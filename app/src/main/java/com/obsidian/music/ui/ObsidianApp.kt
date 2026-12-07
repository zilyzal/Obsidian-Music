@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.obsidian.music.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.style.TextOverflow
import com.obsidian.music.data.LibraryView
import com.obsidian.music.data.Track
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.obsidian.music.PlayerViewModel

private const val audioPermission = Manifest.permission.READ_MEDIA_AUDIO

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun ObsidianApp(vm: PlayerViewModel) {
    val context = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    var hasAudio by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED)
    }
    // True once Android will no longer show the permission dialog: the only way forward is Settings.
    var blocked by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var position by remember { mutableLongStateOf(0L) }
    val keyboard = LocalSoftwareKeyboardController.current

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        // Re-check the real state: the result map only holds what was requested.
        hasAudio = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        val activity = context.findActivity()
        blocked = !hasAudio && activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(activity, audioPermission)
        if (hasAudio) vm.loadLibrary()
    }

    // Pick up newly added songs whenever the app comes back to the foreground
    // (this also catches the person returning from Settings after allowing access).
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        hasAudio = ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        if (hasAudio) vm.loadLibrary()
    }

    // Remember what was playing whenever the app leaves the screen.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { vm.saveSession() }

    // Position ticks only while a song is playing and the screen is visible.
    LaunchedEffect(state.isPlaying, state.current?.id) {
        position = vm.currentPositionMs()
        if (state.isPlaying) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.trackPosition { position = it }
            }
        }
    }

    var dest by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf(runCatching { Dest.valueOf(context.getSharedPreferences("ui", Context.MODE_PRIVATE).getString("dest", "")!!) }.getOrDefault(Dest.Home))
    }
    LaunchedEffect(dest) {
        context.getSharedPreferences("ui", Context.MODE_PRIVATE).edit().putString("dest", dest.name).apply()
        if (dest != Dest.Search) vm.setQuery("")
    }
    var showSettings by remember { mutableStateOf(false) }
    // The song whose long-press menu is open. The full player handles its own back gesture.
    var menuTrack by remember { mutableStateOf<Track?>(null) }
    // Playlist the long-pressed song was opened in, for "Remove from this playlist".
    var menuPlaylist by remember { mutableStateOf<Long?>(null) }
    var pickTrack by remember { mutableStateOf<Track?>(null) }
    var naming by remember { mutableStateOf<NameTarget?>(null) }
    var playlistMenu by remember { mutableStateOf<com.obsidian.music.data.Playlist?>(null) }
    var jumpAlbum by remember { mutableStateOf<Long?>(null) }
    var jumpArtist by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = !expanded && !menuOpen && !showSettings && dest != Dest.Home) { dest = Dest.Home }
    BackHandler(enabled = menuTrack != null) { menuTrack = null }

    fun share(t: Track) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, t.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share ${t.title}"))
    }

    val cfg = state.settings
    val coverAccent = rememberAccent(state.current)
    val accent = if (cfg.accentLock) Obsidian.Accent else coverAccent
    val current = state.current
    val onHome = hasAudio && state.library.isNotEmpty()
    val tabPrefs = remember { context.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE) }
    var homeTab by androidx.compose.runtime.saveable.rememberSaveable {
        mutableStateOf(runCatching { HomeTab.valueOf(tabPrefs.getString("tab", "")!!) }.getOrDefault(HomeTab.Songs))
    }
    androidx.compose.runtime.LaunchedEffect(homeTab) { tabPrefs.edit().putString("tab", homeTab.name).apply() }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val haptics = LocalHapticFeedback.current
    // The tab bar hides as the list scrolls down and returns as it scrolls up, then settles open or shut.
    val headerHide = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val headerPx = with(androidx.compose.ui.platform.LocalDensity.current) { 60.dp.toPx() }
    val headerScroll = remember(headerPx) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                headerHide.floatValue = (headerHide.floatValue - available.y / headerPx).coerceIn(0f, 1f)
                return androidx.compose.ui.geometry.Offset.Zero
            }
            override suspend fun onPostFling(consumed: androidx.compose.ui.unit.Velocity, available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                androidx.compose.animation.core.animate(headerHide.floatValue, if (headerHide.floatValue > 0.5f) 1f else 0f, animationSpec = MotionSpecs.settle()) { v, _ -> headerHide.floatValue = v }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }
    LaunchedEffect(homeTab, dest) { headerHide.floatValue = 0f }
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dockSpace = DockHeight + navBottom

    val baseHaptics = LocalHapticFeedback.current
    val quietHaptics = remember(baseHaptics, cfg.haptics) {
        if (cfg.haptics) baseHaptics else object : androidx.compose.ui.hapticfeedback.HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {}
        }
    }
    CompositionLocalProvider(LocalHapticFeedback provides quietHaptics, LocalRiseIn provides !cfg.reducedMotion) {
    ProvideSkin(accent, midnight = cfg.theme == 1) {
    val skin = LocalSkin.current
    SharedTransitionLayout(Modifier.fillMaxSize()) {
      CompositionLocalProvider(LocalSharedScope provides this@SharedTransitionLayout) {
        Box(Modifier.fillMaxSize()) {
            SolidBackground(accent, 0.14f, 0.93f, midnight = cfg.theme == 1)

            when {
                !hasAudio -> WelcomeScreen(blocked = blocked) {
                    if (blocked) {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                        )
                    } else {
                        // Notifications are what lets the media notification show on Android 13+.
                        val wanted = buildList {
                            add(audioPermission)
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        permissionLauncher.launch(wanted.toTypedArray())
                    }
                }

                state.loading && state.library.isEmpty() ->
                    SkeletonList(Modifier.padding(top = top + 140.dp))

                // Judge the whole library, so an empty Favorites list still shows the home screen.
                state.library.isEmpty() -> Box(Modifier.fillMaxSize().padding(horizontal = 32.dp), contentAlignment = Alignment.Center) {
                    StateCard(
                        icon = Icons.Rounded.MusicNote,
                        title = "No music yet",
                        body = "Add some songs to your phone and they'll show up here, newest first.",
                        actionLabel = "Scan again",
                        onAction = vm::rescan,
                    )
                }

                else -> {
                    val listBottom = dockSpace + (if (current != null) 84.dp else 8.dp)
                    val hideMod = Modifier
                        .layout { m, c ->
                            val pl = m.measure(c)
                            val hide = headerHide.floatValue
                            layout(pl.width, (pl.height * (1f - hide)).roundToInt()) { pl.place(0, -(pl.height * hide).roundToInt()) }
                        }
                        .graphicsLayer { alpha = 1f - headerHide.floatValue }
                    val common: @Composable (HomeTab, Dp) -> Unit = { tabNow, bottom ->
                        LibraryScreen(
                            library = state.library,
                            favorites = state.favorites,
                            stats = state.stats,
                            view = state.view,
                            query = state.query,
                            current = current,
                            isPlaying = state.isPlaying,
                            tab = tabNow,
                            bottomPadding = bottom,
                            onPlay = { t -> keyboard?.hide(); vm.play(t) },
                            onMenu = { menuTrack = it },
                            onPlayNext = vm::playNext,
                            onOpenViews = { menuOpen = true },
                            onBrowseLatest = { vm.setView(LibraryView.LATEST) },
                            onPlayList = { list, start, from -> vm.playList(list, start, from) },
                            playlists = state.playlists,
                            onNewPlaylist = { naming = NameTarget(null, null) },
                            onPlaylistMenu = { playlistMenu = it },
                            onMenuIn = { t, pid -> haptics.performHapticFeedback(HapticFeedbackType.LongPress); menuPlaylist = pid; menuTrack = t },
                            jumpAlbum = jumpAlbum,
                            jumpArtist = jumpArtist,
                            onJumped = { jumpAlbum = null; jumpArtist = null },
                            albumColumns = cfg.albumColumns,
                            denseRows = cfg.denseRows,
                        )
                    }
                    Column(Modifier.fillMaxSize().padding(top = top).nestedScroll(headerScroll)) {
                        when (dest) {
                            Dest.Home -> HomeScreen(
                                library = state.library,
                                favorites = state.favorites,
                                stats = state.stats,
                                playlists = state.playlists,
                                settings = cfg,
                                current = current,
                                positionProvider = { position },
                                durationMs = state.durationMs,
                                bottomPadding = listBottom,
                                onPlayList = { list, start, from -> vm.playList(list, start, from) },
                                onShuffleAll = {
                                    val list = state.library.shuffled()
                                    if (list.isNotEmpty()) vm.playList(list, list.first(), "Shuffle all")
                                },
                                onOpenPlayer = { expanded = true },
                                onOpenPlaylist = { dest = Dest.Playlists },
                                onSettings = { showSettings = true },
                                onSeeAll = { dest = it },
                            )
                            Dest.Library -> {
                                val shown = if (homeTab == HomeTab.Playlists) HomeTab.Songs else homeTab
                                LibraryHeader(
                                    tab = shown,
                                    tabs = listOf(HomeTab.Songs, HomeTab.Albums, HomeTab.Artists, HomeTab.Folders, HomeTab.Genres),
                                    onTab = { homeTab = it },
                                    modifier = hideMod,
                                )
                                Box(Modifier.weight(1f)) { common(shown, listBottom) }
                            }
                            Dest.Search -> {
                                SearchHeader(
                                    query = state.query,
                                    onQuery = vm::setQuery,
                                    recents = state.recents,
                                    onRecent = vm::setQuery,
                                    onCommit = vm::commitSearch,
                                    library = state.library,
                                    onArtist = { a -> vm.commitSearch(state.query); vm.setQuery(""); homeTab = HomeTab.Artists; jumpArtist = a; dest = Dest.Library },
                                    onAlbum = { t -> vm.commitSearch(state.query); vm.setQuery(""); homeTab = HomeTab.Albums; jumpAlbum = t.albumId; dest = Dest.Library },
                                )
                                Box(Modifier.weight(1f)) { common(HomeTab.Songs, listBottom) }
                            }
                            Dest.Playlists -> {
                                PageTitle("Playlists", hideMod)
                                Box(Modifier.weight(1f)) { common(HomeTab.Playlists, listBottom) }
                            }
                        }
                    }
                }
            }

            if (hasAudio && state.library.isNotEmpty() && !expanded) {
                Dock(dest, { d -> if (d != Dest.Search) keyboard?.hide(); dest = d }, Modifier.align(Alignment.BottomCenter))
            }

            // Mini player <-> full player. The cover flies between the two.
            val stage = when {
                current == null || !hasAudio -> Stage.None
                expanded -> Stage.Full
                else -> Stage.Mini
            }
            AnimatedContent(
                targetState = stage,
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.BottomCenter,
                transitionSpec = {
                    when {
                        targetState == Stage.Full ->
                            (fadeIn(tween(200)) + slideInVertically(spring(dampingRatio = 0.88f, stiffness = 380f)) { it / 6 }) togetherWith
                                fadeOut(tween(140))
                        initialState == Stage.Full ->
                            fadeIn(tween(200, delayMillis = 60)) togetherWith
                                (fadeOut(tween(180)) + slideOutVertically(tween(240)) { it / 6 })
                        else ->
                            (slideInVertically(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) { it } + fadeIn(tween(180))) togetherWith
                                (slideOutVertically(tween(200)) { it } + fadeOut(tween(140)))
                    }
                },
                label = "playerStage",
            ) { s ->
                val t = current
                if (t == null || s == Stage.None) {
                    Box(Modifier)
                } else {
                    val art = Modifier.sharedElement(
                        sharedContentState = rememberSharedContentState(key = "cover"),
                        animatedVisibilityScope = this@AnimatedContent,
                        boundsTransform = { _, _ -> spring(dampingRatio = 0.85f, stiffness = 320f) },
                    )
                    if (s == Stage.Mini) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                            MiniPlayer(
                                navInset = false,
                                modifier = Modifier.padding(bottom = dockSpace),
                                track = t,
                                previous = state.previous,
                                next = state.next,
                                isPlaying = state.isPlaying,
                                positionProvider = { position },
                                durationMs = state.durationMs,
                                onOpen = {
                                    keyboard?.hide()
                                    expanded = true
                                },
                                onToggle = vm::togglePlayPause,
                                onSkipNext = vm::next,
                                onSkipBack = vm::skipBack,
                                artModifier = art,
                            )
                        }
                    } else {
                        NowPlaying(
                            track = t,
                            previous = state.previous,
                            next = state.next,
                            isPlaying = state.isPlaying,
                            shuffle = state.shuffle,
                            repeatOne = state.repeatOne,
                            favorite = t.id in state.favorites,
                            accent = accent,
                            playingFrom = state.playingFrom ?: "Your music",
                            durationMs = state.durationMs,
                            positionProvider = { position },
                            upNext = state.upNext,
                            sleepAtMs = state.sleepAtMs,
                            sleepAfterSong = state.sleepAfterSong,
                            onSeek = { ms -> vm.seekTo(ms); position = ms },
                            onToggle = vm::togglePlayPause,
                            onNext = vm::next,
                            onPrevious = vm::previous,
                            onSkipNext = vm::next,
                            onSkipBack = vm::skipBack,
                            onShuffle = vm::toggleShuffle,
                            onRepeat = vm::toggleRepeatOne,
                            onFavorite = { vm.toggleFavorite(t) },
                            onJumpTo = vm::jumpTo,
                            onSleep = vm::setSleepTimer,
                            onSleepAfterSong = vm::setSleepAfterSong,
                            onClose = { expanded = false },
                            speed = state.speed,
                            onSpeed = vm::cycleSpeed,
                            fx = state.fx,
                            onEqEnabled = vm::setEqEnabled,
                            onSkipSilence = vm::setSkipSilence,
                            onEqLevels = vm::setEqLevels,
                            onSpeedSet = vm::setSpeed,
                            onClearQueue = vm::clearUpcoming,
                            onShuffleQueue = vm::shuffleUpcoming,
                            onSaveQueue = { vm.saveQueueAsPlaylist("Queue " + java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault()).format(java.util.Date())) },
                            onRemoveQueued = vm::removeFromQueue,
                            onQueuedToTop = vm::moveToTop,
                            onArtist = {
                                expanded = false
                                vm.setQuery("")
                                homeTab = HomeTab.Artists
                                jumpArtist = t.artist
                                dest = Dest.Library
                            },
                            artModifier = art,
                        )
                    }
                }
            }

            ViewSheet(
                visible = menuOpen && onHome,
                selected = state.view,
                onSelect = { v -> menuOpen = false; vm.setView(v) },
                onDismiss = { menuOpen = false },
            )

            TrackSheet(
                track = menuTrack,
                favorite = menuTrack?.let { it.id in state.favorites } ?: false,
                onPlayNext = vm::playNext,
                onQueueEnd = vm::addToQueue,
                onFavorite = vm::toggleFavorite,
                onShare = ::share,
                onDismiss = { menuTrack = null },
                onAddToPlaylist = { t -> menuTrack = null; pickTrack = t },
                onGoAlbum = { t ->
                    vm.setQuery(""); keyboard?.hide()
                    homeTab = HomeTab.Albums; jumpAlbum = t.albumId; dest = Dest.Library
                },
                onInfo = vm::showInfo,
                onGoArtist = { t ->
                    vm.setQuery(""); keyboard?.hide()
                    homeTab = HomeTab.Artists; jumpArtist = t.artist; dest = Dest.Library
                },
                onRemoveFromPlaylist = menuPlaylist?.let { pid -> { t: Track -> vm.removeFromPlaylist(pid, t) } },
            )

            SongInfoSheet(state.info, onDismiss = vm::hideInfo)

            androidx.compose.animation.AnimatedVisibility(
                visible = showSettings,
                enter = slideInVertically(tween(260)) { it / 8 } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(200)) { it / 8 } + fadeOut(tween(160)),
            ) {
                SettingsScreen(
                    settings = cfg,
                    onChange = vm::updateSettings,
                    library = state.library,
                    stats = state.stats,
                    favorites = state.favorites.size,
                    playlists = state.playlists.size,
                    versionName = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "",
                    onRescan = vm::rescan,
                    onBack = { showSettings = false },
                )
            }

            PlaylistPicker(
                track = pickTrack,
                playlists = state.playlists,
                onPick = { pl -> pickTrack?.let { vm.addToPlaylist(pl.id, it) }; pickTrack = null },
                onNew = { naming = NameTarget(null, pickTrack); pickTrack = null },
                onDismiss = { pickTrack = null },
            )

            PlaylistMenu(
                playlist = playlistMenu,
                onPlay = { pl ->
                    val list = pl.trackIds.mapNotNull { id -> state.library.firstOrNull { it.id == id } }
                    if (list.isNotEmpty()) vm.playList(list, list.first(), pl.name)
                    playlistMenu = null
                },
                onRename = { pl -> naming = NameTarget(pl, null); playlistMenu = null },
                onDelete = { pl -> vm.deletePlaylist(pl.id); playlistMenu = null },
                onDismiss = { playlistMenu = null },
            )

            val nameTarget = naming
            var lastNaming by remember { mutableStateOf<NameTarget?>(null) }
            if (nameTarget != null) lastNaming = nameTarget
            NameSheet(
                visible = nameTarget != null,
                title = if (lastNaming?.rename != null) "Rename playlist" else "New playlist",
                initial = lastNaming?.rename?.name ?: "",
                confirm = if (lastNaming?.rename != null) "Rename" else "Create",
                onConfirm = { name ->
                    val tgt = naming
                    if (tgt?.rename != null) vm.renamePlaylist(tgt.rename.id, name) else vm.createPlaylist(name, tgt?.firstTrack)
                    keyboard?.hide()
                    naming = null
                },
                onDismiss = { naming = null; keyboard?.hide() },
            )

            // Short confirmation ("Playing next: ...") that drops in from the top.
            val toast = state.toast
            AnimatedVisibility(
                visible = toast != null,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = top + 64.dp),
                enter = slideInVertically(spring(dampingRatio = 0.6f, stiffness = 380f)) { -it * 2 } + fadeIn(tween(160)),
                exit = slideOutVertically(tween(200)) { -it * 2 } + fadeOut(tween(160)),
            ) {
                var last by remember { mutableStateOf("") }
                if (toast != null) last = toast.text
                Text(
                    last,
                    style = ObsidianType.MiniSub,
                    color = skin.onAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = 40.dp)
                        .skinBlock(CircleShape) { accent }
                        .padding(horizontal = 18.dp, vertical = 11.dp),
                )
            }
        }
      }
    }
    }
    }
}

private enum class Stage { None, Mini, Full }

/** What the name sheet is for: a new playlist (optionally starting with [firstTrack]) or renaming [rename]. */
private data class NameTarget(val rename: com.obsidian.music.data.Playlist?, val firstTrack: Track?)
