package com.casa.pleer.ui.components

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

@Composable
fun Artwork(
    uri: Uri?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp),
    seed: String = "",
) {
    Box(
        modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        GeneratedCover(seed.ifEmpty { uri?.toString().orEmpty() }, Modifier.fillMaxSize())
        AsyncImage(
            model = uri,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
fun GeneratedCover(seed: String, modifier: Modifier = Modifier) {
    val h = seed.hashCode()
    val hue1 = ((h and 0x7fffffff) % 360).toFloat()
    val hue2 = (hue1 + 40f + ((h ushr 9) and 0x3f)) % 360f
    val c1 = Color.hsv(hue1, 0.55f, 0.55f)
    val c2 = Color.hsv(hue2, 0.65f, 0.88f)
    val white = Color.White.copy(alpha = 0.92f)
    Canvas(modifier) {
        val w = size.width
        val hh = size.height
        val u = minOf(w, hh)
        drawRect(Brush.linearGradient(listOf(c1, c2), start = Offset.Zero, end = Offset(w, hh)))
        drawCircle(Color.White.copy(alpha = 0.10f), w * 0.55f, Offset(w * 0.9f, hh * 0.1f))
        drawCircle(Color.White.copy(alpha = 0.08f), w * 0.45f, Offset(w * 0.05f, hh * 0.95f))
        val cx = w / 2f
        val cy = hh / 2f
        for (i in 1..3) {
            drawCircle(
                Color.White.copy(alpha = 0.12f),
                u * (0.18f + 0.10f * i),
                Offset(cx, cy),
                style = Stroke(width = u * 0.008f),
            )
        }
        val r = u * 0.07f
        val headX = cx - u * 0.05f
        val headY = cy + u * 0.10f
        drawOval(white, Offset(headX - r * 1.2f, headY - r), Size(r * 2.4f, r * 2f))
        val stemX = headX + r * 1.1f
        val top = cy - u * 0.14f
        drawLine(white, Offset(stemX, headY), Offset(stemX, top), strokeWidth = u * 0.025f, cap = StrokeCap.Round)
        val flag = Path().apply {
            moveTo(stemX, top)
            cubicTo(stemX + u * 0.10f, top + u * 0.02f, stemX + u * 0.12f, top + u * 0.10f, stemX + u * 0.08f, top + u * 0.14f)
            cubicTo(stemX + u * 0.09f, top + u * 0.07f, stemX + u * 0.04f, top + u * 0.06f, stemX, top + u * 0.06f)
            close()
        }
        drawPath(flag, white)
    }
}
