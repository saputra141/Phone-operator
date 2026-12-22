package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AgentPhase
import com.example.ai.AgentStep
import com.example.ai.StepStatus
import com.example.ui.AgentConsoleState
import com.example.ui.components.AgentPhasePipeline
import com.example.ui.components.EmergencyStopButton
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ErrorBanner
import com.example.ui.components.ObsidianCard
import com.example.ui.components.RiskBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CrimsonStop
import com.example.ui.theme.CyanMint
import com.example.ui.theme.CyanMintDim
import com.example.ui.theme.EmeraldDim
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AiOperatorScreen(
    agentState: AgentConsoleState,
    onRunGoal: (String) -> Unit,
    onQuickAsk: (String) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onEmergencyStop: () -> Unit,
    onSaveDoc: () -> Unit
) {
    var localPrompt by rememberSaveable { mutableStateOf("") }
    val isRunning = agentState.phase in listOf(
        AgentPhase.OBSERVE, AgentPhase.ANALYZE, AgentPhase.PLAN,
        AgentPhase.EXECUTE, AgentPhase.VERIFY, AgentPhase.CONTINUE,
        AgentPhase.AWAITING_CONFIRM, AgentPhase.PAUSED
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "AI Operator Brain",
                subtitle = "Gemini autonomous loop with real verification",
                trailing = {
                    if (agentState.usedFallbackModel) {
                        StatusPill(text = "LITE FALLBACK", accent = CobaltPulse)
                    } else {
                        StatusPill(text = "GEMINI 4", accent = CyanMint)
                    }
                }
            )
        }

        // Phase Pipeline
        item {
            ObsidianCard(contentPadding = PaddingValues(14.dp)) {
                AgentPhasePipeline(currentPhase = agentState.phase)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = agentState.statusBanner,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanMint,
                        modifier = Modifier.weight(1f)
                    )
                    if (agentState.phase == AgentPhase.PLAN || agentState.phase == AgentPhase.VERIFY) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = CyanMint
                        )
                    }
                }
                if (isRunning) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (agentState.isPaused) {
                            OutlinedButton(
                                onClick = onResume,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("operator_resume_button"),
                                border = BorderStroke(1.dp, CyanMint)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = CyanMint)
                                Spacer(Modifier.width(4.dp))
                                Text("Resume", color = CyanMint)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onPause,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("operator_pause_button"),
                                border = BorderStroke(1.dp, SignalAmber)
                            ) {
                                Icon(Icons.Rounded.Pause, contentDescription = null, tint = SignalAmber)
                                Spacer(Modifier.width(4.dp))
                                Text("Pause", color = SignalAmber)
                            }
                        }
                        EmergencyStopButton(onClick = onEmergencyStop, compact = true)
                    }
                }
            }
        }

        // Inline command bar
        item {
            ObsidianCard(contentPadding = PaddingValues(12.dp)) {
                OutlinedTextField(
                    value = localPrompt,
                    onValueChange = { localPrompt = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("operator_prompt_input"),
                    placeholder = {
                        Text(
                            "Enter autonomous task or ask Gemini…",
                            color = TextMuted
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanMint,
                        unfocusedBorderColor = SlateOutline,
                        focusedContainerColor = ObsidianVoid,
                        unfocusedContainerColor = ObsidianVoid
                    ),
                    shape = RoundedCornerShape(14.dp),
                    maxLines = 3
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (localPrompt.isNotBlank()) {
                                onRunGoal(localPrompt)
                                localPrompt = ""
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("operator_plan_execute_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanMint,
                            contentColor = ObsidianVoid
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Plan & Execute")
                    }
                    OutlinedButton(
                        onClick = {
                            if (localPrompt.isNotBlank()) {
                                onQuickAsk(localPrompt)
                                localPrompt = ""
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("operator_quick_ask_button"),
                        border = BorderStroke(1.dp, CobaltPulse),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CobaltPulse, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Ask AI", color = CobaltPulse)
                    }
                }
            }
        }

        if (agentState.lastError != null) {
            item { ErrorBanner(message = agentState.lastError) }
        }

        // Active Plan Summary
        if (agentState.currentPlan != null) {
            item {
                ObsidianCard(
                    borderColor = CyanMint.copy(alpha = 0.35f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Text(
                        text = agentState.currentPlan.goal,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = agentState.currentPlan.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = SignalAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = agentState.currentPlan.safetyNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = SignalAmber
                        )
                    }
                }
            }
        }

        // Execution Steps
        if (agentState.steps.isNotEmpty()) {
            item {
                SectionHeader(title = "Autonomous Steps (${agentState.steps.size})")
            }
            items(agentState.steps, key = { "${it.stepNumber}_${it.title}" }) { step ->
                AgentStepCard(step = step)
            }
        } else if (agentState.assistantStreamText.isBlank() && agentState.phase == AgentPhase.IDLE) {
            item {
                EmptyStateView(
                    icon = Icons.Rounded.Psychology,
                    title = "No Active Agent Session",
                    description = "Submit any natural-language goal above or from Home to launch a verified Gemini multi-step execution plan."
                )
            }
        }

        // Streaming Gemini Output / Research Summary
        if (agentState.assistantStreamText.isNotBlank()) {
            item {
                ObsidianCard(
                    borderColor = CobaltPulse.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Gemini Output",
                            style = MaterialTheme.typography.titleMedium,
                            color = CobaltPulse
                        )
                        OutlinedButton(
                            onClick = onSaveDoc,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("save_ai_doc_button"),
                            border = BorderStroke(1.dp, CyanMint)
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, tint = CyanMint, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Save Doc", color = CyanMint)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = agentState.assistantStreamText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun AgentStepCard(step: AgentStep) {
    val accent = when (step.status) {
        StepStatus.VERIFIED -> EmeraldSuccess
        StepStatus.RUNNING -> CyanMint
        StepStatus.AWAITING_CONFIRM, StepStatus.NEEDS_USER, StepStatus.UNVERIFIED -> SignalAmber
        StepStatus.FAILED -> CrimsonStop
        StepStatus.SKIPPED -> TextMuted
        StepStatus.PENDING -> CobaltPulse
    }

    val statusLabel = when (step.status) {
        StepStatus.VERIFIED -> "VERIFIED"
        StepStatus.NEEDS_USER -> "PERLU AKSI"
        StepStatus.UNVERIFIED -> "BELUM DIVERIFIKASI"
        StepStatus.AWAITING_CONFIRM -> "KONFIRMASI"
        StepStatus.RUNNING -> "BERJALAN"
        StepStatus.FAILED -> "GAGAL"
        StepStatus.SKIPPED -> "DILEWATI"
        StepStatus.PENDING -> "ANTRI"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SlateCard,
        border = BorderStroke(
            1.dp,
            when (step.status) {
                StepStatus.RUNNING -> CyanMint
                StepStatus.NEEDS_USER, StepStatus.UNVERIFIED -> SignalAmber.copy(alpha = 0.5f)
                else -> SlateOutline
            }
        )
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
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(if (step.status == StepStatus.VERIFIED) EmeraldDim else CyanMintDim),
                        contentAlignment = Alignment.Center
                    ) {
                        when (step.status) {
                            StepStatus.VERIFIED -> Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldSuccess, modifier = Modifier.size(18.dp))
                            StepStatus.FAILED -> Icon(Icons.Rounded.ErrorOutline, null, tint = CrimsonStop, modifier = Modifier.size(18.dp))
                            StepStatus.SKIPPED -> Icon(Icons.Rounded.SkipNext, null, tint = TextMuted, modifier = Modifier.size(18.dp))
                            StepStatus.RUNNING -> CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = CyanMint)
                            else -> Text(
                                text = step.stepNumber.toString(),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = accent
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            text = "${step.actionType.name} • $statusLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
                RiskBadge(risk = step.riskLevel)
            }

            if (step.rationale.isNotBlank()) {
                Text(
                    text = step.rationale,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            if (step.target.isNotBlank()) {
                Text(
                    text = "Target: ${step.target}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CobaltPulse
                )
            }
            if (step.resultMessage.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianVoid
                ) {
                    Text(
                        text = step.resultMessage,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = when (step.status) {
                            StepStatus.VERIFIED -> EmeraldSuccess
                            StepStatus.FAILED -> CrimsonStop
                            StepStatus.NEEDS_USER, StepStatus.UNVERIFIED -> SignalAmber
                            else -> TextSecondary
                        }
                    )
                }
            }
        }
    }
}
