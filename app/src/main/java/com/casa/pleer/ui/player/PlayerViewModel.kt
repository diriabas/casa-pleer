package com.casa.pleer.ui.player

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.casa.pleer.domain.Track
import com.casa.pleer.playback.PlaybackService
import com.casa.pleer.playback.toMediaItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PlayerState(
    val hasMedia: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artworkUri: Uri? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
)

data class SleepState(
    val remainingMs: Long = 0L,
    val totalMs: Long = 0L,
    val afterTrack: Boolean = false,
    val waitingForTrackEnd: Boolean = false,
)

class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("casa_settings", Context.MODE_PRIVATE)
    private var controller: MediaController? = null
    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private var sleepJob: Job? = null
    private val _sleep = MutableStateFlow(SleepState())
    val sleep: StateFlow<SleepState> = _sleep.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = publish(player)
    }

    init {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener(
            {
                runCatching { future.get() }.getOrNull()?.let { c ->
                    controller = c
                    c.addListener(listener)
                    val saved = prefs.getFloat("speed", 1f)
                    if (saved != 1f) c.setPlaybackSpeed(saved)
                    publish(c)
                }
            },
            ContextCompat.getMainExecutor(app),
        )
        viewModelScope.launch {
            while (true) {
                delay(500)
                controller?.let { if (it.isPlaying) publish(it) }
            }
        }
    }

    private fun publish(player: Player) {
        val md = player.mediaMetadata
        _state.value = PlayerState(
            hasMedia = player.currentMediaItem != null,
            title = md.title?.toString().orEmpty(),
            artist = md.artist?.toString().orEmpty(),
            album = md.albumTitle?.toString().orEmpty(),
            artworkUri = md.artworkUri,
            isPlaying = player.isPlaying,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L,
            speed = player.playbackParameters.speed,
        )
    }

    fun play(tracks: List<Track>, startIndex: Int) {
        val c = controller ?: return
        c.setMediaItems(tracks.map { it.toMediaItem() }, startIndex, 0L)
        c.prepare()
        c.play()
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() {
        controller?.seekToNext()
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    fun seekTo(positionMs: Long) {
        controller?.let {
            it.seekTo(positionMs)
            publish(it)
        }
    }

    fun setSpeed(speed: Float) {
        prefs.edit().putFloat("speed", speed).apply()
        controller?.let {
            it.setPlaybackSpeed(speed)
            publish(it)
        }
    }

    fun setSleepTimer(minutes: Int?, afterTrack: Boolean = false) {
        sleepJob?.cancel()
        sleepJob = null
        runCatching { controller?.volume = 1f }
        if (minutes == null || minutes <= 0) {
            _sleep.value = SleepState()
            return
        }
        val total = minutes * 60_000L
        val end = SystemClock.elapsedRealtime() + total
        sleepJob = viewModelScope.launch {
            while (true) {
                val left = end - SystemClock.elapsedRealtime()
                if (left <= 0L) break
                _sleep.value = SleepState(left, total, afterTrack)
                delay(1000)
            }
            if (afterTrack) {
                _sleep.value = SleepState(0L, total, true, true)
                pauseAtTrackEnd()
            } else {
                fadeOutAndPause()
            }
            _sleep.value = SleepState()
        }
    }

    private suspend fun fadeOutAndPause() {
        val c = controller ?: return
        if (c.isPlaying) {
            for (i in 1..20) {
                runCatching { c.volume = 1f - i / 20f }
                delay(150)
            }
        }
        c.pause()
        runCatching { c.volume = 1f }
    }

    private suspend fun pauseAtTrackEnd() {
        val c = controller ?: return
        val index = c.currentMediaItemIndex
        while (c.isPlaying) {
            val dur = c.duration
            val nearEnd = dur != C.TIME_UNSET && dur > 0L && c.currentPosition >= dur - 120L
            if (c.currentMediaItemIndex != index || nearEnd) {
                c.pause()
                break
            }
            delay(40)
        }
    }

    override fun onCleared() {
        sleepJob?.cancel()
        controller?.run {
            removeListener(listener)
            release()
        }
        controller = null
    }
}
