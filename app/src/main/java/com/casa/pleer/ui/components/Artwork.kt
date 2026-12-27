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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.casa.pleer.ui.theme.LocalThemeGradient
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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

private val monogramPath: Path by lazy {
    PathParser().parsePathString(MONOGRAM_PATH).toPath().apply { fillType = PathFillType.EvenOdd }
}

@Composable
fun GeneratedCover(seed: String, modifier: Modifier = Modifier) {
    val grad = LocalThemeGradient.current
    val mid = grad[1]
    val light = mid.luminance() > 0.5f
    val inner = lerp(mid, Color.Black, if (light) 0.40f else 0.15f)
    val outer = lerp(mid, Color.Black, if (light) 0.55f else 0.28f)
    val gold = Brush.linearGradient(
        listOf(
            Color(0xFFFFF3C4),
            Color(0xFFF0C75E),
            Color(0xFFC48A1E),
            Color(0xFFF3D77E),
            Color(0xFF9A640F),
        ),
        start = Offset(14f, 12f),
        end = Offset(94f, 96f),
    )
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val u = minOf(w, h)
        drawRect(
            Brush.radialGradient(
                listOf(inner, outer),
                center = Offset(w / 2f, h * 0.45f),
                radius = u * 0.85f,
            ),
        )
        val s = u / 108f
        val c = Offset(54f, 54f)
        withTransform({
            translate((w - u) / 2f, (h - u) / 2f)
            scale(s, s, pivot = Offset.Zero)
        }) {
            drawCircle(
                Brush.radialGradient(listOf(Color(0x30FFD479), Color.Transparent), center = c, radius = 42f),
                radius = 42f,
                center = c,
            )
            drawCircle(gold, 47.5f, c, alpha = 0.9f, style = Stroke(width = 0.5f))
            drawCircle(gold, 44.3f, c, alpha = 0.6f, style = Stroke(width = 0.25f))
            val step = (2.0 * PI / 48.0)
            for (i in 0 until 48) {
                val a = i * step
                val big = i % 12 == 0
                val p = Offset(54f + 45.9f * cos(a).toFloat(), 54f + 45.9f * sin(a).toFloat())
                drawCircle(gold, if (big) 1.0f else 0.38f, p, alpha = if (big) 1f else 0.8f)
            }
            translate(0.4f, 0.7f) {
                drawPath(monogramPath, Color(0x59000000))
            }
            drawPath(monogramPath, gold)
        }
    }
}
