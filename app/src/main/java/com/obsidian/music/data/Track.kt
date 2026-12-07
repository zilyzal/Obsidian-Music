package com.obsidian.music.data

import android.net.Uri

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val dateAddedSec: Long,
    val uri: Uri,
    /** Folder the file lives in, like "Music/Rock"; empty when unknown. */
    val folder: String = "",
    val genre: String = "",
) {
    val artworkUri: Uri
        get() = Uri.parse("content://media/external/audio/albumart/$albumId")
}
