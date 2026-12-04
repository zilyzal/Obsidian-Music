package com.obsidian.music.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.obsidian.music.data.LibraryView
import com.obsidian.music.data.PlayStats
import com.obsidian.music.data.Track
import com.obsidian.music.data.arranged
import com.obsidian.music.data.matching
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ChevronRight
import kotlin.math.roundToInt
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.nestedscroll.nestedScroll
import kotlinx.coroutines.launch

/** Height of the floating top bar's controls; the list starts below it and scrolls under it. */
val TopBarHeight = 44.dp

enum class HomeTab(val label: String) { Songs("Songs"), Albums("Albums"), Artists("Artists") }

private data class AlbumItem(val key: Long, val name: String, val artist: String, val cover: Track, val tracks: List<Track>)
private data class ArtistItem(val name: String, val cover: Track, val tracks: List<Track>)
private data class Page(val tab: HomeTab, val view: LibraryView, val album: Long?, val artist: String?)

/**
 * The library page. It lives inside the glass backdrop layer, so the floating top bar and mini
 * player refract it as it scrolls underneath. Three tabs: Songs (the view picked in the menu),
 * Albums and Artists. Opening an album or artist shows its songs with Play and Shuffle.
 */
@Composable
fun HomeList(
    library: List<Track>,
    favorites: Set<Long>,
    stats: PlayStats,
    view: LibraryView,
    query: String,
    current: Track?,
    isPlaying: Boolean,
    accent: Color,
    bottomPadding: Dp,
    onPlay: (Track) -> Unit,
    onMenu: (Track) -> Unit,
    onBrowseLatest: () -> Unit,
    onOpenView: (LibraryView) -> Unit,
    onPlayList: (List<Track>, Track, String) -> Unit,
    tab: HomeTab,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var openAlbum by rememberSaveable { mutableStateOf<Long?>(null) }
    var openArtist by rememberSaveable { mutableStateOf<String?>(null) }
    val searching = query.isNotBlank()
    val liquid = remember { Animatable(0f) }
    val liquidScope = rememberCoroutineScope()
    val liquidConn = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
                liquidScope.launch {
                    liquid.snapTo((liquid.value + available.y * 0.0007f).coerceIn(-0.09f, 0.09f))
                    liquid.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = 130f))
                }
                return Offset.Zero
            }
        }
    }
    androidx.compose.runtime.LaunchedEffect(tab) { openAlbum = null; openArtist = null }

    val albums = remember(library) {
        library.groupBy { it.albumId }.map { (id, list) ->
            val artists = list.map { it.artist }.distinct()
            AlbumItem(id, list.first().album, if (artists.size == 1) artists.first() else "Various artists", list.first(), list.sortedBy { it.dateAddedSec })
        }
    }
    val artists = remember(library) {
        library.groupBy { it.artist }.map { (name, list) -> ArtistItem(name, list.first(), list) }.sortedBy { it.name.lowercase() }
    }
    val page = Page(if (searching) HomeTab.Songs else tab, view, if (searching) null else openAlbum, if (searching) null else openArtist)

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val forward = targetState.tab.ordinal >= initialState.tab.ordinal
            (fadeIn(tween(260, delayMillis = 60)) +
                slideInHorizontally(spring(dampingRatio = 0.86f, stiffness = 380f)) { if (forward) it / 10 else -it / 10 }) togetherWith
                (fadeOut(tween(140)) + slideOutHorizontally(tween(180)) { if (forward) -it / 14 else it / 14 })
        },
        label = "page",
    ) { p ->
        val album = p.album?.let { id -> albums.firstOrNull { it.key == id } }
        val artist = p.artist?.let { n -> artists.firstOrNull { it.name == n } }
        val inDetail = album != null || artist != null
        val songs = remember(library, favorites, stats, p, query) {
            when {
                album != null -> album.tracks
                artist != null -> artist.tracks
                p.tab == HomeTab.Songs -> library.arranged(p.view, favorites, stats).matching(query)
                else -> emptyList()
            }
        }
        val title = album?.name ?: artist?.name ?: if (searching) "search" else if (p.tab == HomeTab.Songs) p.view.label else p.tab.label
        val from = album?.name ?: artist?.name ?: p.view.label
        val showSongs = p.tab == HomeTab.Songs || inDetail

        androidx.compose.runtime.CompositionLocalProvider(LocalScrollLiquid provides liquid.asState()) {
        LazyColumn(
            Modifier.fillMaxSize().nestedScroll(liquidConn),
            contentPadding = PaddingValues(top = top + 12.dp + TopBarHeight + 10.dp + (if (searching) 0.dp else 66.dp), bottom = bottom + bottomPadding + 16.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (inDetail) item(key = "header", contentType = "header") {
                Column(Modifier.padding(horizontal = 24.dp).padding(top = 6.dp, bottom = 14.dp)) {
                    if (inDetail) {
                        Row(
                            Modifier
                                .padding(bottom = 10.dp)
                                .bouncyClick(0.92f) { openAlbum = null; openArtist = null }
                                .tileGlass(CircleShape, Color.White, 0.05f)
                                .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Obsidian.TextPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tab.label, style = ObsidianType.Caption, color = Obsidian.TextPrimary)
                        }
                    }
                    val pop = remember(title) { Animatable(0.78f) }
                    LaunchedEffect(title) { pop.animateTo(1f, spring(dampingRatio = 0.33f, stiffness = 240f)) }
                    Text(
                        title,
                        modifier = Modifier.graphicsLayer {
                            scaleX = pop.value; scaleY = pop.value
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 1f)
                        },
                        style = ObsidianType.Welcome.copy(fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = (-1).sp),
                        color = Obsidian.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (album != null) {
                        Text(album.artist, style = ObsidianType.RowSub, color = Obsidian.TextSecondary, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
            if (showSongs) {
                if (songs.isNotEmpty() && !searching) {
                    item(key = "actions", contentType = "actions") {
                        Row(
                            Modifier.riseIn(1, 30.dp).padding(horizontal = 24.dp).padding(bottom = 12.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ActionPill("Play", Icons.Rounded.PlayArrow, filled = true, accent = accent, modifier = Modifier.weight(1f)) {
                                onPlayList(songs, songs.first(), from)
                            }
                            ActionPill("Shuffle", Icons.Rounded.Shuffle, filled = false, accent = accent, modifier = Modifier.weight(1f)) {
                                val mixed = songs.shuffled()
                                onPlayList(mixed, mixed.first(), from)
                            }
                        }
                    }
                }
                if (songs.isEmpty()) {
                    item(key = "empty", contentType = "empty") {
                        val (icon, ttl, body) = when {
                            searching -> Triple(Icons.Rounded.SearchOff, "No matches", "Nothing in ${p.view.label} matches “${query.trim()}”.")
                            p.view == LibraryView.FAVORITES -> Triple(Icons.Rounded.Star, "Nothing starred yet", "Open a song's player and tap the star to keep it here.")
                            p.view == LibraryView.RECENT || p.view == LibraryView.MOST_PLAYED ->
                                Triple(Icons.Rounded.PlayCircle, "Nothing played yet", "Songs you listen to show up here.")
                            else -> Triple(Icons.Rounded.MusicNote, "No songs", "There is nothing in this view.")
                        }
                        StateCard(
                            icon = icon,
                            title = ttl,
                            body = body,
                            accent = accent,
                            actionLabel = if (searching) null else "Browse Latest",
                            onAction = if (searching) null else onBrowseLatest,
                            modifier = Modifier.padding(horizontal = 32.dp).padding(top = 40.dp).animateItem(),
                        )
                    }
                }
                itemsIndexed(songs, key = { _, t -> t.id }, contentType = { _, _ -> "track" }) { index, track ->
                    val isCurrent = track.id == current?.id
                    SongTile(
                        track = track,
                        isCurrent = isCurrent,
                        isPlaying = isPlaying && isCurrent,
                        accent = accent,
                        first = index == 0,
                        last = index == songs.lastIndex,
                        index = index,
                        onClick = { if (inDetail) onPlayList(songs, track, from) else onPlay(track) },
                        onLongClick = { onMenu(track) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(220),
                            placementSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                            fadeOutSpec = tween(160),
                        ),
                    )
                }
            } else if (p.tab == HomeTab.Albums) {
                val rows = albums.chunked(2)
                itemsIndexed(rows, key = { _, r -> r.first().key }, contentType = { _, _ -> "albumRow" }) { index, row ->
                    Row(
                        Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        row.forEachIndexed { col, a ->
                            AlbumCard(a, index * 2 + col, accent, Modifier.weight(1f).padding(top = if (col == 1) 30.dp else 0.dp)) { openAlbum = a.key }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                itemsIndexed(artists, key = { _, a -> a.name }, contentType = { _, _ -> "artist" }) { index, a ->
                    ArtistRow(a, index) { openArtist = a.name }
                }
            }
        }
        }
    }
}

/**
 * The Songs / Albums / Artists switch: a pane of true liquid glass with a thick glass lens that
 * slides under the labels, stretching toward the tab it is heading to.
 */
@Composable
fun HomeTabBar(tab: HomeTab, accent: Color, onSelect: (HomeTab) -> Unit, modifier: Modifier = Modifier) {
    val position by animateFloatAsState(tab.ordinal.toFloat(), spring(dampingRatio = 0.5f, stiffness = 300f), label = "tabPos")
    val tabs = HomeTab.values()
    BoxWithConstraints(
        modifier
            .padding(horizontal = 18.dp)
            .fillMaxWidth()
            .height(58.dp)
            .liquidGlass(CircleShape, GlassStyle.Panel, tint = accent, tintAlpha = 0.06f)
            .padding(5.dp),
    ) {
        val w = maxWidth / tabs.size
        Box(
            Modifier
                .offset { IntOffset((w.toPx() * position).roundToInt(), 0) }
                .width(w)
                .fillMaxHeight()
                .graphicsLayer {
                    val d = kotlin.math.abs(position - kotlin.math.round(position)).coerceIn(0f, 0.5f)
                    scaleX = 1f + d * 0.7f
                    scaleY = 1f - d * 0.25f
                }
                .liquidGlass(CircleShape, GlassStyle.Lens, tint = accent, tintAlpha = 0.30f, rim = 1.4f)
        )
        Row(Modifier.fillMaxSize()) {
            tabs.forEach { t ->
                val on = kotlin.math.abs(position - t.ordinal) < 0.5f
                val fg by animateColorAsState(if (on) LocalSkin.current.onAccent else Obsidian.TextSecondary, tween(200), label = "tabFg")
                Box(
                    Modifier.weight(1f).fillMaxHeight().bouncyClick(0.94f) { onSelect(t) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(t.label, style = ObsidianType.Button, color = fg)
                }
            }
        }
    }
}

@Composable
private fun ActionPill(label: String, icon: ImageVector, filled: Boolean, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .height(52.dp)
            .bouncyClick(0.92f, onClick)
            .tileGlass(CircleShape, if (filled) accent else Color.White, if (filled) 0.45f else 0.05f, rim = 1.2f),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = if (filled) LocalSkin.current.onAccent else Obsidian.TextPrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = ObsidianType.Button, color = if (filled) LocalSkin.current.onAccent else Obsidian.TextPrimary)
    }
}

@Composable
private fun AlbumCard(album: AlbumItem, index: Int, accent: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val rise = remember { Animatable(if (index < 8) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (rise.value < 1f) {
            delay(index * 45L)
            rise.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = 260f))
        }
    }
    Column(
        modifier
            .graphicsLayer {
                alpha = rise.value
                val sc = 0.9f + 0.1f * rise.value
                scaleX = sc; scaleY = sc
                translationY = (1f - rise.value) * 40.dp.toPx()
            }
            .bouncyClick(0.95f, onClick),
    ) {
        val coverShape = remember(index) {
            when (index % 3) {
                0 -> MorphShape(2f, 10, 0.055f)
                1 -> MorphShape(4f)
                else -> MorphShape(2.7f)
            }
        }
        Artwork(
            album.cover,
            coverShape,
            Modifier.fillMaxWidth().aspectRatio(1f),
            large = true,
        )
        Text(album.name, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp, start = 4.dp))
        Text(album.artist, style = ObsidianType.RowSub, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
    }
}

@Composable
private fun ArtistRow(artist: ArtistItem, index: Int, onClick: () -> Unit) {
    val rise = remember { Animatable(if (index < 10) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (rise.value < 1f) {
            delay(index * 30L)
            rise.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 300f))
        }
    }
    Row(
        Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .graphicsLayer { alpha = rise.value; translationY = (1f - rise.value) * 30.dp.toPx() }
            .bouncyClick(0.97f, onClick)
            .tileGlass(RoundedCornerShape(30.dp), Color.White, 0.04f)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(artist.cover, CircleShape, Modifier.size(54.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(artist.name, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (artist.tracks.size == 1) "1 song" else "${artist.tracks.size} songs", style = ObsidianType.RowSub, color = Obsidian.TextSecondary)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Obsidian.TextTertiary)
    }
}

/**
 * Floating glass bar: view pill on the left, search and shuffle on the right.
 * Opening search stretches the search lens across the bar like a drop of liquid spreading out.
 */
@Composable
fun TopBar(
    view: LibraryView,
    query: String,
    searchOpen: Boolean,
    canShuffle: Boolean,
    shuffle: Boolean,
    accent: Color,
    menuOpen: Boolean,
    onOpenMenu: () -> Unit,
    onSearchOpenChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val drop = remember { Animatable(0f) }
    LaunchedEffect(Unit) { drop.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 220f)) }
    Row(
        modifier
            .graphicsLayer { translationY = (drop.value - 1f) * 90.dp.toPx(); alpha = drop.value.coerceIn(0f, 1f) }
            .fillMaxWidth()
            .padding(top = top + 12.dp, start = 18.dp, end = 18.dp)
            .height(TopBarHeight),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(
            visible = !searchOpen,
            enter = fadeIn(tween(220, delayMillis = 80)) + expandHorizontally(spring(dampingRatio = 0.8f, stiffness = 380f), expandFrom = Alignment.Start),
            exit = fadeOut(tween(120)) + shrinkHorizontally(spring(dampingRatio = 0.9f, stiffness = 500f), shrinkTowards = Alignment.Start),
        ) {
            ViewPill(view = view, open = menuOpen, onClick = onOpenMenu)
        }
        Spacer(Modifier.weight(1f).width(8.dp))
        SearchLens(
            open = searchOpen,
            query = query,
            onOpenChange = onSearchOpenChange,
            onQueryChange = onQueryChange,
        )
        AnimatedVisibility(
            visible = !searchOpen,
            enter = fadeIn(tween(200, delayMillis = 100)) + scaleIn(spring(dampingRatio = 0.6f, stiffness = 420f), initialScale = 0.6f),
            exit = fadeOut(tween(100)) + scaleOut(tween(140), targetScale = 0.6f),
        ) {
            Row {
                Spacer(Modifier.width(10.dp))
                GlassRoundButton(
                    icon = Icons.Rounded.Shuffle,
                    description = "Shuffle play",
                    enabled = canShuffle,
                    tint = if (shuffle) accent else Color.Transparent,
                    tintAlpha = if (shuffle) 0.32f else 0f,
                    onClick = onShuffle,
                )
            }
        }
    }
}

/** Glass pill showing the current view. Tap to open the menu of other views. */
@Composable
private fun ViewPill(view: LibraryView, open: Boolean, onClick: () -> Unit) {
    val press = rememberLiquidPress()
    val chevron by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "chevron",
    )
    val hue by animateColorAsState(view.hue(), tween(400), label = "viewHue")
    Row(
        Modifier
            .liquidClickable(press, onClick = onClick)
            .liquidGlass(CircleShape, GlassStyle.Pill, tint = hue, tintAlpha = 0.14f, press = { press.value })
            .height(TopBarHeight)
            .animateContentSize(spring(dampingRatio = 0.75f, stiffness = 420f))
            .padding(start = 18.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(hue))
        Spacer(Modifier.width(7.dp))
        AnimatedContent(
            targetState = view,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(spring(dampingRatio = 0.7f, stiffness = 420f)) { it / 2 }) togetherWith
                    (fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 2 })
            },
            label = "viewLabel",
        ) { v ->
            Text(v.label, style = ObsidianType.Pill, color = Obsidian.TextPrimary)
        }
        Icon(
            Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (open) "Close menu" else "Change view",
            tint = Obsidian.TextSecondary,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer { rotationZ = chevron },
        )
    }
}

/** Round search lens that spreads into a full-width glass search field. */
@Composable
private fun SearchLens(
    open: Boolean,
    query: String,
    onOpenChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
) {
    val press = rememberLiquidPress()
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(open) {
        if (open) runCatching { focus.requestFocus() } else keyboard?.hide()
    }
    Row(
        Modifier
            .then(if (open) Modifier.fillMaxWidth() else Modifier)
            .liquidClickable(press, enabled = !open) { onOpenChange(true) }
            .liquidGlass(CircleShape, GlassStyle.Pill, press = { press.value })
            .animateContentSize(spring(dampingRatio = 0.72f, stiffness = 340f))
            .height(TopBarHeight)
            .then(if (open) Modifier.fillMaxWidth() else Modifier.width(TopBarHeight)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(TopBarHeight), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = Obsidian.TextPrimary, modifier = Modifier.size(21.dp))
        }
        if (open) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text("Songs, artists, albums", style = ObsidianType.BodySmall, color = Obsidian.TextTertiary, maxLines = 1)
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = ObsidianType.BodySmall.copy(color = Obsidian.TextPrimary),
                    cursorBrush = SolidColor(Obsidian.TextPrimary),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focus),
                )
            }
            Box(
                Modifier
                    .size(TopBarHeight)
                    .bouncyClick(0.85f) { onOpenChange(false) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close search", tint = Obsidian.TextSecondary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Round liquid-glass icon button. */
@Composable
fun GlassRoundButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = TopBarHeight,
    iconSize: Dp = 21.dp,
    enabled: Boolean = true,
    tint: Color = Color.Transparent,
    tintAlpha: Float = 0f,
    iconTint: Color = Obsidian.TextPrimary,
    style: GlassStyle = GlassStyle.Pill,
) {
    val press = rememberLiquidPress()
    val animatedTint by animateColorAsState(tint, tween(300), label = "btnTint")
    val animatedAlpha by animateFloatAsState(tintAlpha, tween(300), label = "btnTintAlpha")
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .liquidClickable(press, enabled = enabled, onClick = onClick)
            .liquidGlass(CircleShape, style, tint = animatedTint, tintAlpha = animatedAlpha, press = { press.value })
            .size(size),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = description, tint = iconTint, modifier = Modifier.size(iconSize))
    }
}

/**
 * Glass menu of views. It drops out of the pill with a springy, top-left-anchored stretch;
 * no descriptions under the items, just icon, name and a check.
 */
@Composable
fun ViewMenu(selected: LibraryView, accent: Color, onSelect: (LibraryView) -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier
            .width(236.dp)
            .liquidGlass(RoundedCornerShape(30.dp), GlassStyle.Panel, tint = accent, tintAlpha = 0.08f)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        LibraryView.entries.forEachIndexed { i, v ->
            // Rows cascade in one after another.
            val appear = remember { Animatable(0f) }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(30L * i)
                appear.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 420f))
            }
            MenuRow(
                view = v,
                selected = v == selected,
                accent = accent,
                onClick = { onSelect(v) },
                modifier = Modifier.graphicsLayer {
                    alpha = appear.value.coerceIn(0f, 1f)
                    translationY = (1f - appear.value) * -14.dp.toPx()
                },
            )
        }
    }
}

@Composable
private fun MenuRow(view: LibraryView, selected: Boolean, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val bg by animateColorAsState(
        if (selected) accent.copy(alpha = 0.24f) else Color.Transparent,
        tween(200),
        label = "menuRow",
    )
    val edge by animateColorAsState(
        if (selected) Color.White.copy(alpha = 0.22f) else Color.Transparent,
        tween(200),
        label = "menuRowEdge",
    )
    val shape = RoundedCornerShape(23.dp)
    Row(
        modifier
            .fillMaxWidth()
            .bouncyClick(pressedScale = 0.96f, onClick = onClick)
            .clip(shape)
            .background(bg)
            .border(1.dp, edge, shape)
            .padding(start = 10.dp, end = 14.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(view.hue().copy(alpha = if (selected) 0.40f else 0.24f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                view.icon(),
                contentDescription = null,
                tint = view.hue(),
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Text(view.label, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary, modifier = Modifier.weight(1f))
        AnimatedVisibility(
            visible = selected,
            enter = scaleIn(spring(dampingRatio = 0.5f, stiffness = 500f)) + fadeIn(),
            exit = scaleOut() + fadeOut(),
        ) {
            Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Obsidian.TextPrimary, modifier = Modifier.size(20.dp))
        }
    }
}

private fun LibraryView.hue(): Color = when (this) {
    LibraryView.LATEST -> Color(0xFF5AC8FA)
    LibraryView.FAVORITES -> Color(0xFFFFD60A)
    LibraryView.RECENT -> Color(0xFF30D158)
    LibraryView.MOST_PLAYED -> Color(0xFFFF6B4A)
    LibraryView.AZ -> Color(0xFFBF5AF2)
    LibraryView.OLDEST -> Color(0xFFFF9F0A)
    LibraryView.LONGEST -> Color(0xFFFF375F)
}

private fun LibraryView.icon(): ImageVector = when (this) {
    LibraryView.LATEST -> Icons.Rounded.Schedule
    LibraryView.FAVORITES -> Icons.Rounded.Star
    LibraryView.RECENT -> Icons.Rounded.PlayCircle
    LibraryView.MOST_PLAYED -> Icons.Rounded.Whatshot
    LibraryView.AZ -> Icons.Rounded.SortByAlpha
    LibraryView.OLDEST -> Icons.Rounded.History
    LibraryView.LONGEST -> Icons.Rounded.Timer
}

@Composable
private fun SongTile(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    accent: Color,
    first: Boolean,
    last: Boolean,
    index: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = remember { Animatable(1f) }
    val rise = remember { Animatable(if (index < 10) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (rise.value < 1f) {
            delay(index * 28L)
            rise.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 300f))
        }
    }
    val liquidState = LocalScrollLiquid.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val origin = remember { floatArrayOf(0f, 0f) }
    val ripple = remember { Animatable(1f) }
    // A bright band sweeps across the tile the moment it becomes the playing song.
    val sweep = remember { Animatable(1f) }
    LaunchedEffect(isCurrent) {
        if (isCurrent) { sweep.snapTo(0f); sweep.animateTo(1f, tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    }
    // Grouped list: the ends are big and round, the middles nearly square.
    val big = 30.dp
    val small = 8.dp
    val shape = RoundedCornerShape(
        topStart = if (first) big else small,
        topEnd = if (first) big else small,
        bottomStart = if (last) big else small,
        bottomEnd = if (last) big else small,
    )
    Row(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .graphicsLayer {
                val s = liquidState?.value ?: 0f
                val wob = kotlin.math.abs(s)
                scaleX = scale.value * (1f + wob * 0.9f)
                scaleY = scale.value * (1f - wob * 0.7f)
                alpha = rise.value
                translationY = (1f - rise.value) * 36.dp.toPx()
                rotationZ = (1f - rise.value) * (if (index % 2 == 0) -5f else 5f)
            }
            .tileGlass(shape, Color.White, if (isCurrent) 0.5f else 0.1f)
            .drawBehind {
                if (ripple.value < 1f) {
                    // Ink spreads from the touch point.
                    drawCircle(
                        Color.White.copy(alpha = 0.24f * (1f - ripple.value)),
                        radius = size.width * 1.15f * ripple.value,
                        center = Offset(origin[0], origin[1]),
                    )
                }
                if (sweep.value < 1f) {
                    val x = (sweep.value * 1.6f - 0.3f) * size.width
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.35f * (1f - sweep.value)), Color.Transparent),
                            startX = x - size.width * 0.25f,
                            endX = x + size.width * 0.25f,
                        )
                    )
                }
            }
            .pointerInput(track.id) {
                detectTapGestures(
                    onPress = { off ->
                        origin[0] = off.x; origin[1] = off.y
                        scope.launch { ripple.snapTo(0f); ripple.animateTo(1f, tween(520, easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
                        scope.launch { scale.animateTo(0.96f, spring(dampingRatio = 0.5f, stiffness = 600f)) }
                        tryAwaitRelease()
                        scope.launch { scale.animateTo(1f, spring(dampingRatio = 0.28f, stiffness = 320f)) }
                    },
                    onTap = { onClick() },
                    onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    },
                )
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(track, RoundedCornerShape(19.dp), Modifier.size(56.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(track.title, style = ObsidianType.RowTitle, color = if (isCurrent) LocalSkin.current.onAccent else Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = ObsidianType.RowSub, color = if (isCurrent) LocalSkin.current.onAccent.copy(alpha = 0.75f) else Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(12.dp))
        AnimatedContent(
            targetState = isCurrent,
            transitionSpec = {
                (fadeIn(tween(200)) + scaleIn(spring(dampingRatio = 0.55f, stiffness = 500f), initialScale = 0.5f)) togetherWith
                    (fadeOut(tween(120)) + scaleOut(tween(140), targetScale = 0.5f))
            },
            label = "rowTrailing",
        ) { cur ->
            if (cur) Equalizer(playing = isPlaying, color = LocalSkin.current.onAccent)
            else Text(formatTime(track.durationMs), style = ObsidianType.Duration, color = Obsidian.TextTertiary)
        }
    }
}

/** Three-bar equalizer. Animates only while this row is the playing song. */
@Composable
private fun Equalizer(playing: Boolean, color: Color) {
    val transition = if (playing) rememberInfiniteTransition(label = "eq") else null
    Row(
        Modifier
            .height(18.dp)
            .width(20.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(420, 560, 340).forEachIndexed { i, ms ->
            val h = transition?.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(ms, easing = LinearEasing), RepeatMode.Reverse),
                label = "bar$i",
            )
            // The height is read while drawing, so the bars move without recomposing anything.
            Bar({ h?.value ?: 0.35f }, color)
        }
    }
}

@Composable
private fun Bar(fraction: () -> Float, color: Color) {
    Box(
        Modifier
            .width(4.dp)
            .fillMaxHeight()
            .graphicsLayer {
                scaleY = fraction()
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            .clip(RoundedCornerShape(2.dp))
            .background(Brush.verticalGradient(listOf(Color.White, color)))
    )
}
