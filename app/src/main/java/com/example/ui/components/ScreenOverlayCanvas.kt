package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CobaltPulse
import com.example.ui.theme.CyanMint
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SlateOutline
import com.example.vision.OcrElement

@Composable
fun LiveScreenPreviewCanvas(
    bitmap: Bitmap,
    elements: List<OcrElement>,
    targetX: Int?,
    targetY: Int?,
    showOcrBoxes: Boolean,
    modifier: Modifier = Modifier
) {
    val bmpW = bitmap.width.coerceAtLeast(1).toFloat()
    val bmpH = bitmap.height.coerceAtLeast(1).toFloat()
    val aspect = (bmpW / bmpH).coerceIn(0.42f, 2.2f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(RoundedCornerShape(18.dp))
            .background(ObsidianVoid)
            .border(1.dp, SlateOutline, RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "Live screen capture frame",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Compute exact letterboxed display rect matching ContentScale.Fit for pixel-perfect OCR boxes
            val fitScale = minOf(size.width / bmpW, size.height / bmpH)
            val drawW = bmpW * fitScale
            val drawH = bmpH * fitScale
            val offsetX = (size.width - drawW) / 2f
            val offsetY = (size.height - drawH) / 2f

            if (showOcrBoxes) {
                elements.take(80).forEach { el ->
                    val color = if (el.likelyInteractive) CyanMint else CobaltPulse.copy(alpha = 0.7f)
                    val left = offsetX + el.bounds.left * fitScale
                    val top = offsetY + el.bounds.top * fitScale
                    val w = el.bounds.width() * fitScale
                    val h = el.bounds.height() * fitScale
                    drawRect(
                        color = color.copy(alpha = 0.14f),
                        topLeft = Offset(left, top),
                        size = Size(w, h)
                    )
                    drawRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }
            }

            if (targetX != null && targetY != null) {
                val tx = offsetX + targetX.coerceIn(0, bitmap.width) * fitScale
                val ty = offsetY + targetY.coerceIn(0, bitmap.height) * fitScale
                drawCircle(
                    color = SignalAmber.copy(alpha = 0.25f),
                    radius = 22.dp.toPx(),
                    center = Offset(tx, ty)
                )
                drawCircle(
                    color = SignalAmber,
                    radius = 11.dp.toPx(),
                    center = Offset(tx, ty),
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawLine(
                    color = SignalAmber,
                    start = Offset(tx - 16.dp.toPx(), ty),
                    end = Offset(tx + 16.dp.toPx(), ty),
                    strokeWidth = 2.dp.toPx()
                )
                drawLine(
                    color = SignalAmber,
                    start = Offset(tx, ty - 16.dp.toPx()),
                    end = Offset(tx, ty + 16.dp.toPx()),
                    strokeWidth = 2.dp.toPx()
                )
                drawCircle(
                    color = Color.White,
                    radius = 3.dp.toPx(),
                    center = Offset(tx, ty)
                )
            }
        }
    }
}
