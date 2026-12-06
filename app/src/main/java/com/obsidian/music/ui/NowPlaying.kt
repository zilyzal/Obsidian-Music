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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.foundation.background
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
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
    speed: Float = 1f,
    onSpeed: () -> Unit = {},
    onRemoveQueued: (QueueEntry) -> Unit = {},
    onQueuedToTop: (QueueEntry) -> Unit = {},
    onArtist: () -> Unit = {},
    fx: com.obsidian.music.Fx = com.obsidian.music.Fx(),
    onEqEnabled: (Boolean) -> Unit = {},
    onSkipSilence: (Boolean) -> Unit = {},
    onEqLevels: (List<Int>) -> Unit = {},
    onSpeedSet: (Float) -> Unit = {},
    onClearQueue: () -> Unit = {},
    onSaveQueue: () -> Unit = {},
    onShuffleQueue: () -> Unit = {},
) {
    val skin = LocalSkin.current
    val scope = rememberCoroutineScope()
    var sheet by remember { mutableIntStateOf(0) } // 0 none, 1 up next, 2 sleep, 3 sound
    val pull = remember { Animatable(0f) }
    val back = remember { Animatable(0f) }
    val heart = remember { Animatable(0f) }
    val tapFeel = LocalHapticFeedback.current
    // System back gesture: the player shrinks as the finger travels; release commits, cancel springs back.
    androidx.activity.compose.PredictiveBackHandler { progress ->
        try {
            progress.collect { e -> back.snapTo(e.progress) }
            onClose()
        } catch (c: kotlinx.coroutines.CancellationException) {
            back.animateTo(0f, MotionSpecs.settle())
        }
    }

    Box(modifier.fillMaxSize()) {
        SolidBackground(accent, 0.5f, 0.32f)
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    // Shrinks a little with the pull (rubber-band) and with the back gesture.
                    val s = 1f - (pull.value / 2400f).coerceAtMost(0.05f) - 0.08f * back.value
                    scaleX = s; scaleY = s
                    translationY = pull.value + back.value * 24.dp.toPx()
                    shape = RoundedCornerShape((28f * maxOf(back.value, (pull.value / 400f).coerceAtMost(1f))).dp)
                    clip = back.value > 0f || pull.value > 0f
                }
                .pointerInput(Unit) {
                    val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                    var armed = false
                    detectVerticalDragGestures(
                        onDragStart = { tracker.resetTracking(); armed = false },
                        onVerticalDrag = { change, dy ->
                            change.consume()
                            tracker.addPosition(change.uptimeMillis, change.position)
                            val next = (pull.value + dy * (if (pull.value > 300.dp.toPx()) 0.6f else 1f)).coerceAtLeast(0f)
                            val over = next > 150.dp.toPx()
                            if (over != armed) { armed = over; tapFeel.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
                            scope.launch { pull.snapTo(next) }
                        },
                        onDragEnd = {
                            val v = tracker.calculateVelocity().y
                            scope.launch {
                                if (v > 1400f || pull.value > 150.dp.toPx()) onClose() else pull.animateTo(0f, MotionSpecs.settle())
                            }
                        },
                        onDragCancel = { scope.launch { pull.animateTo(0f, MotionSpecs.settle()) } },
                    )
                },
        ) {
            // Full-bleed cover with the close and queue buttons floating on it.
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .pointerInput(favorite) {
                        detectTapGestures(onDoubleTap = {
                            if (!favorite) { tapFeel.performHapticFeedback(HapticFeedbackType.Confirm); onFavorite() }
                            scope.launch { heart.snapTo(0f); heart.animateTo(1f, tween(650, easing = MotionSpecs.EaseOut)) }
                        })
                    },
            ) {
                // Double-tap the cover: a star pops up, and the song is favourited.
                Icon(
                    Icons.Rounded.Star, null, tint = LocalSkin.current.accent2,
                    modifier = Modifier.align(Alignment.Center).size(110.dp).graphicsLayer {
                        val f = heart.value
                        val sc = 0.4f + 0.9f * (1f - (1f - f) * (1f - f))
                        scaleX = sc; scaleY = sc
                        alpha = if (f <= 0f || f >= 1f) 0f else 1f - f * f
                    },
                )
                TrackPager(
                    previous = previous, current = track, next = next,
                    onPrevious = onSkipBack, onNext = onSkipNext,
                    parallax = true,
                    modifier = Modifier.fillMaxSize(),
                ) { t, offset ->
                    if (t != null) {
                        Artwork(
                            t, androidx.compose.ui.graphics.RectangleShape,
                            Modifier.fillMaxSize().then(if (offset == 0) artModifier else Modifier),
                            large = true,
                        )
                    }
                }
                // Confirms play/pause on the cover: a dark disc with the new glyph pops and fades.
                val flash = remember { Animatable(1f) }
                var flashFirst by remember { mutableStateOf(true) }
                LaunchedEffect(isPlaying) {
                    if (flashFirst) { flashFirst = false; return@LaunchedEffect }
                    flash.snapTo(0f); flash.animateTo(1f, tween(450, easing = MotionSpecs.EaseOut))
                }
                Box(
                    Modifier
                        .align(Alignment.Center)
                        .size(84.dp)
                        .graphicsLayer {
                            val f = flash.value
                            val sc = 0.7f + 0.45f * f
                            scaleX = sc; scaleY = sc
                            alpha = if (f >= 1f) 0f else (1f - f) * 0.9f
                        }
                        .background(Color.Black.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(if (isPlaying) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null, tint = Color.White, modifier = Modifier.size(42.dp)) }
                Row(
                    Modifier.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    RoundButton(Icons.Rounded.KeyboardArrowDown, "Close player", onClick = onClose)
                    RoundButton(Icons.Rounded.QueueMusic, "Up next", onClick = { sheet = 1 })
                }
            }

            Column(
                Modifier.weight(1f).fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 24.dp),
            ) {
                Spacer(Modifier.height(20.dp))
                AnimatedContent(
                    targetState = track,
                    contentKey = { it.id },
                    modifier = Modifier.fillMaxWidth().riseIn(0, 16.dp),
                    transitionSpec = {
                        (fadeIn(tween(200, delayMillis = 60)) + slideInVertically(spring(stiffness = 500f)) { it / 3 }) togetherWith
                            (fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 3 })
                    },
                    label = "titles",
                ) { t ->
                    Column(Modifier.fillMaxWidth()) {
                        Text(t.title, style = ObsidianType.PlayerTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Clip, modifier = Modifier.basicMarquee(initialDelayMillis = 1500, velocity = 30.dp))
                        Text(t.artist, style = ObsidianType.PlayerArtist, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp).bouncyClick(0.96f, onArtist))
                    }
                }

                Spacer(Modifier.weight(1f))
                Column(Modifier.riseIn(1, 16.dp)) {
                    SeekBar(positionProvider, durationMs, onSeek)
                    TimeRow(positionProvider, durationMs)
                }
                Spacer(Modifier.height(6.dp))

                val tap = LocalHapticFeedback.current
                fun buzz(t: HapticFeedbackType) = tap.performHapticFeedback(t)
                // Shuffle, previous, play, next, favourite
                Row(Modifier.fillMaxWidth().riseIn(2, 16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconAction(Icons.Rounded.Shuffle, if (shuffle) "Shuffle on" else "Shuffle off", on = shuffle) { buzz(if (shuffle) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn); onShuffle() }
                    IconAction(Icons.Rounded.SkipPrevious, "Previous", size = 60.dp, iconSize = 38.dp) { buzz(HapticFeedbackType.SegmentTick); onPrevious() }
                    PlayButton(isPlaying) { buzz(HapticFeedbackType.SegmentTick); onToggle() }
                    IconAction(Icons.Rounded.SkipNext, "Next", size = 60.dp, iconSize = 38.dp) { buzz(HapticFeedbackType.SegmentTick); onNext() }
                    StarButton(favorite) { buzz(HapticFeedbackType.Confirm); onFavorite() }
                }

                Spacer(Modifier.weight(1f))
                Row(Modifier.fillMaxWidth().riseIn(3, 16.dp).padding(bottom = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    UtilItem(if (repeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, if (repeatOne) "Song" else "Repeat", repeatOne) { buzz(if (repeatOne) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn); onRepeat() }
                    UtilItem(Icons.Rounded.Tune, if (speed != 1f) speedLabel(speed) else "Sound", speed != 1f || fx.enabled || fx.skip) { buzz(HapticFeedbackType.SegmentTick); sheet = 3 }
                    UtilItem(Icons.Rounded.Bedtime, "Sleep", sleepAtMs != null || sleepAfterSong) { sheet = 2 }
                    UtilItem(Icons.Rounded.QueueMusic, "Up next", false) { sheet = 1 }
                }
            }
        }

        SoundSheet(
            visible = sheet == 3, onDismiss = { sheet = 0 },
            speed = speed, fx = fx,
            onSpeed = onSpeedSet, onSkip = onSkipSilence, onEq = onEqEnabled, onLevels = onEqLevels,
        )

        BottomSheet(
            visible = sheet == 1, onDismiss = { sheet = 0 },
            title = "Up next",
            subtitle = if (upNext.isEmpty()) "Nothing queued after this song" else "${upNext.size} songs",
        ) {
            if (upNext.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BlockButton("Clear", null, Modifier.weight(1f), bright = false) { onClearQueue() }
                BlockButton("Mix", null, Modifier.weight(1f), bright = false) { onShuffleQueue() }
                BlockButton("Save", null, Modifier.weight(1f), bright = false) { onSaveQueue() }
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                items(upNext, key = { it.windowIndex }) { e ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .bouncyClick(0.98f) { onJumpTo(e); sheet = 0 }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Artwork(e.track, RoundedCornerShape(10.dp), Modifier.size(46.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.track.title, style = ObsidianType.MiniTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(e.track.artist, style = ObsidianType.MiniSub, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconAction(Icons.Rounded.VerticalAlignTop, "Play next", size = 40.dp, iconSize = 22.dp) { onQueuedToTop(e) }
                        IconAction(Icons.Rounded.Close, "Remove from queue", size = 40.dp, iconSize = 22.dp) { onRemoveQueued(e) }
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
            Column {
                listOf(5, 15, 30, 45, 60, 90).forEachIndexed { i, m -> SheetRow("$m minutes", null, index = i) { onSleep(m); sheet = 0 } }
                SheetRow("End of this song", null, selected = sleepAfterSong) { onSleepAfterSong(); sheet = 0 }
                if (sleepAfterSong || leftMin != null) SheetRow("Turn off", null) { onSleep(0); sheet = 0 }
            }
        }
    }
}

private fun speedLabel(s: Float) = (if (s == s.toInt().toFloat()) s.toInt().toString() else s.toString().trimEnd('0')) + "x"

@Composable
private fun PlayButton(isPlaying: Boolean, onToggle: () -> Unit) {
    val skin = LocalSkin.current
    // Round while paused, a rounded square while playing.
    val corner by animateDpAsState(if (isPlaying) 26.dp else 38.dp, spring(dampingRatio = 0.55f, stiffness = 320f), label = "playCorner")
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
            .size(76.dp)
            .drawBehind {
                val r = ring.value
                if (r < 1f) drawCircle(skin.accent.copy(alpha = 1f - r), radius = size.minDimension / 2f * (1f + r * 0.55f), style = Stroke(4.dp.toPx() * (1f - r)))
            }
            .bouncyClick(0.9f, onToggle)
            .skinBlock(RoundedCornerShape(corner)) { accent },
        contentAlignment = Alignment.Center,
    ) {
        PlayPauseIcon(isPlaying, size = 40.dp, tint = skin.onAccent)
    }
}

/** Icon and label side by side, no container; accent when switched on. */
@Composable
private fun UtilItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, on: Boolean, onClick: () -> Unit) {
    val skin = LocalSkin.current
    val ink = if (on) skin.accent else Obsidian.TextSecondary
    Row(Modifier.bouncyClick(0.92f, onClick).padding(vertical = 10.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = ObsidianType.Button, color = ink, maxLines = 1)
    }
}

@Composable
private fun TimeRow(positionProvider: () -> Long, durationMs: Long) {
    var remaining by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        val p = positionProvider()
        Text(formatTime(p), style = ObsidianType.Duration, color = Obsidian.TextSecondary)
        // Tap the end time to count down instead.
        Text(
            if (remaining) "-" + formatTime((durationMs - p).coerceAtLeast(0L)) else formatTime(durationMs),
            style = ObsidianType.Duration, color = Obsidian.TextSecondary,
            modifier = Modifier.bouncyClick(0.94f) { remaining = !remaining },
        )
    }
}

/** A thin straight line. The handle grows and a time bubble appears while you drag. */
@Composable
private fun SeekBar(positionProvider: () -> Long, durationMs: Long, onSeek: (Long) -> Unit) {
    val skin = LocalSkin.current
    val haptics = LocalHapticFeedback.current
    val dur = durationMs.coerceAtLeast(1L)
    var drag by remember { mutableStateOf<Float?>(null) }
    val grow by animateFloatAsState(if (drag != null) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "grow")
    var lastTick by remember { mutableIntStateOf(-1) }
    var widthPx by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxWidth().height(36.dp).onSizeChanged { widthPx = it.width }) {
        drag?.let { f ->
            Text(
                formatTime((f * dur).toLong()),
                style = ObsidianType.Caption,
                color = skin.onAccent,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .offset { IntOffset((widthPx * f - 26.dp.toPx()).toInt().coerceIn(0, (widthPx - 52.dp.toPx()).toInt().coerceAtLeast(0)), -38.dp.toPx().toInt()) }
                    .width(52.dp)
                    .skinBlock(RoundedCornerShape(10.dp)) { accent }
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
            val h = (4f + 2f * grow).dp.toPx()
            val cy = size.height / 2f
            val x = size.width * frac
            drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, cy), Offset(size.width, cy), h, StrokeCap.Round)
            drawLine(skin.accent, Offset(0f, cy), Offset(x, cy), h, StrokeCap.Round)
            drawCircle(Color.White, radius = (6f + 5f * grow).dp.toPx(), center = Offset(x, cy))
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
            .size(48.dp)
            .drawBehind {
                val b = burst.value
                if (b < 1f) drawCircle(skin.accent2.copy(alpha = 1f - b), radius = size.minDimension / 2f * (1f + b * 1.1f), style = Stroke(3.dp.toPx() * (1f - b)))
            }
            .graphicsLayer {
                val pop = 1f + 0.3f * sin(burst.value * PI.toFloat())
                scaleX = pop; scaleY = pop
            },
    ) {
        IconAction(
            if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            if (favorite) "Remove from favorites" else "Add to favorites",
            on = favorite, onClick = onClick,
        )
    }
}

private fun bandLabel(milliHz: Int): String {
    val hz = milliHz / 1000
    return if (hz >= 1000) "%.1f kHz".format(hz / 1000f).replace(".0 ", " ") else "$hz Hz"
}

/** Speed, skip silence and the equalizer in one sheet. */
@Composable
private fun SoundSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    speed: Float,
    fx: com.obsidian.music.Fx,
    onSpeed: (Float) -> Unit,
    onSkip: (Boolean) -> Unit,
    onEq: (Boolean) -> Unit,
    onLevels: (List<Int>) -> Unit,
) {
    val skin = LocalSkin.current
    val haptics = LocalHapticFeedback.current
    BottomSheet(visible, onDismiss, title = "Sound") {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
            Text("Speed", style = ObsidianType.Caption, color = Obsidian.TextSecondary)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { v ->
                    val sel = kotlin.math.abs(v - speed) < 0.01f
                    Box(
                        Modifier.weight(1f).height(42.dp)
                            .skinBlock(RoundedCornerShape(12.dp)) { if (sel) accent else containerHigh }
                            .bouncyClick(0.94f) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onSpeed(v) },
                        contentAlignment = Alignment.Center,
                    ) { Text(speedLabel(v), style = ObsidianType.Pill, color = if (sel) skin.onAccent else Obsidian.TextPrimary) }
                }
            }
            Spacer(Modifier.height(6.dp))
            SoundSwitch("Skip silence", fx.skip) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onSkip(!fx.skip) }
            if (!fx.available) {
                Text("Equalizer isn't available on this device", style = ObsidianType.Caption, color = Obsidian.TextSecondary, modifier = Modifier.padding(vertical = 12.dp))
            } else {
                SoundSwitch("Equalizer", fx.enabled) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onEq(!fx.enabled) }
                val n = fx.levels.size
                var levels by remember(n) { mutableStateOf(fx.levels) }
                fun preset(f: (Float) -> Float) {
                    levels = List(n) { i ->
                        val t = if (n <= 1) 0.5f else i / (n - 1f)
                        (f(t) * fx.max).toInt().coerceIn(fx.min, fx.max)
                    }
                    if (!fx.enabled) onEq(true)
                    onLevels(levels)
                }
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf<Pair<String, (Float) -> Float>>(
                        "Flat" to { _ -> 0f },
                        "Bass" to { t -> 0.7f - t },
                        "Vocal" to { t -> 0.5f - 1.4f * kotlin.math.abs(t - 0.5f) },
                        "Treble" to { t -> t - 0.3f },
                        "Loud" to { t -> 0.7f * kotlin.math.abs(2 * t - 1f) - 0.1f },
                    ).forEach { (name, f) ->
                        Box(
                            Modifier.weight(1f).height(38.dp).skinBlock(RoundedCornerShape(12.dp)) { containerHigh }
                                .bouncyClick(0.94f) { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); preset(f) },
                            contentAlignment = Alignment.Center,
                        ) { Text(name, style = ObsidianType.Caption, color = Obsidian.TextPrimary) }
                    }
                }
                Column(Modifier.graphicsLayer { alpha = if (fx.enabled) 1f else 0.45f }) {
                    levels.forEachIndexed { i, lv ->
                        Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(bandLabel(fx.freqs.getOrElse(i) { 0 }), style = ObsidianType.Caption, color = Obsidian.TextSecondary, modifier = Modifier.width(64.dp))
                            androidx.compose.material3.Slider(
                                value = lv.toFloat().coerceIn(fx.min.toFloat(), fx.max.toFloat()),
                                onValueChange = { nv ->
                                    levels = levels.toMutableList().also { it[i] = nv.toInt() }
                                    if (!fx.enabled) onEq(true)
                                    onLevels(levels)
                                },
                                valueRange = fx.min.toFloat()..fx.max.toFloat(),
                                colors = androidx.compose.material3.SliderDefaults.colors(
                                    thumbColor = skin.accent, activeTrackColor = skin.accent,
                                    inactiveTrackColor = skin.containerHigh,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundSwitch(label: String, on: Boolean, onClick: () -> Unit) {
    val skin = LocalSkin.current
    Row(Modifier.fillMaxWidth().height(52.dp).bouncyClick(0.98f, onClick), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary, modifier = Modifier.weight(1f))
        Box(Modifier.size(width = 46.dp, height = 28.dp).skinBlock(RoundedCornerShape(14.dp)) { if (on) accent else containerHigh }) {
            val x by androidx.compose.animation.core.animateDpAsState(if (on) 20.dp else 2.dp, MotionSpecs.settle(), label = "sw")
            Box(Modifier.offset(x = x, y = 2.dp).size(24.dp).background(if (on) skin.onAccent else Obsidian.TextSecondary, CircleShape))
        }
    }
}
