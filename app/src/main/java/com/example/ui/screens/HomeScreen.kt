package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.ScreenshotMonitor
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AgentPhase
import com.example.data.db.AutomationTemplateEntity
import com.example.data.db.TaskRecordEntity
import com.example.ui.AgentConsoleState
import com.example.ui.components.EmergencyStopButton
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.navigation.OperatorDestination
import com.example.ui.theme.CobaltDim
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CrimsonStop
import com.example.ui.theme.CyanMint
import com.example.ui.theme.CyanMintDim
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateOutlineSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.vision.LiveScreenTelemetry
import com.example.voice.VoiceState

@Composable
fun HomeScreen(
    commandInput: String,
    onCommandChange: (String) -> Unit,
    onSubmitCommand: (String) -> Unit,
    onToggleVoice: () -> Unit,
    onNavigate: (OperatorDestination) -> Unit,
    onEmergencyStop: () -> Unit,
    agentState: AgentConsoleState,
    telemetry: LiveScreenTelemetry,
    voiceState: VoiceState,
    templates: List<AutomationTemplateEntity>,
    recentTasks: List<TaskRecordEntity>,
    language: String
) {
    val isIndonesian = language == "id"
    val isBusy = agentState.phase in listOf(
        AgentPhase.OBSERVE, AgentPhase.ANALYZE, AgentPhase.PLAN,
        AgentPhase.EXECUTE, AgentPhase.VERIFY, AgentPhase.CONTINUE,
        AgentPhase.AWAITING_CONFIRM
    ) || telemetry.isCapturing

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Flagship Hero Command Core Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(ObsidianVoid)
            ) {
                Image(
                    painter = painterResource(R.drawable.hero_operator_core),
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ObsidianVoid.copy(alpha = 0.94f),
                                    ObsidianVoid.copy(alpha = 0.58f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(
                            text = if (telemetry.isCapturing) "VISION LIVE" else agentState.phase.label,
                            accent = if (telemetry.isCapturing) EmeraldSuccess else CyanMint,
                            pulse = isBusy
                        )
                        if (isBusy) {
                            EmergencyStopButton(onClick = onEmergencyStop, compact = true)
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Nova Operator",
                            style = MaterialTheme.typography.displaySmall,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isIndonesian) {
                                "Agen AI mandiri untuk melihat layar, merencanakan, dan mengoperasikan smartphone Anda."
                            } else {
                                "Autonomous AI agent to observe your screen, plan multi-step actions, and operate Android."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2
                        )
                    }
                }
            }
        }

        // 2. Giant Natural-Language + Voice Command Box
        item {
            ObsidianCard(
                borderColor = if (voiceState.isListening) CyanMint else CyanMint.copy(alpha = 0.35f),
                containerColor = SlateCard,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = CyanMint,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isIndonesian) "Perintah AI Operator" else "Command AI Operator",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    StatusPill(
                        text = if (isIndonesian) "ID • EN" else "EN • ID",
                        accent = CobaltPulse
                    )
                }

                Spacer(Modifier.height(12.dp))

                OutlinedTextField(
                    value = if (voiceState.isListening && voiceState.partialTranscript.isNotBlank()) {
                        voiceState.partialTranscript
                    } else commandInput,
                    onValueChange = onCommandChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 104.dp)
                        .testTag("home_command_input"),
                    placeholder = {
                        Text(
                            text = if (isIndonesian) {
                                "Contoh: Buka Chrome, cari teknologi AI terbaru, rangkum lalu simpan ke dokumen…"
                            } else {
                                "Example: Open Chrome, search latest AI news, summarize and save as document…"
                            },
                            color = TextMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanMint,
                        unfocusedBorderColor = SlateOutline,
                        focusedContainerColor = ObsidianVoid.copy(alpha = 0.7f),
                        unfocusedContainerColor = ObsidianVoid.copy(alpha = 0.55f),
                        cursorColor = CyanMint
                    ),
                    shape = RoundedCornerShape(16.dp),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSubmitCommand(commandInput) })
                )

                if (voiceState.errorMessage != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = voiceState.errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalAmber
                    )
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (voiceState.isListening) CrimsonStop.copy(alpha = 0.2f) else SlateElevated,
                        border = BorderStroke(
                            1.dp,
                            if (voiceState.isListening) CrimsonStop else SlateOutline
                        )
                    ) {
                        IconButton(
                            onClick = onToggleVoice,
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("home_voice_button")
                        ) {
                            Icon(
                                imageVector = if (voiceState.isListening) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.cd_voice_input),
                                tint = if (voiceState.isListening) CrimsonStop else CyanMint
                            )
                        }
                    }

                    Button(
                        onClick = { onSubmitCommand(commandInput) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("home_run_command_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanMint,
                            contentColor = ObsidianVoid
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_command),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isIndonesian) "Jalankan Tugas" else "Run Operator",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        // 3. Telemetry Metric Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricTile(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigate(OperatorDestination.LIVE) },
                    icon = Icons.Rounded.ScreenshotMonitor,
                    label = "OCR Elements",
                    value = telemetry.detectedElements.size.toString(),
                    accent = CyanMint
                )
                MetricTile(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigate(OperatorDestination.TASKS) },
                    icon = Icons.Rounded.CheckCircle,
                    label = "Completed",
                    value = recentTasks.count { it.status == "COMPLETED" }.toString(),
                    accent = EmeraldSuccess
                )
                MetricTile(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onNavigate(OperatorDestination.AUTOMATION) },
                    icon = Icons.Rounded.AccountTree,
                    label = "Workflows",
                    value = templates.size.toString(),
                    accent = CobaltPulse
                )
            }
        }

        // 4. Quick Multi-App Missions (Tasks A-E)
        item {
            SectionHeader(
                title = if (isIndonesian) "Misi Otomasi Cepat" else "Quick Automations",
                subtitle = if (isIndonesian) "Satu ketukan untuk menjalankan alur lintas aplikasi" else "One-tap multi-app workflows",
                trailing = {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CobaltDim,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable { onNavigate(OperatorDestination.AUTOMATION) }
                            .padding(horizontal = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "View All",
                                style = MaterialTheme.typography.labelLarge,
                                color = CobaltPulse
                            )
                        }
                    }
                }
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(templates.take(5), key = { it.id }) { tpl ->
                    Surface(
                        modifier = Modifier
                            .width(236.dp)
                            .clickable {
                                onCommandChange(tpl.prompt)
                                onSubmitCommand(tpl.prompt)
                            }
                            .testTag("quick_template_${tpl.code.lowercase().replace(" ", "_")}"),
                        shape = RoundedCornerShape(18.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, SlateOutline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = CyanMintDim
                                ) {
                                    Text(
                                        text = tpl.code,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = CyanMint
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = SignalAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = tpl.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tpl.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 5. Security & Control Posture Banner
        item {
            ObsidianCard(
                borderColor = SlateOutline,
                containerColor = SlateElevated.copy(alpha = 0.7f),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.clickable { onNavigate(OperatorDestination.SETTINGS) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(CyanMintDim),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = CyanMint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isIndonesian) "Aman & Terkendali Pengguna" else "Privacy-First & User Controlled",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = if (isIndonesian) {
                                "Konfirmasi aktif untuk pesan & aksi berisiko. Tanpa root atau ADB."
                            } else {
                                "Confirmation guard active for messaging & sensitive actions. Zero root required."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // 6. Recent Activity
        if (recentTasks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = if (isIndonesian) "Riwayat Eksekusi Terbaru" else "Recent Executions"
                )
            }
            items(recentTasks.take(3), key = { it.id }) { task ->
                ObsidianCard(contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = CyanMint,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${task.stepsCompleted}/${task.stepsTotal} steps",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                        StatusPill(
                            text = task.status,
                            accent = when (task.status) {
                                "COMPLETED" -> EmeraldSuccess
                                "RUNNING" -> CyanMint
                                "FAILED", "STOPPED" -> CrimsonStop
                                else -> SignalAmber
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, SlateOutlineSubtle)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
