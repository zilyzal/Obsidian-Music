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

    var searchOpen by remember { mutableStateOf(false) }
    // The song whose long-press menu is open. The full player handles its own back gesture.
    var menuTrack by remember { mutableStateOf<Track?>(null) }

    BackHandler(enabled = !expanded && !menuOpen && searchOpen) {
        searchOpen = false
        vm.setQuery("")
    }
    BackHandler(enabled = menuTrack != null) { menuTrack = null }

    fun share(t: Track) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, t.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Share ${t.title}"))
    }

    val accent = rememberAccent(state.current)
    val current = state.current
    val onHome = hasAudio && state.library.isNotEmpty()
    var homeTab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(HomeTab.Songs) }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    ProvideSkin(accent) {
    val skin = LocalSkin.current
    SharedTransitionLayout(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize()) {
            SolidBackground(accent, 0.14f, 0.93f)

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
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = skin.accent, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                    }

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

                else -> Column(Modifier.fillMaxSize().padding(top = top + 6.dp)) {
                    TopBar(
                        view = state.view,
                        query = state.query,
                        searchOpen = searchOpen,
                        canShuffle = state.tracks.isNotEmpty(),
                        onOpenViews = { menuOpen = true },
                        onSearchOpenChange = { open ->
                            searchOpen = open
                            if (!open) { vm.setQuery(""); keyboard?.hide() }
                        },
                        onQueryChange = vm::setQuery,
                        onShuffle = vm::shufflePlay,
                    )
                    AnimatedVisibility(
                        visible = !searchOpen,
                        enter = fadeIn(tween(200)) + androidx.compose.animation.expandVertically(spring(dampingRatio = 0.7f, stiffness = 400f)),
                        exit = fadeOut(tween(120)) + androidx.compose.animation.shrinkVertically(tween(160)),
                    ) {
                        Box(Modifier.padding(top = 4.dp, bottom = 6.dp)) { TabStrip(homeTab, onSelect = { homeTab = it }) }
                    }
                    AnimatedVisibility(
                        visible = !searchOpen && homeTab == HomeTab.Songs,
                        enter = fadeIn(tween(200)) + androidx.compose.animation.expandVertically(spring(dampingRatio = 0.7f, stiffness = 400f)),
                        exit = fadeOut(tween(120)) + androidx.compose.animation.shrinkVertically(tween(160)),
                    ) {
                        Box(Modifier.padding(bottom = 6.dp)) { FilterChips(state.view, onSelect = { vm.setView(it) }) }
                    }
                    Box(Modifier.weight(1f)) {
                        LibraryScreen(
                            library = state.library,
                            favorites = state.favorites,
                            stats = state.stats,
                            view = state.view,
                            query = state.query,
                            current = current,
                            isPlaying = state.isPlaying,
                            tab = homeTab,
                            bottomPadding = if (current != null) 96.dp else 0.dp,
                            onPlay = { t ->
                                if (searchOpen) keyboard?.hide()
                                vm.play(t)
                            },
                            onMenu = { menuTrack = it },
                            onBrowseLatest = { vm.setView(LibraryView.LATEST) },
                            onPlayList = { list, start, from -> vm.playList(list, start, from) },
                        )
                    }
                }
            }

            // The list fades into the page colour before it reaches the mini player.
            if (onHome && current != null) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(150.dp)
                        .drawBehind {
                            drawRect(Brush.verticalGradient(0f to Color.Transparent, 0.6f to skin.bg.copy(alpha = 0.92f), 1f to skin.bg))
                        }
                )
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
                                track = t,
                                previous = state.previous,
                                next = state.next,
                                isPlaying = state.isPlaying,
                                positionProvider = { position },
                                durationMs = state.durationMs,
                                onOpen = {
                                    if (searchOpen) keyboard?.hide()
                                    expanded = true
                                },
                                onToggle = vm::togglePlayPause,
                                onSkipNext = vm::next,
                                onSkipBack = vm::skipBack,
                                modifier = Modifier
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                    .padding(bottom = 10.dp),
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

private enum class Stage { None, Mini, Full }
