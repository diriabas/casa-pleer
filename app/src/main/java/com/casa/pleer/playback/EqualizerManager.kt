package com.casa.pleer.playback

import android.content.Context
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqState(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val bandFreqsHz: List<Int> = emptyList(),
    val levels: List<Int> = emptyList(),
    val minLevel: Int = 0,
    val maxLevel: Int = 0,
    val presets: List<String> = emptyList(),
    val presetIndex: Int = -1,
    val bassSupported: Boolean = false,
    val bassStrength: Int = 0,
    val virtSupported: Boolean = false,
    val virtStrength: Int = 0,
)

object EqualizerManager {

    private const val PREFS = "casa_settings"
    private var eq: Equalizer? = null
    private var bass: BassBoost? = null
    private var virt: Virtualizer? = null
    private var appContext: Context? = null
    private val _state = MutableStateFlow(EqState())
    val state: StateFlow<EqState> = _state.asStateFlow()

    private fun prefs() = appContext?.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun attach(context: Context, sessionId: Int) {
        val app = context.applicationContext
        appContext = app
        releaseEffects()
        if (sessionId == 0) {
            _state.value = EqState()
            return
        }
        val p = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        eq = runCatching { Equalizer(0, sessionId) }.getOrNull()?.also { e ->
            val bands = e.numberOfBands.toInt()
            val range = e.bandLevelRange
            val saved = p.getString("eq_levels", null)?.split(",")?.mapNotNull { it.toIntOrNull() }
            if (saved != null && saved.size == bands) {
                saved.forEachIndexed { i, l ->
                    e.setBandLevel(i.toShort(), l.coerceIn(range[0].toInt(), range[1].toInt()).toShort())
                }
            }
            e.enabled = p.getBoolean("eq_enabled", false)
        }
        bass = runCatching { BassBoost(0, sessionId) }.getOrNull()?.also { b ->
            if (b.strengthSupported) {
                val s = p.getInt("bass", 0).coerceIn(0, 1000)
                b.setStrength(s.toShort())
                b.enabled = s > 0
            }
        }
        virt = runCatching { Virtualizer(0, sessionId) }.getOrNull()?.also { v ->
            if (v.strengthSupported) {
                val s = p.getInt("virt", 0).coerceIn(0, 1000)
                v.setStrength(s.toShort())
                v.enabled = s > 0
            }
        }
        publish(p.getInt("eq_preset", -1))
    }

    private fun releaseEffects() {
        runCatching { eq?.release() }
        runCatching { bass?.release() }
        runCatching { virt?.release() }
        eq = null
        bass = null
        virt = null
    }

    fun release() {
        releaseEffects()
        _state.value = EqState()
    }

    fun setEnabled(on: Boolean) {
        val e = eq ?: return
        e.enabled = on
        commit(_state.value.presetIndex)
    }

    fun setBandLevel(band: Int, level: Int) {
        val e = eq ?: return
        val range = e.bandLevelRange
        e.setBandLevel(band.toShort(), level.coerceIn(range[0].toInt(), range[1].toInt()).toShort())
        commit(-1)
    }

    fun usePreset(index: Int) {
        val e = eq ?: return
        e.usePreset(index.toShort())
        commit(index)
    }

    fun reset() {
        val e = eq ?: return
        for (i in 0 until e.numberOfBands.toInt()) e.setBandLevel(i.toShort(), 0)
        commit(-1)
    }

    fun setBass(strength: Int) {
        val b = bass ?: return
        if (!b.strengthSupported) return
        val s = strength.coerceIn(0, 1000)
        b.setStrength(s.toShort())
        b.enabled = s > 0
        prefs()?.edit()?.putInt("bass", s)?.apply()
        publish(_state.value.presetIndex)
    }

    fun setVirtualizer(strength: Int) {
        val v = virt ?: return
        if (!v.strengthSupported) return
        val s = strength.coerceIn(0, 1000)
        v.setStrength(s.toShort())
        v.enabled = s > 0
        prefs()?.edit()?.putInt("virt", s)?.apply()
        publish(_state.value.presetIndex)
    }

    fun resetAll() {
        eq?.let { e ->
            for (i in 0 until e.numberOfBands.toInt()) e.setBandLevel(i.toShort(), 0)
            e.enabled = false
        }
        bass?.let { b ->
            if (b.strengthSupported) b.setStrength(0)
            b.enabled = false
        }
        virt?.let { v ->
            if (v.strengthSupported) v.setStrength(0)
            v.enabled = false
        }
        prefs()?.edit()?.remove("bass")?.remove("virt")?.apply()
        commit(-1)
    }

    private fun commit(presetIndex: Int) {
        val e = eq
        val p = prefs()
        if (e != null && p != null) {
            val levels = (0 until e.numberOfBands.toInt()).joinToString(",") { e.getBandLevel(it.toShort()).toString() }
            p.edit()
                .putBoolean("eq_enabled", e.enabled)
                .putString("eq_levels", levels)
                .putInt("eq_preset", presetIndex)
                .apply()
        }
        publish(presetIndex)
    }

    private fun publish(presetIndex: Int) {
        val e = eq
        val b = bass
        val v = virt
        if (e == null && b == null && v == null) {
            _state.value = EqState()
            return
        }
        val n = e?.numberOfBands?.toInt() ?: 0
        val range = e?.bandLevelRange
        val bassOk = b != null && b.strengthSupported
        val virtOk = v != null && v.strengthSupported
        _state.value = EqState(
            available = e != null,
            enabled = e?.enabled ?: false,
            bandFreqsHz = if (e != null) List(n) { e.getCenterFreq(it.toShort()) / 1000 } else emptyList(),
            levels = if (e != null) List(n) { e.getBandLevel(it.toShort()).toInt() } else emptyList(),
            minLevel = range?.get(0)?.toInt() ?: 0,
            maxLevel = range?.get(1)?.toInt() ?: 0,
            presets = if (e != null) List(e.numberOfPresets.toInt()) { e.getPresetName(it.toShort()) } else emptyList(),
            presetIndex = presetIndex,
            bassSupported = bassOk,
            bassStrength = if (bassOk && b != null) b.roundedStrength.toInt() else 0,
            virtSupported = virtOk,
            virtStrength = if (virtOk && v != null) v.roundedStrength.toInt() else 0,
        )
    }
}
