package com.obsidian.music.data

import android.content.Context

/** Everything the person can change in Settings. Plain values, saved right away. */
data class AppSettings(
    /** 0 follows the cover, 1 is true black with the cover's accent. */
    val theme: Int = 0,
    /** Keep one accent for the whole app instead of following covers. */
    val accentLock: Boolean = false,
    val shelfContinue: Boolean = true,
    val shelfRecent: Boolean = true,
    val shelfFavorites: Boolean = true,
    val shelfPlaylists: Boolean = true,
    val shelfMostPlayed: Boolean = false,
    val shelfRediscover: Boolean = false,
    /** 2 or 3 album columns. */
    val albumColumns: Int = 2,
    /** Rows are 52 dp when true, 64 dp otherwise. */
    val denseRows: Boolean = false,
    val haptics: Boolean = true,
    /** Songs shorter than this many seconds are hidden. */
    val minSeconds: Int = 30,
    /** Reduced motion shortens or removes decorative animation. */
    val reducedMotion: Boolean = false,
)

class SettingsStore(context: Context) {
    private val p = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    fun load() = AppSettings(
        theme = p.getInt("theme", 0),
        accentLock = p.getBoolean("accentLock", false),
        shelfContinue = p.getBoolean("shelfContinue", true),
        shelfRecent = p.getBoolean("shelfRecent", true),
        shelfFavorites = p.getBoolean("shelfFavorites", true),
        shelfPlaylists = p.getBoolean("shelfPlaylists", true),
        shelfMostPlayed = p.getBoolean("shelfMostPlayed", false),
        shelfRediscover = p.getBoolean("shelfRediscover", false),
        albumColumns = p.getInt("albumColumns", 2),
        denseRows = p.getBoolean("denseRows", false),
        haptics = p.getBoolean("haptics", true),
        minSeconds = p.getInt("minSeconds", 30),
        reducedMotion = p.getBoolean("reducedMotion", false),
    )

    fun save(s: AppSettings) {
        p.edit()
            .putInt("theme", s.theme).putBoolean("accentLock", s.accentLock)
            .putBoolean("shelfContinue", s.shelfContinue).putBoolean("shelfRecent", s.shelfRecent)
            .putBoolean("shelfFavorites", s.shelfFavorites).putBoolean("shelfPlaylists", s.shelfPlaylists)
            .putBoolean("shelfMostPlayed", s.shelfMostPlayed).putBoolean("shelfRediscover", s.shelfRediscover)
            .putInt("albumColumns", s.albumColumns).putBoolean("denseRows", s.denseRows)
            .putBoolean("haptics", s.haptics).putInt("minSeconds", s.minSeconds)
            .putBoolean("reducedMotion", s.reducedMotion)
            .apply()
    }
}
