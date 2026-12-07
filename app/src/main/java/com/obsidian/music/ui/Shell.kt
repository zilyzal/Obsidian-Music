package com.obsidian.music.ui

import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.obsidian.music.data.AppSettings
import com.obsidian.music.data.PlayStats
import com.obsidian.music.data.Playlist
import com.obsidian.music.data.Track

/** The four places the dock leads to. */
enum class Dest(val label: String, val icon: ImageVector) {
    Home("Home", Icons.Rounded.Home),
    Library("Library", Icons.Rounded.LibraryMusic),
    Search("Search", Icons.Rounded.Search),
    Playlists("Playlists", Icons.Rounded.PlaylistPlay),
}

/** Height of the dock above the system navigation bar. */
val DockHeight = 64.dp

/** A flat bar at the bottom: four places, with a block that slides to the chosen one. */
@Composable
fun Dock(dest: Dest, onDest: (Dest) -> Unit, modifier: Modifier = Modifier) {
    val skin = LocalSkin.current
    val haptics = LocalHapticFeedback.current
    Box(
        modifier
            .fillMaxWidth()
            .skinBlock(androidx.compose.ui.graphics.RectangleShape) { container }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .height(DockHeight),
    ) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val slot = maxWidth / Dest.values().size
            val x by animateDpAsState(slot * dest.ordinal + (slot - 60.dp) / 2, MotionSpecs.settle(), label = "dockX")
            Box(
                Modifier.offset(x = x, y = 10.dp).size(width = 60.dp, height = 30.dp)
                    .skinBlock(CircleShape) { accent }
            )
            Row(Modifier.fillMaxSize()) {
                Dest.values().forEach { d ->
                    val selected = d == dest
                    Column(
                        Modifier.weight(1f).fillMaxSize().bouncyClick(0.92f) {
                            if (!selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onDest(d)
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(Modifier.height(10.dp))
                        Box(Modifier.height(30.dp), contentAlignment = Alignment.Center) {
                            Icon(d.icon, d.label, tint = if (selected) skin.onAccent else Obsidian.TextSecondary, modifier = Modifier.size(24.dp))
                        }
                        Text(d.label, style = ObsidianType.Caption, color = if (selected) Obsidian.TextPrimary else Obsidian.TextSecondary, maxLines = 1)
                    }
                }
            }
        }
    }
}

/** A small tappable tag: filters and quick actions. */
@Composable
fun Chip(label: String, selected: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val skin = LocalSkin.current
    Box(
        modifier.height(34.dp).bouncyClick(0.94f, onClick)
            .skinBlock(RoundedCornerShape(10.dp)) { if (selected) accent else containerHigh }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, style = ObsidianType.Caption, color = if (selected) skin.onAccent else Obsidian.TextPrimary, maxLines = 1) }
}

/** Shelf title with an optional action on the right. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = ObsidianType.CardTitle, color = Obsidian.TextPrimary, modifier = Modifier.weight(1f))
        if (action != null) Text(action, style = ObsidianType.Caption, color = LocalSkin.current.accent, modifier = Modifier.bouncyClick(0.94f, onAction).padding(8.dp))
    }
}

/** A square cover with a title and a line under it. */
@Composable
fun CoverCard(track: Track?, title: String, subtitle: String, modifier: Modifier = Modifier, size: Dp = 136.dp, onClick: () -> Unit) {
    Column(modifier.width(size).bouncyClick(0.96f, onClick)) {
        Artwork(track, RoundedCornerShape(12.dp), Modifier.size(size))
        Spacer(Modifier.height(8.dp))
        Text(title, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = ObsidianType.RowSub, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** 2x2 of the first covers, or an icon block when the list is empty. */
@Composable
fun Mosaic(tracks: List<Track>, size: Dp, modifier: Modifier = Modifier) {
    val half = size / 2
    if (tracks.isEmpty()) {
        Box(modifier.size(size).skinBlock(RoundedCornerShape(12.dp)) { container }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlaylistPlay, null, tint = Obsidian.TextSecondary, modifier = Modifier.size(size / 3))
        }
    } else if (tracks.size < 4) {
        Artwork(tracks.first(), RoundedCornerShape(12.dp), modifier.size(size))
    } else {
        Column(modifier.size(size).clip(RoundedCornerShape(12.dp))) {
            Row { Artwork(tracks[0], androidx.compose.ui.graphics.RectangleShape, Modifier.size(half)); Artwork(tracks[1], androidx.compose.ui.graphics.RectangleShape, Modifier.size(half)) }
            Row { Artwork(tracks[2], androidx.compose.ui.graphics.RectangleShape, Modifier.size(half)); Artwork(tracks[3], androidx.compose.ui.graphics.RectangleShape, Modifier.size(half)) }
        }
    }
}

/** A labelled on/off row with a sliding thumb. */
@Composable
fun SwitchRow(label: String, on: Boolean, hint: String? = null, onToggle: (Boolean) -> Unit) {
    val skin = LocalSkin.current
    val haptics = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().height(if (hint == null) 54.dp else 66.dp)
            .bouncyClick(0.98f) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onToggle(!on) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary)
            if (hint != null) Text(hint, style = ObsidianType.RowSub, color = Obsidian.TextSecondary)
        }
        Box(Modifier.size(width = 46.dp, height = 28.dp).skinBlock(RoundedCornerShape(14.dp)) { if (on) accent else containerHigh }) {
            val x by animateDpAsState(if (on) 20.dp else 2.dp, MotionSpecs.settle(), label = "sw")
            Box(Modifier.offset(x = x, y = 2.dp).size(24.dp).background(if (on) skin.onAccent else Obsidian.TextSecondary, CircleShape))
        }
    }
}

/** Two to four choices in one row; the chosen one is a bright block. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, o ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).height(42.dp).skinBlock(RoundedCornerShape(12.dp)) { if (sel) accent else containerHigh }
                    .bouncyClick(0.95f) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { Text(o, style = ObsidianType.Caption, color = if (sel) LocalSkin.current.onAccent else Obsidian.TextPrimary) }
        }
    }
}

// ───────────────────────────────── Home ─────────────────────────────────

/**
 * Quiet shelves: where you left off, new songs, favourites, playlists. Each shelf can be hidden in
 * Settings; nothing here repeats what the dock already offers.
 */
@Composable
fun HomeScreen(
    library: List<Track>,
    favorites: Set<Long>,
    stats: PlayStats,
    playlists: List<Playlist>,
    settings: AppSettings,
    current: Track?,
    positionProvider: () -> Long,
    durationMs: Long,
    bottomPadding: Dp,
    onPlayList: (List<Track>, Track, String) -> Unit,
    onShuffleAll: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenPlaylist: (Playlist) -> Unit,
    onSettings: () -> Unit,
    onSeeAll: (Dest) -> Unit,
) {
    val skin = LocalSkin.current
    val byId = androidx.compose.runtime.remember(library) { library.associateBy { it.id } }
    val recent = androidx.compose.runtime.remember(library) { library.take(24) }
    val favs = androidx.compose.runtime.remember(library, favorites) { library.filter { it.id in favorites }.take(24) }
    val most = androidx.compose.runtime.remember(library, stats) {
        library.filter { (stats.counts[it.id] ?: 0) > 0 }.sortedByDescending { stats.counts[it.id] ?: 0 }.take(24)
    }
    val rediscover = androidx.compose.runtime.remember(library, stats) {
        val cutoff = System.currentTimeMillis() - 60L * 24 * 3600 * 1000
        library.filter { (stats.lastPlayed[it.id] ?: 0L) in 1 until cutoff }.shuffled().take(24)
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 8.dp, bottom = bottomPadding + 24.dp)) {
        item(key = "head") {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Home", style = ObsidianType.Display, color = Obsidian.TextPrimary, modifier = Modifier.weight(1f))
                IconAction(Icons.Rounded.Settings, "Settings", onClick = onSettings)
            }
        }
        item(key = "shuffle") {
            BlockButton("Shuffle all", Icons.Rounded.Shuffle, Modifier.padding(horizontal = 20.dp, vertical = 12.dp).fillMaxWidth(), onClick = onShuffleAll)
        }
        if (settings.shelfContinue && current != null) item(key = "continue") {
            Row(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth().skinBlock(RoundedCornerShape(16.dp)) { container }
                    .bouncyClick(0.98f, onOpenPlayer).padding(12.dp).riseIn(0, 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Artwork(current, RoundedCornerShape(12.dp), Modifier.size(72.dp))
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Continue", style = ObsidianType.Caption, color = skin.accent)
                    Text(current.title, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(current.artist, style = ObsidianType.RowSub, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.fillMaxWidth().height(4.dp).skinBlock(CircleShape) { containerHigh }) {
                        Box(Modifier.fillMaxSize().androidxProgress(positionProvider, durationMs).skinBlock(CircleShape) { accent })
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
        }
        if (settings.shelfRecent && recent.isNotEmpty()) item(key = "recent") {
            TrackShelf("Recently added", recent, onPlayList, "Recently added", { onSeeAll(Dest.Library) })
        }
        if (settings.shelfFavorites && favs.isNotEmpty()) item(key = "favs") {
            TrackShelf("Favourites", favs, onPlayList, "Favorites")
        }
        if (settings.shelfPlaylists && playlists.isNotEmpty()) item(key = "pls") {
            Column {
                SectionHeader("Playlists", action = "See all", onAction = { onSeeAll(Dest.Playlists) })
                Spacer(Modifier.height(10.dp))
                LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(playlists, key = { it.id }) { pl ->
                        val tracks = pl.trackIds.mapNotNull { byId[it] }
                        Column(Modifier.width(136.dp).bouncyClick(0.96f) { onOpenPlaylist(pl) }) {
                            Mosaic(tracks, 136.dp)
                            Spacer(Modifier.height(8.dp))
                            Text(pl.name, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${tracks.size} songs", style = ObsidianType.RowSub, color = Obsidian.TextSecondary)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        if (settings.shelfMostPlayed && most.isNotEmpty()) item(key = "most") { TrackShelf("Most played", most, onPlayList, "Most played") }
        if (settings.shelfRediscover && rediscover.isNotEmpty()) item(key = "redis") { TrackShelf("Rediscover", rediscover, onPlayList, "Rediscover") }
    }
}

private fun Modifier.androidxProgress(positionProvider: () -> Long, durationMs: Long): Modifier =
    this.then(Modifier.layout { m, c ->
        val frac = (positionProvider().toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
        val w = (c.maxWidth * frac).toInt()
        val p = m.measure(androidx.compose.ui.unit.Constraints.fixed(w, c.maxHeight.coerceAtLeast(0)))
        layout(w, p.height) { p.place(0, 0) }
    })

@Composable
private fun TrackShelf(title: String, tracks: List<Track>, onPlayList: (List<Track>, Track, String) -> Unit, from: String, onSeeAll: (() -> Unit)? = null) {
    Column {
        SectionHeader(title, action = if (onSeeAll != null) "See all" else null, onAction = { onSeeAll?.invoke() })
        Spacer(Modifier.height(10.dp))
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(tracks, key = { it.id }) { t -> CoverCard(t, t.title, t.artist) { onPlayList(tracks, t, from) } }
        }
        Spacer(Modifier.height(24.dp))
    }
}
