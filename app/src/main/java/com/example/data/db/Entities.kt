package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "task_records")
data class TaskRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val instruction: String,
    val status: String, // QUEUED, RUNNING, COMPLETED, FAILED, STOPPED, SCHEDULED
    val stepsTotal: Int = 0,
    val stepsCompleted: Int = 0,
    val retryCount: Int = 0,
    val summary: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val scheduledDelayMinutes: Int = 0
)

@Entity(tableName = "execution_logs")
data class ExecutionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val phase: String,
    val title: String,
    val detail: String,
    val success: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "memory_entries")
data class MemoryEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val keyLabel: String,
    val valueText: String,
    val category: String = "Preference",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "automation_templates")
data class AutomationTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val code: String,
    val title: String,
    val description: String,
    val prompt: String,
    val category: String,
    val isBuiltIn: Boolean = false
)
