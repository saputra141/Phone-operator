package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.AutomationTemplateEntity
import com.example.ui.HubState
import com.example.ui.components.ObsidianCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CyanMint
import com.example.ui.theme.CyanMintDim
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AutomationScreen(
    templates: List<AutomationTemplateEntity>,
    hubState: HubState,
    onRunTemplate: (String) -> Unit,
    onAddTemplate: (String, String, String, String) -> Unit,
    onDeleteTemplate: (AutomationTemplateEntity) -> Unit,
    onLoadPhotoForEdit: (Uri) -> Unit,
    onApplyPhotoCaption: (String) -> Unit
) {
    var captionText by rememberSaveable { mutableStateOf("Nova AI Studio Edit") }
    var newTitle by rememberSaveable { mutableStateOf("") }
    var newPrompt by rememberSaveable { mutableStateOf("") }
    var showCreator by rememberSaveable { mutableStateOf(false) }

    val editPhotoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { onLoadPhotoForEdit(it) } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(
                title = "Multi-App Automation",
                subtitle = "Ready-to-run Tasks A–E & custom workflow studio",
                trailing = {
                    OutlinedButton(
                        onClick = { showCreator = !showCreator },
                        modifier = Modifier.heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, CyanMint)
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = CyanMint, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New", color = CyanMint)
                    }
                }
            )
        }

        if (showCreator) {
            item {
                ObsidianCard(borderColor = CyanMint.copy(alpha = 0.45f)) {
                    Text("Create Custom Workflow", style = MaterialTheme.typography.titleMedium, color = CyanMint)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Workflow Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanMint,
                            unfocusedBorderColor = SlateOutline
                        )
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPrompt,
                        onValueChange = { newPrompt = it },
                        label = { Text("Autonomous Instruction") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyanMint,
                            unfocusedBorderColor = SlateOutline
                        )
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (newTitle.isNotBlank() && newPrompt.isNotBlank()) {
                                onAddTemplate(newTitle, "Custom multi-step automation", newPrompt, "Custom")
                                newTitle = ""
                                newPrompt = ""
                                showCreator = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanMint, contentColor = ObsidianVoid)
                    ) {
                        Text("Save Workflow Template")
                    }
                }
            }
        }

        // Photo Caption Overlay Studio (Real Task C execution!)
        item {
            ObsidianCard(borderColor = CobaltPulse.copy(alpha = 0.45f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, null, tint = CobaltPulse)
                        Text("Task C • Photo Caption Studio", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    }
                    StatusPill(text = "REAL EDIT", accent = EmeraldSuccess)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Pick a photo from Gallery, add a styled overlay caption, and export a PNG to your operator gallery.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                hubState.selectedPhotoBitmap?.let { bmp ->
                    Spacer(Modifier.height(10.dp))
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Selected photo preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio((bmp.width.toFloat() / bmp.height.coerceAtLeast(1)).coerceIn(0.6f, 1.8f))
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = captionText,
                    onValueChange = { captionText = it },
                    label = { Text("Overlay Caption Text") },
                    modifier = Modifier.fillMaxWidth().testTag("caption_studio_input"),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CobaltPulse,
                        unfocusedBorderColor = SlateOutline
                    )
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            editPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("pick_photo_edit_button"),
                        border = BorderStroke(1.dp, CobaltPulse)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, null, tint = CobaltPulse, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo", color = CobaltPulse)
                    }
                    Button(
                        onClick = { onApplyPhotoCaption(captionText) },
                        enabled = hubState.selectedPhotoBitmap != null,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("apply_caption_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyanMint, contentColor = ObsidianVoid)
                    ) {
                        Text("Apply & Save")
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Automation Library (${templates.size})")
        }

        items(templates, key = { it.id }) { tpl ->
            Surface(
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatusPill(
                                text = tpl.code,
                                accent = if (tpl.isBuiltIn) CyanMint else CobaltPulse
                            )
                            Text(
                                text = tpl.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        if (!tpl.isBuiltIn) {
                            IconButton(onClick = { onDeleteTemplate(tpl) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete workflow", tint = TextMuted)
                            }
                        }
                    }
                    Text(tpl.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Button(
                        onClick = { onRunTemplate(tpl.prompt) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("run_template_${tpl.id}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyanMintDim,
                            contentColor = CyanMint
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Run Autonomous Workflow")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
