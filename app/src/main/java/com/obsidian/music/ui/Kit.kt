package com.obsidian.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import kotlinx.coroutines.launch
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A flat colour block. The colour is read while drawing, so a song change repaints the block
 * without recomposing whatever is inside it.
 */
@Composable
fun Modifier.skinBlock(shape: Shape, color: Skin.() -> Color): Modifier {
    val skin = LocalSkin.current
    return drawBehind { drawOutline(shape.createOutline(size, layoutDirection, this), skin.color()) }
}

/** Round icon button. [bright] paints it in the accent block, otherwise a raised container. */
@Composable
fun RoundButton(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    bright: Boolean = false,
    alt: Boolean = false,
    onClick: () -> Unit,
) {
    val skin = LocalSkin.current
    // Round button on a dark scrim, for use over cover art.
    Box(
        modifier
            .size(size)
            .bouncyClick(0.86f, onClick)
            .skinBlock(CircleShape) { if (bright) (if (alt) accent2 else accent) else Color.Black.copy(alpha = 0.38f) },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon, description,
            tint = if (bright) skin.onAccent else Color.White,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

/** A bare icon: no container. [on] tints it with the accent. */
@Composable
fun IconAction(
    icon: ImageVector,
    description: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 26.dp,
    on: Boolean = false,
    onClick: () -> Unit,
) {
    val skin = LocalSkin.current
    Box(modifier.size(size).bouncyClick(0.82f, onClick), contentAlignment = Alignment.Center) {
        Icon(icon, description, tint = if (on) skin.accent else Obsidian.TextPrimary, modifier = Modifier.size(iconSize))
    }
}

/** Wide button: bright (accent) or raised. */
@Composable
fun BlockButton(
    label: String,
    icon: ImageVector?,
    modifier: Modifier = Modifier,
    bright: Boolean = true,
    alt: Boolean = false,
    onClick: () -> Unit,
) {
    val skin = LocalSkin.current
    // Not bright means tonal: raised container, accent ink.
    val ink = if (bright) skin.onAccent else skin.accent
    Row(
        modifier
            .height(52.dp)
            .bouncyClick(0.96f, onClick)
            .skinBlock(RoundedCornerShape(14.dp)) { if (bright) (if (alt) accent2 else accent) else containerHigh },
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = ink, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label, style = ObsidianType.ButtonLarge, color = ink)
    }
}

/** Play/pause glyph that pops between its two shapes. */
@Composable
fun PlayPauseIcon(isPlaying: Boolean, modifier: Modifier = Modifier, size: Dp = 32.dp, tint: Color = Obsidian.TextPrimary) {
    AnimatedContent(
        targetState = isPlaying,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(120)) + scaleIn(spring(dampingRatio = 0.5f, stiffness = 520f), initialScale = 0.3f)) togetherWith
                (fadeOut(tween(80)) + scaleOut(tween(100), targetScale = 0.3f))
        },
        label = "playPause",
    ) { playing ->
        Icon(
            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (playing) "Pause" else "Play",
            tint = tint,
            modifier = Modifier.size(size),
        )
    }
}

/** A modal bottom sheet on a solid block: dim scrim, springs up, closes on scrim tap or back. */
@Composable
fun BottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(enabled = visible, onBack = onDismiss)
    val drag = remember { androidx.compose.animation.core.Animatable(0f) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    val dismissPx = with(androidx.compose.ui.platform.LocalDensity.current) { 110.dp.toPx() }
    androidx.compose.runtime.LaunchedEffect(visible) { if (visible) drag.snapTo(0f) }
    val dragState = androidx.compose.foundation.gestures.rememberDraggableState { d ->
        scope.launch { drag.snapTo((drag.value + d).coerceAtLeast(0f)) }
    }
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(tween(160)), exit = fadeOut(tween(140))) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Obsidian.Scrim.copy(alpha = 0.6f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
            )
        }
        AnimatedVisibility(
            visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.8f, stiffness = 380f)) { it },
            exit = slideOutVertically(tween(200)) { it },
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationY = drag.value }
                    .skinBlock(RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)) { container }
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 18.dp),
            ) {
                // The header is the drag handle: a fling or a long enough pull closes the sheet.
                Column(
                    Modifier
                        .fillMaxWidth()
                        .draggable(
                            state = dragState,
                            orientation = androidx.compose.foundation.gestures.Orientation.Vertical,
                            onDragStopped = { v ->
                                if (v > 1100f || drag.value > dismissPx) {
                                    haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.GestureEnd)
                                    onDismiss()
                                } else {
                                    drag.animateTo(0f, MotionSpecs.settle())
                                }
                            },
                        ),
                ) {
                    Box(
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 38.dp, height = 5.dp)
                            .background(Color.White.copy(alpha = 0.25f), CircleShape)
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(title, style = ObsidianType.CardTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (subtitle != null) {
                        Text(subtitle, style = ObsidianType.Caption, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(14.dp))
                }
                content()
            }
        }
    }
}

/** One tappable row inside a sheet: plain, with the accent and a check mark when selected. */
@Composable
fun SheetRow(
    label: String,
    icon: ImageVector?,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    index: Int = 0,
    onClick: () -> Unit,
) {
    val skin = LocalSkin.current
    val ink = if (selected) skin.accent else Obsidian.TextPrimary
    Row(
        modifier
            .fillMaxWidth()
            .riseIn(index, 14.dp)
            .bouncyClick(0.98f, onClick)
            .padding(horizontal = 4.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = ink, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(16.dp))
        }
        Text(label, style = ObsidianType.RowTitle, color = ink, modifier = Modifier.weight(1f))
        if (selected) Icon(androidx.compose.material.icons.Icons.Rounded.Check, null, tint = skin.accent, modifier = Modifier.size(22.dp))
    }
}

/** Centered empty or error state. */
@Composable
fun StateCard(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().riseIn(0, 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(76.dp).skinBlock(RoundedCornerShape(22.dp)) { accent },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = LocalSkin.current.onAccent, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(title, style = ObsidianType.CardTitle, color = Obsidian.TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(body, style = ObsidianType.BodySmall, color = Obsidian.TextSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            BlockButton(actionLabel, null, Modifier.width(200.dp), onClick = onAction)
        }
    }
}

/** Placeholder rows shown while the library loads. One shared pulse, read while drawing. */
@Composable
fun SkeletonList(modifier: Modifier = Modifier) {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "skeleton")
    val pulse = t.animateFloat(
        0.45f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(tween(800), androidx.compose.animation.core.RepeatMode.Reverse),
        label = "pulse",
    )
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp)) {
        repeat(8) { i ->
            Row(
                Modifier.fillMaxWidth().height(54.dp).graphicsLayer { alpha = pulse.value * (1f - i * 0.07f) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(54.dp).skinBlock(RoundedCornerShape(18.dp)) { container })
                Spacer(Modifier.width(14.dp))
                Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.width((150 + (i * 37) % 90).dp).height(14.dp).skinBlock(CircleShape) { container })
                    Box(Modifier.width((90 + (i * 53) % 70).dp).height(11.dp).skinBlock(CircleShape) { container })
                }
            }
        }
    }
}
