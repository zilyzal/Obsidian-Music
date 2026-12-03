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
import kotlinx.coroutines.launch

/** Height of the floating top bar's controls; the list starts below it and scrolls under it. */
val TopBarHeight = 44.dp

/**
 * The song list. It lives inside the glass backdrop layer, so the floating top bar and
 * mini player refract it as it scrolls underneath.
 *
 * Switching views cross-dissolves whole lists (with a small lift), instead of shuffling
 * hundreds of rows around.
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
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    AnimatedContent(
        targetState = view,
        transitionSpec = {
            (fadeIn(tween(260, delayMillis = 60)) +
                slideInVertically(spring(dampingRatio = 0.86f, stiffness = 380f)) { it / 14 } +
                scaleIn(spring(dampingRatio = 0.86f, stiffness = 380f), initialScale = 0.97f, transformOrigin = TransformOrigin(0.5f, 0f))) togetherWith
                (fadeOut(tween(140)) + scaleOut(tween(180), targetScale = 0.985f, transformOrigin = TransformOrigin(0.5f, 0f)))
        },
        label = "viewSwitch",
    ) { v ->
        val tracks = remember(library, favorites, stats, v, query) { library.arranged(v, favorites, stats).matching(query) }
        val showBento = query.isBlank() && v == LibraryView.LATEST && library.isNotEmpty()
        val hero = current ?: library.arranged(LibraryView.RECENT, favorites, stats).firstOrNull() ?: library.firstOrNull()
        val topPlayed = library.arranged(LibraryView.MOST_PLAYED, favorites, stats).firstOrNull() ?: library.getOrNull(1)
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = top + 12.dp + TopBarHeight + 14.dp, bottom = bottom + bottomPadding + 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(key = "header", contentType = "header") {
                Text(
                    v.label,
                    style = ObsidianType.Welcome.copy(fontSize = 46.sp, lineHeight = 50.sp, letterSpacing = (-1.4).sp),
                    color = Obsidian.TextPrimary,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 16.dp),
                )
            }
            if (showBento && hero != null) {
                item(key = "bento", contentType = "bento") {
                    Row(
                        Modifier.padding(horizontal = 24.dp).padding(bottom = 22.dp).fillMaxWidth().height(300.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BentoHero(
                            track = hero,
                            isPlaying = isPlaying && hero.id == current?.id,
                            accent = accent,
                            onClick = { onPlay(hero) },
                            modifier = Modifier.weight(1.32f).fillMaxHeight(),
                        )
                        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            BentoTile(
                                label = "Favorites",
                                icon = Icons.Rounded.Star,
                                cover = null,
                                accent = accent,
                                onClick = { onOpenView(LibraryView.FAVORITES) },
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                            BentoTile(
                                label = "Most played",
                                icon = Icons.Rounded.Whatshot,
                                cover = topPlayed,
                                accent = accent,
                                onClick = { onOpenView(LibraryView.MOST_PLAYED) },
                                modifier = Modifier.weight(1f).fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            if (tracks.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    val searching = query.isNotBlank()
                    val (icon, title, body) = when {
                        searching -> Triple(Icons.Rounded.SearchOff, "No matches", "Nothing in ${v.label} matches “${query.trim()}”.")
                        v == LibraryView.FAVORITES -> Triple(Icons.Rounded.Star, "Nothing starred yet", "Open a song's player and tap the star to keep it here.")
                        v == LibraryView.RECENT || v == LibraryView.MOST_PLAYED ->
                            Triple(Icons.Rounded.PlayCircle, "Nothing played yet", "Songs you listen to show up here.")
                        else -> Triple(Icons.Rounded.MusicNote, "No songs", "There is nothing in this view.")
                    }
                    StateCard(
                        icon = icon,
                        title = title,
                        body = body,
                        accent = accent,
                        actionLabel = if (searching) null else "Browse Latest",
                        onAction = if (searching) null else onBrowseLatest,
                        modifier = Modifier
                            .padding(horizontal = 32.dp)
                            .padding(top = 40.dp)
                            .animateItem(),
                    )
                }
            }
            itemsIndexed(tracks, key = { _, t -> t.id }, contentType = { _, _ -> "track" }) { index, track ->
                val isCurrent = track.id == current?.id
                TrackRow(
                    track = track,
                    isCurrent = isCurrent,
                    // Only the playing row needs to know about play/pause or the accent, so
                    // the rest of the list is skipped when they change.
                    isPlaying = isPlaying && isCurrent,
                    accent = if (isCurrent) accent else Obsidian.Accent,
                    onClick = { onPlay(track) },
                    onLongClick = { onMenu(track) },
                    index = index,
                    modifier = Modifier.animateItem(
                        fadeInSpec = tween(220),
                        placementSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                        fadeOutSpec = tween(160),
                    ),
                )
            }
        }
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
    Row(
        modifier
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
    Row(
        Modifier
            .liquidClickable(press, onClick = onClick)
            .liquidGlass(CircleShape, GlassStyle.Pill, press = { press.value })
            .height(TopBarHeight)
            .animateContentSize(spring(dampingRatio = 0.75f, stiffness = 420f))
            .padding(start = 18.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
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
                .background(Color.White.copy(alpha = if (selected) 0.14f else 0.07f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                view.icon(),
                contentDescription = null,
                tint = if (selected) Obsidian.TextPrimary else Color(0xFFB9B8C6),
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
private fun TrackRow(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    accent: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    index: Int,
    modifier: Modifier = Modifier,
) {
    val scale = remember { Animatable(1f) }
    // The first screenful rises in one row after another.
    val rise = remember { Animatable(if (index < 10) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (rise.value < 1f) {
            delay(index * 28L)
            rise.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 300f))
        }
    }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val ring by animateFloatAsState(if (isCurrent) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 300f), label = "ring")
    val coverShape = RoundedCornerShape(percent = 34)
    Row(
        modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale.value; scaleY = scale.value
                alpha = rise.value
                translationY = (1f - rise.value) * 36.dp.toPx()
            }
            .pointerInput(track.id) {
                detectTapGestures(
                    onPress = {
                        scope.launch { scale.animateTo(0.96f, spring(dampingRatio = 0.6f, stiffness = 600f)) }
                        tryAwaitRelease()
                        scope.launch { scale.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 380f)) }
                    },
                    onTap = { onClick() },
                    onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    },
                )
            }
            .padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(60.dp)
                .drawBehind {
                    if (ring > 0f) {
                        drawRoundRect(
                            accent.copy(alpha = 0.55f * ring),
                            topLeft = Offset(-3.dp.toPx(), -3.dp.toPx()),
                            size = Size(size.width + 6.dp.toPx(), size.height + 6.dp.toPx()),
                            cornerRadius = CornerRadius(24.dp.toPx()),
                            style = Stroke(2.dp.toPx()),
                        )
                    }
                },
        ) {
            Artwork(track, coverShape, Modifier.size(60.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title,
                style = ObsidianType.RowTitle,
                color = if (isCurrent) accent else Obsidian.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(track.artist, style = ObsidianType.RowSub, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            if (cur) Equalizer(playing = isPlaying, color = accent)
            else Text(formatTime(track.durationMs), style = ObsidianType.Duration, color = Obsidian.TextTertiary)
        }
    }
}

/** Big tile: the cover fills it, the title sits on a dark fade, and a round button plays it. */
@Composable
private fun BentoHero(track: Track, isPlaying: Boolean, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(40.dp)
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 200f)) }
    Box(
        modifier
            .graphicsLayer {
                val e = 0.88f + 0.12f * enter.value
                scaleX = e; scaleY = e; alpha = enter.value
            }
            .clip(shape)
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.45f), Color.White.copy(alpha = 0.04f), accent.copy(alpha = 0.35f))), shape)
            .bouncyClick(0.96f, onClick),
    ) {
        Artwork(track, shape, Modifier.fillMaxSize(), large = true)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.86f))))
        Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
            Box(
                Modifier.size(46.dp).clip(CircleShape).background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                PlayPauseIcon(isPlaying, size = 26, tint = Obsidian.Ink)
            }
            Spacer(Modifier.height(14.dp))
            Text(track.title, style = ObsidianType.CardTitle.copy(fontSize = 21.sp, lineHeight = 25.sp), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = ObsidianType.RowSub, color = Color.White.copy(alpha = 0.74f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** Small tile that jumps to a view. With a [cover] it shows that song's art, otherwise a colour wash. */
@Composable
private fun BentoTile(label: String, icon: ImageVector, cover: Track?, accent: Color, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(32.dp)
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(90L)
        enter.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 200f))
    }
    Box(
        modifier
            .graphicsLayer {
                val e = 0.88f + 0.12f * enter.value
                scaleX = e; scaleY = e; alpha = enter.value
            }
            .clip(shape)
            .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.85f), Obsidian.Glacier)))
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.04f))), shape)
            .bouncyClick(0.94f, onClick),
    ) {
        if (cover != null) {
            Artwork(cover, shape, Modifier.fillMaxSize(), large = false)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)))
        }
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.align(Alignment.TopStart).padding(16.dp).size(24.dp))
        Text(label, style = ObsidianType.Button, color = Color.White, modifier = Modifier.align(Alignment.BottomStart).padding(16.dp))
    }
}

/** A tall cover card for the spotlight shelf: the artwork fills it, the title sits on a dark fade. */
@Composable
private fun SpotlightCard(
    track: Track,
    index: Int,
    isCurrent: Boolean,
    isPlaying: Boolean,
    accent: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val scale = remember { Animatable(1f) }
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(80L + index * 60L)
        enter.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = 220f))
    }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val shape = RoundedCornerShape(38.dp)
    Box(
        Modifier
            .size(width = 218.dp, height = 276.dp)
            .graphicsLayer {
                scaleX = scale.value * (0.85f + 0.15f * enter.value)
                scaleY = scale.value * (0.85f + 0.15f * enter.value)
                alpha = enter.value
                translationX = (1f - enter.value) * 60.dp.toPx()
            }
            .clip(shape)
            .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0.04f), accent.copy(alpha = 0.30f))), shape)
            .pointerInput(track.id) {
                detectTapGestures(
                    onPress = {
                        scope.launch { scale.animateTo(0.95f, spring(dampingRatio = 0.6f, stiffness = 600f)) }
                        tryAwaitRelease()
                        scope.launch { scale.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = 380f)) }
                    },
                    onTap = { onClick() },
                    onLongPress = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    },
                )
            },
    ) {
        Artwork(track, shape, Modifier.fillMaxSize(), large = true)
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.82f)))
        )
        Column(Modifier.align(Alignment.BottomStart).padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
            Text(track.title, style = ObsidianType.CardTitle.copy(fontSize = 20.sp, lineHeight = 24.sp), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(track.artist, style = ObsidianType.RowSub, color = Color.White.copy(alpha = 0.72f), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
        }
        if (isCurrent) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) { Equalizer(playing = isPlaying, color = accent) }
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
