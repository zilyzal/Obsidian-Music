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
    NEVER("Never played"),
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
        // A leading "The " is ignored, so "The Weeknd" files under W.
        fun key(t: String) = t.trim().removePrefix("The ").removePrefix("the ")
        sortedWith { a, b -> collator.compare(key(a.title), key(b.title)) }
    }
    LibraryView.OLDEST -> reversed()
    LibraryView.NEVER -> filter { (stats.counts[it.id] ?: 0) == 0 }
    LibraryView.LONGEST -> sortedByDescending { it.durationMs }
}

/** Live search across title, artist and album. */
fun List<Track>.matching(query: String): List<Track> {
    val q = query.trim()
    if (q.isEmpty()) return this
    val needle = fold(q)
    return filter { fold(it.title).contains(needle) || fold(it.artist).contains(needle) || fold(it.album).contains(needle) }
}

/**
 * Makes text comparable for search: lower case, no accents, Arabic letter variants and Persian or
 * Arabic digits mapped to the plain forms, so "Beyonce" finds "Beyoncé" and Persian typed on any keyboard matches.
 */
fun fold(text: String): String {
    val sb = StringBuilder(text.length)
    for (ch in java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)) {
        when {
            Character.getType(ch) == Character.NON_SPACING_MARK.toInt() -> {}
            ch == 'ي' || ch == 'ى' -> sb.append('ی')
            ch == 'ك' -> sb.append('ک')
            ch in '۰'..'۹' -> sb.append('0' + (ch - '۰'))
            ch in '٠'..'٩' -> sb.append('0' + (ch - '٠'))
            else -> sb.append(ch.lowercaseChar())
        }
    }
    return sb.toString()
}
