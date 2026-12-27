package com.casa.pleer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.casa.pleer.ui.library.LibraryScreen
import com.casa.pleer.ui.player.MiniPlayer
import com.casa.pleer.ui.player.NowPlayingScreen
import com.casa.pleer.ui.player.PlayerViewModel
import com.casa.pleer.ui.settings.SettingsScreen
import com.casa.pleer.ui.settings.SettingsViewModel
import com.casa.pleer.ui.theme.AppTheme
import com.casa.pleer.ui.theme.themeById

class MainActivity : ComponentActivity() {

    private val playerViewModel: PlayerViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        setContent {
            val themeId by settingsViewModel.themeId.collectAsState()
            val darkTheme = themeById(themeId).dark
            DisposableEffect(darkTheme) {
                val transparent = android.graphics.Color.TRANSPARENT
                val style = if (darkTheme) {
                    SystemBarStyle.dark(transparent)
                } else {
                    SystemBarStyle.light(transparent, transparent)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            AppTheme(themeId) {
                val player by playerViewModel.state.collectAsState()
                val sleep by playerViewModel.sleep.collectAsState()
                val eq by settingsViewModel.eq.collectAsState()
                val handleFocus by settingsViewModel.handleFocus.collectAsState()
                var screen by rememberSaveable { mutableStateOf("library") }
                val versionName = remember {
                    runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: "?"
                }

                Box(Modifier.navigationBarsPadding()) {
                    when {
                        screen == "settings" -> {
                            BackHandler { screen = "library" }
                            SettingsScreen(
                                themeId = themeId,
                                onThemeSelected = settingsViewModel::setTheme,
                                sleep = sleep,
                                onSetSleepTimer = playerViewModel::setSleepTimer,
                                speed = player.speed,
                                onSetSpeed = playerViewModel::setSpeed,
                                handleFocus = handleFocus,
                                onHandleFocus = settingsViewModel::setHandleFocus,
                                eq = eq,
                                onEqEnabled = settingsViewModel::setEqEnabled,
                                onEqBand = settingsViewModel::setEqBand,
                                onEqPreset = settingsViewModel::setEqPreset,
                                onEqReset = settingsViewModel::resetEq,
                                onBass = settingsViewModel::setBass,
                                onVirtualizer = settingsViewModel::setVirtualizer,
                                versionName = versionName ?: "?",
                                onResetAll = {
                                    settingsViewModel.resetAll()
                                    playerViewModel.setSpeed(1f)
                                    playerViewModel.setSleepTimer(null)
                                },
                                onBack = { screen = "library" },
                            )
                        }
                        screen == "now" && player.hasMedia -> {
                            BackHandler { screen = "library" }
                            NowPlayingScreen(
                                state = player,
                                onBack = { screen = "library" },
                                onSeek = playerViewModel::seekTo,
                                onTogglePlayPause = playerViewModel::togglePlayPause,
                                onNext = playerViewModel::next,
                                onPrevious = playerViewModel::previous,
                            )
                        }
                        else -> {
                            Scaffold(
                                containerColor = Color.Transparent,
                                bottomBar = {
                                    if (player.hasMedia) {
                                        MiniPlayer(
                                            state = player,
                                            onClick = { screen = "now" },
                                            onTogglePlayPause = playerViewModel::togglePlayPause,
                                            onNext = playerViewModel::next,
                                        )
                                    }
                                },
                            ) { padding ->
                                LibraryScreen(
                                    onTrackClick = playerViewModel::play,
                                    onOpenSettings = { screen = "settings" },
                                    modifier = Modifier.padding(padding),
                                )
                            }
                        }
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
