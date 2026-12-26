package com.casa.pleer.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Playlist(val id: String, val name: String, val trackIds: List<Long>)

object PlaylistRepository {

    private const val PREFS = "casa_playlists"
    private const val KEY = "data"
    private var prefs: SharedPreferences? = null
    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = p
        _playlists.value = parse(p.getString(KEY, null))
    }

    fun create(name: String): String {
        val id = UUID.randomUUID().toString()
        save(_playlists.value + Playlist(id, name.trim().ifBlank { "Плейлист" }, emptyList()))
        return id
    }

    fun rename(id: String, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        save(_playlists.value.map { if (it.id == id) it.copy(name = clean) else it })
    }

    fun delete(id: String) {
        save(_playlists.value.filterNot { it.id == id })
    }

    fun addTracks(id: String, ids: List<Long>) {
        save(
            _playlists.value.map { p ->
                if (p.id != id) p
                else p.copy(trackIds = (p.trackIds + ids).distinct())
            },
        )
    }

    fun removeTrack(id: String, trackId: Long) {
        save(_playlists.value.map { if (it.id == id) it.copy(trackIds = it.trackIds - trackId) else it })
    }

    private fun save(list: List<Playlist>) {
        _playlists.value = list
        val arr = JSONArray()
        list.forEach { p ->
            val ids = JSONArray()
            p.trackIds.forEach { ids.put(it) }
            arr.put(JSONObject().put("id", p.id).put("name", p.name).put("tracks", ids))
        }
        prefs?.edit()?.putString(KEY, arr.toString())?.apply()
    }

    private fun parse(json: String?): List<Playlist> {
        if (json.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val ids = o.getJSONArray("tracks")
                Playlist(o.getString("id"), o.getString("name"), List(ids.length()) { ids.getLong(it) })
            }
        }.getOrDefault(emptyList())
    }
}
