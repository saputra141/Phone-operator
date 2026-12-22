package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.HubState
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CyanMint
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhoneFilesScreen(
    hubState: HubState,
    onRefreshHub: () -> Unit,
    onPhotoSelected: (Uri) -> Unit,
    onDocumentPreview: (String, String) -> Unit,
    onContactSelected: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenSettings: (String) -> Unit,
    onOpenBrowser: (String) -> Unit,
    onToggleVoice: () -> Unit,
    onShareFile: (File, String) -> Unit,
    onEditPhotoExternal: (File) -> Unit,
    onDeleteArtifact: (File) -> Unit
) {
    val context = LocalContext.current

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { onPhotoSelected(it) } }

    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { onDocumentPreview("Video Selected", it.toString()) } }

    val docPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            var displayName = it.lastPathSegment ?: "Document"
            try {
                context.contentResolver.query(it, null, null, null, null)?.use { c ->
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (c.moveToFirst() && nameIdx >= 0) {
                        displayName = c.getString(nameIdx)
                    }
                }
            } catch (_: Exception) {
            }
            val preview = try {
                context.contentResolver.openInputStream(it)?.bufferedReader()?.use { r ->
                    r.readText().take(300)
                } ?: "Binary or non-text document ready."
            } catch (_: Exception) {
                "Selected via Storage Access Framework."
            }
            onDocumentPreview(displayName, preview)
        }
    }

    val contactPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickContact()
    ) { uri ->
        uri?.let {
            try {
                context.contentResolver.query(
                    it,
                    arrayOf(ContactsContract.Contacts.DISPLAY_NAME),
                    null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        onContactSelected(cursor.getString(0) ?: "Contact selected")
                    }
                }
            } catch (_: Exception) {
                onContactSelected("Contact selected")
            }
        }
    }

    val cameraPreview = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            onDocumentPreview("Camera Snapshot", "Captured ${bmp.width}x${bmp.height} image.")
        }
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
                title = "Phone Data Hub",
                subtitle = "Zero-permission Photo Picker, SAF, Contacts & Intents",
                trailing = {
                    OutlinedButton(
                        onClick = onRefreshHub,
                        modifier = Modifier.heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, SlateOutline)
                    ) {
                        Text("Refresh", color = CyanMint)
                    }
                }
            )
        }

        // Quick Data Access Grid (2 columns via FlowRow/Rows)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubActionTile(
                        icon = Icons.Rounded.PhotoLibrary,
                        title = "Photos",
                        subtitle = "Photo Picker",
                        accent = CyanMint,
                        modifier = Modifier.weight(1f).testTag("hub_photos_tile"),
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    HubActionTile(
                        icon = Icons.Rounded.VideoLibrary,
                        title = "Videos",
                        subtitle = "Media Picker",
                        accent = CobaltPulse,
                        modifier = Modifier.weight(1f).testTag("hub_videos_tile"),
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubActionTile(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Docs & Downloads",
                        subtitle = "SAF Picker",
                        accent = EmeraldSuccess,
                        modifier = Modifier.weight(1f).testTag("hub_docs_tile"),
                        onClick = { docPicker.launch(arrayOf("*/*")) }
                    )
                    HubActionTile(
                        icon = Icons.Rounded.Contacts,
                        title = "Contacts",
                        subtitle = "Zero-Perm Pick",
                        accent = SignalAmber,
                        modifier = Modifier.weight(1f).testTag("hub_contacts_tile"),
                        onClick = { contactPicker.launch(null) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubActionTile(
                        icon = Icons.Rounded.CameraAlt,
                        title = "Camera",
                        subtitle = "Quick Capture",
                        accent = CyanMint,
                        modifier = Modifier.weight(1f),
                        onClick = { cameraPreview.launch(null) }
                    )
                    HubActionTile(
                        icon = Icons.Rounded.Mic,
                        title = "Microphone",
                        subtitle = "Voice Command",
                        accent = CobaltPulse,
                        modifier = Modifier.weight(1f),
                        onClick = onToggleVoice
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HubActionTile(
                        icon = Icons.Rounded.Public,
                        title = "Browser",
                        subtitle = "Web Search",
                        accent = EmeraldSuccess,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenBrowser("teknologi AI terbaru") }
                    )
                    HubActionTile(
                        icon = Icons.Rounded.Bluetooth,
                        title = "Bluetooth",
                        subtitle = "Device Settings",
                        accent = SignalAmber,
                        modifier = Modifier.weight(1f),
                        onClick = { onOpenSettings("bluetooth") }
                    )
                }
            }
        }

        // Clipboard Card
        item {
            ObsidianCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ContentPaste, null, tint = CyanMint, modifier = Modifier.size(18.dp))
                        Text("Clipboard Snapshot", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    }
                    StatusPill(
                        text = if (hubState.clipboardText.isBlank()) "EMPTY" else "READY",
                        accent = if (hubState.clipboardText.isBlank()) TextMuted else EmeraldSuccess
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = hubState.clipboardText.ifBlank { "No text currently on clipboard. Tap Refresh after copying." },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Selected Document / Contact Preview
        if (hubState.selectedDocumentName.isNotBlank() || hubState.selectedContactSummary.isNotBlank()) {
            item {
                ObsidianCard(borderColor = CobaltPulse.copy(alpha = 0.45f)) {
                    if (hubState.selectedContactSummary.isNotBlank()) {
                        Text(
                            text = "Selected Contact: ${hubState.selectedContactSummary}",
                            style = MaterialTheme.typography.titleSmall,
                            color = SignalAmber
                        )
                    }
                    if (hubState.selectedDocumentName.isNotBlank()) {
                        Text(
                            text = hubState.selectedDocumentName,
                            style = MaterialTheme.typography.titleSmall,
                            color = CyanMint
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = hubState.selectedDocumentPreview,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 5
                        )
                    }
                }
            }
        }

        // Operator Saved Documents
        if (hubState.savedDocuments.isNotEmpty()) {
            item {
                SectionHeader(title = "Saved AI Documents (${hubState.savedDocuments.size})")
            }
            items(hubState.savedDocuments, key = { it.absolutePath }) { file ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, SlateOutline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Description, null, tint = CyanMint, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${(file.length() / 1024f).coerceAtLeast(0.1f).let { String.format("%.1f KB", it) }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        IconButton(onClick = { onShareFile(file, "text/plain") }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share document", tint = CobaltPulse)
                        }
                        IconButton(onClick = { onDeleteArtifact(file) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete document", tint = TextMuted)
                        }
                    }
                }
            }
        }

        // Edited Photos
        if (hubState.editedPhotos.isNotEmpty()) {
            item {
                SectionHeader(title = "Edited Photos (${hubState.editedPhotos.size})")
            }
            items(hubState.editedPhotos, key = { it.absolutePath }) { file ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, SlateOutline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, null, tint = EmeraldSuccess, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(onClick = { onEditPhotoExternal(file) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Open in editor", tint = CyanMint)
                        }
                        IconButton(onClick = { onShareFile(file, "image/png") }) {
                            Icon(Icons.Rounded.Share, contentDescription = "Share photo", tint = CobaltPulse)
                        }
                    }
                }
            }
        }

        // Installed Queryable Apps
        item {
            SectionHeader(
                title = "Queryable Apps",
                subtitle = "Targeted <queries> manifest declarations (no QUERY_ALL_PACKAGES)"
            )
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                hubState.queryableApps.forEach { app ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (app.isInstalled) SlateCard else ObsidianVoid,
                        border = BorderStroke(
                            1.dp,
                            if (app.isInstalled) CyanMint.copy(alpha = 0.4f) else SlateOutline
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(enabled = app.isInstalled) { onLaunchApp(app.packageName) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = null,
                                tint = if (app.isInstalled) CyanMint else TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (app.isInstalled) TextPrimary else TextMuted
                            )
                            if (app.isInstalled) {
                                Icon(Icons.Rounded.OpenInNew, null, tint = TextSecondary, modifier = Modifier.size(13.dp))
                            }
                        }
                    }
                }
            }
        }

        // Quick Settings Shortcuts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenSettings("wifi") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    border = BorderStroke(1.dp, SlateOutline)
                ) {
                    Icon(Icons.Rounded.Wifi, null, tint = CyanMint, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Wi-Fi", color = TextPrimary)
                }
                OutlinedButton(
                    onClick = { onOpenSettings("main") },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    border = BorderStroke(1.dp, SlateOutline)
                ) {
                    Text("All Settings", color = TextPrimary)
                }
            }
        }

        // Honest Privacy & Android Limitations Notice
        item {
            ObsidianCard(
                borderColor = SignalAmber.copy(alpha = 0.4f),
                containerColor = ObsidianVoid
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Info, null, tint = SignalAmber, modifier = Modifier.size(20.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Android Security & Creator Program Boundaries",
                            style = MaterialTheme.typography.titleSmall,
                            color = SignalAmber
                        )
                        Text(
                            text = "Private data inside other apps (WhatsApp chats, banking apps, SMS inbox, and system notifications) cannot be silently read by this compliant build. Nova uses official Android Intents, Photo Picker, SAF, PickContact, and user-consented MediaProjection instead.",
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
private fun HubActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 78.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, SlateOutline)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(22.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
        }
    }
}
