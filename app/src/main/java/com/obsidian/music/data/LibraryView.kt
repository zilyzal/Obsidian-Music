package com.obsidian.music.data

/** The ways the home list can be arranged or filtered. */
enum class LibraryView(val label: String) {
    LATEST("Latest"),
    FAVORITES("Favorites"),
    RECENT("Recently played"),
    MOST_PLAYED("Most played"),
    AZ("A to Z"),
    OLDEST("Oldest"),
    LONGEST("Longest"),
}

/** The library arrives newest-first from MediaStore, so LATEST needs no work. */
fun List<Track>.arranged(view: LibraryView, favorites: Set<Long>, stats: PlayStats): List<Track> = when (view) {
    LibraryView.LATEST -> this
    LibraryView.FAVORITES -> filter { it.id in favorites }
    LibraryView.RECENT -> filter { it.id in stats.lastPlayed }.sortedByDescending { stats.lastPlayed[it.id] }
    LibraryView.MOST_PLAYED -> filter { (stats.counts[it.id] ?: 0) > 0 }.sortedByDescending { stats.counts[it.id] ?: 0 }
    LibraryView.AZ -> {
        // Locale-aware: accents and non-Latin scripts sort the way people expect.
        val collator = java.text.Collator.getInstance().apply { strength = java.text.Collator.SECONDARY }
        sortedWith { a, b -> collator.compare(a.title, b.title) }
    }
    LibraryView.OLDEST -> reversed()
    LibraryView.LONGEST -> sortedByDescending { it.durationMs }
}

/** Live search across title, artist and album. */
fun List<Track>.matching(query: String): List<Track> {
    val q = query.trim()
    if (q.isEmpty()) return this
    return filter {
        it.title.contains(q, ignoreCase = true) ||
            it.artist.contains(q, ignoreCase = true) ||
            it.album.contains(q, ignoreCase = true)
    }
}
