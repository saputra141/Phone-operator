package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.NovaOperatorApp
import com.example.ai.AgentPhase
import com.example.ai.AgentPlan
import com.example.ai.AgentStep
import com.example.ai.AiCallResult
import com.example.ai.OperatorActionType
import com.example.ai.RiskLevel
import com.example.ai.ScreenAnalysis
import com.example.ai.StepStatus
import com.example.core.PermissionStatusSnapshot
import com.example.core.PermissionsHelper
import com.example.core.QueryableAppInfo
import com.example.data.OperatorSettings
import com.example.data.db.AutomationTemplateEntity
import com.example.data.db.ExecutionLogEntity
import com.example.data.db.MemoryEntryEntity
import com.example.data.db.TaskRecordEntity
import com.example.ui.navigation.OperatorDestination
import com.example.vision.LiveScreenTelemetry
import com.example.vision.ScreenCaptureService
import com.example.vision.ScreenCaptureState
import com.example.voice.VoiceOperatorManager
import com.example.voice.VoiceState
import com.example.work.ScheduledTaskWorker
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "NovaOperatorVM"

data class AgentConsoleState(
    val phase: AgentPhase = AgentPhase.IDLE,
    val activeTaskId: Long? = null,
    val currentCommand: String = "",
    val currentPlan: AgentPlan? = null,
    val steps: List<AgentStep> = emptyList(),
    val activeStepIndex: Int = -1,
    val isPaused: Boolean = false,
    val pendingConfirmStep: AgentStep? = null,
    val assistantStreamText: String = "",
    val screenAnalysis: ScreenAnalysis? = null,
    val isAnalyzingScreen: Boolean = false,
    val lastError: String? = null,
    val statusBanner: String = "Ready for instruction",
    val usedFallbackModel: Boolean = false
)

data class HubState(
    val queryableApps: List<QueryableAppInfo> = emptyList(),
    val savedDocuments: List<File> = emptyList(),
    val editedPhotos: List<File> = emptyList(),
    val selectedPhotoBitmap: Bitmap? = null,
    val selectedPhotoLabel: String = "",
    val selectedDocumentName: String = "",
    val selectedDocumentPreview: String = "",
    val selectedContactSummary: String = "",
    val clipboardText: String = "",
    val permissions: PermissionStatusSnapshot = PermissionStatusSnapshot()
)

class NovaOperatorViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as NovaOperatorApp).container
    private val repository = container.repository
    private val settingsStore = container.settingsStore
    private val executor = container.actionExecutor
    private val ocrAnalyzer = container.ocrAnalyzer
    private val gemini = container.geminiEngine
    private val appContext = application.applicationContext

    private val _commandInput = MutableStateFlow("")
    val commandInput: StateFlow<String> = _commandInput.asStateFlow()

    private val _agentState = MutableStateFlow(AgentConsoleState())
    val agentState: StateFlow<AgentConsoleState> = _agentState.asStateFlow()

    private val _hubState = MutableStateFlow(HubState())
    val hubState: StateFlow<HubState> = _hubState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _navigateEvents = MutableSharedFlow<OperatorDestination>(extraBufferCapacity = 4)
    val navigateEvents: SharedFlow<OperatorDestination> = _navigateEvents.asSharedFlow()

    val screenTelemetry: StateFlow<LiveScreenTelemetry> = ScreenCaptureState.telemetry

    val settings: StateFlow<OperatorSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, OperatorSettings())

    val tasks: StateFlow<List<TaskRecordEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<ExecutionLogEntity>> = repository.logs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memories: StateFlow<List<MemoryEntryEntity>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val templates: StateFlow<List<AutomationTemplateEntity>> = repository.templates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val voiceManager = VoiceOperatorManager(appContext) { transcript ->
        _commandInput.value = transcript
        _toastEvents.tryEmit("Voice: \"$transcript\"")
        startAutonomousTask(transcript, navigateToOperator = true)
    }
    val voiceState: StateFlow<VoiceState> = voiceManager.state

    private var activeExecutionJob: Job? = null
    private var confirmContinuation: kotlinx.coroutines.CompletableDeferred<Boolean>? = null

    private var lastAutoOcrMs: Long = 0L

    init {
        viewModelScope.launch {
            repository.ensureSeedTemplates()
            refreshHubData()
        }
        viewModelScope.launch {
            settingsStore.settingsFlow.collect { s ->
                voiceManager.setLanguage(s.language)
            }
        }
        // Keep OCR bounding boxes synced automatically with live MediaProjection frames
        viewModelScope.launch {
            screenTelemetry.collect { tel ->
                val now = System.currentTimeMillis()
                val bmp = tel.activeBitmap
                if (tel.isCapturing && !tel.isPaused && bmp != null &&
                    !tel.isOcrFresh && !tel.isScanningOcr &&
                    now - lastAutoOcrMs >= 1800L
                ) {
                    lastAutoOcrMs = now
                    val capturedCount = tel.frameCount
                    ScreenCaptureState.setScanningOcr(true)
                    try {
                        val ocr = ocrAnalyzer.analyze(bmp)
                        ScreenCaptureState.updateOcr(ocr.elements, ocr.fullText, capturedCount)
                    } catch (e: Exception) {
                        ScreenCaptureState.setScanningOcr(false)
                        Log.w(TAG, "Auto-OCR failed on live frame", e)
                    }
                }
            }
        }
    }

    fun updateCommandInput(text: String) {
        _commandInput.value = text
    }

    fun refreshHubData() {
        val perms = PermissionsHelper.snapshot(appContext)
        _hubState.update {
            it.copy(
                queryableApps = executor.getQueryableApps(),
                savedDocuments = executor.listSavedDocuments(),
                editedPhotos = executor.listEditedPhotos(),
                clipboardText = executor.readClipboard(),
                permissions = perms
            )
        }
    }

    // ---- Autonomous Agent Loop: OBSERVE -> ANALYZE -> PLAN -> EXECUTE -> VERIFY -> CONTINUE ----

    fun startAutonomousTask(rawGoal: String, navigateToOperator: Boolean = true) {
        val goal = rawGoal.trim()
        if (goal.isEmpty()) {
            _toastEvents.tryEmit("Please enter or speak an instruction first.")
            return
        }
        val currentSettings = settings.value
        if (!currentSettings.cloudVisionConsent) {
            _agentState.update {
                it.copy(
                    phase = AgentPhase.ERROR,
                    lastError = "Cloud Gemini AI processing is disabled in Settings. Enable it to run autonomous planning.",
                    statusBanner = "Cloud consent disabled"
                )
            }
            if (navigateToOperator) _navigateEvents.tryEmit(OperatorDestination.OPERATOR)
            return
        }

        // Cancel any previous running task cleanly
        activeExecutionJob?.cancel()
        confirmContinuation?.cancel()
        if (navigateToOperator) _navigateEvents.tryEmit(OperatorDestination.OPERATOR)

        activeExecutionJob = viewModelScope.launch {
            var taskId = 0L
            try {
                _agentState.value = AgentConsoleState(
                    phase = AgentPhase.OBSERVE,
                    currentCommand = goal,
                    statusBanner = "Observing screen context & memory…"
                )
                taskId = repository.insertTask(
                    TaskRecordEntity(
                        title = goal.take(48),
                        instruction = goal,
                        status = "RUNNING"
                    )
                )
                _agentState.update { it.copy(activeTaskId = taskId) }
                repository.logEvent(taskId, "OBSERVE", "Task received", goal)

                // Step 1: OBSERVE (always refresh OCR if frame exists & OCR is stale)
                val liveFrame = screenTelemetry.value.activeBitmap
                val observeFrameCount = screenTelemetry.value.frameCount
                var ocrText = screenTelemetry.value.fullOcrText
                if (liveFrame != null && !screenTelemetry.value.isOcrFresh) {
                    try {
                        ScreenCaptureState.setScanningOcr(true)
                        val ocr = ocrAnalyzer.analyze(liveFrame)
                        ocrText = ocr.fullText
                        ScreenCaptureState.updateOcr(ocr.elements, ocr.fullText, observeFrameCount)
                        repository.logEvent(
                            taskId,
                            "OBSERVE",
                            "OCR scanned ${ocr.elements.size} elements",
                            ocr.fullText.take(180)
                        )
                    } catch (e: Exception) {
                        ScreenCaptureState.setScanningOcr(false)
                        Log.w(TAG, "Optional OCR failed during observe", e)
                    }
                }

                // Step 2: ANALYZE & PLAN via Gemini structured JSON
                _agentState.update {
                    it.copy(
                        phase = AgentPhase.PLAN,
                        statusBanner = "Gemini is planning autonomous steps…"
                    )
                }
                val appsSummary = _hubState.value.queryableApps
                    .filter { it.isInstalled }
                    .joinToString(", ") { it.label }
                val memorySummary = memories.value.take(6)
                    .joinToString(" | ") { "${it.keyLabel}: ${it.valueText}" }

                when (
                    val planResult = gemini.createPlan(
                        goal = goal,
                        preferredLanguage = currentSettings.language,
                        ocrContext = ocrText,
                        memoryContext = memorySummary,
                        installedAppsSummary = appsSummary
                    )
                ) {
                    is AiCallResult.Error -> {
                        repository.updateTask(
                            TaskRecordEntity(
                                id = taskId,
                                title = goal.take(48),
                                instruction = goal,
                                status = "FAILED",
                                summary = planResult.message,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                        repository.logEvent(taskId, "ERROR", "Planning failed", planResult.message, false)
                        _agentState.update {
                            it.copy(
                                phase = AgentPhase.ERROR,
                                lastError = planResult.message,
                                statusBanner = "Planning failed"
                            )
                        }
                        return@launch
                    }

                    is AiCallResult.Success -> {
                        val plan = planResult.data
                        _agentState.update {
                            it.copy(
                                currentPlan = plan,
                                steps = plan.steps,
                                usedFallbackModel = planResult.usedFallback,
                                statusBanner = "Plan ready: ${plan.steps.size} steps"
                            )
                        }
                        repository.logEvent(
                            taskId,
                            "PLAN",
                            "Generated ${plan.steps.size} steps",
                            plan.summary
                        )
                        if (currentSettings.speakResponsesTts) {
                            voiceManager.speak(plan.summary)
                        }

                        var verifiedCount = 0
                        var needsUserCount = 0
                        var unverifiedCount = 0
                        var failedCount = 0
                        var skippedCount = 0
                        for (index in plan.steps.indices) {
                            waitWhilePaused()
                            val step = _agentState.value.steps[index]

                            // Check high-risk confirmation guard
                            val needsConfirm = currentSettings.requireHighRiskConfirm &&
                                step.riskLevel == RiskLevel.HIGH
                            if (needsConfirm) {
                                updateStep(index) { it.copy(status = StepStatus.AWAITING_CONFIRM) }
                                _agentState.update {
                                    it.copy(
                                        phase = AgentPhase.AWAITING_CONFIRM,
                                        activeStepIndex = index,
                                        pendingConfirmStep = step,
                                        statusBanner = "Awaiting approval: ${step.title}"
                                    )
                                }
                                if (currentSettings.speakResponsesTts) {
                                    voiceManager.speak("Confirmation required before ${step.title}")
                                }
                                val deferred = kotlinx.coroutines.CompletableDeferred<Boolean>()
                                confirmContinuation = deferred
                                val approved = deferred.await()
                                confirmContinuation = null
                                _agentState.update { it.copy(pendingConfirmStep = null) }
                                if (!approved) {
                                    updateStep(index) {
                                        it.copy(
                                            status = StepStatus.SKIPPED,
                                            resultMessage = "Skipped by user safety confirmation."
                                        )
                                    }
                                    skippedCount++
                                    repository.logEvent(
                                        taskId,
                                        "CONFIRM",
                                        "Skipped step #${step.stepNumber}",
                                        step.title
                                    )
                                    continue
                                }
                            }

                            // EXECUTE with retry
                            updateStep(index) { it.copy(status = StepStatus.RUNNING) }
                            _agentState.update {
                                it.copy(
                                    phase = AgentPhase.EXECUTE,
                                    activeStepIndex = index,
                                    statusBanner = "Executing #${step.stepNumber}: ${step.title}"
                                )
                            }

                            val preActionFrameCount = screenTelemetry.value.frameCount
                            val maxAttempts = (currentSettings.maxRetries + 1).coerceAtLeast(1)
                            var outcomeMessage = ""
                            var succeeded = false
                            for (attempt in 1..maxAttempts) {
                                val execResult = executeSingleStep(goal, step)
                                outcomeMessage = execResult.message
                                succeeded = execResult.success
                                if (succeeded) break
                                if (attempt < maxAttempts) {
                                    repository.logEvent(
                                        taskId,
                                        "RETRY",
                                        "Retrying step #${step.stepNumber} ($attempt/$maxAttempts)",
                                        outcomeMessage,
                                        false
                                    )
                                    delay(900L)
                                }
                            }

                            // VERIFY step honestly based on real side effects & fresh OCR
                            _agentState.update {
                                it.copy(
                                    phase = AgentPhase.VERIFY,
                                    statusBanner = "Verifying #${step.stepNumber}…"
                                )
                            }

                            val isManualHandoff = step.actionType in setOf(
                                OperatorActionType.USER_GUIDANCE,
                                OperatorActionType.COMPOSE_WHATSAPP,
                                OperatorActionType.COMPOSE_SMS,
                                OperatorActionType.OPEN_DIALER
                            ) || (step.actionType == OperatorActionType.PHOTO_EDITOR && _hubState.value.selectedPhotoBitmap == null)

                            val isExternalIntentLaunch = step.actionType in setOf(
                                OperatorActionType.OPEN_APP,
                                OperatorActionType.WEB_SEARCH,
                                OperatorActionType.OPEN_URL,
                                OperatorActionType.YOUTUBE_SEARCH,
                                OperatorActionType.OPEN_SETTINGS
                            )

                            val isLocallyVerifiable = step.actionType in setOf(
                                OperatorActionType.SAVE_DOCUMENT,
                                OperatorActionType.COPY_CLIPBOARD,
                                OperatorActionType.RUN_OCR,
                                OperatorActionType.NAVIGATE_SCREEN
                            ) || (step.actionType == OperatorActionType.PHOTO_EDITOR && _hubState.value.selectedPhotoBitmap != null)

                            val hasNewFrameAfterAction = screenTelemetry.value.frameCount > preActionFrameCount
                            var stepStatus: StepStatus
                            var verifyNote = outcomeMessage

                            if (!succeeded) {
                                stepStatus = StepStatus.FAILED
                            } else if (isManualHandoff) {
                                stepStatus = StepStatus.NEEDS_USER
                                verifyNote = "$outcomeMessage • Menunggu tindakan manual pengguna."
                            } else if (isExternalIntentLaunch && !hasNewFrameAfterAction) {
                                stepStatus = StepStatus.NEEDS_USER
                                verifyNote = "$outcomeMessage • Intent terkirim, namun belum ada verifikasi layar lanjutan."
                            } else if (currentSettings.autoVerifySteps) {
                                when (
                                    val vResult = gemini.verifyStep(
                                        goal = goal,
                                        step = step,
                                        executionOutput = outcomeMessage,
                                        ocrSnapshot = if (hasNewFrameAfterAction || isLocallyVerifiable) {
                                            screenTelemetry.value.fullOcrText
                                        } else ""
                                    )
                                ) {
                                    is AiCallResult.Success -> {
                                        stepStatus = when {
                                            vResult.data.verified -> StepStatus.VERIFIED
                                            isExternalIntentLaunch -> StepStatus.NEEDS_USER
                                            else -> StepStatus.UNVERIFIED
                                        }
                                        verifyNote = "$outcomeMessage • ${vResult.data.observation}"
                                    }
                                    is AiCallResult.Error -> {
                                        // Never falsely report VERIFIED when Gemini verification fails
                                        stepStatus = if (isLocallyVerifiable) StepStatus.VERIFIED else StepStatus.UNVERIFIED
                                        verifyNote = "$outcomeMessage • Verifikasi AI gagal: ${vResult.message}"
                                    }
                                }
                            } else {
                                stepStatus = if (isLocallyVerifiable) StepStatus.VERIFIED else StepStatus.UNVERIFIED
                            }

                            updateStep(index) {
                                it.copy(
                                    status = stepStatus,
                                    resultMessage = verifyNote
                                )
                            }
                            repository.logEvent(
                                taskId,
                                if (stepStatus == StepStatus.NEEDS_USER) "NEEDS_USER" else "VERIFY",
                                "Step #${step.stepNumber}: ${step.title}",
                                verifyNote,
                                stepStatus == StepStatus.VERIFIED
                            )
                            when (stepStatus) {
                                StepStatus.VERIFIED -> verifiedCount++
                                StepStatus.NEEDS_USER -> needsUserCount++
                                StepStatus.UNVERIFIED -> unverifiedCount++
                                StepStatus.FAILED -> failedCount++
                                StepStatus.SKIPPED -> skippedCount++
                                else -> Unit
                            }

                            repository.updateTask(
                                TaskRecordEntity(
                                    id = taskId,
                                    title = goal.take(48),
                                    instruction = goal,
                                    status = "RUNNING",
                                    stepsTotal = plan.steps.size,
                                    stepsCompleted = verifiedCount,
                                    summary = plan.summary,
                                    updatedAt = System.currentTimeMillis()
                                )
                            )

                            if (index < plan.steps.lastIndex) {
                                _agentState.update {
                                    it.copy(
                                        phase = AgentPhase.CONTINUE,
                                        statusBanner = "Proceeding to next step…"
                                    )
                                }
                                delay(450L)
                            }
                        }

                        // HONEST final status: COMPLETED ONLY when EVERY planned step is genuinely verified
                        val finalStatus = when {
                            plan.steps.isNotEmpty() && verifiedCount == plan.steps.size -> "COMPLETED"
                            failedCount == 0 && skippedCount == 0 && (needsUserCount > 0 || unverifiedCount > 0) -> "NEEDS_USER"
                            (verifiedCount > 0 || needsUserCount > 0 || unverifiedCount > 0) && (failedCount > 0 || skippedCount > 0) -> "PARTIAL"
                            else -> "FAILED"
                        }
                        val finalPhase = when (finalStatus) {
                            "COMPLETED" -> AgentPhase.COMPLETED
                            "NEEDS_USER" -> AgentPhase.AWAITING_CONFIRM
                            "PARTIAL" -> AgentPhase.PAUSED
                            else -> AgentPhase.ERROR
                        }
                        val statusSummary = if (currentSettings.language == "id") {
                            when (finalStatus) {
                                "COMPLETED" -> "Selesai penuh: $verifiedCount/${plan.steps.size} langkah terverifikasi"
                                "NEEDS_USER" -> "Belum selesai: $verifiedCount/${plan.steps.size} terverifikasi, ${needsUserCount + unverifiedCount} perlu aksi/cek layar"
                                "PARTIAL" -> "Sebagian selesai: $verifiedCount terverifikasi, $failedCount gagal, $skippedCount dilewati"
                                else -> "Gagal: $failedCount langkah gagal diverifikasi"
                            }
                        } else {
                            when (finalStatus) {
                                "COMPLETED" -> "Completed: $verifiedCount/${plan.steps.size} steps verified"
                                "NEEDS_USER" -> "In progress: $verifiedCount/${plan.steps.size} verified, ${needsUserCount + unverifiedCount} need user/screen check"
                                "PARTIAL" -> "Partial: $verifiedCount verified, $failedCount failed, $skippedCount skipped"
                                else -> "Failed: $failedCount step(s) failed"
                            }
                        }

                        repository.updateTask(
                            TaskRecordEntity(
                                id = taskId,
                                title = goal.take(48),
                                instruction = goal,
                                status = finalStatus,
                                stepsTotal = plan.steps.size,
                                stepsCompleted = verifiedCount,
                                summary = statusSummary,
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                        _agentState.update {
                            it.copy(
                                phase = finalPhase,
                                statusBanner = statusSummary
                            )
                        }
                        refreshHubData()
                        if (currentSettings.speakResponsesTts) {
                            voiceManager.speak(statusSummary)
                        }
                    }
                }
            } catch (_: CancellationException) {
                if (taskId > 0L) {
                    repository.updateTask(
                        TaskRecordEntity(
                            id = taskId,
                            title = goal.take(48),
                            instruction = goal,
                            status = "STOPPED",
                            summary = "Stopped by user emergency stop.",
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    repository.logEvent(taskId, "STOPPED", "Emergency stop", "Execution cancelled.", false)
                }
                throw CancellationException("Stopped")
            } catch (e: Exception) {
                Log.e(TAG, "Autonomous task failed", e)
                _agentState.update {
                    it.copy(
                        phase = AgentPhase.ERROR,
                        lastError = e.localizedMessage ?: "Unexpected operator error.",
                        statusBanner = "Error occurred"
                    )
                }
            }
        }
    }

    private suspend fun executeSingleStep(
        goal: String,
        step: AgentStep
    ): com.example.core.ExecutionResult = withContext(Dispatchers.Main) {
        when (step.actionType) {
            OperatorActionType.OPEN_APP -> executor.launchAppByNameOrPackage(step.target)
            OperatorActionType.WEB_SEARCH -> executor.openWebSearch(step.target)
            OperatorActionType.OPEN_URL -> executor.openUrl(step.target)
            OperatorActionType.YOUTUBE_SEARCH -> executor.openYouTubeSearch(step.target)
            OperatorActionType.OPEN_SETTINGS -> executor.openSettings(step.target)
            OperatorActionType.COMPOSE_WHATSAPP -> executor.composeWhatsAppMessage(step.target, step.payload)
            OperatorActionType.COMPOSE_SMS -> executor.composeSmsMessage(step.target, step.payload)
            OperatorActionType.OPEN_DIALER -> executor.openDialer(step.target)
            OperatorActionType.COPY_CLIPBOARD -> executor.copyToClipboard(step.target, step.payload)
            OperatorActionType.SAVE_DOCUMENT -> {
                val docContent = if (step.payload.length >= 60) {
                    step.payload
                } else {
                    // Ask Gemini to write rich research/document body when payload is short
                    when (
                        val generated = gemini.streamAssistantReply(
                            "Create a well-structured concise document titled '${step.target}' for user goal: $goal. Additional context: ${step.payload}"
                        ) { partial ->
                            _agentState.update { it.copy(assistantStreamText = partial) }
                        }
                    ) {
                        is AiCallResult.Success -> generated.data
                        is AiCallResult.Error -> step.payload.ifBlank { "Summary for: $goal" }
                    }
                }
                executor.saveDocumentLocally(step.target.ifBlank { "nova_summary" }, docContent)
            }
            OperatorActionType.RUN_OCR -> {
                val bmp = screenTelemetry.value.activeBitmap
                if (bmp == null) {
                    com.example.core.ExecutionResult(
                        false,
                        "No active screen frame. Start Live Capture or pick a screenshot first."
                    )
                } else {
                    try {
                        val ocr = ocrAnalyzer.analyze(bmp)
                        ScreenCaptureState.updateOcr(ocr.elements, ocr.fullText)
                        com.example.core.ExecutionResult(
                            true,
                            "Detected ${ocr.elements.size} text elements via ML Kit OCR."
                        )
                    } catch (e: Exception) {
                        com.example.core.ExecutionResult(false, "OCR failed: ${e.localizedMessage}")
                    }
                }
            }
            OperatorActionType.NAVIGATE_SCREEN -> {
                val dest = OperatorDestination.fromRoute(step.target)
                _navigateEvents.tryEmit(dest)
                com.example.core.ExecutionResult(true, "Navigated to ${dest.label} screen.")
            }
            OperatorActionType.PHOTO_EDITOR -> {
                val src = _hubState.value.selectedPhotoBitmap
                if (src != null) {
                    val caption = step.target.ifBlank { "Edited by Nova Operator" }
                    executor.renderTextOverlayOnPhoto(src, caption)
                } else {
                    _navigateEvents.tryEmit(OperatorDestination.AUTOMATION)
                    com.example.core.ExecutionResult(
                        true,
                        "Opened Photo Caption Studio. Pick a photo to apply caption '${step.target}'."
                    )
                }
            }
            OperatorActionType.USER_GUIDANCE -> {
                com.example.core.ExecutionResult(
                    true,
                    "${step.target}${if (step.payload.isNotBlank()) " — ${step.payload}" else ""}"
                )
            }
        }
    }

    private suspend fun waitWhilePaused() {
        while (_agentState.value.isPaused) {
            delay(250L)
        }
    }

    private fun updateStep(index: Int, transform: (AgentStep) -> AgentStep) {
        _agentState.update { state ->
            if (index !in state.steps.indices) return@update state
            val updated = state.steps.toMutableList()
            updated[index] = transform(updated[index])
            state.copy(steps = updated)
        }
    }

    fun respondToConfirmation(approved: Boolean) {
        confirmContinuation?.complete(approved)
    }

    fun pauseAll() {
        _agentState.update { it.copy(isPaused = true, phase = AgentPhase.PAUSED, statusBanner = "Paused by user") }
        ScreenCaptureState.setPaused(true)
        _toastEvents.tryEmit("Operator paused.")
    }

    fun resumeAll() {
        _agentState.update { it.copy(isPaused = false, statusBanner = "Resuming…") }
        ScreenCaptureState.setPaused(false)
        _toastEvents.tryEmit("Operator resumed.")
    }

    fun emergencyStop() {
        hapticPulse()
        activeExecutionJob?.cancel()
        activeExecutionJob = null
        confirmContinuation?.complete(false)
        confirmContinuation = null
        voiceManager.stopListening()
        voiceManager.stopSpeaking()
        if (screenTelemetry.value.isCapturing) {
            ScreenCaptureService.stop(appContext)
        }
        ScreenCaptureState.setPaused(false)
        _agentState.update {
            it.copy(
                phase = AgentPhase.STOPPED,
                isPaused = false,
                pendingConfirmStep = null,
                statusBanner = "EMERGENCY STOP activated"
            )
        }
        _toastEvents.tryEmit("Emergency Stop triggered. All operations halted.")
    }

    // ---- Quick Gemini streaming query (Research / Q&A) ----
    fun askQuickGemini(prompt: String) {
        if (prompt.isBlank()) return
        if (!settings.value.cloudVisionConsent) {
            _toastEvents.tryEmit("Enable Gemini Cloud consent in Settings first.")
            return
        }
        viewModelScope.launch {
            _agentState.update {
                it.copy(assistantStreamText = "", lastError = null, statusBanner = "Streaming Gemini response…")
            }
            when (
                val res = gemini.streamAssistantReply(prompt) { partial ->
                    _agentState.update { it.copy(assistantStreamText = partial) }
                }
            ) {
                is AiCallResult.Success -> {
                    _agentState.update {
                        it.copy(
                            assistantStreamText = res.data,
                            usedFallbackModel = res.usedFallback,
                            statusBanner = "Response ready"
                        )
                    }
                    if (settings.value.speakResponsesTts) {
                        voiceManager.speak(res.data.take(260))
                    }
                }
                is AiCallResult.Error -> {
                    _agentState.update { it.copy(lastError = res.message, statusBanner = "AI request failed") }
                }
            }
        }
    }

    // ---- Live Screen Vision & ML Kit OCR ----

    fun analyzeActiveScreen(userQuestion: String = "") {
        val initialFrame = screenTelemetry.value.activeBitmap
        if (initialFrame == null) {
            _toastEvents.tryEmit("Start Live Capture or load a screenshot first.")
            return
        }
        if (!settings.value.cloudVisionConsent) {
            _toastEvents.tryEmit("Cloud AI screen analysis is disabled in Settings.")
            return
        }
        if (_agentState.value.isAnalyzingScreen) {
            _toastEvents.tryEmit("Screen analysis is already running. Please wait for the result.")
            return
        }

        viewModelScope.launch {
            var analysisFrame: Bitmap? = null
            _agentState.update {
                it.copy(
                    isAnalyzingScreen = true,
                    lastError = null,
                    statusBanner = "Waiting for the screen to settle before careful inspection…"
                )
            }
            try {
                // Let animations, navigation transitions, and asynchronously loaded UI finish.
                // Always analyze one immutable bitmap snapshot rather than a changing live frame.
                delay(1_200L)
                val latestTelemetry = screenTelemetry.value
                val sourceFrame = latestTelemetry.activeBitmap ?: initialFrame
                analysisFrame = sourceFrame.copy(Bitmap.Config.ARGB_8888, false)
                    ?: throw IllegalStateException("Could not create a stable screenshot snapshot.")
                val capturedFrameCount = latestTelemetry.frameCount

                _agentState.update {
                    it.copy(statusBanner = "Reading all visible text and screen elements…")
                }
                ScreenCaptureState.setScanningOcr(true)
                val ocrRes = try {
                    ocrAnalyzer.analyze(analysisFrame!!)
                } catch (e: Exception) {
                    Log.w(TAG, "OCR failed before Gemini vision", e)
                    null
                } finally {
                    ScreenCaptureState.setScanningOcr(false)
                }

                if (ocrRes != null) {
                    ScreenCaptureState.updateOcr(
                        ocrRes.elements,
                        ocrRes.fullText,
                        capturedFrameCount
                    )
                }
                val elementsSummary = ocrRes?.elements?.take(100)?.joinToString("\n") { el ->
                    "#${el.id} '${el.text}' box=[${el.bounds.left},${el.bounds.top},${el.bounds.right},${el.bounds.bottom}] center=(${el.centerX},${el.centerY}) ${if (el.likelyInteractive) "[POSSIBLE CONTROL]" else ""}"
                }.orEmpty()
                val language = settings.value.language
                val inspectionPrompt = buildString {
                    append("Perform a careful, deliberate visual inspection of this exact Android screenshot. ")
                    append("Do not rush and do not guess. First identify the app and current screen, then describe the visible layout, ")
                    append("read important text, identify controls and their approximate positions, and explain the current UI state. ")
                    append("Use OCR as supporting evidence, but inspect the image itself because OCR can miss icons, labels, dialogs, ")
                    append("selected states, and visual relationships. Distinguish clearly between observed facts and uncertainty. ")
                    append("Only suggest an action when its target is clearly visible. If the target is ambiguous, say so and request clarification. ")
                    if (userQuestion.isNotBlank()) append(" User's question: $userQuestion")
                }

                _agentState.update {
                    it.copy(statusBanner = "Gemini inspection pass 1 of 2…")
                }
                val firstPass = gemini.analyzeScreen(
                    bitmap = analysisFrame!!,
                    ocrText = ocrRes?.fullText.orEmpty(),
                    ocrElementsSummary = elementsSummary,
                    userQuestion = inspectionPrompt,
                    language = language
                )
                if (firstPass is AiCallResult.Error) {
                    throw IllegalStateException(firstPass.message)
                }
                val firstAnalysis = (firstPass as AiCallResult.Success).data

                // Independent verification pass: ask Gemini to challenge its first interpretation
                // against the same frozen screenshot and OCR evidence before showing recommendations.
                _agentState.update {
                    it.copy(statusBanner = "Cross-checking screen details and action target…")
                }
                val verificationPrompt = buildString {
                    append("This is a verification pass. Re-inspect the screenshot independently and check the first analysis ")
                    append("for incorrect text, missed controls, wrong screen identification, and unsupported coordinates. ")
                    append("Correct any mistake; never copy a claim that is not visible in the screenshot. ")
                    append("If the first analysis is accurate, return the same interpretation. ")
                    append("First-pass interpretation: ")
                    append("screen=${firstAnalysis.activeContext}; summary=${firstAnalysis.summary}; ")
                    append("suggestedAction=${firstAnalysis.suggestedAction}; target=${firstAnalysis.targetLabel}; ")
                    append("confidence=${firstAnalysis.confidence}.")
                    if (userQuestion.isNotBlank()) append(" User's question: $userQuestion")
                }
                val verification = gemini.analyzeScreen(
                    bitmap = analysisFrame!!,
                    ocrText = ocrRes?.fullText.orEmpty(),
                    ocrElementsSummary = elementsSummary,
                    userQuestion = verificationPrompt,
                    language = language
                )
                val verifiedAnalysis = when (verification) {
                    is AiCallResult.Success -> verification.data
                    is AiCallResult.Error -> {
                        Log.w(TAG, "Second-pass verification unavailable: ${verification.message}")
                        firstAnalysis
                    }
                }

                // Ground target coordinates by matching the verified label to OCR evidence.
                val labelLower = verifiedAnalysis.targetLabel?.trim()?.lowercase().orEmpty()
                val matchedEl = if (labelLower.length >= 2) {
                    ocrRes?.elements?.firstOrNull {
                        it.text.equals(verifiedAnalysis.targetLabel, ignoreCase = true) ||
                            it.text.lowercase().contains(labelLower)
                    }
                } else null
                val finalX = matchedEl?.centerX ?: verifiedAnalysis.targetX
                val finalY = matchedEl?.centerY ?: verifiedAnalysis.targetY
                val grounded = verifiedAnalysis.copy(targetX = finalX, targetY = finalY)

                ScreenCaptureState.setTargetCoordinate(finalX, finalY, grounded.targetLabel)
                _agentState.update {
                    it.copy(
                        isAnalyzingScreen = false,
                        screenAnalysis = grounded,
                        usedFallbackModel = (firstPass as AiCallResult.Success).usedFallback,
                        statusBanner = if (verification is AiCallResult.Success) {
                            "Screen inspected and independently cross-checked"
                        } else {
                            "Screen inspected; verification pass unavailable"
                        }
                    )
                }
                repository.logEvent(
                    0L,
                    "VISION",
                    "Verified screen inspection: ${grounded.activeContext}",
                    grounded.summary
                )
                if (settings.value.speakResponsesTts) {
                    voiceManager.speak(grounded.summary)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Careful screen analysis failed", e)
                _agentState.update {
                    it.copy(
                        isAnalyzingScreen = false,
                        lastError = e.localizedMessage ?: "Screen analysis failed.",
                        statusBanner = "Screen inspection failed"
                    )
                }
            } finally {
                analysisFrame?.let { if (!it.isRecycled) it.recycle() }
                ScreenCaptureState.setScanningOcr(false)
                _agentState.update { it.copy(isAnalyzingScreen = false) }
            }
        }
    }

    fun runOcrOnlyOnActiveFrame() {
        val frame = screenTelemetry.value.activeBitmap ?: run {
            _toastEvents.tryEmit("No screenshot loaded yet.")
            return
        }
        val frameCount = screenTelemetry.value.frameCount
        viewModelScope.launch {
            ScreenCaptureState.setScanningOcr(true)
            try {
                val res = ocrAnalyzer.analyze(frame)
                ScreenCaptureState.updateOcr(res.elements, res.fullText, frameCount)
                _toastEvents.tryEmit("OCR synced: ${res.elements.size} text elements detected.")
            } catch (e: Exception) {
                ScreenCaptureState.setScanningOcr(false)
                _toastEvents.tryEmit("OCR failed: ${e.localizedMessage}")
            }
        }
    }

    fun loadScreenshotFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val stream = appContext.contentResolver.openInputStream(uri)
                val bmp = BitmapFactory.decodeStream(stream)
                stream?.close()
                if (bmp != null) {
                    ScreenCaptureState.updateFrame(bmp, "Loaded Image", clearOldOcr = true)
                    val loadedCount = screenTelemetry.value.frameCount
                    ScreenCaptureState.setScanningOcr(true)
                    val ocr = ocrAnalyzer.analyze(bmp)
                    ScreenCaptureState.updateOcr(ocr.elements, ocr.fullText, loadedCount)
                    _toastEvents.tryEmit("Loaded frame & synced ${ocr.elements.size} OCR elements.")
                }
            } catch (e: Exception) {
                ScreenCaptureState.setScanningOcr(false)
                _toastEvents.tryEmit("Failed to load image: ${e.localizedMessage}")
            }
        }
    }

    fun loadPhotoForEditing(uri: Uri, label: String = "Selected Photo") {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val stream = appContext.contentResolver.openInputStream(uri)
                val bmp = BitmapFactory.decodeStream(stream)
                stream?.close()
                if (bmp != null) {
                    _hubState.update { it.copy(selectedPhotoBitmap = bmp, selectedPhotoLabel = label) }
                    _toastEvents.tryEmit("Photo loaded into Caption Studio.")
                }
            } catch (e: Exception) {
                _toastEvents.tryEmit("Could not decode photo: ${e.localizedMessage}")
            }
        }
    }

    fun applyCaptionOverlayAndSave(caption: String) {
        val bmp = _hubState.value.selectedPhotoBitmap ?: run {
            _toastEvents.tryEmit("Pick a photo first.")
            return
        }
        if (caption.isBlank()) {
            _toastEvents.tryEmit("Enter overlay caption text.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val res = executor.renderTextOverlayOnPhoto(bmp, caption)
            _toastEvents.tryEmit(res.message)
            if (res.success) {
                repository.logEvent(0L, "PHOTO", "Edited photo saved", res.message)
                refreshHubData()
            }
        }
    }

    fun setDocumentPreview(name: String, preview: String) {
        _hubState.update { it.copy(selectedDocumentName = name, selectedDocumentPreview = preview) }
    }

    fun setSelectedContact(summary: String) {
        _hubState.update { it.copy(selectedContactSummary = summary) }
    }

    fun copyClipboard(label: String, text: String) {
        val res = executor.copyToClipboard(label, text)
        _toastEvents.tryEmit(res.message)
        refreshHubData()
    }

    fun launchApp(target: String) {
        val res = executor.launchAppByNameOrPackage(target)
        _toastEvents.tryEmit(res.message)
    }

    fun openSettingsScreen(category: String) {
        val res = executor.openSettings(category)
        _toastEvents.tryEmit(res.message)
    }

    fun openWebSearch(query: String) {
        val res = executor.openWebSearch(query)
        _toastEvents.tryEmit(res.message)
    }

    fun shareArtifact(file: File, mimeType: String) {
        val res = executor.shareFile(file, mimeType)
        _toastEvents.tryEmit(res.message)
    }

    fun openPhotoInExternalEditor(file: File) {
        val res = executor.editImageWithExternalApp(file)
        _toastEvents.tryEmit(res.message)
    }

    fun deleteArtifact(file: File) {
        val res = executor.deleteLocalArtifact(file.absolutePath)
        _toastEvents.tryEmit(res.message)
        refreshHubData()
    }

    // ---- Scheduled Tasks (Real WorkManager) ----
    fun scheduleTask(title: String, instruction: String, delayMinutes: Int) {
        viewModelScope.launch {
            val cleanDelay = delayMinutes.coerceAtLeast(1)
            val taskId = repository.insertTask(
                TaskRecordEntity(
                    title = title.ifBlank { instruction.take(40) },
                    instruction = instruction,
                    status = "SCHEDULED",
                    scheduledDelayMinutes = cleanDelay
                )
            )
            val data = Data.Builder()
                .putLong(ScheduledTaskWorker.KEY_TASK_ID, taskId)
                .putString(ScheduledTaskWorker.KEY_TITLE, title.ifBlank { "Nova Scheduled Task" })
                .putString(ScheduledTaskWorker.KEY_INSTRUCTION, instruction)
                .build()
            val req = OneTimeWorkRequestBuilder<ScheduledTaskWorker>()
                .setInitialDelay(cleanDelay.toLong(), TimeUnit.MINUTES)
                .setInputData(data)
                .build()
            WorkManager.getInstance(appContext).enqueue(req)
            repository.logEvent(taskId, "SCHEDULE", "Scheduled in $cleanDelay min", instruction)
            _toastEvents.tryEmit("Scheduled \"$title\" in $cleanDelay min.")
        }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch { repository.deleteTask(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            _toastEvents.tryEmit("Execution history cleared.")
        }
    }

    fun addMemory(keyLabel: String, valueText: String, category: String) {
        if (keyLabel.isBlank() || valueText.isBlank()) return
        viewModelScope.launch {
            repository.addMemory(keyLabel, valueText, category)
            _toastEvents.tryEmit("Saved to task memory.")
        }
    }

    fun deleteMemory(entry: MemoryEntryEntity) {
        viewModelScope.launch { repository.deleteMemory(entry) }
    }

    fun addTemplate(title: String, description: String, prompt: String, category: String) {
        if (title.isBlank() || prompt.isBlank()) return
        viewModelScope.launch {
            repository.addTemplate(title, description, prompt, category)
            _toastEvents.tryEmit("Automation template saved.")
        }
    }

    fun deleteTemplate(template: AutomationTemplateEntity) {
        viewModelScope.launch { repository.deleteTemplate(template) }
    }

    // ---- Voice Controls ----
    fun toggleVoiceListening() {
        if (voiceState.value.isListening) {
            voiceManager.stopListening()
        } else {
            voiceManager.startListening()
        }
    }

    fun stopVoiceSpeaking() {
        voiceManager.stopSpeaking()
    }

    // ---- Settings ----
    fun setLanguage(lang: String) = viewModelScope.launch { settingsStore.updateLanguage(lang) }
    fun setCloudConsent(v: Boolean) = viewModelScope.launch { settingsStore.setCloudConsent(v) }
    fun setHighRiskConfirm(v: Boolean) = viewModelScope.launch { settingsStore.setHighRiskConfirm(v) }
    fun setSpeakTts(v: Boolean) = viewModelScope.launch { settingsStore.setSpeakTts(v) }
    fun setContinuousVoice(v: Boolean) = viewModelScope.launch { settingsStore.setContinuousVoice(v) }
    fun setAutoVerify(v: Boolean) = viewModelScope.launch { settingsStore.setAutoVerify(v) }
    fun setMaxRetries(v: Int) = viewModelScope.launch { settingsStore.setMaxRetries(v) }

    fun saveAssistantTextAsDocument() {
        val text = _agentState.value.assistantStreamText
        if (text.isBlank()) {
            _toastEvents.tryEmit("No generated content to save yet.")
            return
        }
        val title = _agentState.value.currentCommand.ifBlank { "nova_report" }
        val res = executor.saveDocumentLocally(title, text)
        _toastEvents.tryEmit(res.message)
        refreshHubData()
    }

    fun stopLiveCapture() {
        ScreenCaptureService.stop(appContext)
    }

    fun showToast(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun hapticPulse() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Vibrator::class.java)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(140L, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } catch (_: Exception) {
        }
    }

    override fun onCleared() {
        voiceManager.release()
        super.onCleared()
    }
}
