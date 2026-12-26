package com.casa.pleer.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.onSizeChanged
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.casa.pleer.ui.components.Artwork

@Composable
fun NowPlayingScreen(
    state: PlayerState,
    onBack: () -> Unit,
    onSeek: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragValue by remember { mutableStateOf<Float?>(null) }
    val maxValue = state.durationMs.coerceAtLeast(1L).toFloat()
    val current = (dragValue ?: state.positionMs.toFloat()).coerceIn(0f, maxValue)

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            TextButton(onClick = onBack) { Text("← Назад") }
        }
        Artwork(
            uri = state.artworkUri,
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            shape = RectangleShape,
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                state.title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            if (state.artist.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(state.artist, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            }
            if (state.album.isNotBlank()) {
                Text(state.album, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            ThinSeekBar(
                value = current,
                max = maxValue,
                enabled = state.durationMs > 0L,
                onChange = { dragValue = it },
                onFinish = {
                    dragValue?.let { onSeek(it.toLong()) }
                    dragValue = null
                },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(current.toLong()), style = MaterialTheme.typography.bodySmall)
                Text(formatTime(state.durationMs), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onPrevious) { Text("Пред.") }
                Button(onClick = onTogglePlayPause, shape = RoundedCornerShape(24.dp)) {
                    Text(if (state.isPlaying) "Пауза" else "Играть")
                }
                TextButton(onClick = onNext) { Text("След.") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ThinSeekBar(
    value: Float,
    max: Float,
    enabled: Boolean,
    onChange: (Float) -> Unit,
    onFinish: () -> Unit,
) {
    val color = MaterialTheme.colorScheme.onSurface
    var widthPx by remember { mutableFloatStateOf(1f) }
    val change by rememberUpdatedState(onChange)
    val finish by rememberUpdatedState(onFinish)
    val maxState by rememberUpdatedState(max)
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures { off ->
                    change((off.x / widthPx).coerceIn(0f, 1f) * maxState)
                    finish()
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { off -> change((off.x / widthPx).coerceIn(0f, 1f) * maxState) },
                    onDragEnd = { finish() },
                    onDragCancel = { finish() },
                ) { pointer, _ ->
                    pointer.consume()
                    change((pointer.position.x / widthPx).coerceIn(0f, 1f) * maxState)
                }
            },
    ) {
        val thumbR = 5.dp.toPx()
        val stroke = 2.dp.toPx()
        val startX = thumbR
        val endX = size.width - thumbR
        val y = size.height / 2f
        val frac = (value / max).coerceIn(0f, 1f)
        val x = startX + (endX - startX) * frac
        drawLine(color.copy(alpha = 0.25f), Offset(startX, y), Offset(endX, y), stroke, StrokeCap.Round)
        drawLine(color, Offset(startX, y), Offset(x, y), stroke, StrokeCap.Round)
        drawCircle(color, thumbR, Offset(x, y))
    }
}

private fun formatTime(ms: Long): String {
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}
