package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.PermissionStatusSnapshot
import com.example.data.OperatorSettings
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CyanMint
import com.example.ui.theme.CyanMintDim
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: OperatorSettings,
    permissions: PermissionStatusSnapshot,
    onRefreshPermissions: () -> Unit,
    onLanguageChange: (String) -> Unit,
    onCloudConsentChange: (Boolean) -> Unit,
    onHighRiskConfirmChange: (Boolean) -> Unit,
    onSpeakTtsChange: (Boolean) -> Unit,
    onContinuousVoiceChange: (Boolean) -> Unit,
    onAutoVerifyChange: (Boolean) -> Unit,
    onMaxRetriesChange: (Int) -> Unit
) {
    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshPermissions() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Security & Settings",
                subtitle = "${permissions.deviceModel} • Android API ${permissions.androidApiLevel}"
            )
        }

        // Permission Dashboard
        item {
            ObsidianCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = CyanMint)
                    Text("Permission Dashboard", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(10.dp))
                PermissionRow(
                    icon = Icons.Rounded.Mic,
                    title = "Microphone (Voice Operator)",
                    granted = permissions.recordAudioGranted,
                    onRequest = { audioLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                )
                Spacer(Modifier.height(8.dp))
                PermissionRow(
                    icon = Icons.Rounded.CameraAlt,
                    title = "Camera (Optional Snapshots)",
                    granted = permissions.cameraGranted,
                    onRequest = { cameraLauncher.launch(Manifest.permission.CAMERA) }
                )
                Spacer(Modifier.height(8.dp))
                PermissionRow(
                    icon = Icons.Rounded.Notifications,
                    title = "Notifications (Live Service & Scheduler)",
                    granted = permissions.notificationsGranted,
                    onRequest = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else onRefreshPermissions()
                    }
                )
            }
        }

        // Language
        item {
            ObsidianCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Language, null, tint = CobaltPulse)
                    Text("Voice & AI Language", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = settings.language == "id",
                        onClick = { onLanguageChange("id") },
                        label = { Text("Bahasa Indonesia") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("lang_id_chip"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanMintDim,
                            selectedLabelColor = CyanMint
                        )
                    )
                    FilterChip(
                        selected = settings.language == "en",
                        onClick = { onLanguageChange("en") },
                        label = { Text("English (US)") },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("lang_en_chip"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanMintDim,
                            selectedLabelColor = CyanMint
                        )
                    )
                }
            }
        }

        // Safety & AI Controls
        item {
            ObsidianCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = SignalAmber)
                    Text("Safety & Agent Controls", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = "Gemini Cloud Processing Consent",
                    subtitle = "Allow sending instructions & selected screen frames to Firebase AI Logic",
                    checked = settings.cloudVisionConsent,
                    onCheckedChange = onCloudConsentChange,
                    testTag = "toggle_cloud_consent"
                )
                ToggleRow(
                    title = "High-Risk Confirmation Guard",
                    subtitle = "Pause before sending messages, opening dialer, or sensitive actions",
                    checked = settings.requireHighRiskConfirm,
                    onCheckedChange = onHighRiskConfirmChange,
                    testTag = "toggle_high_risk_confirm"
                )
                ToggleRow(
                    title = "Auto-Verify Each Step",
                    subtitle = "Verify execution outcome via Gemini after every step",
                    checked = settings.autoVerifySteps,
                    onCheckedChange = onAutoVerifyChange,
                    testTag = "toggle_auto_verify"
                )
                ToggleRow(
                    title = "Spoken TTS Feedback",
                    subtitle = "Read plan summaries and completion updates aloud",
                    checked = settings.speakResponsesTts,
                    onCheckedChange = onSpeakTtsChange,
                    testTag = "toggle_tts"
                )
                ToggleRow(
                    title = "Continuous Voice Mode",
                    subtitle = "Prepare voice operator for quick back-to-back commands",
                    checked = settings.continuousVoiceMode,
                    onCheckedChange = onContinuousVoiceChange,
                    testTag = "toggle_continuous_voice"
                )

                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Retry Attempts", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Retries on transient action failure", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onMaxRetriesChange(settings.maxRetries - 1) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease retries", tint = CyanMint)
                        }
                        Text(
                            text = settings.maxRetries.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        IconButton(onClick = { onMaxRetriesChange(settings.maxRetries + 1) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase retries", tint = CyanMint)
                        }
                    }
                }
            }
        }

        // Compliance Transparency Card
        item {
            ObsidianCard(
                borderColor = EmeraldSuccess.copy(alpha = 0.4f),
                containerColor = ObsidianVoid
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Cloud, null, tint = EmeraldSuccess, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Google Play Creator Program Compliant Build",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldSuccess
                        )
                        Text(
                            text = "This build excludes restricted Accessibility Service, Notification Listener, SMS/Call Log, QUERY_ALL_PACKAGES, and SYSTEM_ALERT_WINDOW permissions. All AI runs securely via Firebase AI Logic with App Check.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ObsidianVoid,
        border = BorderStroke(1.dp, SlateOutline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, null, tint = if (granted) EmeraldSuccess else TextMuted, modifier = Modifier.size(18.dp))
                Text(title, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
            }
            if (granted) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldSuccess, modifier = Modifier.size(16.dp))
                    Text("Granted", style = MaterialTheme.typography.labelSmall, color = EmeraldSuccess)
                }
            } else {
                OutlinedButton(
                    onClick = onRequest,
                    modifier = Modifier.heightIn(min = 48.dp),
                    border = BorderStroke(1.dp, CyanMint)
                ) {
                    Text("Allow", color = CyanMint)
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = CyanMint,
                uncheckedTrackColor = ObsidianVoid,
                uncheckedBorderColor = SlateOutline
            )
        )
    }
}
