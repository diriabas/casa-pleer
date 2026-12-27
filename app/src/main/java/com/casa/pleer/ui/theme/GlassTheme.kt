package com.casa.pleer.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

data class ThemeSpec(
    val id: String,
    val name: String,
    val dark: Boolean,
    val gradient: List<Color>,
    val blobA: Color,
    val blobB: Color,
    val primary: Color,
    val onPrimary: Color,
    val content: Color,
    val fill: Color,
    val borderHi: Color,
    val borderLo: Color,
    val menu: Color,
)

val AppThemes = listOf(
    ThemeSpec(
        "glass", "Стекло", true,
        listOf(Color(0xFF141E5A), Color(0xFF4A1F7A), Color(0xFF0E5F7F)),
        Color(0x66FF6FD8), Color(0x5547E0FF),
        Color(0xFFB9D3FF), Color(0xFF0B1B3F), Color.White,
        Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f),
        Color(0xF02B2F55),
    ),
    ThemeSpec(
        "aurora", "Северное сияние", true,
        listOf(Color(0xFF021B1A), Color(0xFF0B4F4A), Color(0xFF1B6B3A)),
        Color(0x6644FFB0), Color(0x5540C8FF),
        Color(0xFF9BFFD8), Color(0xFF00382B), Color.White,
        Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f),
        Color(0xF0123B38),
    ),
    ThemeSpec(
        "sunset", "Закат", true,
        listOf(Color(0xFF2B0F3F), Color(0xFF8A2A5B), Color(0xFFE2693B)),
        Color(0x66FFC857), Color(0x55FF5C8A),
        Color(0xFFFFD2A8), Color(0xFF4A1500), Color.White,
        Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.1f),
        Color(0xF05A2447),
    ),
    ThemeSpec(
        "ocean", "Океан", true,
        listOf(Color(0xFF031D44), Color(0xFF04395E), Color(0xFF087E8B)),
        Color(0x6600D4FF), Color(0x554D7CFF),
        Color(0xFF9FE7FF), Color(0xFF00344A), Color.White,
        Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f),
        Color(0xF0083055),
    ),
    ThemeSpec(
        "midnight", "Полночь (AMOLED)", true,
        listOf(Color(0xFF000000), Color(0xFF05060A), Color(0xFF0A0A14)),
        Color(0x33806BFF), Color(0x2200C2A8),
        Color(0xFFC7B8FF), Color(0xFF2A1A6B), Color.White,
        Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.3f), Color.White.copy(alpha = 0.06f),
        Color(0xFF15151F),
    ),
    ThemeSpec(
        "frost", "Иней (светлая)", false,
        listOf(Color(0xFFEAF2FF), Color(0xFFD9E4FF), Color(0xFFF3E6FF)),
        Color(0x667AA7FF), Color(0x66FFB7E0),
        Color(0xFF2F5BD6), Color.White, Color(0xFF14213D),
        Color.White.copy(alpha = 0.55f), Color(0x802F5BD6), Color(0x1A2F5BD6),
        Color(0xFFF4F7FF),
    ),
    ThemeSpec(
        "newyear", "Новогодняя ✨", true,
        listOf(Color(0xFF06142E), Color(0xFF0B3B2E), Color(0xFF5A0F1F)),
        Color(0x66FFD166), Color(0x55FF4D6D),
        Color(0xFFFFE08A), Color(0xFF3A1200), Color.White,
        Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.08f),
        Color(0xF0112A3A),
    ),
)

fun themeById(id: String): ThemeSpec = AppThemes.firstOrNull { it.id == id } ?: AppThemes.first()

data class GlassStyle(val fill: Color, val hi: Color, val lo: Color)

val LocalGlassStyle = staticCompositionLocalOf {
    GlassStyle(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f))
}

val LocalThemeGradient = staticCompositionLocalOf {
    listOf(Color(0xFF141E5A), Color(0xFF4A1F7A), Color(0xFF0E5F7F))
}

@Composable
fun AppTheme(themeId: String, content: @Composable () -> Unit) {
    val t = themeById(themeId)
    val g0 by animateColorAsState(t.gradient[0], animationSpec = tween(500), label = "g0")
    val g1 by animateColorAsState(t.gradient[1], animationSpec = tween(500), label = "g1")
    val g2 by animateColorAsState(t.gradient[2], animationSpec = tween(500), label = "g2")
    val blobA by animateColorAsState(t.blobA, animationSpec = tween(500), label = "blobA")
    val blobB by animateColorAsState(t.blobB, animationSpec = tween(500), label = "blobB")
    val scheme = if (t.dark) {
        darkColorScheme(
            primary = t.primary,
            onPrimary = t.onPrimary,
            background = Color.Transparent,
            surface = Color.Transparent,
            onBackground = t.content,
            onSurface = t.content,
            onSurfaceVariant = t.content.copy(alpha = 0.8f),
            surfaceVariant = t.fill,
            outline = t.content.copy(alpha = 0.4f),
            surfaceContainer = t.menu,
            surfaceContainerHigh = t.menu,
        )
    } else {
        lightColorScheme(
            primary = t.primary,
            onPrimary = t.onPrimary,
            background = Color.Transparent,
            surface = Color.Transparent,
            onBackground = t.content,
            onSurface = t.content,
            onSurfaceVariant = t.content.copy(alpha = 0.8f),
            surfaceVariant = t.fill,
            outline = t.content.copy(alpha = 0.4f),
            surfaceContainer = t.menu,
            surfaceContainerHigh = t.menu,
        )
    }
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalContentColor provides t.content,
            LocalGlassStyle provides GlassStyle(t.fill, t.borderHi, t.borderLo),
            LocalThemeGradient provides t.gradient,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(listOf(g0, g1, g2)))
                    .drawBehind {
                        drawRect(
                            Brush.radialGradient(
                                listOf(blobA, Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.12f),
                                radius = size.width * 0.8f,
                            ),
                        )
                        drawRect(
                            Brush.radialGradient(
                                listOf(blobB, Color.Transparent),
                                center = Offset(size.width * 0.1f, size.height * 0.85f),
                                radius = size.width * 0.9f,
                            ),
                        )
                    },
            ) {
                if (t.id == "newyear") NewYearOverlay()
                content()
            }
        }
    }
}

private data class Flake(val x: Float, val phase: Float, val speed: Int, val wob: Int, val r: Float, val a: Float)
private data class Star(val x: Float, val y: Float, val phase: Float, val k: Int, val r: Float)

private fun frac(v: Float): Float = v - floor(v)

@Composable
private fun NewYearOverlay() {
    val transition = rememberInfiniteTransition(label = "newyear")
    val t by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(30000, easing = LinearEasing), RepeatMode.Restart),
        label = "snow",
    )
    val tw by transition.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "twinkle",
    )
    val flakes = remember {
        val rnd = Random(42)
        List(70) {
            Flake(rnd.nextFloat(), rnd.nextFloat(), 1 + rnd.nextInt(4), 3 + rnd.nextInt(6), 1.2f + rnd.nextFloat() * 2.8f, 0.45f + rnd.nextFloat() * 0.5f)
        }
    }
    val stars = remember {
        val rnd = Random(7)
        List(18) { Star(rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat(), 1 + rnd.nextInt(3), 0.8f + rnd.nextFloat() * 1.2f) }
    }
    val bulbColors = remember {
        listOf(Color(0xFFFF4D4D), Color(0xFFFFD166), Color(0xFF4DFF88), Color(0xFF4DB8FF))
    }
    val twoPi = (2.0 * PI).toFloat()
    val pi = PI.toFloat()
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val d = density
        stars.forEach { s ->
            val a = 0.25f + 0.75f * abs(sin(pi * (tw * s.k + s.phase)))
            val c = Offset(s.x * w, s.y * h * 0.6f)
            val r = s.r * d
            drawCircle(Color.White.copy(alpha = a * 0.9f), r, c)
            drawLine(Color.White.copy(alpha = a * 0.5f), Offset(c.x - r * 3f, c.y), Offset(c.x + r * 3f, c.y), strokeWidth = d * 0.8f)
            drawLine(Color.White.copy(alpha = a * 0.5f), Offset(c.x, c.y - r * 3f), Offset(c.x, c.y + r * 3f), strokeWidth = d * 0.8f)
        }
        flakes.forEach { f ->
            val y = frac(t * f.speed + f.phase) * (h + 20f * d) - 10f * d
            val x = f.x * w + sin(twoPi * (t * f.wob + f.phase)) * 16f * d
            drawCircle(Color.White.copy(alpha = f.a), f.r * d, Offset(x, y))
        }
        val segments = 6
        val segLen = w / segments
        val sag = 26f * d
        val rope = Color(0xFF1F3B2A).copy(alpha = 0.9f)
        var px = 0f
        var py = 0f
        var x = 6f
        while (x <= w + 6f) {
            val l = (x % segLen) / segLen
            val y = sag * 4f * l * (1f - l)
            drawLine(rope, Offset(px, py), Offset(x, y), strokeWidth = 1.5f * d)
            px = x
            py = y
            x += 6f
        }
        var i = 0
        for (seg in 0 until segments) {
            for (l in listOf(0.2f, 0.5f, 0.8f)) {
                val bx = (seg + l) * segLen
                val by = sag * 4f * l * (1f - l) + 3f * d
                val b = 0.45f + 0.55f * (0.5f + 0.5f * sin(twoPi * (tw + i * 0.17f)))
                val c = bulbColors[i % bulbColors.size]
                drawCircle(c.copy(alpha = 0.25f * b), 9f * d, Offset(bx, by))
                drawCircle(c.copy(alpha = b), 3.5f * d, Offset(bx, by))
                i++
            }
        }
    }
}

fun Modifier.glass(shape: Shape = RoundedCornerShape(20.dp)): Modifier = composed {
    val s = LocalGlassStyle.current
    this
        .clip(shape)
        .background(s.fill)
        .border(1.dp, Brush.linearGradient(listOf(s.hi, s.lo)), shape)
}
