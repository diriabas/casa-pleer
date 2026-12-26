package com.casa.pleer.ui.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.casa.pleer.ui.components.Artwork
import com.casa.pleer.ui.theme.glass

private val SLEEP_OPTIONS = listOf(15, 30, 45, 60, 90)

@Composable
fun NowPlayingScreen(
    state: PlayerState,
    sleepRemainingMs: Long,
    onBack: () -> Unit,
    onSeek: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSetSleepTimer: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragValue by remember { mutableStateOf<Float?>(null) }
    var sleepMenu by remember { mutableStateOf(false) }
    val maxValue = state.durationMs.coerceAtLeast(1L).toFloat()
    val current = (dragValue ?: state.positionMs.toFloat()).coerceIn(0f, maxValue)

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onBack) { Text("Back") }
            Box {
                TextButton(onClick = { sleepMenu = true }) {
                    Text(if (sleepRemainingMs > 0L) "Sleep ${formatTime(sleepRemainingMs)}" else "Sleep timer")
                }
                DropdownMenu(expanded = sleepMenu, onDismissRequest = { sleepMenu = false }) {
                    SLEEP_OPTIONS.forEach { min ->
                        DropdownMenuItem(
                            text = { Text("$min min") },
                            onClick = {
                                onSetSleepTimer(min)
                                sleepMenu = false
                            },
                        )
                    }
                    if (sleepRemainingMs > 0L) {
                        DropdownMenuItem(
                            text = { Text("Turn off") },
                            onClick = {
                                onSetSleepTimer(null)
                                sleepMenu = false
                            },
                        )
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Artwork(
            uri = state.artworkUri,
            modifier = Modifier.fillMaxWidth(0.8f).aspectRatio(1f),
            shape = RoundedCornerShape(16.dp),
        )
        Spacer(Modifier.height(24.dp))
        Column(
            Modifier.fillMaxWidth().glass(RoundedCornerShape(20.dp)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                state.title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            if (state.artist.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(state.artist, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            }
            if (state.album.isNotBlank()) {
                Text(state.album, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.weight(1f))
        Slider(
            value = current,
            onValueChange = { dragValue = it },
            onValueChangeFinished = {
                dragValue?.let { onSeek(it.toLong()) }
                dragValue = null
            },
            valueRange = 0f..maxValue,
            enabled = state.durationMs > 0L,
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatTime(current.toLong()), style = MaterialTheme.typography.bodySmall)
            Text(formatTime(state.durationMs), style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onPrevious) { Text("Prev") }
            Button(onClick = onTogglePlayPause) { Text(if (state.isPlaying) "Pause" else "Play") }
            TextButton(onClick = onNext) { Text("Next") }
        }
        Spacer(Modifier.height(24.dp))
    }
}

private fun formatTime(ms: Long): String {
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}
