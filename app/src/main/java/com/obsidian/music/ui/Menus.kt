package com.obsidian.music.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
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
    LibraryView.NEVER -> Icons.Rounded.Album
}

/** Picks how the Songs tab is arranged or filtered. */
@Composable
fun ViewSheet(visible: Boolean, selected: LibraryView, onSelect: (LibraryView) -> Unit, onDismiss: () -> Unit) {
    BottomSheet(visible, onDismiss, title = "Songs view", subtitle = "Choose how your songs are arranged") {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            LibraryView.values().forEachIndexed { i, v -> SheetRow(v.label, v.icon(), selected = v == selected, index = i) { onSelect(v) } }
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
    onAddToPlaylist: (Track) -> Unit = {},
    onGoAlbum: (Track) -> Unit = {},
    onGoArtist: (Track) -> Unit = {},
    onInfo: (Track) -> Unit = {},
    /** Set when the menu was opened inside a playlist. */
    onRemoveFromPlaylist: ((Track) -> Unit)? = null,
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
            Column {
                SheetRow("Play next", Icons.Rounded.PlaylistPlay, index = 0) { act(onPlayNext) }
                SheetRow("Add to queue", Icons.Rounded.PlaylistAdd, index = 1) { act(onQueueEnd) }
                SheetRow(if (shownFav) "Remove from favorites" else "Add to favorites", if (shownFav) Icons.Rounded.Star else Icons.Rounded.StarBorder, index = 2) { act(onFavorite) }
                SheetRow("Add to playlist", Icons.Rounded.PlaylistAdd, index = 3) { haptics.performHapticFeedback(HapticFeedbackType.Confirm); onAddToPlaylist(t) }
                if (onRemoveFromPlaylist != null) SheetRow("Remove from this playlist", Icons.Rounded.RemoveCircleOutline, index = 4) { act(onRemoveFromPlaylist) }
                SheetRow("Go to album", Icons.Rounded.Album, index = 5) { act(onGoAlbum) }
                SheetRow("Go to artist", Icons.Rounded.Person, index = 6) { act(onGoArtist) }
                SheetRow("Song info", Icons.Rounded.Info, index = 7) { act(onInfo) }
                SheetRow("Share", Icons.Rounded.Share, index = 8) { act(onShare) }
            }
        }
    }
}

/** Pick a playlist for [track], or start a new one. */
@Composable
fun PlaylistPicker(
    track: Track?,
    playlists: List<com.obsidian.music.data.Playlist>,
    onPick: (com.obsidian.music.data.Playlist) -> Unit,
    onNew: () -> Unit,
    onDismiss: () -> Unit,
) {
    var shown by remember { mutableStateOf<Track?>(null) }
    if (track != null) shown = track
    BottomSheet(track != null, onDismiss, title = "Add to playlist", subtitle = shown?.title) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            SheetRow("New playlist", Icons.Rounded.Add, index = 0) { onNew() }
            playlists.forEachIndexed { i, p ->
                SheetRow(p.name, Icons.Rounded.PlaylistPlay, index = i + 1) { onPick(p) }
            }
        }
    }
}

/** What you can do with a playlist: play it, rename it, delete it. */
@Composable
fun PlaylistMenu(
    playlist: com.obsidian.music.data.Playlist?,
    onPlay: (com.obsidian.music.data.Playlist) -> Unit,
    onRename: (com.obsidian.music.data.Playlist) -> Unit,
    onDelete: (com.obsidian.music.data.Playlist) -> Unit,
    onDismiss: () -> Unit,
) {
    var shown by remember { mutableStateOf<com.obsidian.music.data.Playlist?>(null) }
    if (playlist != null) shown = playlist
    val p = shown
    BottomSheet(playlist != null, onDismiss, title = p?.name ?: "", subtitle = p?.let { "${it.trackIds.size} songs" }) {
        if (p != null) Column {
            SheetRow("Play", Icons.Rounded.PlayArrow, index = 0) { onPlay(p) }
            SheetRow("Rename", Icons.Rounded.Edit, index = 1) { onRename(p) }
            SheetRow("Delete playlist", Icons.Rounded.Delete, index = 2) { onDelete(p) }
        }
    }
}

/** A text field in a sheet: used to name a new playlist or rename one. */
@Composable
fun NameSheet(visible: Boolean, title: String, initial: String, confirm: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember(visible, initial) { mutableStateOf(initial) }
    val skin = LocalSkin.current
    BottomSheet(visible, onDismiss, title = title) {
        Column(Modifier.imePadding()) {
            val focus = remember { androidx.compose.ui.focus.FocusRequester() }
            androidx.compose.runtime.LaunchedEffect(visible) { if (visible) runCatching { focus.requestFocus() } }
            Row(
                Modifier.fillMaxWidth().height(52.dp).skinBlock(RoundedCornerShape(14.dp)) { containerHigh }.padding(horizontal = 16.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                androidx.compose.foundation.text.BasicTextField(
                    value = text,
                    onValueChange = { text = it.take(60) },
                    singleLine = true,
                    textStyle = ObsidianType.Body.copy(color = Obsidian.TextPrimary),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(skin.accent),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                    keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { if (text.isNotBlank()) onConfirm(text) }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
            Spacer(Modifier.height(14.dp))
            BlockButton(confirm, null, Modifier.fillMaxWidth().graphicsLayer { alpha = if (text.isBlank()) 0.4f else 1f }) { if (text.isNotBlank()) onConfirm(text) }
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** File facts for one song. */
@Composable
fun SongInfoSheet(rows: List<Pair<String, String>>?, onDismiss: () -> Unit) {
    var shown by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    if (rows != null) shown = rows
    BottomSheet(rows != null, onDismiss, title = "Song info") {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 12.dp)) {
            shown.forEachIndexed { i, (k, v) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp).riseIn(i, 10.dp)) {
                    Text(k, style = ObsidianType.Caption, color = Obsidian.TextSecondary, modifier = Modifier.width(84.dp))
                    Text(v, style = ObsidianType.Body, color = Obsidian.TextPrimary, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
