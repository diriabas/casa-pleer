package com.casa.pleer.playback

import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import org.json.JSONArray
import org.json.JSONObject

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var prefsListener: SharedPreferences.OnSharedPreferenceChangeListener? = null
    private val handler = Handler(Looper.getMainLooper())
    private val saver = object : Runnable {
        override fun run() {
            saveState()
            handler.postDelayed(this, SAVE_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        val prefs = getSharedPreferences("casa_settings", MODE_PRIVATE)
        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(attrs, prefs.getBoolean("handle_focus", true))
            .setHandleAudioBecomingNoisy(true)
            .build()
        restoreState(player)
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                EqualizerManager.attach(this@PlaybackService, audioSessionId)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                handler.removeCallbacks(saver)
                saveState()
                if (isPlaying) handler.postDelayed(saver, SAVE_INTERVAL_MS)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                saveState()
            }

            override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
                saveState()
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                saveState()
            }
        })
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            if (key == "handle_focus") {
                player.setAudioAttributes(attrs, sp.getBoolean("handle_focus", true))
            }
        }
        prefsListener = listener
        prefs.registerOnSharedPreferenceChangeListener(listener)
        EqualizerManager.attach(this, player.audioSessionId)
        mediaSession = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        saveState()
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        handler.removeCallbacks(saver)
        saveState()
        prefsListener?.let {
            getSharedPreferences("casa_settings", MODE_PRIVATE).unregisterOnSharedPreferenceChangeListener(it)
        }
        prefsListener = null
        EqualizerManager.release()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        super.onDestroy()
    }

    private fun saveState() {
        val player = mediaSession?.player ?: return
        val count = player.mediaItemCount
        if (count == 0) return
        runCatching {
            val arr = JSONArray()
            for (i in 0 until count) {
                val item = player.getMediaItemAt(i)
                val md = item.mediaMetadata
                arr.put(
                    JSONObject()
                        .put("id", item.mediaId)
                        .put("uri", item.localConfiguration?.uri?.toString().orEmpty())
                        .put("title", md.title?.toString().orEmpty())
                        .put("artist", md.artist?.toString().orEmpty())
                        .put("album", md.albumTitle?.toString().orEmpty())
                        .put("art", md.artworkUri?.toString().orEmpty())
                )
            }
            getSharedPreferences(STATE_PREFS, MODE_PRIVATE).edit()
                .putString("queue", arr.toString())
                .putInt("index", player.currentMediaItemIndex)
                .putLong("pos", player.currentPosition.coerceAtLeast(0L))
                .apply()
        }
    }

    private fun restoreState(player: ExoPlayer) {
        runCatching {
            val sp = getSharedPreferences(STATE_PREFS, MODE_PRIVATE)
            val json = sp.getString("queue", null) ?: return
            val arr = JSONArray(json)
            val items = (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val uri = o.optString("uri")
                if (uri.isEmpty()) return@mapNotNull null
                MediaItem.Builder()
                    .setMediaId(o.optString("id"))
                    .setUri(uri)
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(o.optString("title"))
                            .setArtist(o.optString("artist").ifBlank { null })
                            .setAlbumTitle(o.optString("album").ifBlank { null })
                            .setArtworkUri(o.optString("art").ifBlank { null }?.let(Uri::parse))
                            .build()
                    )
                    .build()
            }
            if (items.isEmpty()) return
            val index = sp.getInt("index", 0).coerceIn(0, items.lastIndex)
            player.setMediaItems(items, index, sp.getLong("pos", 0L))
            player.playWhenReady = false
            player.prepare()
        }
    }

    private companion object {
        const val STATE_PREFS = "casa_playback_state"
        const val SAVE_INTERVAL_MS = 5000L
    }
}
