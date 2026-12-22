package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AgentPhase
import com.example.ai.AgentStep
import com.example.ai.RiskLevel
import com.example.ui.theme.AmberDim
import com.example.ui.theme.CobaltDim
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.CrimsonStop
import com.example.ui.theme.CyanMint
import com.example.ui.theme.CyanMintDim
import com.example.ui.theme.EmeraldDim
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.SlateOutlineSubtle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ObsidianCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SlateOutlineSubtle,
    containerColor: Color = SlateCard,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun StatusPill(
    text: String,
    accent: Color = CyanMint,
    pulse: Boolean = false,
    modifier: Modifier = Modifier
) {
    val dotAlpha = if (pulse) {
        val transition = rememberInfiniteTransition(label = "status_pulse")
        val anim by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "dot_alpha"
        )
        anim
    } else 1f

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmergencyStopButton(
    onClick: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag("emergency_stop_button"),
        colors = ButtonDefaults.buttonColors(
            containerColor = CrimsonStop,
            contentColor = ObsidianVoid
        ),
        shape = RoundedCornerShape(14.dp),
        contentPadding = if (compact) {
            PaddingValues(horizontal = 12.dp, vertical = 10.dp)
        } else {
            PaddingValues(horizontal = 18.dp, vertical = 12.dp)
        }
    ) {
        Icon(
            imageVector = Icons.Rounded.Stop,
            contentDescription = stringResource(R.string.cd_emergency_stop),
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (compact) "STOP" else stringResource(R.string.emergency_stop),
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1
        )
    }
}

@Composable
fun AgentPhasePipeline(
    currentPhase: AgentPhase,
    modifier: Modifier = Modifier
) {
    val stages = listOf(
        AgentPhase.OBSERVE,
        AgentPhase.ANALYZE,
        AgentPhase.PLAN,
        AgentPhase.EXECUTE,
        AgentPhase.VERIFY,
        AgentPhase.CONTINUE
    )
    val activeIdx = stages.indexOf(currentPhase)

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(stages) { stage ->
            val idx = stages.indexOf(stage)
            val isActive = currentPhase == stage ||
                (currentPhase == AgentPhase.AWAITING_CONFIRM && stage == AgentPhase.EXECUTE)
            val isDone = currentPhase == AgentPhase.COMPLETED || (activeIdx >= 0 && idx < activeIdx)

            val bg by animateColorAsState(
                targetValue = when {
                    isActive -> CyanMint
                    isDone -> CyanMintDim
                    else -> SlateCard
                },
                label = "phase_bg"
            )
            val fg = when {
                isActive -> ObsidianVoid
                isDone -> CyanMint
                else -> TextMuted
            }
            val borderCol = when {
                isActive -> CyanMint
                isDone -> CyanMint.copy(alpha = 0.45f)
                else -> SlateOutline
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = bg,
                border = BorderStroke(1.dp, borderCol)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isDone) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = stage.label,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = fg
                    )
                }
            }
        }
    }
}

@Composable
fun RiskBadge(risk: RiskLevel, modifier: Modifier = Modifier) {
    val (bg, fg, label) = when (risk) {
        RiskLevel.LOW -> Triple(EmeraldDim, EmeraldSuccess, "LOW RISK")
        RiskLevel.MEDIUM -> Triple(CobaltDim, CobaltPulse, "MEDIUM")
        RiskLevel.HIGH -> Triple(AmberDim, SignalAmber, "CONFIRM")
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg
        )
    }
}

@Composable
fun RiskConfirmationDialog(
    step: AgentStep,
    onApprove: () -> Unit,
    onSkip: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onSkip,
        containerColor = SlateCard,
        iconContentColor = SignalAmber,
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(AmberDim),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Safety confirmation",
                    tint = SignalAmber
                )
            }
        },
        title = {
            Text(
                text = "Confirm Sensitive Action",
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = step.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = CyanMint
                )
                Text(
                    text = step.rationale,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                if (step.target.isNotBlank() || step.payload.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianVoid,
                        border = BorderStroke(1.dp, SlateOutline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "ACTION: ${step.actionType.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SignalAmber
                            )
                            if (step.target.isNotBlank()) {
                                Text(
                                    text = "Target: ${step.target}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                            if (step.payload.isNotBlank()) {
                                Text(
                                    text = "Payload: ${step.payload}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onApprove,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_action_approve"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CyanMint,
                    contentColor = ObsidianVoid
                )
            ) {
                Text("Approve & Proceed")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onSkip,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_action_skip"),
                border = BorderStroke(1.dp, SlateOutline)
            ) {
                Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Skip", color = TextSecondary)
            }
        }
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.linearGradient(listOf(CyanMintDim, CobaltDim))
                )
                .border(1.dp, CyanMint.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = CyanMint,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ErrorBanner(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = CrimsonDim,
        border = BorderStroke(1.dp, CrimsonStop.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = "Error",
                tint = CrimsonStop,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )
        }
    }
}
