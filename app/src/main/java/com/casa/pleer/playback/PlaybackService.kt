package com.casa.pleer.playback

import android.content.SharedPreferences
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var prefsListener: SharedPreferences.OnSharedPreferenceChangeListener? = null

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
        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                EqualizerManager.attach(this@PlaybackService, audioSessionId)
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

    override fun onDestroy() {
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
}
