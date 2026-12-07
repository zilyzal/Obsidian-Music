package com.obsidian.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Text
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.obsidian.music.data.LibraryView
import com.obsidian.music.data.PlayStats
import com.obsidian.music.data.Playlist
import com.obsidian.music.data.Track
import com.obsidian.music.data.arranged
import com.obsidian.music.data.matching

enum class HomeTab(val label: String) { Songs("Songs"), Albums("Albums"), Artists("Artists"), Folders("Folders"), Genres("Genres"), Playlists("Playlists") }

private data class AlbumItem(val key: Long, val name: String, val artist: String, val cover: Track, val tracks: List<Track>)
private data class ArtistItem(val name: String, val cover: Track, val tracks: List<Track>)
private data class Page(val tab: HomeTab, val view: LibraryView, val album: Long?, val artist: String?, val playlist: Long?, val group: String?)

/** The three library tabs plus album and artist detail. Plain lazy lists: nothing here animates per row. */
@Composable
fun LibraryScreen(
    library: List<Track>,
    favorites: Set<Long>,
    stats: PlayStats,
    view: LibraryView,
    query: String,
    current: Track?,
    isPlaying: Boolean,
    tab: HomeTab,
    bottomPadding: Dp,
    onPlay: (Track) -> Unit,
    onMenu: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onOpenViews: () -> Unit,
    onBrowseLatest: () -> Unit,
    onPlayList: (List<Track>, Track, String) -> Unit,
    playlists: List<Playlist> = emptyList(),
    onNewPlaylist: () -> Unit = {},
    onPlaylistMenu: (Playlist) -> Unit = {},
    /** Long-press menu that also knows which playlist (if any) the song was opened in. */
    onMenuIn: (Track, Long?) -> Unit = { t, _ -> onMenu(t) },
    /** Set by the app to open an album or artist page ("Go to album"); cleared with [onJumped]. */
    jumpAlbum: Long? = null,
    jumpArtist: String? = null,
    onJumped: () -> Unit = {},
    albumColumns: Int = 2,
    denseRows: Boolean = false,
) {
    var openAlbum by rememberSaveable { mutableStateOf<Long?>(null) }
    var openArtist by rememberSaveable { mutableStateOf<String?>(null) }
    var openPlaylist by rememberSaveable { mutableStateOf<Long?>(null) }
    // A folder or genre page, written "folder|Music/Rock" or "genre|Rock".
    var openGroup by rememberSaveable { mutableStateOf<String?>(null) }
    val searching = query.isNotBlank()
    val inDetailNow = openAlbum != null || openArtist != null || openPlaylist != null || openGroup != null
    BackHandler(enabled = inDetailNow && !searching) { openAlbum = null; openArtist = null; openPlaylist = null; openGroup = null }
    androidx.compose.runtime.LaunchedEffect(tab) { openAlbum = null; openArtist = null; openPlaylist = null; openGroup = null }
    androidx.compose.runtime.LaunchedEffect(jumpAlbum, jumpArtist) {
        if (jumpAlbum != null) { openArtist = null; openPlaylist = null; openAlbum = jumpAlbum; onJumped() }
        else if (jumpArtist != null) { openAlbum = null; openPlaylist = null; openArtist = jumpArtist; onJumped() }
    }
    val byId = remember(library) { library.associateBy { it.id } }

    val albums = remember(library) {
        library.groupBy { it.albumId }.map { (id, list) ->
            val artists = list.map { it.artist }.distinct()
            AlbumItem(id, list.first().album, if (artists.size == 1) artists.first() else "Various artists", list.first(), list.sortedBy { it.dateAddedSec })
        }
    }
    val artists = remember(library) {
        library.groupBy { it.artist }.map { (name, list) -> ArtistItem(name, list.first(), list) }.sortedBy { it.name.lowercase() }
    }
    val folders = remember(library) {
        library.filter { it.folder.isNotBlank() }.groupBy { it.folder }.map { (k, v) -> k to v }.sortedBy { it.first.lowercase() }
    }
    val genres = remember(library) {
        library.filter { it.genre.isNotBlank() }.groupBy { it.genre }.map { (k, v) -> k to v }.sortedBy { it.first.lowercase() }
    }
    val page = Page(if (searching) HomeTab.Songs else tab, view, if (searching) null else openAlbum, if (searching) null else openArtist, if (searching) null else openPlaylist, if (searching) null else openGroup)

    AnimatedContent(
        targetState = page,
        modifier = Modifier.fillMaxHeight(),
        transitionSpec = {
            val forward = targetState.tab.ordinal >= initialState.tab.ordinal
            (fadeIn(tween(220, delayMillis = 40)) + slideInHorizontally(spring(dampingRatio = 0.85f, stiffness = 420f)) { if (forward) it / 8 else -it / 8 }) togetherWith
                (fadeOut(tween(110)) + slideOutHorizontally(tween(160)) { if (forward) -it / 12 else it / 12 })
        },
        label = "libraryPage",
    ) { p ->
      androidx.compose.runtime.CompositionLocalProvider(LocalPageScope provides this, LocalFavorites provides favorites, LocalDense provides denseRows) {
        val album = p.album?.let { id -> albums.firstOrNull { it.key == id } }
        val artist = p.artist?.let { n -> artists.firstOrNull { it.name == n } }
        val detail = album ?: artist
        val plist = p.playlist?.let { id -> playlists.firstOrNull { it.id == id } }
        val grpKind = p.group?.substringBefore('|')
        val grpName = p.group?.substringAfter('|')
        val grp = p.group
        val songs = remember(library, favorites, stats, p, query, playlists) {
            when {
                plist != null -> plist.trackIds.mapNotNull { byId[it] }
                grp != null -> library.filter { if (grpKind == "folder") it.folder == grpName else it.genre == grpName }
                album != null -> album.tracks
                artist != null -> artist.tracks
                p.tab == HomeTab.Songs -> library.arranged(p.view, favorites, stats).matching(query)
                else -> emptyList()
            }
        }
        val from = album?.name ?: artist?.name ?: plist?.name ?: grpName?.substringAfterLast('/') ?: p.view.label
        val pad = PaddingValues(top = 8.dp, bottom = bottomPadding + 16.dp)

        when {
            p.tab == HomeTab.Playlists && plist == null -> LazyColumn(contentPadding = pad) {
                item(key = "new", contentType = "new") {
                    Row(
                        Modifier.fillMaxWidth().height(64.dp).bouncyClick(0.97f, onNewPlaylist).padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(52.dp).skinBlock(RoundedCornerShape(10.dp)) { accent }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, null, tint = LocalSkin.current.onAccent, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Text("New playlist", style = ObsidianType.RowTitle, color = Obsidian.TextPrimary)
                    }
                }
                if (playlists.isEmpty()) item(key = "none", contentType = "empty") {
                    StateCard(Icons.Rounded.PlaylistAdd, "No playlists yet", "Make one, then long-press any song and choose Add to playlist.", null, null, Modifier.padding(horizontal = 32.dp).padding(top = 32.dp))
                }
                itemsIndexed(playlists, key = { _, pl -> pl.id }, contentType = { _, _ -> "playlist" }) { i, pl ->
                    PlaylistRow(pl, pl.trackIds.mapNotNull { byId[it] }, Modifier.then(if (i < 8) Modifier.riseIn(i, 24.dp) else Modifier), onMore = { onPlaylistMenu(pl) }) { openPlaylist = pl.id }
                }
            }

            p.tab == HomeTab.Folders && grp == null -> LazyColumn(contentPadding = pad) {
                itemsIndexed(folders, key = { _, f -> f.first }, contentType = { _, _ -> "folder" }) { i, f ->
                    GroupRow(f.first.substringAfterLast('/').ifBlank { "Phone" }, f.first, f.second, Modifier.then(if (i < 8) Modifier.riseIn(i, 24.dp) else Modifier)) { openGroup = "folder|" + f.first }
                }
            }

            p.tab == HomeTab.Genres && grp == null -> LazyColumn(contentPadding = pad) {
                itemsIndexed(genres, key = { _, g -> g.first }, contentType = { _, _ -> "genre" }) { i, g ->
                    GroupRow(g.first, "${g.second.size} songs", g.second, Modifier.then(if (i < 8) Modifier.riseIn(i, 24.dp) else Modifier)) { openGroup = "genre|" + g.first }
                }
            }

            p.tab == HomeTab.Albums && detail == null && plist == null && grp == null -> LazyVerticalGrid(
                columns = GridCells.Fixed(albumColumns),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = bottomPadding + 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                gridItemsIndexed(albums, key = { _, a -> a.key }, contentType = { _, _ -> "album" }) { i, a ->
                    AlbumCard(a, Modifier.then(if (i < 8) Modifier.riseIn(i, 28.dp) else Modifier)) { openAlbum = a.key }
                }
            }

            p.tab == HomeTab.Artists && detail == null && plist == null && grp == null -> LazyColumn(contentPadding = pad) {
                itemsIndexed(artists, key = { _, a -> a.name }, contentType = { _, _ -> "artist" }) { i, a -> ArtistRow(a, Modifier.then(if (i < 8) Modifier.riseIn(i, 24.dp) else Modifier)) { openArtist = a.name } }
            }

            else -> {
            val az = p.view == LibraryView.AZ && detail == null && plist == null && grp == null && !searching && p.tab == HomeTab.Songs
            val entries: List<Any> = remember(songs, az) {
                if (!az) songs else buildList {
                    var last: Char? = null
                    songs.forEach { t -> val c = letterOf(t); if (c != last) { last = c; add(c) }; add(t) }
                }
            }
            val listState = androidx.compose.foundation.lazy.rememberLazyListState()
            val lead = (if (detail != null || plist != null || grp != null) 1 else 0) + (if (songs.isNotEmpty() && !searching) 1 else 0)
            Box(Modifier.fillMaxSize()) {
            LazyColumn(state = listState, contentPadding = pad) {
                if (grp != null) item(key = "header", contentType = "header") {
                    PlaylistHeader(grpName!!.substringAfterLast('/'), "${songs.size} songs", onBack = { openGroup = null }, onMore = null)
                }
                if (plist != null) item(key = "header", contentType = "header") {
                    PlaylistHeader(plist.name, "${songs.size} songs" + songs.sumOf { it.durationMs }.let { ms -> val m = (ms / 60000).toInt(); if (m <= 0) "" else " · " + if (m >= 60) "${m / 60} h ${m % 60} min" else "$m min" }, onBack = { openPlaylist = null }, onMore = { onPlaylistMenu(plist) })
                }
                if (detail != null) item(key = "header", contentType = "header") {
                    val title = album?.name ?: artist!!.name
                    val sub = if (album != null) "${album.artist} · ${songs.size} songs" else "${songs.size} songs"
                    val cover = album?.cover ?: artist!!.cover
                    DetailHeader(title, sub, cover, if (album != null) "album-${album.key}" else "artist-${artist!!.name}") { openAlbum = null; openArtist = null }
                }
                if (songs.isNotEmpty() && !searching) item(key = "actions", contentType = "actions") {
                    val mins = songs.sumOf { it.durationMs } / 60_000L
                    val summary = "${songs.size} songs · " + if (mins >= 60) "${mins / 60} h ${mins % 60} min" else "$mins min"
                    if (detail == null && plist == null && grp == null) {
                        ListHeader(
                            view = p.view.label, summary = summary, onOpenViews = onOpenViews,
                            onShuffle = { val mixed = songs.shuffled(); onPlayList(mixed, mixed.first(), from) },
                            onPlay = { onPlayList(songs, songs.first(), from) },
                        )
                    } else {
                        Row(Modifier.padding(horizontal = 20.dp).padding(bottom = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            BlockButton("Play", Icons.Rounded.PlayArrow, Modifier.weight(1f)) { onPlayList(songs, songs.first(), from) }
                            BlockButton("Shuffle", Icons.Rounded.Shuffle, Modifier.weight(1f), bright = false) {
                                val mixed = songs.shuffled(); onPlayList(mixed, mixed.first(), from)
                            }
                        }
                    }
                }
                if (songs.isEmpty()) item(key = "empty", contentType = "empty") {
                    val (icon, ttl, body) = when {
                        searching -> Triple(Icons.Rounded.SearchOff, "No matches", "Nothing in ${p.view.label} matches “${query.trim()}”.")
                        plist != null -> Triple(Icons.Rounded.PlaylistAdd, "Empty playlist", "Long-press a song and choose Add to playlist.")
                        p.view == LibraryView.FAVORITES -> Triple(Icons.Rounded.Star, "Nothing starred yet", "Open a song's player and tap the star to keep it here.")
                        p.view == LibraryView.RECENT || p.view == LibraryView.MOST_PLAYED -> Triple(Icons.Rounded.PlayCircle, "Nothing played yet", "Songs you listen to show up here.")
                        else -> Triple(Icons.Rounded.MusicNote, "No songs", "There is nothing in this view.")
                    }
                    StateCard(icon, ttl, body, if (searching) null else "Browse Latest", if (searching) null else onBrowseLatest, Modifier.padding(horizontal = 32.dp).padding(top = 40.dp))
                }
                itemsIndexed(entries, key = { _, e -> if (e is Char) "h$e" else (e as Track).id }, contentType = { _, e -> if (e is Char) "letter" else "track" }) { index, e ->
                    if (e is Char) {
                        Text(e.toString(), style = ObsidianType.Tab, color = LocalSkin.current.accent, modifier = Modifier.padding(start = 20.dp, top = 14.dp, bottom = 4.dp))
                    } else {
                        val track = e as Track
                        val isCurrent = track.id == current?.id
                        SongRow(
                            track, isCurrent, isPlaying && isCurrent, index,
                            onClick = { if (detail != null || plist != null || grp != null) onPlayList(songs, track, from) else onPlay(track) },
                            onLongClick = { onMenuIn(track, plist?.id) },
                            onSwipeNext = { onPlayNext(track) },
                        )
                    }
                }
            }
            if (az) {
                val letters = remember(entries) { entries.filterIsInstance<Char>() }
                LetterScroller(letters, Modifier.align(Alignment.CenterEnd).padding(end = 2.dp)) { letter ->
                    val i = entries.indexOf(letter)
                    if (i >= 0) listState.requestScrollToItem(lead + i)
                }
            }
            }
            }
        }
      }
    }
}

@Composable
private fun GroupRow(title: String, subtitle: String, tracks: List<Track>, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().height(70.dp).bouncyClick(0.97f, onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Mosaic(tracks, 54.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle + if (tracks.isNotEmpty() && subtitle.contains('/').not() && !subtitle.endsWith("songs")) "" else "", style = ObsidianType.RowSub, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text("${tracks.size}", style = ObsidianType.Duration, color = Obsidian.TextTertiary)
    }
}

@Composable
private fun PlaylistHeader(title: String, subtitle: String, onBack: () -> Unit, onMore: (() -> Unit)?) {
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconAction(Icons.AutoMirrored.Rounded.ArrowBack, "Back", Modifier.offset(x = (-12).dp), onClick = onBack)
            Spacer(Modifier.weight(1f))
            if (onMore != null) IconAction(Icons.Rounded.MoreVert, "Playlist options", Modifier.offset(x = 12.dp), onClick = onMore)
        }
        Text(title, style = ObsidianType.Display, color = Obsidian.TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        Text(subtitle, style = ObsidianType.RowSub, color = Obsidian.TextSecondary, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun PlaylistRow(playlist: Playlist, tracks: List<Track>, modifier: Modifier = Modifier, onMore: () -> Unit, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().height(70.dp).bouncyClick(0.97f, onClick).padding(start = 20.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (tracks.isNotEmpty()) Artwork(tracks.first(), RoundedCornerShape(10.dp), Modifier.size(54.dp))
        else Box(Modifier.size(54.dp).skinBlock(RoundedCornerShape(10.dp)) { container }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlaylistPlay, null, tint = Obsidian.TextSecondary, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(playlist.name, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${tracks.size} songs", style = ObsidianType.RowSub, color = Obsidian.TextSecondary)
        }
        IconAction(Icons.Rounded.MoreVert, "Playlist options", onClick = onMore)
    }
}

@Composable
private fun DetailHeader(title: String, subtitle: String, cover: Track, sharedKey: String, onBack: () -> Unit) {
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
        IconAction(Icons.AutoMirrored.Rounded.ArrowBack, "Back", Modifier.offset(x = (-12).dp), onClick = onBack)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Artwork(cover, RoundedCornerShape(12.dp), Modifier.sharedCover(sharedKey).size(124.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = ObsidianType.Display, color = Obsidian.TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = ObsidianType.RowSub, color = Obsidian.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

/** One line above the songs: the view (tap to change it), the count, shuffle and play. */
@Composable
private fun ListHeader(view: String, summary: String, onOpenViews: () -> Unit, onShuffle: () -> Unit, onPlay: () -> Unit) {
    val skin = LocalSkin.current
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).bouncyClick(0.97f, onOpenViews)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(view, style = ObsidianType.Pill, color = Obsidian.TextPrimary)
                Icon(Icons.Rounded.ExpandMore, "Change view", tint = Obsidian.TextSecondary, modifier = Modifier.size(22.dp))
            }
            Text(summary, style = ObsidianType.Caption, color = Obsidian.TextSecondary)
        }
        IconAction(Icons.Rounded.Shuffle, "Shuffle", onClick = onShuffle)
        Box(
            Modifier.size(48.dp).bouncyClick(0.88f, onPlay).skinBlock(RoundedCornerShape(16.dp)) { accent },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.PlayArrow, "Play all", tint = skin.onAccent, modifier = Modifier.size(28.dp)) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
/** Favourite ids, so rows can show a small star without every call site passing them down. */
val LocalFavorites = androidx.compose.runtime.compositionLocalOf<Set<Long>> { emptySet() }
val LocalDense = androidx.compose.runtime.compositionLocalOf { false }

@Composable
private fun SongRow(track: Track, isCurrent: Boolean, isPlaying: Boolean, index: Int, onClick: () -> Unit, onLongClick: () -> Unit, onSwipeNext: () -> Unit) {
    val skin = LocalSkin.current
    val haptics = LocalHapticFeedback.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val shape = androidx.compose.ui.graphics.RectangleShape
    // The accent bar sweeps in from the left when this song becomes the current one.
    val wipe = if (isCurrent) remember { androidx.compose.animation.core.Animatable(0f) } else null
    if (wipe != null) androidx.compose.runtime.LaunchedEffect(Unit) { wipe.animateTo(1f, MotionSpecs.enter()) }
    val inked = isCurrent && (wipe?.value ?: 1f) > 0.35f
    val swipe = androidx.compose.material3.rememberSwipeToDismissBoxState(
        confirmValueChange = { v ->
            if (v == androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                onSwipeNext()
            }
            false
        },
    )
    androidx.compose.material3.SwipeToDismissBox(
        state = swipe,
        enableDismissFromEndToStart = false,
        modifier = Modifier.fillMaxWidth(),
        backgroundContent = {
            if (swipe.dismissDirection == androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd) {
                Row(
                    Modifier.fillMaxSize().skinBlock(shape) { accent }.padding(start = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.material3.Icon(Icons.Rounded.PlaylistPlay, null, tint = skin.onAccent, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Play next", style = ObsidianType.Button, color = skin.onAccent)
                }
            }
        },
    ) {
    Row(
        Modifier
            .padding(horizontal = 0.dp)
            .fillMaxWidth()
            .height(if (LocalDense.current) 56.dp else 70.dp)
            .then(if (index < 10) Modifier.riseIn(index, 28.dp) else Modifier)
            .then(if (isCurrent) Modifier.drawBehind { drawRect(skin.accent, size = androidx.compose.ui.geometry.Size(size.width * (wipe?.value ?: 1f), size.height)) } else Modifier.graphicsLayer { if (pressed) alpha = 0.6f })
            .combinedClickable(
                interactionSource = source, indication = null,
                onClick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onClick() },
                onLongClick = { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onLongClick() },
            )
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(track, RoundedCornerShape(10.dp), Modifier.size(52.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, style = ObsidianType.RowTitle, color = if (inked) skin.onAccent else Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = ObsidianType.RowSub, color = if (inked) skin.onAccent.copy(alpha = 0.7f) else Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(8.dp))
        if (track.id in LocalFavorites.current) Icon(Icons.Rounded.Star, null, tint = if (inked) skin.onAccent else skin.accent2, modifier = Modifier.padding(end = 8.dp).size(14.dp))
        if (isCurrent) Equalizer(isPlaying, if (inked) skin.onAccent else Obsidian.TextPrimary)
        else Text(formatTime(track.durationMs), style = ObsidianType.Duration, color = Obsidian.TextTertiary)
    }
    }
}

@Composable
private fun AlbumCard(album: AlbumItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.fillMaxWidth().bouncyClick(0.95f, onClick)) {
        Artwork(album.cover, RoundedCornerShape(10.dp), Modifier.sharedCover("album-${album.key}").fillMaxWidth().aspectRatio(1f))
        Text(album.name, style = ObsidianType.Pill.copy(fontSize = 16.sp, lineHeight = 20.sp), color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
        Text(album.artist, style = ObsidianType.RowSub, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun ArtistRow(artist: ArtistItem, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().height(70.dp).bouncyClick(0.97f, onClick).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(artist.cover, CircleShape, Modifier.sharedCover("artist-${artist.name}").size(54.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(artist.name, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${artist.tracks.size} songs", style = ObsidianType.RowSub, color = Obsidian.TextSecondary)
        }
    }
}

@Composable
private fun Equalizer(playing: Boolean, color: Color) {
    val transition = if (playing) rememberInfiniteTransition(label = "eq") else null
    Row(Modifier.height(18.dp).width(20.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        listOf(420, 560, 340).forEachIndexed { i, ms ->
            val h = transition?.animateFloat(0.25f, 1f, infiniteRepeatable(tween(ms, easing = LinearEasing), RepeatMode.Reverse), label = "bar$i")
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .graphicsLayer { scaleY = h?.value ?: 0.35f; transformOrigin = TransformOrigin(0.5f, 1f) }
                    .background(color, RoundedCornerShape(2.dp))
            )
        }
    }
}

private fun letterOf(t: Track): Char = t.title.trim().firstOrNull()?.uppercaseChar()?.takeIf { it.isLetter() } ?: '#'

/** A–Z strip on the right edge: drag or tap to jump. */
@Composable
private fun LetterScroller(letters: List<Char>, modifier: Modifier, onPick: (Char) -> Unit) {
    val haptics = LocalHapticFeedback.current
    var active by remember { mutableStateOf<Char?>(null) }
    val skin = LocalSkin.current
    Column(
        modifier
            .width(26.dp)
            .pointerInput(letters) {
                fun pick(y: Float) {
                    if (letters.isEmpty()) return
                    val c = letters[((y / size.height) * letters.size).toInt().coerceIn(0, letters.size - 1)]
                    if (c != active) { active = c; haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick); onPick(c) }
                }
                detectTapGestures(onPress = { o -> pick(o.y); tryAwaitRelease(); active = null })
            }
            .pointerInput(letters) {
                fun pick(y: Float) {
                    if (letters.isEmpty()) return
                    val c = letters[((y / size.height) * letters.size).toInt().coerceIn(0, letters.size - 1)]
                    if (c != active) { active = c; haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick); onPick(c) }
                }
                detectVerticalDragGestures(
                    onDragStart = { pick(it.y) },
                    onDragEnd = { active = null },
                    onDragCancel = { active = null },
                    onVerticalDrag = { c, _ -> pick(c.position.y) },
                )
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        letters.forEach { l ->
            Text(l.toString(), style = ObsidianType.Caption, color = if (l == active) skin.accent else Obsidian.TextSecondary, modifier = Modifier.padding(vertical = 1.dp))
        }
    }
}
