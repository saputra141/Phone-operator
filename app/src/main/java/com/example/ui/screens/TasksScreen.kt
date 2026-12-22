package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.ExecutionLogEntity
import com.example.data.db.MemoryEntryEntity
import com.example.data.db.TaskRecordEntity
import com.example.ui.components.EmptyStateView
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

@Composable
fun TasksScreen(
    tasks: List<TaskRecordEntity>,
    logs: List<ExecutionLogEntity>,
    memories: List<MemoryEntryEntity>,
    onRetryTask: (String) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onScheduleTask: (String, String, Int) -> Unit,
    onAddMemory: (String, String, String) -> Unit,
    onDeleteMemory: (MemoryEntryEntity) -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Queue, 1=Schedule, 2=Memory, 3=Logs
    var schedTitle by rememberSaveable { mutableStateOf("") }
    var schedPrompt by rememberSaveable { mutableStateOf("") }
    var schedMinutes by rememberSaveable { mutableIntStateOf(15) }
    var memKey by rememberSaveable { mutableStateOf("") }
    var memValue by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Autonomous Task Manager",
                subtitle = "Queue, WorkManager scheduler, memory & audit logs",
                trailing = {
                    if (tasks.isNotEmpty() || logs.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onClearHistory,
                            modifier = Modifier.heightIn(min = 48.dp),
                            border = BorderStroke(1.dp, SlateOutline)
                        ) {
                            Text("Clear", color = TextSecondary)
                        }
                    }
                }
            )
        }

        // Section Filter Tabs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tabs = listOf("Queue", "Schedule", "Memory", "Logs")
                tabs.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        label = { Text(label) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("tasks_tab_${label.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyanMintDim,
                            selectedLabelColor = CyanMint
                        )
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> {
                if (tasks.isEmpty()) {
                    item {
                        ObsidianCard {
                            EmptyStateView(
                                icon = Icons.Rounded.History,
                                title = "No Tasks Executed Yet",
                                description = "Run an instruction from Home or AI Operator to track live progress, retries, and verified results here."
                            )
                        }
                    }
                } else {
                    items(tasks, key = { it.id }) { task ->
                        ObsidianCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${task.stepsCompleted}/${task.stepsTotal} steps" +
                                            if (task.scheduledDelayMinutes > 0) " • Scheduled ${task.scheduledDelayMinutes}m" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                StatusPill(
                                    text = task.status,
                                    accent = when (task.status) {
                                        "COMPLETED" -> EmeraldSuccess
                                        "RUNNING" -> CyanMint
                                        "SCHEDULED" -> CobaltPulse
                                        "FAILED", "STOPPED" -> CrimsonStop
                                        else -> SignalAmber
                                    }
                                )
                            }
                            if (task.summary.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = task.summary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (task.status) {
                                        "COMPLETED" -> EmeraldSuccess
                                        "FAILED", "STOPPED" -> CrimsonStop
                                        else -> SignalAmber
                                    }
                                )
                            }
                            if (task.instruction.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = task.instruction,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onRetryTask(task.instruction) },
                                    modifier = Modifier.testTag("retry_task_${task.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Refresh,
                                        contentDescription = "Run again",
                                        tint = CyanMint
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteTask(task.id) },
                                    modifier = Modifier.testTag("delete_task_${task.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete task",
                                        tint = TextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    ObsidianCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Schedule, null, tint = CobaltPulse)
                            Text("Schedule with WorkManager", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = schedTitle,
                            onValueChange = { schedTitle = it },
                            label = { Text("Task Title") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanMint,
                                unfocusedBorderColor = SlateOutline
                            ),
                            singleLine = true
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = schedPrompt,
                            onValueChange = { schedPrompt = it },
                            label = { Text("Operator Instruction") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanMint,
                                unfocusedBorderColor = SlateOutline
                            ),
                            maxLines = 3
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(5, 15, 30, 60).forEach { mins ->
                                FilterChip(
                                    selected = schedMinutes == mins,
                                    onClick = { schedMinutes = mins },
                                    label = { Text("${mins}m") },
                                    modifier = Modifier.heightIn(min = 48.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (schedPrompt.isNotBlank()) {
                                    onScheduleTask(schedTitle, schedPrompt, schedMinutes)
                                    schedTitle = ""
                                    schedPrompt = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("schedule_task_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CobaltPulse,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            Icon(Icons.Rounded.Schedule, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Schedule Task (${schedMinutes}m)")
                        }
                    }
                }
            }

            2 -> {
                item {
                    ObsidianCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Memory, null, tint = CyanMint)
                            Text("Task Memory Context", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        }
                        Text(
                            text = "Stored locally in Room and supplied to Gemini when planning instructions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = memKey,
                            onValueChange = { memKey = it },
                            label = { Text("Memory Key (e.g., Full Name, Default Browser)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanMint,
                                unfocusedBorderColor = SlateOutline
                            )
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = memValue,
                            onValueChange = { memValue = it },
                            label = { Text("Memory Value") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanMint,
                                unfocusedBorderColor = SlateOutline
                            )
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                if (memKey.isNotBlank() && memValue.isNotBlank()) {
                                    onAddMemory(memKey, memValue, "User Context")
                                    memKey = ""
                                    memValue = ""
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("add_memory_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CyanMint,
                                contentColor = ObsidianVoid
                            )
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Memory")
                        }
                    }
                }
                items(memories, key = { it.id }) { mem ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, SlateOutline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mem.keyLabel, style = MaterialTheme.typography.titleSmall, color = CyanMint)
                                Text(mem.valueText, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            IconButton(onClick = { onDeleteMemory(mem) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete memory", tint = TextMuted)
                            }
                        }
                    }
                }
            }

            3 -> {
                if (logs.isEmpty()) {
                    item {
                        ObsidianCard {
                            EmptyStateView(
                                icon = Icons.Rounded.History,
                                title = "No Execution Logs",
                                description = "Every observed frame, planned step, retry, and verification will appear here."
                            )
                        }
                    }
                } else {
                    items(logs, key = { it.id }) { log ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianVoid,
                            border = BorderStroke(1.dp, if (log.success) SlateOutline else CrimsonStop.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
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
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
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
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
