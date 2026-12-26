package com.casa.pleer.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.casa.pleer.domain.Track
import java.text.Collator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStoreMusicRepository(private val context: Context) {

    @Suppress("DEPRECATION")
    suspend fun loadTracks(minDurationMs: Long = 10_000L): List<Track> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
        )
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val args = arrayOf(minDurationMs.toString())

        val result = mutableListOf<Track>()
        context.contentResolver.query(collection, projection, selection, args, null)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = c.getColumnIndex(MediaStore.Audio.Media.DATA)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val albumId = c.getLong(albumIdCol)
                val path = if (dataCol >= 0) c.getString(dataCol).orEmpty() else ""
                result += Track(
                    id = id,
                    title = c.getString(titleCol).orEmpty(),
                    artist = cleanUnknown(c.getString(artistCol)),
                    album = cleanUnknown(c.getString(albumCol)),
                    albumId = albumId,
                    durationMs = c.getLong(durCol),
                    uri = ContentUris.withAppendedId(collection, id),
                    artworkUri = ContentUris.withAppendedId(ALBUM_ART_URI, albumId),
                    folder = path.substringBeforeLast('/', ""),
                )
            }
        }
        val collator = Collator.getInstance().apply { strength = Collator.PRIMARY }
        result.sortedWith { a, b -> collator.compare(a.title, b.title) }
    }

    private fun cleanUnknown(value: String?): String =
        if (value.isNullOrBlank() || value == MediaStore.UNKNOWN_STRING) "" else value

    private companion object {
        val ALBUM_ART_URI: Uri = Uri.parse("content://media/external/audio/albumart")
    }
}
