package com.obsidian.music

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.obsidian.music.data.LibraryView
import com.obsidian.music.data.PlayStats
import com.obsidian.music.data.Track
import com.obsidian.music.ui.*
import org.junit.Rule
import org.junit.Test

class ShotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_5)

    private val names = listOf(
        "Midnight City" to "M83", "Genesis" to "Grimes", "Blinding Lights" to "The Weeknd", "Nights" to "Frank Ocean",
        "Cool Down" to "Tame Impala", "Redbone" to "Childish Gambino", "Heat Waves" to "Glass Animals", "Electric Feel" to "MGMT",
        "Dreams" to "Fleetwood Mac", "Sunset Lover" to "Petit Biscuit", "Intro" to "The xx", "Pink + White" to "Frank Ocean",
        "Space Song" to "Beach House", "Pursuit of Happiness" to "Kid Cudi", "Do I Wanna Know?" to "Arctic Monkeys",
    )
    private val tracks = names.mapIndexed { i, (t, a) ->
        Track(i + 1L, t, a, "Album ${i / 3}", i / 3L, 180_000L + i * 7_000L, 1_700_000_000L - i, Uri.parse("content://x/$i"))
    }
    private val accent = Color(0xFFB07CFF)

    private val warm = Color(0xFFFF8A4C)
    private val teal = Color(0xFF38D6C4)

    @Test fun library() = paparazzi.snapshot {
        androidx.compose.runtime.CompositionLocalProvider(LocalRiseIn provides false) { ObsidianTheme { ProvideSkin(warm) {
            Box(Modifier.fillMaxSize()) {
                SolidBackground(warm, 0.14f, 0.93f)
                Column(Modifier.fillMaxSize().padding(top = 28.dp)) {
                    TopBar(HomeTab.Songs, {}, "", false, {}, {})
                                        Box(Modifier.weight(1f)) {
                        LibraryScreen(tracks, emptySet(), PlayStats(), LibraryView.LATEST, "", tracks[2], true, HomeTab.Songs, 96.dp, {}, {}, {}, {}, {}, { _, _, _ -> })
                    }
                }
                Box(Modifier.fillMaxSize().padding(bottom = 0.dp), contentAlignment = androidx.compose.ui.Alignment.BottomCenter) {
                    MiniPlayer(tracks[2], tracks[1], tracks[3], true, { 70_000L }, tracks[2].durationMs, {}, {}, {}, {})
                }
            }
        } } }
    }

    @Test fun playlists() = paparazzi.snapshot {
        androidx.compose.runtime.CompositionLocalProvider(LocalRiseIn provides false) { ObsidianTheme { ProvideSkin(accent) {
            Box(Modifier.fillMaxSize()) {
                SolidBackground(accent, 0.14f, 0.93f)
                Column(Modifier.fillMaxSize().padding(top = 28.dp)) {
                    TopBar(HomeTab.Playlists, {}, "", false, {}, {})
                    Box(Modifier.weight(1f)) {
                        LibraryScreen(
                            tracks, emptySet(), PlayStats(), LibraryView.LATEST, "", null, false, HomeTab.Playlists, 0.dp, {}, {}, {}, {}, {}, { _, _, _ -> },
                            playlists = listOf(
                                com.obsidian.music.data.Playlist(1, "Night drive", tracks.take(4).map { it.id }),
                                com.obsidian.music.data.Playlist(2, "Gym", tracks.drop(2).take(3).map { it.id }),
                                com.obsidian.music.data.Playlist(3, "Empty one", emptyList()),
                            ),
                        )
                    }
                }
            }
        } } }
    }

    @Test fun albums() = paparazzi.snapshot {
        androidx.compose.runtime.CompositionLocalProvider(LocalRiseIn provides false) { ObsidianTheme { ProvideSkin(accent) {
            Box(Modifier.fillMaxSize()) {
                SolidBackground(accent, 0.14f, 0.93f)
                Column(Modifier.fillMaxSize().padding(top = 28.dp)) {
                    TopBar(HomeTab.Albums, {}, "", false, {}, {})
                                        Box(Modifier.weight(1f)) {
                        LibraryScreen(tracks, emptySet(), PlayStats(), LibraryView.LATEST, "", null, false, HomeTab.Albums, 0.dp, {}, {}, {}, {}, {}, { _, _, _ -> })
                    }
                }
            }
        } } }
    }

    @Test fun player() = paparazzi.snapshot {
        androidx.compose.runtime.CompositionLocalProvider(LocalRiseIn provides false) { ObsidianTheme { ProvideSkin(teal) {
            NowPlaying(
                track = tracks[2], previous = tracks[1], next = tracks[3], isPlaying = true, shuffle = true, repeatOne = false,
                favorite = true, accent = teal, playingFrom = "Latest", durationMs = tracks[2].durationMs,
                positionProvider = { 70_000L }, upNext = emptyList(), sleepAtMs = null, sleepAfterSong = false,
                onSeek = {}, onToggle = {}, onNext = {}, onPrevious = {}, onSkipNext = {}, onSkipBack = {},
                onShuffle = {}, onRepeat = {}, onFavorite = {}, onJumpTo = {}, onSleep = {}, onSleepAfterSong = {}, onClose = {},
            )
        } } }
    }

    @Test fun welcome() = paparazzi.snapshot {
        androidx.compose.runtime.CompositionLocalProvider(LocalRiseIn provides false) { ObsidianTheme { ProvideSkin(accent) { Box(Modifier.fillMaxSize()) { SolidBackground(accent, 0.5f, 0.3f); WelcomeScreen(false) {} } } } }
    }
}
