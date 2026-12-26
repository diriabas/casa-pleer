package com.casa.pleer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.casa.pleer.ui.library.LibraryScreen
import com.casa.pleer.ui.player.MiniPlayer
import com.casa.pleer.ui.player.NowPlayingScreen
import com.casa.pleer.ui.player.PlayerViewModel
import com.casa.pleer.ui.theme.GlassTheme

class MainActivity : ComponentActivity() {

    private val playerViewModel: PlayerViewModel by viewModels()

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        setContent {
            GlassTheme {
                val player by playerViewModel.state.collectAsState()
                val sleepRemaining by playerViewModel.sleepRemainingMs.collectAsState()
                var showNowPlaying by rememberSaveable { mutableStateOf(false) }

                if (showNowPlaying && player.hasMedia) {
                    BackHandler { showNowPlaying = false }
                    NowPlayingScreen(
                        state = player,
                        sleepRemainingMs = sleepRemaining,
                        onBack = { showNowPlaying = false },
                        onSeek = playerViewModel::seekTo,
                        onTogglePlayPause = playerViewModel::togglePlayPause,
                        onNext = playerViewModel::next,
                        onPrevious = playerViewModel::previous,
                        onSetSleepTimer = playerViewModel::setSleepTimer,
                    )
                } else {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentColor = Color.White,
                        bottomBar = {
                            if (player.hasMedia) {
                                MiniPlayer(
                                    state = player,
                                    onClick = { showNowPlaying = true },
                                    onTogglePlayPause = playerViewModel::togglePlayPause,
                                    onNext = playerViewModel::next,
                                )
                            }
                        },
                    ) { padding ->
                        LibraryScreen(
                            onTrackClick = playerViewModel::play,
                            modifier = Modifier.padding(padding),
                        )
                    }
                }
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
