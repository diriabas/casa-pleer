package com.casa.pleer.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.casa.pleer.playback.EqState
import com.casa.pleer.ui.components.CompactField
import com.casa.pleer.ui.player.SleepState
import com.casa.pleer.ui.theme.AppThemes
import com.casa.pleer.ui.theme.ThemeSpec
import com.casa.pleer.ui.theme.glass

@Composable
fun SettingsScreen(
    themeId: String,
    onThemeSelected: (String) -> Unit,
    sleep: SleepState,
    onSetSleepTimer: (Int?, Boolean) -> Unit,
    speed: Float,
    onSetSpeed: (Float) -> Unit,
    handleFocus: Boolean,
    onHandleFocus: (Boolean) -> Unit,
    eq: EqState,
    onEqEnabled: (Boolean) -> Unit,
    onEqBand: (Int, Int) -> Unit,
    onEqPreset: (Int) -> Unit,
    onEqReset: () -> Unit,
    onBass: (Int) -> Unit,
    onVirtualizer: (Int) -> Unit,
    versionName: String,
    onResetAll: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var customMinutes by remember { mutableStateOf("") }
    var afterTrack by rememberSaveable { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    val onSurface = MaterialTheme.colorScheme.onSurface

    Column(
        modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Назад") }
            Spacer(Modifier.width(4.dp))
            Text("Настройки", style = MaterialTheme.typography.titleLarge)
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Section("🎨", "Тема") {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AppThemes.forEach { t ->
                        ThemeCard(t, t.id == themeId) { onThemeSelected(t.id) }
                    }
                }
            }

            Section("⏱", "Таймер сна") {
                val fraction =
                    if (sleep.totalMs > 0L && sleep.remainingMs > 0L) sleep.remainingMs.toFloat() / sleep.totalMs else 0f
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 6.dp,
                            trackColor = onSurface.copy(alpha = 0.15f),
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                when {
                                    sleep.waitingForTrackEnd -> "..."
                                    sleep.remainingMs > 0L -> formatTime(sleep.remainingMs)
                                    else -> "--:--"
                                },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                when {
                                    sleep.waitingForTrackEnd -> "доигрываем"
                                    sleep.remainingMs > 0L -> "до паузы"
                                    else -> "выключен"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(15, 30, 60).forEach { m ->
                                FilterChip(selected = false, onClick = { onSetSleepTimer(m, afterTrack) }, label = { Text("$m") })
                            }
                            if (sleep.remainingMs > 0L || sleep.waitingForTrackEnd) {
                                FilterChip(selected = false, onClick = { onSetSleepTimer(null, false) }, label = { Text("Стоп") })
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Доиграть трек", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Switch(checked = afterTrack, onCheckedChange = { afterTrack = it })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CompactField(
                                value = customMinutes,
                                onValueChange = { customMinutes = it.filter(Char::isDigit).take(3) },
                                placeholder = "Минуты",
                                modifier = Modifier.weight(1f),
                                keyboardType = KeyboardType.Number,
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    customMinutes.toIntOrNull()?.takeIf { it > 0 }?.let { onSetSleepTimer(it, afterTrack) }
                                },
                                modifier = Modifier.height(36.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            ) { Text("Старт") }
                        }
                    }
                }
            }

            Section("▶", "Воспроизведение") {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { s ->
                        FilterChip(
                            selected = kotlin.math.abs(speed - s) < 0.01f,
                            onClick = { onSetSpeed(s) },
                            label = { Text("${s}x") },
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Пауза при звонках и других звуках",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = handleFocus, onCheckedChange = onHandleFocus)
                }
            }

            Section("🎚", "Эквалайзер") {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Включён", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = eq.enabled, onCheckedChange = onEqEnabled, enabled = eq.available)
                }
                if (!eq.available) {
                    Text("Пока недоступен: запустите любой трек.", style = MaterialTheme.typography.bodySmall)
                } else {
                    if (eq.presets.isNotEmpty()) {
                        Row(
                            Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            eq.presets.forEachIndexed { i, name ->
                                FilterChip(selected = eq.presetIndex == i, onClick = { onEqPreset(i) }, label = { Text(presetRu(name)) })
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        eq.levels.forEachIndexed { i, level ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "%+.0f".format(level / 100f),
                                    style = MaterialTheme.typography.labelSmall,
                                    textAlign = TextAlign.Center,
                                )
                                VerticalBand(
                                    level = level,
                                    min = eq.minLevel,
                                    max = eq.maxLevel,
                                    enabled = eq.enabled,
                                    onChange = { onEqBand(i, it) },
                                )
                                Text(freqLabel(eq.bandFreqsHz[i]), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    if (eq.bassSupported) {
                        Text("Усиление баса  ${eq.bassStrength / 10}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = eq.bassStrength.toFloat(),
                            onValueChange = { onBass(it.toInt()) },
                            valueRange = 0f..1000f,
                            modifier = Modifier.height(30.dp),
                        )
                    } else {
                        Text("Усиление баса не поддерживается на этом устройстве.", style = MaterialTheme.typography.bodySmall)
                    }
                    if (eq.virtSupported) {
                        Text("Объёмный звук  ${eq.virtStrength / 10}%", style = MaterialTheme.typography.labelMedium)
                        Slider(
                            value = eq.virtStrength.toFloat(),
                            onValueChange = { onVirtualizer(it.toInt()) },
                            valueRange = 0f..1000f,
                            modifier = Modifier.height(30.dp),
                        )
                    } else {
                        Text("Объёмный звук не поддерживается на этом устройстве.", style = MaterialTheme.typography.bodySmall)
                    }
                    TextButton(
                        onClick = onEqReset,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) { Text("Сбросить эквалайзер") }
                }
            }

            Section("ℹ", "О приложении") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Casa Pleer v$versionName", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            if (confirmReset) {
                                onResetAll()
                                confirmReset = false
                            } else {
                                confirmReset = true
                            }
                        },
                        modifier = Modifier.height(36.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    ) { Text(if (confirmReset) "Подтвердить" else "Сброс настроек") }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun presetRu(name: String): String = when (name.trim().lowercase()) {
    "normal" -> "Обычный"
    "classical" -> "Классика"
    "dance" -> "Танцы"
    "flat" -> "Ровный"
    "folk" -> "Фолк"
    "heavy metal" -> "Метал"
    "hip hop" -> "Хип-хоп"
    "jazz" -> "Джаз"
    "pop" -> "Поп"
    "rock" -> "Рок"
    else -> name
}

@Composable
private fun Section(icon: String, title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(16.dp)).padding(12.dp)) {
        Text("$icon  $title", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun ThemeCard(t: ThemeSpec, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val primary = MaterialTheme.colorScheme.primary
    Column(
        Modifier.width(80.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(shape)
                .background(Brush.linearGradient(t.gradient))
                .border(if (selected) 2.dp else 1.dp, if (selected) primary else Color.White.copy(alpha = 0.35f), shape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .fillMaxWidth(0.6f)
                    .height(16.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(t.fill)
                    .border(1.dp, t.borderHi, RoundedCornerShape(6.dp)),
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            if (selected) "${t.name} ✓" else t.name,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
        )
    }
}

@Composable
private fun VerticalBand(
    level: Int,
    min: Int,
    max: Int,
    enabled: Boolean,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
    val current by rememberUpdatedState(onChange)
    Canvas(
        modifier
            .width(38.dp)
            .height(120.dp)
            .pointerInput(min, max, enabled) {
                if (!enabled) return@pointerInput
                val pad = 10.dp.toPx()
                detectVerticalDragGestures(
                    onDragStart = { o -> current(levelAt(o.y, size.height.toFloat(), pad, min, max)) },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        current(levelAt(change.position.y, size.height.toFloat(), pad, min, max))
                    },
                )
            }
            .pointerInput(min, max, enabled) {
                if (!enabled) return@pointerInput
                val pad = 10.dp.toPx()
                detectTapGestures { o -> current(levelAt(o.y, size.height.toFloat(), pad, min, max)) }
            },
    ) {
        val cx = size.width / 2f
        val pad = 10.dp.toPx()
        val usable = size.height - 2f * pad
        val frac = if (max > min) (level - min).toFloat() / (max - min) else 0.5f
        val y = pad + usable * (1f - frac.coerceIn(0f, 1f))
        val active = if (enabled) primary else primary.copy(alpha = 0.4f)
        drawLine(trackColor, Offset(cx, pad), Offset(cx, size.height - pad), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        drawLine(active, Offset(cx, y), Offset(cx, size.height - pad), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(active, radius = 8.dp.toPx(), center = Offset(cx, y))
    }
}

private fun levelAt(y: Float, height: Float, pad: Float, min: Int, max: Int): Int {
    val usable = (height - 2f * pad).coerceAtLeast(1f)
    val frac = 1f - ((y - pad) / usable).coerceIn(0f, 1f)
    return (min + frac * (max - min)).toInt()
}

private fun freqLabel(hz: Int): String =
    if (hz >= 1000) "%.1fk".format(hz / 1000f) else "$hz"

private fun formatTime(ms: Long): String {
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}
