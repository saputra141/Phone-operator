package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.ExecutionLogEntity
import com.example.ui.AgentConsoleState
import com.example.ui.components.EmergencyStopButton
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LiveScreenPreviewCanvas
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CrimsonStop
import com.example.ui.theme.CyanMint
import com.example.ui.theme.CyanMintDim
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.vision.LiveScreenTelemetry

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LiveScreenScreen(
    telemetry: LiveScreenTelemetry,
    agentState: AgentConsoleState,
    recentLogs: List<ExecutionLogEntity>,
    onRequestMediaProjection: () -> Unit,
    onStopCapture: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onEmergencyStop: () -> Unit,
    onRunOcr: () -> Unit,
    onAnalyzeWithGemini: () -> Unit,
    onLoadScreenshotUri: (android.net.Uri) -> Unit
) {
    var showBoxes by rememberSaveable { mutableStateOf(true) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { onLoadScreenshotUri(it) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Live Screen Vision",
                subtitle = "MediaProjection capture • ML Kit OCR • Gemini Vision",
                trailing = {
                    StatusPill(
                        text = if (telemetry.isCapturing) "LIVE" else "STANDBY",
                        accent = if (telemetry.isCapturing) EmeraldSuccess else TextMuted,
                        pulse = telemetry.isCapturing && !telemetry.isPaused
                    )
                }
            )
        }

        // Control Console
        item {
            ObsidianCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!telemetry.isCapturing) {
                        Button(
                            onClick = onRequestMediaProjection,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("start_capture_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanMint,
                                contentColor = ObsidianVoid
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.ScreenshotMonitor, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start Capture")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onStopCapture,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("stop_capture_button"),
                            border = BorderStroke(1.dp, CrimsonStop),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, tint = CrimsonStop, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Stop Capture", color = CrimsonStop)
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("pick_screenshot_button"),
                        border = BorderStroke(1.dp, CobaltPulse),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = CobaltPulse, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Load", color = CobaltPulse)
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (telemetry.isPaused) {
                        OutlinedButton(
                            onClick = onResume,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("live_resume_button"),
                            border = BorderStroke(1.dp, EmeraldSuccess)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Resume", color = EmeraldSuccess)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onPause,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("live_pause_button"),
                            border = BorderStroke(1.dp, SignalAmber)
                        ) {
                            Icon(Icons.Rounded.Pause, null, tint = SignalAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pause", color = SignalAmber)
                        }
                    }
                    EmergencyStopButton(onClick = onEmergencyStop, compact = true)
                }
            }
        }

        // Live Screen Preview Canvas
        item {
            val bitmap = telemetry.activeBitmap
            if (bitmap != null) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiveScreenPreviewCanvas(
                        bitmap = bitmap,
                        elements = telemetry.detectedElements,
                        targetX = telemetry.targetX,
                        targetY = telemetry.targetY,
                        showOcrBoxes = showBoxes
                    )
                    // Telemetry Strip
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = showBoxes,
                            onClick = { showBoxes = !showBoxes },
                            label = { Text("OCR Boxes") },
                            leadingIcon = { Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanMintDim,
                                selectedLabelColor = CyanMint
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                        StatusPill(
                            text = when {
                                telemetry.isScanningOcr -> "SCANNING OCR…"
                                telemetry.isOcrFresh -> "OCR SYNCED"
                                else -> "OCR STALE"
                            },
                            accent = when {
                                telemetry.isScanningOcr -> CyanMint
                                telemetry.isOcrFresh -> EmeraldSuccess
                                else -> SignalAmber
                            },
                            pulse = telemetry.isScanningOcr
                        )
                        StatusPill(
                            text = "${telemetry.frameWidth}x${telemetry.frameHeight}",
                            accent = CobaltPulse
                        )
                        if (telemetry.targetX != null && telemetry.targetY != null) {
                            StatusPill(
                                text = "XY ${telemetry.targetX},${telemetry.targetY}",
                                accent = SignalAmber
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRunOcr,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("run_ocr_button"),
                            border = BorderStroke(1.dp, CyanMint)
                        ) {
                            Icon(Icons.Rounded.DocumentScanner, null, tint = CyanMint, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan OCR", color = CyanMint)
                        }
                        Button(
                            onClick = onAnalyzeWithGemini,
                            enabled = !agentState.isAnalyzingScreen,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("analyze_screen_gemini_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaltPulse,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            if (agentState.isAnalyzingScreen) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = ObsidianVoid
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Analyze AI")
                            }
                        }
                    }
                }
            } else {
                ObsidianCard {
                    EmptyStateView(
                        icon = Icons.Rounded.ScreenshotMonitor,
                        title = "No Active Screen Frame",
                        description = "Tap 'Start Capture' to grant explicit MediaProjection consent for real-time screen observation, or tap 'Load' to inspect a screenshot with ML Kit OCR and Gemini Vision."
                    )
                }
            }
        }

        if (agentState.lastError != null) {
            item { ErrorBanner(agentState.lastError) }
        }

        // Gemini Vision Analysis Result
        agentState.screenAnalysis?.let { analysis ->
            item {
                ObsidianCard(borderColor = CyanMint.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = analysis.activeContext,
                            style = MaterialTheme.typography.titleMedium,
                            color = CyanMint
                        )
                        StatusPill(
                            text = "${(analysis.confidence * 100).toInt()}% conf",
                            accent = EmeraldSuccess
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = analysis.summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianVoid
                    ) {
                        Text(
                            text = "Recommended Next Action: ${analysis.suggestedAction}",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalAmber
                        )
                    }
                    if (analysis.keyElements.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            analysis.keyElements.take(10).forEach { elem ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = SlateOutline.copy(alpha = 0.45f)
                                ) {
                                    Text(
                                        text = elem,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Detected OCR Elements
        if (telemetry.detectedElements.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Detected Elements (${telemetry.detectedElements.size})",
                    subtitle = "Bounding box centers from ML Kit OCR"
                )
            }
            items(telemetry.detectedElements.take(20), key = { it.id }) { el ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, if (el.likelyInteractive) CyanMint.copy(alpha = 0.35f) else SlateOutline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = el.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "(${el.centerX}, ${el.centerY})",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (el.likelyInteractive) CyanMint else TextMuted
                        )
                    }
                }
            }
        }

        // Action History
        if (recentLogs.isNotEmpty()) {
            item {
                SectionHeader(title = "Action Telemetry History")
            }
            items(recentLogs.take(6), key = { it.id }) { log ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianVoid,
                    border = BorderStroke(1.dp, SlateOutline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (log.success) TextPrimary else CrimsonStop
                            )
                            Text(
                                text = log.detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1
                            )
                        }
                        StatusPill(
                            text = log.phase,
                            accent = if (log.success) CyanMint else CrimsonStop
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
