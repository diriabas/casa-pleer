package com.casa.pleer.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
        "glass", "Glass", true,
        listOf(Color(0xFF141E5A), Color(0xFF4A1F7A), Color(0xFF0E5F7F)),
        Color(0x66FF6FD8), Color(0x5547E0FF),
        Color(0xFFB9D3FF), Color(0xFF0B1B3F), Color.White,
        Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f),
        Color(0xF02B2F55),
    ),
    ThemeSpec(
        "aurora", "Aurora", true,
        listOf(Color(0xFF021B1A), Color(0xFF0B4F4A), Color(0xFF1B6B3A)),
        Color(0x6644FFB0), Color(0x5540C8FF),
        Color(0xFF9BFFD8), Color(0xFF00382B), Color.White,
        Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f),
        Color(0xF0123B38),
    ),
    ThemeSpec(
        "sunset", "Sunset", true,
        listOf(Color(0xFF2B0F3F), Color(0xFF8A2A5B), Color(0xFFE2693B)),
        Color(0x66FFC857), Color(0x55FF5C8A),
        Color(0xFFFFD2A8), Color(0xFF4A1500), Color.White,
        Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.1f),
        Color(0xF05A2447),
    ),
    ThemeSpec(
        "ocean", "Ocean", true,
        listOf(Color(0xFF031D44), Color(0xFF04395E), Color(0xFF087E8B)),
        Color(0x6600D4FF), Color(0x554D7CFF),
        Color(0xFF9FE7FF), Color(0xFF00344A), Color.White,
        Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f),
        Color(0xF0083055),
    ),
    ThemeSpec(
        "midnight", "Midnight (AMOLED)", true,
        listOf(Color(0xFF000000), Color(0xFF05060A), Color(0xFF0A0A14)),
        Color(0x33806BFF), Color(0x2200C2A8),
        Color(0xFFC7B8FF), Color(0xFF2A1A6B), Color.White,
        Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.3f), Color.White.copy(alpha = 0.06f),
        Color(0xFF15151F),
    ),
    ThemeSpec(
        "frost", "Frost (light)", false,
        listOf(Color(0xFFEAF2FF), Color(0xFFD9E4FF), Color(0xFFF3E6FF)),
        Color(0x667AA7FF), Color(0x66FFB7E0),
        Color(0xFF2F5BD6), Color.White, Color(0xFF14213D),
        Color.White.copy(alpha = 0.55f), Color(0x802F5BD6), Color(0x1A2F5BD6),
        Color(0xFFF4F7FF),
    ),
)

fun themeById(id: String): ThemeSpec = AppThemes.firstOrNull { it.id == id } ?: AppThemes.first()

data class GlassStyle(val fill: Color, val hi: Color, val lo: Color)

val LocalGlassStyle = staticCompositionLocalOf {
    GlassStyle(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f))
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
                content()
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
