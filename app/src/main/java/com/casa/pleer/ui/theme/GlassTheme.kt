package com.casa.pleer.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

private val GlassScheme = darkColorScheme(
    primary = Color(0xFFB9D3FF),
    onPrimary = Color(0xFF0B1B3F),
    background = Color.Transparent,
    surface = Color.Transparent,
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xCCFFFFFF),
    surfaceVariant = Color(0x33FFFFFF),
    outline = Color(0x66FFFFFF),
    surfaceContainer = Color(0xF02B2F55),
    surfaceContainerHigh = Color(0xF02B2F55),
)

@Composable
fun GlassTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = GlassScheme) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF141E5A), Color(0xFF4A1F7A), Color(0xFF0E5F7F)),
                        ),
                    )
                    .drawBehind {
                        drawRect(
                            Brush.radialGradient(
                                listOf(Color(0x66FF6FD8), Color.Transparent),
                                center = Offset(size.width * 0.85f, size.height * 0.12f),
                                radius = size.width * 0.8f,
                            ),
                        )
                        drawRect(
                            Brush.radialGradient(
                                listOf(Color(0x5547E0FF), Color.Transparent),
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

fun Modifier.glass(shape: Shape = RoundedCornerShape(20.dp)): Modifier = this
    .clip(shape)
    .background(Color.White.copy(alpha = 0.12f))
    .border(
        1.dp,
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f))),
        shape,
    )
