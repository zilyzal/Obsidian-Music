package com.obsidian.music.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.obsidian.music.data.Track

/**
 * The mini player: one bright accent block. Swipe the title area to change song, tap it to open
 * the full player. A thin line along the bottom edge shows progress.
 */
@Composable
fun MiniPlayer(
    track: Track,
    previous: Track?,
    next: Track?,
    isPlaying: Boolean,
    positionProvider: () -> Long,
    durationMs: Long,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipBack: () -> Unit,
    modifier: Modifier = Modifier,
    artModifier: Modifier = Modifier,
    /** False when a dock below already covers the navigation bar. */
    navInset: Boolean = true,
) {
    val skin = LocalSkin.current
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    // A small bump of life when the song changes (not on first show).
    val bump = remember { androidx.compose.animation.core.Animatable(1f) }
    val seen = remember { longArrayOf(track.id) }
    androidx.compose.runtime.LaunchedEffect(track.id) {
        if (seen[0] != track.id) {
            seen[0] = track.id
            bump.snapTo(1.04f); bump.animateTo(1f, MotionSpecs.playful())
        }
    }
    // An edge-to-edge bar docked to the bottom; its colour runs behind the navigation bar.
    Box(
        modifier
            .fillMaxWidth()
            .graphicsLayer { scaleY = bump.value; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f) }
            .skinBlock(androidx.compose.ui.graphics.RectangleShape) { accent }
            .then(if (navInset) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier)
            .height(68.dp)
            .pointerInput(Unit) {
                var dy = 0f
                detectVerticalDragGestures(
                    onDragStart = { dy = 0f },
                    onVerticalDrag = { _, d -> dy += d },
                    onDragEnd = { if (dy < -36.dp.toPx()) onOpen() },
                )
            }
            .drawBehind {
                val frac = (positionProvider().toFloat() / durationMs.coerceAtLeast(1L)).coerceIn(0f, 1f)
                val h = 3.dp.toPx()
                drawRect(skin.onAccent.copy(alpha = 0.3f), Offset(0f, 0f), Size(size.width * frac, h))
            },
    ) {
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            TrackPager(
                previous = previous, current = track, next = next,
                onPrevious = onSkipBack, onNext = onSkipNext,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onOpen),
            ) { t, offset ->
                Row(Modifier.fillMaxSize().padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (t != null) {
                        Artwork(
                            t, RoundedCornerShape(10.dp),
                            Modifier.size(46.dp).then(if (offset == 0) artModifier else Modifier),
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.title, style = ObsidianType.MiniTitle, color = skin.onAccent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(t.artist, style = ObsidianType.MiniSub, color = skin.onAccent.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
            Box(
                Modifier
                    .padding(end = 16.dp)
                    .size(46.dp)
                    .bouncyClick(0.88f) { haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick); onToggle() }
                    .skinBlock(RoundedCornerShape(15.dp)) { onAccent },
                contentAlignment = Alignment.Center,
            ) {
                PlayPauseIcon(isPlaying, size = 26.dp, tint = skin.accent)
            }
        }
    }
}
