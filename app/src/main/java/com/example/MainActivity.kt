package com.example

import android.app.Activity
import android.content.Context
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.ui.NovaOperatorViewModel
import com.example.ui.components.EmergencyStopButton
import com.example.ui.components.RiskConfirmationDialog
import com.example.ui.navigation.OperatorDestination
import com.example.ui.screens.AiOperatorScreen
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveScreenScreen
import com.example.ui.screens.PhoneFilesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CyanMint
import com.example.ui.theme.CyanMintDim
import com.example.ui.theme.NovaOperatorTheme
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.vision.ScreenCaptureService

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase ops
        configureAppCheck(this, intent)

        // STEP 2: Full-bleed edge-to-edge layout
        enableEdgeToEdge()

        setContent {
            NovaOperatorTheme {
                NovaOperatorRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NovaOperatorRoot(
    viewModel: NovaOperatorViewModel = viewModel()
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentDestinationName by rememberSaveable { mutableStateOf(OperatorDestination.HOME.name) }
    val currentDest = OperatorDestination.valueOf(currentDestinationName)

    val commandInput by viewModel.commandInput.collectAsStateWithLifecycle()
    val agentState by viewModel.agentState.collectAsStateWithLifecycle()
    val hubState by viewModel.hubState.collectAsStateWithLifecycle()
    val telemetry by viewModel.screenTelemetry.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val logs by viewModel.logs.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val voiceState by viewModel.voiceState.collectAsStateWithLifecycle()

    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            ScreenCaptureService.start(context, result.resultCode, result.data!!)
            viewModel.showToast("Live MediaProjection capture started.")
        } else {
            viewModel.showToast("Screen capture permission declined.")
        }
    }

    val requestMediaProjection: () -> Unit = {
        val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(mpm.createScreenCaptureIntent())
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.navigateEvents.collect { dest ->
            currentDestinationName = dest.name
        }
    }

    // Back handler returns from secondary screens to Home
    if (currentDest != OperatorDestination.HOME) {
        BackHandler {
            currentDestinationName = OperatorDestination.HOME.name
        }
    }

    // High-risk action confirmation dialog (always visible regardless of active screen)
    agentState.pendingConfirmStep?.let { pending ->
        RiskConfirmationDialog(
            step = pending,
            onApprove = { viewModel.respondToConfirmation(true) },
            onSkip = { viewModel.respondToConfirmation(false) }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val isExpanded = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (currentDest == OperatorDestination.HOME) {
                                stringResource(R.string.app_name)
                            } else currentDest.label,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TextPrimary
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CarbonSurface.copy(alpha = 0.94f),
                        titleContentColor = TextPrimary
                    ),
                    actions = {
                        if (telemetry.isCapturing) {
                            EmergencyStopButton(
                                onClick = { viewModel.emergencyStop() },
                                compact = true,
                                modifier = Modifier.padding(end = 6.dp)
                            )
                        }
                        if (!isExpanded) {
                            IconButton(
                                onClick = { currentDestinationName = OperatorDestination.AUTOMATION.name },
                                modifier = Modifier.testTag("topbar_automation_button")
                            ) {
                                Icon(
                                    imageVector = if (currentDest == OperatorDestination.AUTOMATION) {
                                        Icons.Rounded.AccountTree
                                    } else Icons.Outlined.AccountTree,
                                    contentDescription = stringResource(R.string.cd_automation),
                                    tint = if (currentDest == OperatorDestination.AUTOMATION) CyanMint else TextPrimary
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.refreshHubData()
                                    currentDestinationName = OperatorDestination.SETTINGS.name
                                },
                                modifier = Modifier.testTag("topbar_settings_button")
                            ) {
                                Icon(
                                    imageVector = if (currentDest == OperatorDestination.SETTINGS) {
                                        Icons.Rounded.Settings
                                    } else Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.cd_settings),
                                    tint = if (currentDest == OperatorDestination.SETTINGS) CyanMint else TextPrimary
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!isExpanded) {
                    NavigationBar(
                        containerColor = CarbonSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        OperatorDestination.compactBarItems.forEach { dest ->
                            val selected = currentDest == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (dest == OperatorDestination.FILES) viewModel.refreshHubData()
                                    currentDestinationName = dest.name
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = CyanMint,
                                    selectedTextColor = CyanMint,
                                    indicatorColor = CyanMintDim,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isExpanded) {
                    NavigationRail(
                        containerColor = CarbonSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        OperatorDestination.entries.forEach { dest ->
                            val selected = currentDest == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (dest == OperatorDestination.FILES || dest == OperatorDestination.SETTINGS) {
                                        viewModel.refreshHubData()
                                    }
                                    currentDestinationName = dest.name
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = CyanMint,
                                    selectedTextColor = CyanMint,
                                    indicatorColor = CyanMintDim,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Crossfade(targetState = currentDest, label = "screen_crossfade") { dest ->
                        when (dest) {
                            OperatorDestination.HOME -> HomeScreen(
                                commandInput = commandInput,
                                onCommandChange = viewModel::updateCommandInput,
                                onSubmitCommand = { viewModel.startAutonomousTask(it) },
                                onToggleVoice = viewModel::toggleVoiceListening,
                                onNavigate = {
                                    if (it == OperatorDestination.FILES || it == OperatorDestination.SETTINGS) {
                                        viewModel.refreshHubData()
                                    }
                                    currentDestinationName = it.name
                                },
                                onEmergencyStop = viewModel::emergencyStop,
                                agentState = agentState,
                                telemetry = telemetry,
                                voiceState = voiceState,
                                templates = templates,
                                recentTasks = tasks,
                                language = settings.language
                            )

                            OperatorDestination.OPERATOR -> AiOperatorScreen(
                                agentState = agentState,
                                onRunGoal = { viewModel.startAutonomousTask(it, navigateToOperator = false) },
                                onQuickAsk = viewModel::askQuickGemini,
                                onPause = viewModel::pauseAll,
                                onResume = viewModel::resumeAll,
                                onEmergencyStop = viewModel::emergencyStop,
                                onSaveDoc = viewModel::saveAssistantTextAsDocument
                            )

                            OperatorDestination.LIVE -> LiveScreenScreen(
                                telemetry = telemetry,
                                agentState = agentState,
                                recentLogs = logs,
                                onRequestMediaProjection = requestMediaProjection,
                                onStopCapture = viewModel::stopLiveCapture,
                                onPause = viewModel::pauseAll,
                                onResume = viewModel::resumeAll,
                                onEmergencyStop = viewModel::emergencyStop,
                                onRunOcr = viewModel::runOcrOnlyOnActiveFrame,
                                onAnalyzeWithGemini = { viewModel.analyzeActiveScreen() },
                                onLoadScreenshotUri = viewModel::loadScreenshotFromUri
                            )

                            OperatorDestination.TASKS -> TasksScreen(
                                tasks = tasks,
                                logs = logs,
                                memories = memories,
                                onRetryTask = { viewModel.startAutonomousTask(it) },
                                onDeleteTask = viewModel::deleteTask,
                                onClearHistory = viewModel::clearHistory,
                                onScheduleTask = viewModel::scheduleTask,
                                onAddMemory = viewModel::addMemory,
                                onDeleteMemory = viewModel::deleteMemory
                            )

                            OperatorDestination.FILES -> PhoneFilesScreen(
                                hubState = hubState,
                                onRefreshHub = viewModel::refreshHubData,
                                onPhotoSelected = { uri ->
                                    viewModel.loadPhotoForEditing(uri)
                                    viewModel.loadScreenshotFromUri(uri)
                                    viewModel.showToast("Photo loaded into Vision & Caption Studio.")
                                },
                                onDocumentPreview = viewModel::setDocumentPreview,
                                onContactSelected = viewModel::setSelectedContact,
                                onLaunchApp = viewModel::launchApp,
                                onOpenSettings = viewModel::openSettingsScreen,
                                onOpenBrowser = viewModel::openWebSearch,
                                onToggleVoice = viewModel::toggleVoiceListening,
                                onShareFile = viewModel::shareArtifact,
                                onEditPhotoExternal = viewModel::openPhotoInExternalEditor,
                                onDeleteArtifact = viewModel::deleteArtifact
                            )

                            OperatorDestination.AUTOMATION -> AutomationScreen(
                                templates = templates,
                                hubState = hubState,
                                onRunTemplate = { viewModel.startAutonomousTask(it) },
                                onAddTemplate = viewModel::addTemplate,
                                onDeleteTemplate = viewModel::deleteTemplate,
                                onLoadPhotoForEdit = { viewModel.loadPhotoForEditing(it) },
                                onApplyPhotoCaption = viewModel::applyCaptionOverlayAndSave
                            )

                            OperatorDestination.SETTINGS -> SettingsScreen(
                                settings = settings,
                                permissions = hubState.permissions,
                                onRefreshPermissions = viewModel::refreshHubData,
                                onLanguageChange = viewModel::setLanguage,
                                onCloudConsentChange = viewModel::setCloudConsent,
                                onHighRiskConfirmChange = viewModel::setHighRiskConfirm,
                                onSpeakTtsChange = viewModel::setSpeakTts,
                                onContinuousVoiceChange = viewModel::setContinuousVoice,
                                onAutoVerifyChange = viewModel::setAutoVerify,
                                onMaxRetriesChange = viewModel::setMaxRetries
                            )
                        }
                    }
                }
            }
        }
    }
}
