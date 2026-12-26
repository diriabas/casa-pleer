package com.casa.pleer.ui.settings

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.casa.pleer.playback.EqState
import com.casa.pleer.playback.EqualizerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("casa_settings", Context.MODE_PRIVATE)

    private val _themeId = MutableStateFlow(prefs.getString("theme", "glass") ?: "glass")
    val themeId: StateFlow<String> = _themeId.asStateFlow()

    private val _handleFocus = MutableStateFlow(prefs.getBoolean("handle_focus", true))
    val handleFocus: StateFlow<Boolean> = _handleFocus.asStateFlow()

    val eq: StateFlow<EqState> = EqualizerManager.state

    fun setTheme(id: String) {
        _themeId.value = id
        prefs.edit().putString("theme", id).apply()
    }

    fun setHandleFocus(on: Boolean) {
        _handleFocus.value = on
        prefs.edit().putBoolean("handle_focus", on).apply()
    }

    fun setEqEnabled(on: Boolean) = EqualizerManager.setEnabled(on)
    fun setEqBand(band: Int, level: Int) = EqualizerManager.setBandLevel(band, level)
    fun setEqPreset(index: Int) = EqualizerManager.usePreset(index)
    fun resetEq() = EqualizerManager.reset()
    fun setBass(strength: Int) = EqualizerManager.setBass(strength)
    fun setVirtualizer(strength: Int) = EqualizerManager.setVirtualizer(strength)

    fun resetAll() {
        EqualizerManager.resetAll()
        prefs.edit().clear().putBoolean("handle_focus", true).apply()
        _themeId.value = "glass"
        _handleFocus.value = true
    }
}
