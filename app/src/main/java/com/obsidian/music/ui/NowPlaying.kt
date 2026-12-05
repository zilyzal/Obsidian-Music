@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.obsidian.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.basicMarquee
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.obsidian.music.PlayerViewModel
import com.obsidian.music.QueueEntry
import com.obsidian.music.data.Track
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * The full player. One column, top to bottom: header, cover pager, title, seek bar, controls,
 * utilities. Everything is a flat block in the song's colours. Pull down or press back to close.
 */
@Composable
fun NowPlaying(
    track: Track,
    previous: Track?,
    next: Track?,
    isPlaying: Boolean,
    shuffle: Boolean,
    repeatOne: Boolean,
    favorite: Boolean,
    accent: Color,
    playingFrom: String,
    durationMs: Long,
    positionProvider: () -> Long,
    upNext: List<QueueEntry>,
    sleepAtMs: Long?,
    sleepAfterSong: Boolean,
    onSeek: (Long) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipBack: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onFavorite: () -> Unit,
    onJumpTo: (QueueEntry) -> Unit,
    onSleep: (Int) -> Unit,
    onSleepAfterSong: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    artModifier: Modifier = Modifier,
) {
    val skin = LocalSkin.current
    val scope = rememberCoroutineScope()
    var sheet by remember { mutableIntStateOf(0) } // 0 none, 1 up next, 2 sleep
    val pull = remember { Animatable(0f) }
    BackHandler(onBack = onClose)

    Box(modifier.fillMaxSize()) {
        SolidBackground(accent, 0.5f, 0.32f)
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = pull.value }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dy ->
                            change.consume()
                            scope.launch { pull.snapTo((pull.value + dy).coerceAtLeast(0f)) }
                        },
                        onDragEnd = {
                            scope.launch {
                                if (pull.value > 150.dp.toPx()) onClose() else pull.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 400f))
                            }
                        },
                        onDragCancel = { scope.launch { pull.animateTo(0f) } },
                    )
                }
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                RoundButton(Icons.Rounded.KeyboardArrowDown, "Close player", onClick = onClose)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("PLAYING FROM", style = ObsidianType.Overline, color = Obsidian.TextTertiary)
                    Text(playingFrom, style = ObsidianType.MiniTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                RoundButton(Icons.Rounded.QueueMusic, "Up next", onClick = { sheet = 1 })
            }

            Spacer(Modifier.weight(0.5f))

            // Cover. It shrinks a little while paused and springs back when playing.
            val coverScale by animateFloatAsState(if (isPlaying) 1f else 0.88f, spring(dampingRatio = 0.55f, stiffness = 260f), label = "coverScale")
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .graphicsLayer { scaleX = coverScale; scaleY = coverScale },
            ) {
                // Two plates tilted behind the cover give it depth.
                Box(
                    Modifier.fillMaxSize().padding(horizontal = 26.dp)
                        .graphicsLayer { rotationZ = -6f; translationY = 6.dp.toPx() }
                        .skinBlock(RoundedCornerShape(40.dp)) { containerHigh }
                )
                Box(
                    Modifier.fillMaxSize().padding(horizontal = 26.dp)
                        .graphicsLayer { rotationZ = 5f; translationY = 2.dp.toPx() }
                        .skinBlock(RoundedCornerShape(40.dp)) { container }
                )
                TrackPager(
                    previous = previous, current = track, next = next,
                    onPrevious = onSkipBack, onNext = onSkipNext,
                    pageSpacing = 0.dp,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 26.dp),
                    parallax = true,
                    modifier = Modifier.fillMaxSize(),
                ) { t, offset ->
                    if (t != null) {
                        Artwork(
                            t, RoundedCornerShape(40.dp),
                            Modifier.fillMaxSize().then(if (offset == 0) artModifier else Modifier),
                            large = true,
                        )
                    }
                }
            }

            Spacer(Modifier.weight(0.5f))

            // Title and artist
            AnimatedContent(
                targetState = track,
                contentKey = { it.id },
                modifier = Modifier.fillMaxWidth(),
                transitionSpec = {
                    (fadeIn(tween(200, delayMillis = 60)) + slideInVertically(spring(stiffness = 500f)) { it / 3 }) togetherWith
                        (fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 3 })
                },
                label = "titles",
            ) { t ->
                Column(Modifier.fillMaxWidth()) {
                    Text(t.title, style = ObsidianType.PlayerTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee(initialDelayMillis = 1500, velocity = 30.dp))
                    Text(t.artist, style = ObsidianType.PlayerArtist, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(t.album, style = ObsidianType.Caption, color = Obsidian.TextTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                }
            }

            Spacer(Modifier.height(14.dp))
            SeekBar(isPlaying, positionProvider, durationMs, onSeek)
            TimeRow(positionProvider, durationMs)

            Spacer(Modifier.height(10.dp))
            // Controls: shuffle, previous, play, next, favourite
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                RoundButton(Icons.Rounded.Shuffle, if (shuffle) "Shuffle on" else "Shuffle off", bright = shuffle, onClick = onShuffle)
                RoundButton(Icons.Rounded.SkipPrevious, "Previous", size = 56.dp, onClick = onPrevious)
                PlayButton(isPlaying, onToggle)
                RoundButton(Icons.Rounded.SkipNext, "Next", size = 56.dp, onClick = onNext)
                StarButton(favorite, onFavorite)
            }

            Spacer(Modifier.weight(0.35f))
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Chip(if (repeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, if (repeatOne) "Repeat song" else "Repeat off", repeatOne, Modifier.weight(1f), onRepeat)
                Chip(Icons.Rounded.Bedtime, "Sleep", sleepAtMs != null || sleepAfterSong, Modifier.weight(1f)) { sheet = 2 }
                Chip(Icons.Rounded.QueueMusic, "Up next", false, Modifier.weight(1f)) { sheet = 1 }
            }
        }

        BottomSheet(
            visible = sheet == 1, onDismiss = { sheet = 0 },
            title = "Up next",
            subtitle = if (upNext.isEmpty()) "Nothing queued after this song" else "${upNext.size} songs",
        ) {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(upNext, key = { it.windowIndex }) { e ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .bouncyClick(0.97f) { onJumpTo(e); sheet = 0 }
                            .skinBlock(RoundedCornerShape(20.dp)) { containerHigh }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Artwork(e.track, RoundedCornerShape(14.dp), Modifier.size(44.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.track.title, style = ObsidianType.MiniTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(e.track.artist, style = ObsidianType.MiniSub, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(formatTime(e.track.durationMs), style = ObsidianType.Duration, color = Obsidian.TextTertiary)
                    }
                }
            }
        }
        val leftMin = sleepAtMs?.let { ((it - System.currentTimeMillis()) / 60_000L + 1).toInt().coerceAtLeast(1) }
        BottomSheet(
            visible = sheet == 2, onDismiss = { sheet = 0 },
            title = "Sleep timer",
            subtitle = when {
                sleepAfterSong -> "Stops after this song"
                leftMin != null -> "Pauses in $leftMin min"
                else -> "Off"
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(15, 30, 45, 60).forEach { m -> SheetRow("$m minutes", null) { onSleep(m); sheet = 0 } }
                SheetRow("End of this song", null, selected = sleepAfterSong) { onSleepAfterSong(); sheet = 0 }
                if (sleepAfterSong || leftMin != null) SheetRow("Turn off", null) { onSleep(0); sheet = 0 }
            }
        }
    }
}

@Composable
private fun PlayButton(isPlaying: Boolean, onToggle: () -> Unit) {
    val skin = LocalSkin.current
    // Circle while paused, scalloped cookie while playing.
    val n by animateFloatAsState(if (isPlaying) 2.7f else 2f, spring(dampingRatio = 0.5f, stiffness = 300f), label = "playN")
    val amp by animateFloatAsState(if (isPlaying) 0.05f else 0f, spring(dampingRatio = 0.5f, stiffness = 300f), label = "playAmp")
    // A ring expands from the button each time it is toggled.
    val ring = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(isPlaying) {
        if (first) { first = false; return@LaunchedEffect }
        ring.snapTo(0f)
        ring.animateTo(1f, tween(600))
    }
    Box(
        Modifier
            .size(88.dp)
            .drawBehind {
                val r = ring.value
                if (r < 1f) drawCircle(skin.accent.copy(alpha = 1f - r), radius = size.minDimension / 2f * (1f + r * 0.55f), style = Stroke(4.dp.toPx() * (1f - r)))
            }
            .bouncyClick(0.9f, onToggle)
            .skinBlock(MorphShape(n, 10, amp)) { accent },
        contentAlignment = Alignment.Center,
    ) {
        PlayPauseIcon(isPlaying, size = 44.dp, tint = skin.onAccent)
    }
}

@Composable
private fun Chip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val skin = LocalSkin.current
    val ink = if (on) skin.onAccent else Obsidian.TextPrimary
    Row(
        modifier
            .height(46.dp)
            .bouncyClick(0.94f, onClick)
            .skinBlock(RoundedCornerShape(23.dp)) { if (on) accent2 else container },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = ObsidianType.Caption, color = ink, maxLines = 1)
    }
}

@Composable
private fun TimeRow(positionProvider: () -> Long, durationMs: Long) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val p = positionProvider()
        Text(formatTime(p), style = ObsidianType.Duration, color = Obsidian.TextSecondary)
        Text("-" + formatTime((durationMs - p).coerceAtLeast(0L)), style = ObsidianType.Duration, color = Obsidian.TextSecondary)
    }
}

/**
 * A wavy progress line: the played part ripples while music plays and goes flat when paused or
 * dragged; the round handle grows while held. Everything animated is read while drawing.
 */
@Composable
private fun SeekBar(isPlaying: Boolean, positionProvider: () -> Long, durationMs: Long, onSeek: (Long) -> Unit) {
    val skin = LocalSkin.current
    val haptics = LocalHapticFeedback.current
    val dur = durationMs.coerceAtLeast(1L)
    var drag by remember { mutableStateOf<Float?>(null) }
    val amp = remember { Animatable(0f) }
    val phase = remember { Animatable(0f) }
    val grow by animateFloatAsState(if (drag != null) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "grow")
    LaunchedEffect(isPlaying, drag != null) {
        amp.animateTo(if (isPlaying && drag == null) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 200f))
    }
    LaunchedEffect(isPlaying) {
        if (isPlaying) while (true) { phase.snapTo(0f); phase.animateTo(1f, tween(1500, easing = LinearEasing)) }
    }
    var lastTick by remember { mutableIntStateOf(-1) }

    var widthPx by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxWidth().height(40.dp).onSizeChanged { widthPx = it.width }) {
    drag?.let { f ->
        Text(
            formatTime((f * dur).toLong()),
            style = ObsidianType.Caption,
            color = skin.onAccent,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .offset { IntOffset((widthPx * f - 26.dp.toPx()).toInt().coerceIn(0, (widthPx - 52.dp.toPx()).toInt().coerceAtLeast(0)), -38.dp.toPx().toInt()) }
                .width(52.dp)
                .skinBlock(RoundedCornerShape(14.dp)) { accent }
                .padding(vertical = 5.dp),
        )
    }
    Canvas(
        Modifier
            .fillMaxSize()
            .pointerInput(dur) { detectTapGestures { o -> onSeek((o.x / size.width * dur).toLong().coerceIn(0L, dur)) } }
            .pointerInput(dur) {
                detectHorizontalDragGestures(
                    onDragStart = { o ->
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                        drag = (o.x / size.width).coerceIn(0f, 1f)
                        lastTick = (drag!! * 20).toInt()
                    },
                    onDragCancel = { drag = null },
                    onDragEnd = { drag?.let { onSeek((it * dur).toLong()) }; drag = null },
                    onHorizontalDrag = { change, _ ->
                        val f = (change.position.x / size.width).coerceIn(0f, 1f)
                        drag = f
                        val step = (f * 20).toInt()
                        if (step != lastTick) { lastTick = step; haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
                    },
                )
            },
    ) {
        val frac = drag ?: (positionProvider().toFloat() / dur).coerceIn(0f, 1f)
        val h = 6.dp.toPx()
        val cy = size.height / 2f
        val x = size.width * frac
        val len = 28.dp.toPx()
        val a = amp.value * 5.dp.toPx()
        drawLine(Color.White.copy(alpha = 0.2f), Offset(x, cy), Offset(size.width, cy), h, StrokeCap.Round)
        val path = Path()
        path.moveTo(0f, cy)
        var px = 0f
        val step = 4.dp.toPx()
        while (px <= x) {
            val ramp = (px / (len * 0.8f)).coerceIn(0f, 1f)
            path.lineTo(px, cy + sin((px / len - phase.value) * 2f * PI.toFloat()) * a * ramp)
            px += step
        }
        path.lineTo(x, cy)
        drawPath(path, skin.accent, style = Stroke(h, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(Color.White, radius = (9f + 6f * grow).dp.toPx(), center = Offset(x, cy))
    }
    }
}

/** Favourite star: pops and sends out a ring when it turns on. */
@Composable
private fun StarButton(favorite: Boolean, onClick: () -> Unit) {
    val skin = LocalSkin.current
    val burst = remember { Animatable(1f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(favorite) {
        if (first) { first = false; return@LaunchedEffect }
        if (favorite) { burst.snapTo(0f); burst.animateTo(1f, tween(600)) }
    }
    Box(
        Modifier
            .size(44.dp)
            .drawBehind {
                val b = burst.value
                if (b < 1f) drawCircle(skin.accent2.copy(alpha = 1f - b), radius = size.minDimension / 2f * (1f + b * 1.1f), style = Stroke(3.dp.toPx() * (1f - b)))
            }
            .graphicsLayer {
                val pop = 1f + 0.3f * sin(burst.value * PI.toFloat())
                scaleX = pop; scaleY = pop
            },
    ) {
        RoundButton(
            if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            if (favorite) "Remove from favorites" else "Add to favorites",
            bright = favorite, alt = true, onClick = onClick,
        )
    }
}
