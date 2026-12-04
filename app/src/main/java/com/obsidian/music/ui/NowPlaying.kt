package com.obsidian.music.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.obsidian.music.QueueEntry
import com.obsidian.music.data.Track
import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.sin
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material.icons.rounded.QueueMusic
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class PlayerSheet { None, UpNext, Sleep }

@Composable
fun NowPlaying(
    track: Track,
    isPlaying: Boolean,
    shuffle: Boolean,
    repeatOne: Boolean,
    favorite: Boolean,
    accent: Color,
    playingFrom: String,
    durationMs: Long,
    positionProvider: () -> Long,
    upNext: List<QueueEntry>,
    previous: Track?,
    next: Track?,
    sleepAtMs: Long?,
    sleepAfterSong: Boolean,
    onSeek: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onFavorite: () -> Unit,
    onJumpTo: (QueueEntry) -> Unit,
    onSleep: (Int) -> Unit,
    onSleepAfterSong: () -> Unit,
    onClose: () -> Unit,
    artModifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val dismiss = remember { Animatable(0f) }
    var sheet by remember { mutableStateOf(PlayerSheet.None) }
    BackHandler(enabled = sheet != PlayerSheet.None) { sheet = PlayerSheet.None }

    // Back gesture: the player shrinks toward the mini player while the finger moves, and either
    // closes or springs back if the gesture is cancelled.
    val backProgress = remember { Animatable(0f) }
    PredictiveBackHandler(enabled = sheet == PlayerSheet.None) { events ->
        try {
            events.collect { backProgress.snapTo(it.progress) }
            haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
            onClose()
        } catch (e: CancellationException) {
            backProgress.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium))
        }
    }
    val tilt = rememberTilt(enabled = false)

    // Two layers: the coloured background (refracted by the controls) and the whole player
    // (refracted by the sheets that slide over it).
    val backgroundLayer = rememberLayerBackdrop()
    val playerLayer = rememberLayerBackdrop()

    // The artwork "breathes": full size while playing, gently receded while paused.
    val artScale by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.88f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow),
        label = "artScale",
    )

    // Remaining sleep time, refreshed every 20 s only while a timer is set.
    val sleepLeftMin by produceState<Int?>(null, sleepAtMs) {
        if (sleepAtMs == null) { value = null; return@produceState }
        while (true) {
            value = (((sleepAtMs - System.currentTimeMillis()) + 59_999L) / 60_000L).toInt().coerceAtLeast(0)
            delay(20_000L)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                // Layout-phase offset (not graphicsLayer), so the shared artwork knows where it is
                // when the player is dragged down and closed.
                .offset { IntOffset(0, dismiss.value.roundToInt()) }
                .graphicsLayer {
                    val p = (dismiss.value / size.height).coerceIn(0f, 1f)
                    val b = backProgress.value
                    alpha = 1f - p * 0.4f
                    scaleX = 1f - 0.12f * b
                    scaleY = 1f - 0.12f * b
                    translationY = b * 56.dp.toPx()
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    if (b > 0f) {
                        clip = true
                        shape = RoundedCornerShape(44.dp.toPx() * b)
                    }
                }
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        scope.launch { dismiss.snapTo((dismiss.value + delta).coerceAtLeast(0f)) }
                    },
                    onDragStopped = { velocity ->
                        if (dismiss.value > 240f || velocity > 1800f) onClose()
                        else dismiss.animateTo(0f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium))
                    },
                )
                .layerBackdrop(playerLayer),
        ) {
            PlayerBackground(track, accent, Modifier.layerBackdrop(backgroundLayer))

            CompositionLocalProvider(LocalGlassBackdrop provides backgroundLayer, LocalGlassTilt provides tilt) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        GlassRoundButton(Icons.Rounded.KeyboardArrowDown, "Close player", onClose, iconSize = 26.dp)
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("PLAYING FROM", style = ObsidianType.Overline, color = Obsidian.TextSecondary)
                            Text(
                                playingFrom,
                                style = ObsidianType.MiniTitle,
                                color = Obsidian.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                        GlassRoundButton(Icons.Rounded.QueueMusic, "Up next", { sheet = PlayerSheet.UpNext }, iconSize = 24.dp)
                    }

                    CoverCarousel(
                        playing = isPlaying,
                        track = track,
                        previous = previous,
                        next = next,
                        artModifier = artModifier,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onSeekBy = onSeekBy,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )

                    // The controls live on a solid dock that springs up from the bottom edge.
                    val dockRise = remember { Animatable(0f) }
                    LaunchedEffect(Unit) { dockRise.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = 200f)) }
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .graphicsLayer { translationY = (1f - dockRise.value) * 420.dp.toPx() }
                            .clip(RoundedCornerShape(topStart = 44.dp, topEnd = 44.dp))
                            .background(LocalSkin.current.containerHigh)
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp)
                            .padding(top = 26.dp, bottom = 14.dp),
                    ) {
                        // Title and artist slide in the direction the queue moved.
                        AnimatedContent(
                            targetState = track,
                            contentKey = { it.id },
                            transitionSpec = {
                                (fadeIn(tween(200, delayMillis = 30)) + slideInHorizontally(spring(dampingRatio = 0.8f, stiffness = 450f)) { it / 6 }) togetherWith
                                    (fadeOut(tween(100)) + slideOutHorizontally(tween(140)) { -it / 6 })
                            },
                            modifier = Modifier.fillMaxWidth(),
                            label = "playerTitle",
                        ) { t ->
                            Column(Modifier.fillMaxWidth()) {
                                Text(t.title, style = ObsidianType.PlayerTitle.copy(fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = (-0.8).sp), color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    t.artist,
                                    style = ObsidianType.PlayerArtist,
                                    color = Obsidian.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))
                        LiquidSeekBar(isPlaying, positionProvider, durationMs, accent, onSeek, Modifier)
                        TimeRow(positionProvider, durationMs)

                        Row(
                            Modifier.fillMaxWidth().height(96.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val shuffleTint by animateColorAsState(if (shuffle) accent else Obsidian.TextTertiary, tween(250), label = "shuffleTint")
                            Box(
                                Modifier.size(48.dp).bouncyClick(0.8f) {
                                    haptics.performHapticFeedback(if (shuffle) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                                    onShuffle()
                                },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Shuffle,
                                    contentDescription = if (shuffle) "Shuffle on" else "Shuffle off",
                                    tint = shuffleTint,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                            SkipButton(Icons.Rounded.SkipPrevious, "Previous", accent, direction = -1f, onClick = onPrevious)
                            PlayLens(isPlaying, accent, onToggle)
                            SkipButton(Icons.Rounded.SkipNext, "Next", accent, direction = 1f, onClick = onNext)
                            FavoriteStar(favorite = favorite, accent = accent) {
                                haptics.performHapticFeedback(if (favorite) HapticFeedbackType.ToggleOff else HapticFeedbackType.Confirm)
                                onFavorite()
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        UtilityBar(
                            repeatOne = repeatOne,
                            sleepActive = sleepAtMs != null || sleepAfterSong,
                            sleepLabel = when {
                                sleepAfterSong -> "End"
                                sleepLeftMin != null -> "${sleepLeftMin}m"
                                else -> null
                            },
                            upNextCount = upNext.size,
                            accent = accent,
                            onRepeat = {
                                haptics.performHapticFeedback(if (repeatOne) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                                onRepeat()
                            },
                            onSleep = { sheet = PlayerSheet.Sleep },
                            onUpNext = { sheet = PlayerSheet.UpNext },
                        )
                    }
                }
            }
        }

        // Sheets over the player. They refract the whole player beneath them.
        AnimatedVisibility(
            visible = sheet != PlayerSheet.None,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(200)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { sheet = PlayerSheet.None }
            )
        }
        CompositionLocalProvider(LocalGlassBackdrop provides playerLayer, LocalGlassTilt provides tilt) {
            var shown by remember { mutableStateOf(PlayerSheet.UpNext) }
            if (sheet != PlayerSheet.None) shown = sheet
            AnimatedVisibility(
                visible = sheet != PlayerSheet.None,
                modifier = Modifier.align(Alignment.BottomCenter),
                enter = slideInVertically(spring(dampingRatio = 0.78f, stiffness = 340f)) { it } + fadeIn(tween(120)),
                exit = slideOutVertically(spring(dampingRatio = 1f, stiffness = 500f)) { it } + fadeOut(tween(200, delayMillis = 60)),
            ) {
                when (shown) {
                    PlayerSheet.Sleep -> SleepSheet(
                        sleepLeftMin = sleepLeftMin,
                        afterSong = sleepAfterSong,
                        accent = accent,
                        onPick = { m ->
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            onSleep(m)
                            sheet = PlayerSheet.None
                        },
                        onAfterSong = {
                            haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                            onSleepAfterSong()
                            sheet = PlayerSheet.None
                        },
                    )
                    else -> UpNextSheet(
                        entries = upNext,
                        accent = accent,
                        onJump = { e ->
                            onJumpTo(e)
                            sheet = PlayerSheet.None
                        },
                    )
                }
            }
        }
    }
}

/**
 * The cover as a soft wash behind the player. A 32 px copy of it is stretched over the screen,
 * which reads as a deep blur for the price of one texture draw (a live blur shader on this
 * GPU would cost most of a frame). It crossfades when the song changes.
 */
@Composable
private fun PlayerBackground(track: Track, accent: Color, modifier: Modifier = Modifier) {
    // Flat colour; a new song's colour spreads out from behind the cover.
    SolidBackground(accent, 0.5f, 0.33f, modifier)
}

/**
 * The cover carousel: the previous and next covers wait on either side. Drag and all three
 * slide together; let go past a quarter of a card and the queue moves on. The next cover is
 * already sitting where it needs to be, so the swap is seamless. At the ends of the queue the
 * carousel resists and bounces back.
 */
@Composable
private fun CoverCarousel(
    playing: Boolean,
    track: Track,
    previous: Track?,
    next: Track?,
    artModifier: Modifier,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeekBy: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val drag = remember { Animatable(0f) }
    val currentId by rememberUpdatedState(track.id)
    val hasPrev by rememberUpdatedState(previous != null)
    val hasNext by rememberUpdatedState(next != null)
    val skin = LocalSkin.current
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxWidth - 64.dp, maxHeight - 16.dp).coerceAtLeast(0.dp)
        val pitch = with(LocalDensity.current) { (side + 18.dp).toPx() }
        val shape = RoundedCornerShape(44.dp)
        Box(
            Modifier
                .fillMaxSize()
                // Double-tap the left or right half to jump 10 seconds.
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { o ->
                            haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onSeekBy(if (o.x < size.width / 2f) -10_000L else 10_000L)
                        },
                    )
                }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { d ->
                        val blocked = (d > 0f && !hasPrev && drag.value >= 0f) || (d < 0f && !hasNext && drag.value <= 0f)
                        val step = if (blocked) d * 0.25f else d
                        scope.launch { drag.snapTo((drag.value + step).coerceIn(-pitch, pitch)) }
                    },
                    onDragStopped = { velocity ->
                        val v = drag.value
                        val far = abs(v) > pitch * 0.25f
                        val forward = if (far) v < 0f else velocity < -1400f
                        val backward = if (far) v > 0f else velocity > 1400f
                        if ((forward && hasNext) || (backward && hasPrev)) {
                            haptics.performHapticFeedback(HapticFeedbackType.GestureEnd)
                            val startId = currentId
                            drag.animateTo(if (forward) -pitch else pitch, spring(dampingRatio = 0.8f, stiffness = 450f))
                            if (forward) onNext() else onPrevious()
                            // The cover that slid in is the new song's, so once it is current, reset the track.
                            withTimeoutOrNull(800L) { snapshotFlow { currentId }.first { it != startId } }
                            drag.snapTo(0f)
                        } else {
                            drag.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 380f))
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            // A bright plate behind the cover wobbles to a new angle with every song.
            val plate = remember { Animatable(0f) }
            LaunchedEffect(track.id) {
                plate.animateTo(if (track.id % 2L == 0L) -7f else 7f, spring(dampingRatio = 0.3f, stiffness = 110f))
            }
            Box(
                Modifier
                    .size(side)
                    .graphicsLayer {
                        rotationZ = plate.value
                        scaleX = 0.93f
                        scaleY = 0.93f
                        alpha = 1f - (abs(drag.value) / pitch).coerceIn(0f, 1f)
                    }
                    .clip(shape)
                    .background(skin.accent)
            )
            if (playing) {
                // A slow ripple leaves the cover while it is being played.
                val pulse = rememberInfiniteTransition(label = "pulse").animateFloat(
                    0f, 1f, infiniteRepeatable(tween(2800, easing = LinearOutSlowInEasing)), label = "pulseP",
                )
                Canvas(Modifier.size(side)) {
                    val p = pulse.value
                    val grow = p * 30.dp.toPx()
                    drawRoundRect(
                        skin.accent.copy(alpha = 0.55f * (1f - p)),
                        topLeft = Offset(-grow, -grow),
                        size = Size(size.width + grow * 2f, size.height + grow * 2f),
                        cornerRadius = CornerRadius(44.dp.toPx() + grow),
                        style = Stroke(2.dp.toPx()),
                    )
                }
            }
            if (previous != null) CarouselCard(previous, -1, side, pitch, drag, shape, large = false, modifier = Modifier)
            if (next != null) CarouselCard(next, 1, side, pitch, drag, shape, large = false, modifier = Modifier)
            CarouselCard(track, 0, side, pitch, drag, shape, large = true, modifier = artModifier)
        }
    }
}

@Composable
private fun CarouselCard(
    track: Track,
    slot: Int,
    side: androidx.compose.ui.unit.Dp,
    pitch: Float,
    drag: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    shape: androidx.compose.ui.graphics.Shape,
    large: Boolean,
    modifier: Modifier,
) {
    Box(
        modifier
            .size(side)
            .graphicsLayer {
                val off = slot * pitch + drag.value
                val d = (abs(off) / pitch).coerceAtMost(1f)
                translationX = off
                scaleX = 1f - 0.16f * d
                scaleY = 1f - 0.16f * d
                alpha = 1f - 0.5f * d
                rotationZ = off / pitch * 6f
            }
    ) {
        Artwork(track, shape, Modifier.fillMaxSize(), large = large)
    }
}

/** Elapsed and total time under the seek bar; it only recomposes when the second changes. */
@Composable
private fun TimeRow(positionProvider: () -> Long, durationMs: Long) {
    val sec by produceState(0L) {
        while (true) {
            value = positionProvider() / 1000L
            delay(250L)
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(formatTime(sec * 1000L), style = ObsidianType.Duration, color = Obsidian.TextSecondary)
        Text(formatTime(durationMs), style = ObsidianType.Duration, color = Obsidian.TextSecondary)
    }
}

/** The big play button: a thick, accent-tinted lens. */
@Composable
private fun PlayLens(isPlaying: Boolean, accent: Color, onToggle: () -> Unit) {
    val press = rememberLiquidPress()
    // Playing: a wide, soft squircle. Paused: a perfect circle. The shape springs between them.
    val corner by animateFloatAsState(if (isPlaying) 34f else 50f, spring(dampingRatio = 0.55f, stiffness = 260f), label = "playCorner")
    val width by animateDpAsState(if (isPlaying) 104.dp else 80.dp, spring(dampingRatio = 0.55f, stiffness = 260f), label = "playWidth")
    val lens = RoundedCornerShape(percent = corner.toInt().coerceIn(1, 50))
    Box(
        Modifier
            .size(width = width, height = 80.dp)
            .liquidClickable(press, onClick = onToggle)
            .liquidGlass(lens, GlassStyle.Lens, tint = accent, tintAlpha = 0.30f, rim = 1.5f, press = { press.value }),
        contentAlignment = Alignment.Center,
    ) {
        PlayPauseIcon(isPlaying, size = 38, tint = LocalSkin.current.onAccent)
    }
}

/** Skip arrow that nudges in its direction when tapped. */
@Composable
private fun SkipButton(icon: ImageVector, description: String, accent: Color, direction: Float, onClick: () -> Unit) {
    val scope = rememberCoroutineScope()
    val nudge = remember { Animatable(0f) }
    Box(
        Modifier
            .size(58.dp)
            .bouncyClick(0.82f) {
                onClick()
                scope.launch {
                    nudge.snapTo(0f)
                    nudge.animateTo(1f, tween(90))
                    nudge.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 420f))
                }
            }
            .clip(CircleShape)
            .background(LocalSkin.current.container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = Obsidian.TextPrimary,
            modifier = Modifier
                .size(38.dp)
                .graphicsLayer { translationX = nudge.value * direction * 9.dp.toPx() },
        )
    }
}

/** Star that pops with a springy overshoot and a soft glow when a song is added to Favorites. */
@Composable
private fun FavoriteStar(favorite: Boolean, accent: Color, onClick: () -> Unit) {
    val pop = remember { Animatable(1f) }
    val spin = remember { Animatable(0f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(favorite) {
        if (first) {
            first = false
        } else if (favorite) {
            launch { spin.snapTo(-40f); spin.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 300f)) }
            pop.snapTo(0.5f)
            pop.animateTo(1f, spring(dampingRatio = 0.32f, stiffness = Spring.StiffnessMedium))
        } else {
            pop.snapTo(0.8f)
            pop.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium))
        }
    }
    val tint by animateColorAsState(if (favorite) Obsidian.TextPrimary else Obsidian.TextTertiary, tween(220), label = "starTint")
    val glow by animateFloatAsState(if (favorite) 1f else 0f, tween(400), label = "starGlow")
    Box(
        Modifier
            .size(48.dp)
            .graphicsLayer { scaleX = pop.value; scaleY = pop.value; rotationZ = spin.value }
            .bouncyClick(0.8f, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(48.dp)) {
            if (glow > 0f) {
                drawCircle(
                    Brush.radialGradient(listOf(accent.copy(alpha = 0.35f * glow), Color.Transparent)),
                    radius = size.minDimension / 2f,
                )
            }
        }
        Icon(
            if (favorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = if (favorite) "Remove from favorites" else "Add to favorites",
            tint = tint,
            modifier = Modifier.size(27.dp),
        )
    }
}

/** Glass capsule with repeat-one, sleep timer and Up Next. */
@Composable
private fun UtilityBar(
    repeatOne: Boolean,
    sleepActive: Boolean,
    sleepLabel: String?,
    upNextCount: Int,
    accent: Color,
    onRepeat: () -> Unit,
    onSleep: () -> Unit,
    onUpNext: () -> Unit,
) {
    Row(
        Modifier
            .riseIn(4)
            .liquidGlass(CircleShape, GlassStyle.Pill)
            .height(48.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        UtilityChip(
            icon = if (repeatOne) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
            label = if (repeatOne) "One" else null,
            active = repeatOne,
            accent = accent,
            description = if (repeatOne) "Repeat one on" else "Repeat one off",
            onClick = onRepeat,
        )
        UtilityChip(
            icon = Icons.Rounded.Bedtime,
            label = sleepLabel,
            active = sleepActive,
            accent = accent,
            description = "Sleep timer",
            onClick = onSleep,
        )
        UtilityChip(
            icon = Icons.AutoMirrored.Rounded.QueueMusic,
            label = null,
            active = false,
            accent = accent,
            description = "Up next, $upNextCount songs",
            onClick = onUpNext,
        )
    }
}

@Composable
private fun UtilityChip(
    icon: ImageVector,
    label: String?,
    active: Boolean,
    accent: Color,
    description: String,
    onClick: () -> Unit,
) {
    val bg by animateColorAsState(if (active) accent.copy(alpha = 0.30f) else Color.Transparent, tween(260), label = "chipBg")
    val fg by animateColorAsState(if (active) Obsidian.TextPrimary else Obsidian.TextSecondary, tween(260), label = "chipFg")
    Row(
        Modifier
            .height(38.dp)
            .bouncyClick(0.88f, onClick)
            .background(bg, CircleShape)
            .animateContentSize(spring(dampingRatio = 0.7f, stiffness = 420f))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = description, tint = fg, modifier = Modifier.size(21.dp))
        AnimatedVisibility(visible = label != null) {
            Text(
                label.orEmpty(),
                style = ObsidianType.Caption,
                color = fg,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
}

/**
 * Seek bar with a clear glass thumb. The bar is drawn into its own little layer and the thumb
 * refracts it, so the progress line visibly bends and magnifies under your finger.
 */
@Composable
private fun LiquidSeekBar(
    isPlaying: Boolean,
    positionProvider: () -> Long,
    durationMs: Long,
    accent: Color,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    val dragging = dragFraction != null
    val thumbW by animateDpAsState(if (dragging) 44.dp else 26.dp, spring(dampingRatio = 0.5f, stiffness = 500f), label = "thumbW")
    val thumbH by animateDpAsState(if (dragging) 30.dp else 18.dp, spring(dampingRatio = 0.5f, stiffness = 500f), label = "thumbH")
    val solid by animateFloatAsState(if (dragging) 0.06f else 0.92f, tween(220), label = "thumbSolid")
    val barH by animateDpAsState(if (dragging) 9.dp else 6.dp, spring(dampingRatio = 0.6f, stiffness = 500f), label = "barH")
    val dur = durationMs.coerceAtLeast(1L)
    val seekLayer = rememberLayerBackdrop()
    val skin = LocalSkin.current
    val haptics = LocalHapticFeedback.current
    val waveAmp = remember { Animatable(0f) }
    val wavePhase = remember { Animatable(0f) }
    val waveFlat by animateFloatAsState(if (dragging) 1f else 0f, spring(dampingRatio = 0.6f, stiffness = 300f), label = "waveFlat")
    LaunchedEffect(isPlaying) {
        waveAmp.animateTo(if (isPlaying) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = 120f))
    }
    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (true) {
                wavePhase.snapTo(0f)
                wavePhase.animateTo(1f, tween(1600, easing = LinearEasing))
            }
        }
    }
    var lastTick by remember { mutableIntStateOf(-1) }

    fun fraction(): Float = dragFraction ?: (positionProvider().toFloat() / dur).coerceIn(0f, 1f)

    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(36.dp)
                .pointerInput(dur) {
                    detectTapGestures { o -> onSeek((o.x / size.width * dur).toLong().coerceIn(0L, dur)) }
                }
                .pointerInput(dur) {
                    detectHorizontalDragGestures(
                        onDragStart = { o ->
                            haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            dragFraction = (o.x / size.width).coerceIn(0f, 1f)
                            lastTick = (dragFraction!! * 20).toInt()
                        },
                        onDragCancel = { dragFraction = null },
                        onDragEnd = {
                            dragFraction?.let { onSeek((it * dur).toLong()) }
                            dragFraction = null
                        },
                        onHorizontalDrag = { change, _ ->
                            val f = (change.position.x / size.width).coerceIn(0f, 1f)
                            dragFraction = f
                            // A tick every 5 % of the song while scrubbing.
                            val step = (f * 20).toInt()
                            if (step != lastTick) {
                                lastTick = step
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                            }
                        },
                    )
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Canvas(Modifier.fillMaxSize().layerBackdrop(seekLayer)) {
                val h = barH.toPx()
                val cy = size.height / 2f
                val x = size.width * fraction()
                val amp = waveAmp.value * 5.dp.toPx() * (1f - waveFlat)
                val len = 26.dp.toPx()
                val shift = wavePhase.value * len
                // Upcoming part: straight, faint.
                drawLine(Color.White.copy(alpha = 0.18f), Offset(x, cy), Offset(size.width, cy), h, StrokeCap.Round)
                // Played part: a travelling wave that settles flat when paused or dragging.
                val path = Path()
                var px = 0f
                path.moveTo(0f, cy)
                while (px <= x) {
                    val ramp = (px / (len * 0.8f)).coerceIn(0f, 1f)
                    path.lineTo(px, cy + sin((px - shift) / len * 2f * PI.toFloat()) * amp * ramp)
                    px += 3.dp.toPx()
                }
                path.lineTo(x, cy)
                drawPath(
                    path,
                    androidx.compose.ui.graphics.SolidColor(skin.accent),
                    style = Stroke(h, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            Box(
                Modifier
                    .thumbPlacement { fraction() }
                    .size(width = thumbW, height = thumbH)
                    .liquidGlass(
                        CircleShape,
                        GlassStyle.Thumb,
                        tint = Color.White,
                        tintAlpha = solid,
                        rim = 1.2f,
                        backdrop = seekLayer,
                    )
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val shown = dragFraction?.let { (it * dur).toLong() } ?: positionProvider()
            Text(formatTime(shown), style = ObsidianType.Duration, color = Obsidian.TextSecondary)
            Text("-" + formatTime((dur - shown).coerceAtLeast(0L)), style = ObsidianType.Duration, color = Obsidian.TextSecondary)
        }
    }
}

/** Up Next: the songs coming in play order. Tap one to jump to it. */
@Composable
private fun UpNextSheet(entries: List<QueueEntry>, accent: Color, onJump: (QueueEntry) -> Unit) {
    SheetFrame(title = "Up next", subtitle = if (entries.isEmpty()) "Nothing queued after this song" else "${entries.size} songs") {
        LazyColumn(
            Modifier.fillMaxWidth().heightIn(max = 420.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(entries, key = { it.windowIndex }) { e ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .bouncyClick(0.97f) { onJump(e) }
                        .frostRow(RoundedCornerShape(20.dp), selected = false, accent = accent)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Artwork(e.track, RoundedCornerShape(13.dp), Modifier.size(44.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.track.title, style = ObsidianType.MiniTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(e.track.artist, style = ObsidianType.MiniSub, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(formatTime(e.track.durationMs), style = ObsidianType.Duration, color = Obsidian.TextTertiary)
                }
            }
        }
    }
}

/** Sleep timer choices. */
@Composable
private fun SleepSheet(
    sleepLeftMin: Int?,
    afterSong: Boolean,
    accent: Color,
    onPick: (Int) -> Unit,
    onAfterSong: () -> Unit,
) {
    val status = when {
        afterSong -> "Stops after this song"
        sleepLeftMin != null -> "Pauses in $sleepLeftMin min"
        else -> "Off"
    }
    SheetFrame(title = "Sleep timer", subtitle = status) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(15, 30, 45, 60).forEach { m ->
                SheetOption("$m minutes", selected = false, accent = accent) { onPick(m) }
            }
            SheetOption("End of this song", selected = afterSong, accent = accent, onClick = onAfterSong)
            if (afterSong || sleepLeftMin != null) {
                SheetOption("Turn off", selected = false, accent = accent) { onPick(0) }
            }
        }
    }
}

@Composable
private fun SheetOption(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .bouncyClick(0.97f, onClick)
            .frostRow(RoundedCornerShape(20.dp), selected = selected, accent = accent)
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary, modifier = Modifier.weight(1f))
        if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Obsidian.TextPrimary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SheetFrame(title: String, subtitle: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(10.dp)
            .liquidGlass(RoundedCornerShape(34.dp), GlassStyle.Sheet)
            // Taps inside the sheet must not reach the scrim behind it.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 16.dp),
    ) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 38.dp, height = 5.dp)
                .background(Color.White.copy(alpha = 0.28f), CircleShape)
        )
        Spacer(Modifier.height(14.dp))
        Text(title, style = ObsidianType.CardTitle, color = Obsidian.TextPrimary, modifier = Modifier.padding(start = 6.dp))
        Text(subtitle, style = ObsidianType.Caption, color = Obsidian.TextSecondary, modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 14.dp))
        content()
    }
}

/** Places the thumb along the full width at [fraction], in the layout phase (no recomposition). */
private fun Modifier.thumbPlacement(fraction: () -> Float): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    val width = constraints.maxWidth
    layout(width, p.height) {
        val x = ((width - p.width) * fraction().coerceIn(0f, 1f)).roundToInt()
        p.place(x, 0)
    }
}
