package com.obsidian.music.playback

import android.content.Context
import android.media.audiofx.Equalizer
import android.os.Bundle

/**
 * Equalizer and skip-silence settings. Lives in the service because audio effects attach to the
 * player's audio session. Settings persist so they apply before any screen connects.
 */
class SoundEffects(context: Context, private val setSkipSilence: (Boolean) -> Unit) {

    private val prefs = context.getSharedPreferences("sound", Context.MODE_PRIVATE)
    private var eq: Equalizer? = null

    var enabled = prefs.getBoolean("eq_on", false)
        private set
    var skip = prefs.getBoolean("skip", false)
        private set
    private var saved: IntArray = prefs.getString("levels", "")!!.split(',').mapNotNull { it.toIntOrNull() }.toIntArray()

    /** (Re)attaches the equalizer to [sessionId]; a device without one simply has no equalizer. */
    fun attach(sessionId: Int) {
        runCatching { eq?.release() }
        eq = runCatching { Equalizer(0, sessionId) }.getOrNull()
        eq?.let { e ->
            if (saved.size == e.numberOfBands.toInt()) saved.forEachIndexed { i, v -> runCatching { e.setBandLevel(i.toShort(), v.toShort()) } }
            runCatching { e.enabled = enabled }
        }
        setSkipSilence(skip)
    }

    fun release() {
        runCatching { eq?.release() }
        eq = null
    }

    fun state(): Bundle = Bundle().apply {
        val e = eq
        putBoolean("available", e != null)
        putBoolean("enabled", enabled)
        putBoolean("skip", skip)
        if (e != null) {
            val n = e.numberOfBands.toInt()
            val range = e.bandLevelRange
            putInt("min", range[0].toInt())
            putInt("max", range[1].toInt())
            putIntArray("freqs", IntArray(n) { e.getCenterFreq(it.toShort()) })
            putIntArray("levels", IntArray(n) { e.getBandLevel(it.toShort()).toInt() })
        }
    }

    fun apply(args: Bundle) {
        if (args.containsKey("skip")) {
            skip = args.getBoolean("skip")
            setSkipSilence(skip)
            prefs.edit().putBoolean("skip", skip).apply()
        }
        if (args.containsKey("enabled")) {
            enabled = args.getBoolean("enabled")
            runCatching { eq?.enabled = enabled }
            prefs.edit().putBoolean("eq_on", enabled).apply()
        }
        args.getIntArray("levels")?.let { levels ->
            val e = eq ?: return@let
            if (levels.size != e.numberOfBands.toInt()) return@let
            levels.forEachIndexed { i, v -> runCatching { e.setBandLevel(i.toShort(), v.toShort()) } }
            saved = levels
            prefs.edit().putString("levels", levels.joinToString(",")).apply()
        }
    }

    companion object {
        const val GET = "fx_get"
        const val SET = "fx_set"
    }
}
