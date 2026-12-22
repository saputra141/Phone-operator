package com.example.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat

data class PermissionStatusSnapshot(
    val recordAudioGranted: Boolean = false,
    val cameraGranted: Boolean = false,
    val notificationsGranted: Boolean = true,
    val speechRecognitionAvailable: Boolean = false,
    val androidApiLevel: Int = Build.VERSION.SDK_INT,
    val deviceModel: String = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
)

object PermissionsHelper {
    fun snapshot(context: Context): PermissionStatusSnapshot {
        val audio = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val camera = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val speechAvailable = try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }

        return PermissionStatusSnapshot(
            recordAudioGranted = audio,
            cameraGranted = camera,
            notificationsGranted = notifications,
            speechRecognitionAvailable = speechAvailable
        )
    }
}
