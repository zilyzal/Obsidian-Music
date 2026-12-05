package com.obsidian.music.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SortByAlpha
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Update
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.obsidian.music.data.LibraryView
import com.obsidian.music.data.Track

internal fun LibraryView.icon(): ImageVector = when (this) {
    LibraryView.LATEST -> Icons.Rounded.Schedule
    LibraryView.FAVORITES -> Icons.Rounded.Star
    LibraryView.RECENT -> Icons.Rounded.History
    LibraryView.MOST_PLAYED -> Icons.Rounded.TrendingUp
    LibraryView.AZ -> Icons.Rounded.SortByAlpha
    LibraryView.OLDEST -> Icons.Rounded.Update
    LibraryView.LONGEST -> Icons.Rounded.Timer
}

/** Picks how the Songs tab is arranged or filtered. */
@Composable
fun ViewSheet(visible: Boolean, selected: LibraryView, onSelect: (LibraryView) -> Unit, onDismiss: () -> Unit) {
    BottomSheet(visible, onDismiss, title = "Songs view", subtitle = "Choose how your songs are arranged") {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            LibraryView.values().forEach { v -> SheetRow(v.label, v.icon(), selected = v == selected) { onSelect(v) } }
        }
    }
}

/** Long-press menu for a song. */
@Composable
fun TrackSheet(
    track: Track?,
    favorite: Boolean,
    onPlayNext: (Track) -> Unit,
    onQueueEnd: (Track) -> Unit,
    onFavorite: (Track) -> Unit,
    onShare: (Track) -> Unit,
    onDismiss: () -> Unit,
) {
    // Keep showing the last song while the sheet slides away.
    var shown by remember { mutableStateOf<Track?>(null) }
    var shownFav by remember { mutableStateOf(false) }
    if (track != null) { shown = track; shownFav = favorite }
    val haptics = LocalHapticFeedback.current
    val t = shown
    BottomSheet(track != null, onDismiss, title = t?.title ?: "", subtitle = t?.artist) {
        if (t != null) {
            fun act(block: (Track) -> Unit) {
                haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                block(t)
                onDismiss()
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SheetRow("Play next", Icons.Rounded.PlaylistPlay) { act(onPlayNext) }
                SheetRow("Add to queue", Icons.Rounded.PlaylistAdd) { act(onQueueEnd) }
                SheetRow(if (shownFav) "Remove from favorites" else "Add to favorites", if (shownFav) Icons.Rounded.Star else Icons.Rounded.StarBorder) { act(onFavorite) }
                SheetRow("Share", Icons.Rounded.Share) { act(onShare) }
            }
        }
    }
}
