package com.obsidian.music.data

import android.content.Context

/** How often and how recently each song was played. */
data class PlayStats(
    val counts: Map<Long, Int> = emptyMap(),
    val lastPlayed: Map<Long, Long> = emptyMap(),
)

/** Counts plays in a tiny preferences file: no database, no background work. */
class PlayStatsStore(context: Context) {

    private val prefs = context.getSharedPreferences("play_stats", Context.MODE_PRIVATE)

    fun load(): PlayStats {
        val counts = HashMap<Long, Int>()
        val last = HashMap<Long, Long>()
        for ((key, value) in prefs.all) {
            val id = key.drop(1).toLongOrNull() ?: continue
            when {
                key.startsWith("c") && value is Int -> counts[id] = value
                key.startsWith("t") && value is Long -> last[id] = value
            }
        }
        return PlayStats(counts, last)
    }

    /** Adds one play of [id] and returns the updated stats. */
    fun record(id: Long, current: PlayStats): PlayStats {
        val count = (current.counts[id] ?: 0) + 1
        val now = System.currentTimeMillis()
        prefs.edit().putInt("c$id", count).putLong("t$id", now).apply()
        return PlayStats(current.counts + (id to count), current.lastPlayed + (id to now))
    }
}
