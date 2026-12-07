package com.obsidian.music.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Reads every music file the system media scanner knows about.
 * One MediaStore query, newest first; no background polling, so no idle battery cost.
 */
class MusicRepository(private val context: Context) {

    /** Changes whenever anything in the media library changes; -1 if the system will not say. */
    fun libraryGeneration(): Long =
        runCatching { MediaStore.getGeneration(context, MediaStore.VOLUME_EXTERNAL) }.getOrDefault(-1L)

    /** Extra facts about one file for the Song info sheet; empty columns are left out. */
    suspend fun info(track: Track): List<Pair<String, String>> = withContext(Dispatchers.IO) {
        val out = ArrayList<Pair<String, String>>()
        val projection = arrayOf(
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.BITRATE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.YEAR,
            MediaStore.Audio.Media.DISPLAY_NAME,
        )
        runCatching {
            context.contentResolver.query(track.uri, projection, null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    c.getString(0)?.takeIf { it.isNotBlank() }?.let { out += "Format" to it.substringAfter('/').uppercase() }
                    c.getInt(1).takeIf { it > 0 }?.let { out += "Bitrate" to "${it / 1000} kbps" }
                    c.getLong(2).takeIf { it > 0 }?.let { out += "Size" to "%.1f MB".format(it / 1_048_576.0) }
                    c.getInt(4).takeIf { it > 0 }?.let { out += "Year" to it.toString() }
                    c.getString(5)?.takeIf { it.isNotBlank() }?.let { out += "File" to it }
                    c.getString(3)?.takeIf { it.isNotBlank() }?.let { out += "Folder" to it.trimEnd('/') }
                }
            }
        }
        out
    }

    suspend fun loadTracks(minMs: Long = 30_000L): List<Track> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.GENRE,
        )

        // Real music only: skips ringtones, notification sounds and clips under 30 seconds.
        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND " +
            "${MediaStore.Audio.Media.DURATION} >= $minMs"
        val sort = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        val result = ArrayList<Track>()
        context.contentResolver.query(collection, projection, selection, null, sort)?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val addedCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val pathCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.RELATIVE_PATH)
            val genreCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.GENRE)

            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val artist = c.getString(artistCol).orEmpty()
                result += Track(
                    id = id,
                    title = c.getString(titleCol).orEmpty().ifBlank { "Unknown title" },
                    artist = if (artist.isBlank() || artist == "<unknown>") "Unknown artist" else artist,
                    album = c.getString(albumCol).orEmpty(),
                    albumId = c.getLong(albumIdCol),
                    durationMs = c.getLong(durCol),
                    dateAddedSec = c.getLong(addedCol),
                    uri = ContentUris.withAppendedId(collection, id),
                    folder = c.getString(pathCol).orEmpty().trim('/'),
                    genre = c.getString(genreCol).orEmpty().trim(),
                )
            }
        }
        result
    }
}
