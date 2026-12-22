package com.example.vision

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

data class OcrResult(
    val fullText: String,
    val elements: List<OcrElement>
)

class OcrAnalyzer {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val interactiveKeywords = listOf(
        "ok", "send", "kirim", "save", "simpan", "cancel", "batal", "next", "lanjut",
        "search", "cari", "open", "buka", "allow", "izinkan", "deny", "tolak",
        "login", "masuk", "sign", "daftar", "submit", "confirm", "konfirmasi",
        "yes", "ya", "no", "tidak", "done", "selesai", "settings", "pengaturan",
        "bluetooth", "wifi", "wi-fi", "edit", "delete", "hapus", "share", "bagikan",
        "back", "kembali", "close", "tutup", "retry", "coba", "approve", "setujui"
    )

    private val clockOrStatusRegex = Regex("^(\\d{1,2}:\\d{2}|\\d{1,3}%|4G|5G|LTE|Wi-?Fi)$", RegexOption.IGNORE_CASE)

    suspend fun analyze(bitmap: Bitmap): OcrResult = suspendCancellableCoroutine { cont ->
        // Upscale tiny frames slightly so ML Kit catches crisp glyph edges
        val scale = if (bitmap.width < 720) {
            (1080f / bitmap.width.coerceAtLeast(1)).coerceAtMost(2.0f)
        } else 1f
        val working = if (scale > 1.05f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt(),
                (bitmap.height * scale).toInt(),
                true
            )
        } else bitmap

        val inputImage = InputImage.fromBitmap(working, 0)
        recognizer.process(inputImage)
            .addOnSuccessListener { visionText ->
                val rawItems = mutableListOf<OcrElement>()
                visionText.textBlocks.forEach { block ->
                    block.lines.forEach { line ->
                        val text = line.text.trim()
                        val box: Rect = line.boundingBox ?: return@forEach
                        if (text.isBlank()) return@forEach

                        // Map coordinates back to the ORIGINAL bitmap space
                        val mapped = Rect(
                            (box.left / scale).toInt().coerceIn(0, bitmap.width),
                            (box.top / scale).toInt().coerceIn(0, bitmap.height),
                            (box.right / scale).toInt().coerceIn(0, bitmap.width),
                            (box.bottom / scale).toInt().coerceIn(0, bitmap.height)
                        )
                        if (mapped.width() < 6 || mapped.height() < 8) return@forEach

                        val lower = text.lowercase()
                        val isNoiseStatus = clockOrStatusRegex.matches(text) && mapped.top < (bitmap.height * 0.06f)
                        val interactive = !isNoiseStatus && (
                            interactiveKeywords.any { kw -> lower.contains(kw) } ||
                                (text.length in 2..20 && mapped.height() in 22..130 && mapped.top > bitmap.height * 0.06f)
                            )

                        rawItems.add(
                            OcrElement(
                                id = 0,
                                text = text,
                                bounds = mapped,
                                centerX = mapped.centerX(),
                                centerY = mapped.centerY(),
                                likelyInteractive = interactive
                            )
                        )
                    }
                }

                // Sort strictly in natural reading order (row bands top->bottom, left->right)
                val sorted = rawItems.sortedWith(
                    compareBy<OcrElement>({ it.bounds.top / 24 }, { it.bounds.left })
                ).mapIndexed { index, el -> el.copy(id = index + 1) }

                val orderedText = sorted.joinToString("\n") { it.text }
                if (working !== bitmap && !working.isRecycled) {
                    working.recycle()
                }
                cont.resume(OcrResult(fullText = orderedText, elements = sorted))
            }
            .addOnFailureListener { error ->
                if (working !== bitmap && !working.isRecycled) {
                    working.recycle()
                }
                cont.resumeWithException(error)
            }
    }
}
