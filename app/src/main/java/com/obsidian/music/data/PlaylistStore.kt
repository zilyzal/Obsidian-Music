package com.obsidian.music.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** A playlist the person made. Song ids that no longer exist on the phone are skipped when shown. */
data class Playlist(val id: Long, val name: String, val trackIds: List<Long>)

/** Keeps playlists as one small JSON string. Tiny and synchronous, like the favourites store. */
class PlaylistStore(context: Context) {

    private val prefs = context.getSharedPreferences("playlists", Context.MODE_PRIVATE)

    fun load(): List<Playlist> = runCatching {
        val arr = JSONArray(prefs.getString("json", "[]"))
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val ids = o.getJSONArray("ids")
            Playlist(o.getLong("id"), o.getString("name"), List(ids.length()) { ids.getLong(it) })
        }
    }.getOrDefault(emptyList())

    fun save(list: List<Playlist>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().put("id", p.id).put("name", p.name).put("ids", JSONArray(p.trackIds)))
        }
        prefs.edit().putString("json", arr.toString()).apply()
    }
}
