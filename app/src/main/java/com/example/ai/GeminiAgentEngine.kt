package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiAgentEngine"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiAgentEngine {

    private val plannerInstruction = content("system") {
        text(
            """
            You are Nova Operator, an autonomous Android AI smartphone operator agent.
            You receive a natural language goal (Bahasa Indonesia or English), optional screen OCR context,
            optional task memory, and list of available compliant Android tools.
            Plan precise, executable sequential steps using ONLY these actionType values:
            - OPEN_APP (target = app name or package, e.g. Chrome, YouTube, WhatsApp, Settings, Facebook)
            - WEB_SEARCH (target = search query string)
            - OPEN_URL (target = full https URL)
            - YOUTUBE_SEARCH (target = video search query)
            - OPEN_SETTINGS (target = bluetooth, wifi, display, sound, battery, apps, storage, location, airplane, main)
            - COMPOSE_WHATSAPP (target = phone digits or empty, payload = drafted message text). ALWAYS riskLevel = HIGH.
            - COMPOSE_SMS (target = phone digits or empty, payload = drafted SMS text). ALWAYS riskLevel = HIGH.
            - OPEN_DIALER (target = phone number). riskLevel = MEDIUM.
            - COPY_CLIPBOARD (target = label, payload = text to copy)
            - SAVE_DOCUMENT (target = document title, payload = full summarized or structured document content)
            - RUN_OCR (target = current_screen, payload = reason)
            - NAVIGATE_SCREEN (target = home, operator, live, tasks, files, automation, settings)
            - PHOTO_EDITOR (target = caption overlay text, payload = guidance)
            - USER_GUIDANCE (target = clear instruction for user manual confirmation or next step, payload = details)

            Be honest about Android security boundaries: messaging sends, payments, deletions, and sensitive system toggles
            require explicit user confirmation (mark riskLevel = HIGH). Respond strictly in the user's language (id or en).
            """.trimIndent()
        )
    }

    private val planSchema = Schema.obj(
        properties = mapOf(
            "language" to Schema.enumeration(listOf("id", "en"), description = "Detected user language"),
            "summary" to Schema.string(description = "Concise 1-2 sentence plan overview"),
            "safetyNote" to Schema.string(description = "Safety or confirmation reminder for the user"),
            "steps" to Schema.array(
                description = "Ordered list of executable autonomous steps (2 to 6 steps)",
                items = Schema.obj(
                    properties = mapOf(
                        "stepNumber" to Schema.integer(description = "1-based step index"),
                        "title" to Schema.string(description = "Short action title"),
                        "rationale" to Schema.string(description = "Why this step is needed"),
                        "actionType" to Schema.enumeration(
                            OperatorActionType.entries.map { it.name },
                            description = "Tool action enum"
                        ),
                        "target" to Schema.string(description = "Primary parameter (query, app name, URL, title, setting)"),
                        "payload" to Schema.string(description = "Secondary parameter (draft message, document body, caption)"),
                        "riskLevel" to Schema.enumeration(
                            RiskLevel.entries.map { it.name },
                            description = "Risk classification"
                        ),
                        "verifyHint" to Schema.string(description = "How to verify this step succeeded")
                    )
                )
            )
        )
    )

    private val visionSchema = Schema.obj(
        properties = mapOf(
            "activeContext" to Schema.string(description = "Likely app or screen shown"),
            "summary" to Schema.string(description = "What is visible on the screen"),
            "suggestedAction" to Schema.string(description = "Recommended next operator action"),
            "keyElements" to Schema.array(
                items = Schema.string(),
                description = "Detected buttons, inputs, titles, or key content"
            ),
            "confidence" to Schema.double(description = "Confidence score 0.0 to 1.0"),
            "targetX" to Schema.integer(description = "Optional pixel X coordinate of recommended focus element", nullable = true),
            "targetY" to Schema.integer(description = "Optional pixel Y coordinate of recommended focus element", nullable = true),
            "targetLabel" to Schema.string(description = "Label of the focused element", nullable = true)
        ),
        optionalProperties = listOf("targetX", "targetY", "targetLabel")
    )

    private val verifySchema = Schema.obj(
        properties = mapOf(
            "verified" to Schema.boolean(description = "Whether the step execution looks successful"),
            "observation" to Schema.string(description = "Observed outcome explanation"),
            "nextActionAdvice" to Schema.string(description = "Whether to continue, retry, or ask user")
        )
    )

    private fun buildJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        maxTokens: Int,
        includePlannerInstruction: Boolean = false
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = if (includePlannerInstruction) plannerInstruction else null
    )

    private fun buildTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content("system") {
                text("You are Nova Operator, a concise, capable Android AI agent. Reply in the user's language (Bahasa Indonesia or English). Provide accurate, structured, immediately actionable results.")
            }
        )

    private val verifierInstruction = content("system") {
        text(
            """
            You are Nova Operator's strict step verifier.
            Never claim verified=true just because an Android Intent was launched if the user's goal still requires work inside that external app or manual confirmation.
            Return verified=true ONLY when concrete evidence confirms this specific step finished completely (for example: a file was saved with bytes verified, clipboard verified, photo PNG saved, or OCR explicitly shows the target state).
            If the result requires manual user review/action or no post-action OCR confirms it, set verified=false and clearly explain what remains unfinished.
            """.trimIndent()
        )
    }

    private val primaryPlanner by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, planSchema, 8192, true) }
    private val fallbackPlanner by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, planSchema, 8192, true) }

    private val primaryVision by lazy { buildJsonModel(PRIMARY_MODEL, ThinkingLevel.LOW, visionSchema, 4096) }
    private val fallbackVision by lazy { buildJsonModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, visionSchema, 4096) }

    private val primaryVerifier by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = verifySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = verifierInstruction
        )
    }
    private val fallbackVerifier by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = verifySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            },
            systemInstruction = verifierInstruction
        )
    }

    private val primaryResearch by lazy { buildTextModel(PRIMARY_MODEL, ThinkingLevel.LOW) }
    private val fallbackResearch by lazy { buildTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): Pair<T, Boolean> {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) } to false
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) } to true
    }

    suspend fun createPlan(
        goal: String,
        preferredLanguage: String,
        ocrContext: String,
        memoryContext: String,
        installedAppsSummary: String
    ): AiCallResult<AgentPlan> {
        return try {
            val prompt = buildString {
                appendLine("User instruction: $goal")
                appendLine("Preferred language: $preferredLanguage")
                if (installedAppsSummary.isNotBlank()) {
                    appendLine("Queryable installed apps: $installedAppsSummary")
                }
                if (memoryContext.isNotBlank()) {
                    appendLine("Relevant task memory: $memoryContext")
                }
                if (ocrContext.isNotBlank()) {
                    appendLine("Current screen OCR snapshot (truncated):\n${ocrContext.take(1800)}")
                }
            }
            val (jsonText, usedFallback) = runWithFallback(primaryPlanner, fallbackPlanner) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) {
                return AiCallResult.Error("Gemini returned an empty plan.")
            }
            val obj = JSONObject(jsonText)
            val stepsArray = obj.getJSONArray("steps")
            val parsedSteps = (0 until stepsArray.length()).map { idx ->
                val s = stepsArray.getJSONObject(idx)
                val actionStr = s.optString("actionType", OperatorActionType.USER_GUIDANCE.name)
                val riskStr = s.optString("riskLevel", RiskLevel.LOW.name)
                AgentStep(
                    stepNumber = s.optInt("stepNumber", idx + 1),
                    title = s.optString("title", "Step ${idx + 1}"),
                    rationale = s.optString("rationale", ""),
                    actionType = runCatching { OperatorActionType.valueOf(actionStr) }
                        .getOrDefault(OperatorActionType.USER_GUIDANCE),
                    target = s.optString("target", ""),
                    payload = s.optString("payload", ""),
                    riskLevel = runCatching { RiskLevel.valueOf(riskStr) }
                        .getOrDefault(RiskLevel.LOW),
                    verifyHint = s.optString("verifyHint", "")
                )
            }
            AiCallResult.Success(
                AgentPlan(
                    goal = goal,
                    language = obj.optString("language", preferredLanguage),
                    summary = obj.optString("summary", "Autonomous execution plan generated."),
                    steps = parsedSteps,
                    safetyNote = obj.optString("safetyNote", "High-risk actions require your approval.")
                ),
                usedFallback = usedFallback
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "createPlan timed out", e)
            AiCallResult.Error("Planning timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "createPlan failed", e)
            AiCallResult.Error(e.localizedMessage ?: "Failed to generate execution plan.")
        }
    }

    suspend fun analyzeScreen(
        bitmap: Bitmap,
        ocrText: String,
        ocrElementsSummary: String,
        userQuestion: String,
        language: String
    ): AiCallResult<ScreenAnalysis> {
        return try {
            // Preserve crisp detail up to 1440px so small Android labels remain readable
            val safeBitmap = scaleForUpload(bitmap, maxEdge = 1440)
            val request = content {
                image(safeBitmap)
                text(
                    buildString {
                        appendLine("Analyze this Android screen screenshot accurately and respond in language '$language'.")
                        appendLine("Uploaded image dimensions: ${safeBitmap.width}x${safeBitmap.height}.")
                        appendLine("CRITICAL: Only report text, apps, and buttons you can actually SEE or confirm from OCR. Never guess unseen screens.")
                        appendLine("If selecting targetX/targetY, return exact pixel coordinates within [0..${safeBitmap.width}, 0..${safeBitmap.height}] matching the element center.")
                        if (userQuestion.isNotBlank()) appendLine("User focus question: $userQuestion")
                        if (ocrText.isNotBlank()) appendLine("On-device ML Kit OCR (reading order):\n${ocrText.take(3500)}")
                        if (ocrElementsSummary.isNotBlank()) appendLine("Detected elements with exact coordinates:\n${ocrElementsSummary.take(2500)}")
                    }
                )
            }
            val (jsonText, usedFallback) = runWithFallback(primaryVision, fallbackVision) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(request).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) buffer.append(delta)
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) {
                return AiCallResult.Error("Gemini returned an empty screen analysis.")
            }
            val obj = JSONObject(jsonText.trim())
            val elementsArr = obj.optJSONArray("keyElements")
            val keyList = if (elementsArr != null) {
                (0 until elementsArr.length()).map { elementsArr.getString(it) }
            } else emptyList()
            val scaleX = bitmap.width.toFloat() / safeBitmap.width.coerceAtLeast(1)
            val scaleY = bitmap.height.toFloat() / safeBitmap.height.coerceAtLeast(1)
            val rawX = if (obj.has("targetX") && !obj.isNull("targetX")) obj.optInt("targetX") else null
            val rawY = if (obj.has("targetY") && !obj.isNull("targetY")) obj.optInt("targetY") else null
            val clampedX = rawX?.let { (it * scaleX).toInt().coerceIn(0, bitmap.width) }
            val clampedY = rawY?.let { (it * scaleY).toInt().coerceIn(0, bitmap.height) }
            AiCallResult.Success(
                ScreenAnalysis(
                    activeContext = obj.optString("activeContext", "Android Screen"),
                    summary = obj.optString("summary", ""),
                    suggestedAction = obj.optString("suggestedAction", ""),
                    keyElements = keyList,
                    confidence = obj.optDouble("confidence", 0.7).coerceIn(0.0, 1.0),
                    targetX = clampedX,
                    targetY = clampedY,
                    targetLabel = if (obj.has("targetLabel") && !obj.isNull("targetLabel")) obj.optString("targetLabel") else null
                ),
                usedFallback = usedFallback
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "analyzeScreen timed out", e)
            AiCallResult.Error("Screen analysis timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "analyzeScreen failed", e)
            AiCallResult.Error(e.localizedMessage ?: "Screen analysis failed.")
        }
    }

    suspend fun verifyStep(
        goal: String,
        step: AgentStep,
        executionOutput: String,
        ocrSnapshot: String
    ): AiCallResult<StepVerification> {
        return try {
            val prompt = buildString {
                appendLine("Overall goal: $goal")
                appendLine("Executed step: #${step.stepNumber} ${step.title} (${step.actionType})")
                appendLine("Target: ${step.target}")
                appendLine("Execution result: $executionOutput")
                appendLine("Verification hint: ${step.verifyHint}")
                if (ocrSnapshot.isNotBlank()) appendLine("Post-action OCR:\n${ocrSnapshot.take(1000)}")
                appendLine("Assess honestly whether this step succeeded using available evidence.")
            }
            val (jsonText, usedFallback) = runWithFallback(primaryVerifier, fallbackVerifier) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) {
                Log.w(TAG, "verifyStep received empty response from verifier model")
                return AiCallResult.Error("Verifier returned an empty response.")
            }
            val obj = JSONObject(jsonText.trim())
            AiCallResult.Success(
                StepVerification(
                    verified = obj.optBoolean("verified", true),
                    observation = obj.optString("observation", executionOutput),
                    nextActionAdvice = obj.optString("nextActionAdvice", "Continue to next step.")
                ),
                usedFallback = usedFallback
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "verifyStep timed out after fallback attempt", e)
            AiCallResult.Error("Verification timed out.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "verifyStep failed: ${e::class.java.simpleName}: ${e.message}", e)
            AiCallResult.Error(e.localizedMessage ?: "Verification unavailable.")
        }
    }

    suspend fun streamAssistantReply(
        prompt: String,
        onPartial: (String) -> Unit
    ): AiCallResult<String> {
        return try {
            val (full, usedFallback) = runWithFallback(primaryResearch, fallbackResearch) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        onPartial(buffer.toString())
                    }
                }
                buffer.toString()
            }
            if (full.isBlank()) {
                AiCallResult.Error("Model returned an empty response.")
            } else {
                AiCallResult.Success(full, usedFallback)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "streamAssistantReply timed out", e)
            AiCallResult.Error("Request timed out. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "streamAssistantReply failed", e)
            AiCallResult.Error(e.localizedMessage ?: "AI generation failed.")
        }
    }

    private fun scaleForUpload(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
