package com.example.data

import com.example.data.db.AutomationTemplateEntity
import com.example.data.db.ExecutionLogEntity
import com.example.data.db.MemoryEntryEntity
import com.example.data.db.OperatorDatabase
import com.example.data.db.TaskRecordEntity
import kotlinx.coroutines.flow.Flow

class OperatorRepository(private val db: OperatorDatabase) {

    val tasks: Flow<List<TaskRecordEntity>> = db.taskRecordDao().observeAll()
    val logs: Flow<List<ExecutionLogEntity>> = db.executionLogDao().observeRecent()
    val memories: Flow<List<MemoryEntryEntity>> = db.memoryEntryDao().observeAll()
    val templates: Flow<List<AutomationTemplateEntity>> = db.automationTemplateDao().observeAll()

    suspend fun ensureSeedTemplates() {
        if (db.automationTemplateDao().count() == 0) {
            db.automationTemplateDao().insertAll(builtInTemplates)
        }
    }

    suspend fun insertTask(task: TaskRecordEntity): Long = db.taskRecordDao().insert(task)
    suspend fun updateTask(task: TaskRecordEntity) = db.taskRecordDao().update(task)
    suspend fun deleteTask(id: Long) = db.taskRecordDao().deleteById(id)
    suspend fun clearHistory() {
        db.executionLogDao().clearAll()
        db.taskRecordDao().clearAll()
    }

    suspend fun logEvent(
        taskId: Long,
        phase: String,
        title: String,
        detail: String,
        success: Boolean = true
    ) {
        db.executionLogDao().insert(
            ExecutionLogEntity(
                taskId = taskId,
                phase = phase,
                title = title,
                detail = detail,
                success = success
            )
        )
    }

    suspend fun addMemory(keyLabel: String, valueText: String, category: String) {
        db.memoryEntryDao().insert(
            MemoryEntryEntity(
                keyLabel = keyLabel.trim(),
                valueText = valueText.trim(),
                category = category
            )
        )
    }

    suspend fun deleteMemory(entry: MemoryEntryEntity) = db.memoryEntryDao().delete(entry)

    suspend fun addTemplate(title: String, description: String, prompt: String, category: String) {
        db.automationTemplateDao().insert(
            AutomationTemplateEntity(
                code = "CUSTOM",
                title = title.trim(),
                description = description.trim(),
                prompt = prompt.trim(),
                category = category,
                isBuiltIn = false
            )
        )
    }

    suspend fun deleteTemplate(template: AutomationTemplateEntity) = db.automationTemplateDao().delete(template)

    companion object {
        private val builtInTemplates = listOf(
            AutomationTemplateEntity(
                code = "TASK A",
                title = "AI Research & Save Document",
                description = "Open Chrome, search latest AI technology news, summarize key findings with Gemini, and save a structured report file.",
                prompt = "Buka Chrome, cari informasi tentang teknologi AI terbaru, rangkum hasilnya secara terstruktur, lalu simpan ke dokumen.",
                category = "Research",
                isBuiltIn = true
            ),
            AutomationTemplateEntity(
                code = "TASK B",
                title = "WhatsApp Smart Draft Composer",
                description = "Draft a polite contextual message and open WhatsApp composer for your manual review before sending.",
                prompt = "Buka WhatsApp, siapkan draf pesan sopan untuk mengonfirmasi jadwal meeting besok jam 10 pagi, dan minta konfirmasi saya sebelum mengirim.",
                category = "Messaging",
                isBuiltIn = true
            ),
            AutomationTemplateEntity(
                code = "TASK C",
                title = "Gallery Photo Caption Studio",
                description = "Pick a photo, apply a crisp styled text overlay caption, save to edited gallery folder, and open in external editor if desired.",
                prompt = "Buka Photo Editor, siapkan langkah untuk memilih foto, menambahkan teks overlay profesional, lalu menyimpannya.",
                category = "Media",
                isBuiltIn = true
            ),
            AutomationTemplateEntity(
                code = "TASK D",
                title = "YouTube Android Tutorial Finder",
                description = "Search YouTube for Android Kotlin Compose tutorials and generate a curated watchlist document.",
                prompt = "Buka YouTube, cari video tutorial Android Kotlin Jetpack Compose terbaru, lalu buat daftar rekomendasi video dan simpan sebagai dokumen.",
                category = "Learning",
                isBuiltIn = true
            ),
            AutomationTemplateEntity(
                code = "TASK E",
                title = "Android Bluetooth Settings",
                description = "Navigate directly to Android Bluetooth Settings so you can toggle Bluetooth safely without root or restricted permissions.",
                prompt = "Buka pengaturan Android, arahkan ke pengaturan Bluetooth agar saya bisa mengaktifkan Bluetooth.",
                category = "System",
                isBuiltIn = true
            )
        )
    }
}
