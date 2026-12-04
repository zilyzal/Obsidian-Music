package com.obsidian.music.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.obsidian.music.data.Track

/**
 * Glass sheet for a long-pressed song: play it next, queue it, star it or share it.
 * It refracts the home list behind it, so it needs [LocalGlassBackdrop] to be set.
 */
@Composable
fun TrackMenu(
    track: Track?,
    favorite: Boolean,
    accent: Color,
    onPlayNext: (Track) -> Unit,
    onQueueEnd: (Track) -> Unit,
    onFavorite: (Track) -> Unit,
    onShare: (Track) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Keep showing the last song while the sheet slides away.
    var shown by remember { mutableStateOf<Track?>(null) }
    var shownFavorite by remember { mutableStateOf(false) }
    if (track != null) {
        shown = track
        shownFavorite = favorite
    }
    val haptics = LocalHapticFeedback.current

    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(visible = track != null, enter = fadeIn(tween(180)), exit = fadeOut(tween(160))) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Obsidian.Scrim.copy(alpha = 0.55f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onDismiss() }
            )
        }
        AnimatedVisibility(
            visible = track != null,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(spring(dampingRatio = 0.78f, stiffness = 340f)) { it } + fadeIn(tween(120)),
            exit = slideOutVertically(spring(dampingRatio = 1f, stiffness = 500f)) { it } + fadeOut(tween(180, delayMillis = 40)),
        ) {
            val t = shown ?: return@AnimatedVisibility
            fun act(block: (Track) -> Unit) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                block(t)
                onDismiss()
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(10.dp)
                    .liquidGlass(RoundedCornerShape(34.dp), GlassStyle.Sheet, tint = accent, tintAlpha = 0.08f)
                    // Taps inside the sheet must not reach the scrim behind it.
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 38.dp, height = 5.dp)
                        .background(Color.White.copy(alpha = 0.28f), CircleShape)
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.padding(start = 6.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Artwork(t, RoundedCornerShape(14.dp), Modifier.size(48.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t.title, style = ObsidianType.MiniTitle, color = Obsidian.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(t.artist, style = ObsidianType.MiniSub, color = Obsidian.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                MenuAction(Icons.Rounded.SkipNext, "Play next", accent, 0) { act(onPlayNext) }
                MenuAction(Icons.AutoMirrored.Rounded.PlaylistAdd, "Add to queue", accent, 1) { act(onQueueEnd) }
                MenuAction(
                    if (shownFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    if (shownFavorite) "Remove from favorites" else "Add to favorites",
                    accent,
                    2,
                ) { act(onFavorite) }
                MenuAction(Icons.Rounded.Share, "Share", accent, 3) { act(onShare) }
            }
        }
    }
}

@Composable
private fun MenuAction(icon: ImageVector, label: String, accent: Color, index: Int, onClick: () -> Unit) {
    val rise = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(120L + index * 55L)
        rise.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 300f))
    }
    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = rise.value.coerceIn(0f, 1f)
                translationY = (1f - rise.value) * 46.dp.toPx()
            }
            .bouncyClick(0.96f, onClick)
            .frostRow(RoundedCornerShape(22.dp), selected = false, accent = accent)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(Brush.linearGradient(listOf(accent, iris(accent)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(14.dp))
        Text(label, style = ObsidianType.RowTitle, color = Obsidian.TextPrimary)
    }
}
