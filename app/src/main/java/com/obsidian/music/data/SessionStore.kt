package com.obsidian.music.data

import android.content.Context

/** What was playing when the app last stopped, so it can pick up where it left off. */
data class SavedSession(
    val ids: List<Long>,
    val index: Int,
    val positionMs: Long,
    val shuffle: Boolean,
    val repeatOne: Boolean,
    val from: String?,
)

class SessionStore(context: Context) {

    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    fun save(session: SavedSession) {
        prefs.edit()
            .putString("ids", session.ids.take(MAX_IDS).joinToString(","))
            .putInt("index", session.index)
            .putLong("position", session.positionMs)
            .putBoolean("shuffle", session.shuffle)
            .putBoolean("repeatOne", session.repeatOne)
            .putString("from", session.from)
            .apply()
    }

    fun load(): SavedSession? {
        val ids = prefs.getString("ids", null)
            ?.split(',')
            ?.mapNotNull { it.toLongOrNull() }
            .orEmpty()
        if (ids.isEmpty()) return null
        return SavedSession(
            ids = ids,
            index = prefs.getInt("index", 0).coerceIn(0, ids.lastIndex),
            positionMs = prefs.getLong("position", 0L).coerceAtLeast(0L),
            shuffle = prefs.getBoolean("shuffle", false),
            repeatOne = prefs.getBoolean("repeatOne", false),
            from = prefs.getString("from", null),
        )
    }

    private companion object {
        const val MAX_IDS = 10_000
    }
}
