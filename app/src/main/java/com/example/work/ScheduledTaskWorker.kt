package com.example.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.db.ExecutionLogEntity
import com.example.data.db.OperatorDatabase

class ScheduledTaskWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getLong(KEY_TASK_ID, -1L)
        val title = inputData.getString(KEY_TITLE) ?: "Scheduled Nova Task"
        val instruction = inputData.getString(KEY_INSTRUCTION) ?: ""

        val db = OperatorDatabase.getInstance(applicationContext)
        db.executionLogDao().insert(
            ExecutionLogEntity(
                taskId = if (taskId > 0) taskId else 0L,
                phase = "SCHEDULED",
                title = "Ready to execute: $title",
                detail = instruction,
                success = true
            )
        )

        showTaskReadyNotification(title, instruction)
        return Result.success()
    }

    private fun showTaskReadyNotification(title: String, instruction: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val nm = applicationContext.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                applicationContext.getString(R.string.channel_tasks_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = applicationContext.getString(R.string.channel_tasks_desc)
            }
            nm.createNotificationChannel(channel)
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            applicationContext,
            title.hashCode(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(instruction.ifBlank { "Tap to run this scheduled operator task." })
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        nm.notify((System.currentTimeMillis() % 10000).toInt() + 5000, notification)
    }

    companion object {
        const val CHANNEL_ID = "nova_scheduled_tasks"
        const val KEY_TASK_ID = "key_task_id"
        const val KEY_TITLE = "key_title"
        const val KEY_INSTRUCTION = "key_instruction"
    }
}
