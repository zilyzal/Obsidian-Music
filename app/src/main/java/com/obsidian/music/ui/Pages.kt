package com.obsidian.music.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.obsidian.music.data.AppSettings
import com.obsidian.music.data.PlayStats
import com.obsidian.music.data.Track
import com.obsidian.music.data.fold

/** Library section header: the sections as big type that scroll sideways. */
@Composable
fun LibraryHeader(tab: HomeTab, tabs: List<HomeTab>, onTab: (HomeTab) -> Unit, modifier: Modifier = Modifier) {
    val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(
        modifier.fillMaxWidth().height(60.dp).padding(horizontal = 20.dp)
            .horizontalScrollRow(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEach { t ->
            TabLabel(t, t == tab) {
                if (t != tab) haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.SegmentTick)
                onTab(t)
            }
        }
    }
}

@Composable
private fun Modifier.horizontalScrollRow(): Modifier = this.horizontalScroll(androidx.compose.foundation.rememberScrollState())

/** Title row used by Playlists and Search: one big word. */
@Composable
fun PageTitle(title: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth().height(60.dp).padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = ObsidianType.Display, color = Obsidian.TextPrimary, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Search field plus matching artists and albums as chips; songs come from the list below. */
@Composable
fun SearchHeader(
    query: String,
    onQuery: (String) -> Unit,
    recents: List<String>,
    onRecent: (String) -> Unit,
    onCommit: (String) -> Unit,
    library: List<Track>,
    onArtist: (String) -> Unit,
    onAlbum: (Track) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Column(Modifier.fillMaxWidth()) {
        PageTitle("Search")
        Row(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth().height(50.dp).skinBlock(RoundedCornerShape(14.dp)) { container }.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = Obsidian.TextSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) Text("Songs, artists, albums", style = ObsidianType.Body, color = Obsidian.TextTertiary)
                BasicTextField(
                    value = query, onValueChange = onQuery, singleLine = true,
                    textStyle = ObsidianType.Body.copy(color = Obsidian.TextPrimary),
                    cursorBrush = SolidColor(LocalSkin.current.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onCommit(query); keyboard?.hide() }),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
            if (query.isNotEmpty()) IconAction(Icons.Rounded.Close, "Clear", size = 36.dp, iconSize = 20.dp) { onQuery("") }
        }
        Spacer(Modifier.height(12.dp))
        if (query.isBlank()) {
            if (recents.isNotEmpty()) {
                SectionHeader("Recent")
                Spacer(Modifier.height(8.dp))
                LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(recents) { r -> Chip(r) { onRecent(r) } }
                }
            }
        } else {
            val q = fold(query.trim())
            val artists = remember(library, q) { library.map { it.artist }.distinct().filter { fold(it).contains(q) }.take(8) }
            val albums = remember(library, q) { library.distinctBy { it.albumId }.filter { it.album.isNotBlank() && fold(it.album).contains(q) }.take(8) }
            if (artists.isNotEmpty() || albums.isNotEmpty()) {
                LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(artists) { a -> Chip("Artist · $a") { onCommit(query); onArtist(a) } }
                    items(albums, key = { it.albumId }) { t -> Chip("Album · ${t.album}") { onCommit(query); onAlbum(t) } }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** Everything you can change, plus a few numbers about your library. */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    library: List<Track>,
    stats: PlayStats,
    favorites: Int,
    playlists: Int,
    versionName: String,
    onRescan: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    Box(Modifier.fillMaxSize().skinBlock(androidx.compose.ui.graphics.RectangleShape) { bg }) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).verticalScroll(rememberScrollState()).padding(bottom = 48.dp)) {
            Row(Modifier.fillMaxWidth().height(60.dp).padding(start = 8.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                IconAction(Icons.Rounded.ArrowBack, "Back", onClick = onBack)
                Text("Settings", style = ObsidianType.Display, color = Obsidian.TextPrimary)
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                // Library numbers
                val hours = library.sumOf { it.durationMs } / 3_600_000L
                val plays = stats.counts.values.sum()
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Songs", library.size.toString(), Modifier.weight(1f))
                    StatTile("Hours", hours.toString(), Modifier.weight(1f))
                    StatTile("Plays", plays.toString(), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Favourites", favorites.toString(), Modifier.weight(1f))
                    StatTile("Playlists", playlists.toString(), Modifier.weight(1f))
                    StatTile("Artists", library.map { it.artist }.distinct().size.toString(), Modifier.weight(1f))
                }

                SettingsTitle("Appearance")
                Text("Theme", style = ObsidianType.RowSub, color = Obsidian.TextSecondary)
                Spacer(Modifier.height(8.dp))
                Segmented(listOf("Cover", "Midnight"), settings.theme) { v -> onChange { it.copy(theme = v) } }
                Spacer(Modifier.height(8.dp))
                SwitchRow("Lock accent colour", settings.accentLock, "Keep one colour instead of following the cover") { v -> onChange { it.copy(accentLock = v) } }
                Text("Album columns", style = ObsidianType.RowSub, color = Obsidian.TextSecondary, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(8.dp))
                Segmented(listOf("2", "3"), settings.albumColumns - 2) { v -> onChange { it.copy(albumColumns = v + 2) } }
                Spacer(Modifier.height(8.dp))
                SwitchRow("Compact rows", settings.denseRows) { v -> onChange { it.copy(denseRows = v) } }

                SettingsTitle("Home shelves")
                SwitchRow("Continue", settings.shelfContinue) { v -> onChange { it.copy(shelfContinue = v) } }
                SwitchRow("Recently added", settings.shelfRecent) { v -> onChange { it.copy(shelfRecent = v) } }
                SwitchRow("Favourites", settings.shelfFavorites) { v -> onChange { it.copy(shelfFavorites = v) } }
                SwitchRow("Playlists", settings.shelfPlaylists) { v -> onChange { it.copy(shelfPlaylists = v) } }
                SwitchRow("Most played", settings.shelfMostPlayed) { v -> onChange { it.copy(shelfMostPlayed = v) } }
                SwitchRow("Rediscover", settings.shelfRediscover, "Songs you haven't played for two months") { v -> onChange { it.copy(shelfRediscover = v) } }

                SettingsTitle("Feel")
                SwitchRow("Haptics", settings.haptics) { v -> onChange { it.copy(haptics = v) } }
                SwitchRow("Reduce motion", settings.reducedMotion, "Skips entrance animations") { v -> onChange { it.copy(reducedMotion = v) } }

                SettingsTitle("Library")
                Text("Hide songs shorter than", style = ObsidianType.RowSub, color = Obsidian.TextSecondary)
                Spacer(Modifier.height(8.dp))
                val mins = listOf(0, 30, 60, 120)
                Segmented(listOf("Off", "30 s", "1 min", "2 min"), mins.indexOf(settings.minSeconds).coerceAtLeast(1)) { i -> onChange { it.copy(minSeconds = mins[i]) } }
                Spacer(Modifier.height(12.dp))
                BlockButton("Scan library again", null, Modifier.fillMaxWidth(), bright = false, onClick = onRescan)

                SettingsTitle("About")
                Text("Obsidian Music $versionName", style = ObsidianType.Body, color = Obsidian.TextPrimary)
                Text("Plays only what is on your phone. No account, no network.", style = ObsidianType.RowSub, color = Obsidian.TextSecondary, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun SettingsTitle(text: String) {
    Text(text, style = ObsidianType.CardTitle, color = Obsidian.TextPrimary, modifier = Modifier.padding(top = 28.dp, bottom = 10.dp))
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.skinBlock(RoundedCornerShape(14.dp)) { container }.padding(14.dp)) {
        Text(value, style = ObsidianType.Display.copy(fontSize = 26.sp, lineHeight = 30.sp), color = Obsidian.TextPrimary, maxLines = 1)
        Text(label, style = ObsidianType.Caption, color = Obsidian.TextSecondary, maxLines = 1)
    }
}
