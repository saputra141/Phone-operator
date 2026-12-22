package com.example.vision

import android.graphics.Bitmap
import android.graphics.Rect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class OcrElement(
    val id: Int,
    val text: String,
    val bounds: Rect,
    val centerX: Int,
    val centerY: Int,
    val likelyInteractive: Boolean
)

data class LiveScreenTelemetry(
    val isCapturing: Boolean = false,
    val isPaused: Boolean = false,
    val frameCount: Long = 0L,
    val frameWidth: Int = 0,
    val frameHeight: Int = 0,
    val lastCaptureTimestampMs: Long = 0L,
    val lastOcrFrameCount: Long = -1L,
    val lastOcrTimestampMs: Long = 0L,
    val isScanningOcr: Boolean = false,
    val sourceLabel: String = "Idle",
    val statusText: String = "Standby",
    val activeBitmap: Bitmap? = null,
    val detectedElements: List<OcrElement> = emptyList(),
    val fullOcrText: String = "",
    val targetX: Int? = null,
    val targetY: Int? = null,
    val targetLabel: String? = null
) {
    val isOcrFresh: Boolean
        get() = activeBitmap != null && lastOcrFrameCount == frameCount
}

object ScreenCaptureState {
    private val _telemetry = MutableStateFlow(LiveScreenTelemetry())
    val telemetry: StateFlow<LiveScreenTelemetry> = _telemetry.asStateFlow()

    fun updateCapturing(capturing: Boolean, status: String) {
        _telemetry.update {
            it.copy(
                isCapturing = capturing,
                isPaused = if (!capturing) false else it.isPaused,
                statusText = status,
                sourceLabel = if (capturing) "MediaProjection Live" else if (it.activeBitmap != null) it.sourceLabel else "Idle"
            )
        }
    }

    fun setPaused(paused: Boolean) {
        _telemetry.update {
            it.copy(
                isPaused = paused,
                statusText = if (paused) "Paused by user" else if (it.isCapturing) "Observing live screen" else "Ready"
            )
        }
    }

    fun setScanningOcr(scanning: Boolean) {
        _telemetry.update { it.copy(isScanningOcr = scanning) }
    }

    fun updateFrame(bitmap: Bitmap, sourceLabel: String, clearOldOcr: Boolean = true) {
        _telemetry.update {
            val nextCount = it.frameCount + 1
            val dimensionsChanged = it.frameWidth != bitmap.width || it.frameHeight != bitmap.height
            val shouldClear = clearOldOcr && dimensionsChanged
            it.copy(
                activeBitmap = bitmap,
                frameWidth = bitmap.width,
                frameHeight = bitmap.height,
                frameCount = nextCount,
                lastCaptureTimestampMs = System.currentTimeMillis(),
                sourceLabel = sourceLabel,
                statusText = if (it.isCapturing) "Live Frame #$nextCount" else "Frame Loaded",
                // Never leave stale bounding boxes or crosshair on a differently sized frame
                detectedElements = if (shouldClear) emptyList() else it.detectedElements,
                fullOcrText = if (shouldClear) "" else it.fullOcrText,
                lastOcrFrameCount = if (shouldClear) -1L else it.lastOcrFrameCount,
                targetX = if (clearOldOcr) null else it.targetX,
                targetY = if (clearOldOcr) null else it.targetY,
                targetLabel = if (clearOldOcr) null else it.targetLabel
            )
        }
    }

    fun updateOcr(elements: List<OcrElement>, fullText: String, frameCount: Long = _telemetry.value.frameCount) {
        _telemetry.update {
            it.copy(
                detectedElements = elements,
                fullOcrText = fullText,
                lastOcrFrameCount = frameCount,
                lastOcrTimestampMs = System.currentTimeMillis(),
                isScanningOcr = false
            )
        }
    }

    fun setTargetCoordinate(x: Int?, y: Int?, label: String?) {
        _telemetry.update {
            it.copy(targetX = x, targetY = y, targetLabel = label)
        }
    }

    fun reset() {
        _telemetry.value = LiveScreenTelemetry()
    }
}
