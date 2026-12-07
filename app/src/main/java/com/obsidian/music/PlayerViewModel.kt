package com.obsidian.music

import android.app.Application
import android.content.ComponentName
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.obsidian.music.data.FavoritesStore
import com.obsidian.music.data.LibraryView
import com.obsidian.music.data.MusicRepository
import com.obsidian.music.data.PlayStats
import com.obsidian.music.data.Playlist
import com.obsidian.music.data.PlaylistStore
import com.obsidian.music.data.AppSettings
import com.obsidian.music.data.SettingsStore
import com.obsidian.music.data.PlayStatsStore
import com.obsidian.music.data.SavedSession
import com.obsidian.music.data.SessionStore
import com.obsidian.music.data.Track
import com.obsidian.music.data.arranged
import com.obsidian.music.data.matching
import com.obsidian.music.playback.PlaybackService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Equalizer and skip-silence as reported by the service. */
data class Fx(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val skip: Boolean = false,
    val min: Int = -1500,
    val max: Int = 1500,
    val freqs: List<Int> = emptyList(),
    val levels: List<Int> = emptyList(),
)

data class PlayerUiState(
    val loading: Boolean = true,
    /** Every song on the phone, newest first. */
    val library: List<Track> = emptyList(),
    /** What the home list shows: the library arranged by [view]. */
    val tracks: List<Track> = emptyList(),
    val view: LibraryView = LibraryView.LATEST,
    val favorites: Set<Long> = emptySet(),
    val playlists: List<Playlist> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val recents: List<String> = emptyList(),
    /** Playback speed, 1.0 is normal. */
    val speed: Float = 1f,
    val fx: Fx = Fx(),
    val info: List<Pair<String, String>>? = null,
    val stats: PlayStats = PlayStats(),
    val current: Track? = null,
    val isPlaying: Boolean = false,
    val shuffle: Boolean = false,
    val durationMs: Long = 0L,
    /** Name of the view the queue was started from ("Latest", "Favorites", ...), shown in the player. */
    val playingFrom: String? = null,
    /** Live search text; blank shows the whole view. */
    val query: String = "",
    /** True while the current song loops instead of the whole queue. */
    val repeatOne: Boolean = false,
    /** The next songs in play order (shuffle-aware), for the Up Next sheet. */
    val upNext: List<QueueEntry> = emptyList(),
    /** The songs a swipe left or right would land on, in play order. */
    val previous: Track? = null,
    val next: Track? = null,
    /** Wall-clock time the sleep timer pauses playback, or null. */
    val sleepAtMs: Long? = null,
    /** Pause when the current song ends. */
    val sleepAfterSong: Boolean = false,
    /** A short confirmation shown in a glass toast ("Playing next"), with an id so repeats re-show. */
    val toast: Toast? = null,
) {
    fun arrangedWith(
        library: List<Track> = this.library,
        view: LibraryView = this.view,
        favorites: Set<Long> = this.favorites,
        stats: PlayStats = this.stats,
        query: String = this.query,
    ): PlayerUiState = copy(
        library = library,
        view = view,
        favorites = favorites,
        stats = stats,
        query = query,
        tracks = library.arranged(view, favorites, stats).matching(query),
    )
}

data class QueueEntry(val track: Track, val windowIndex: Int)

data class Toast(val id: Long, val text: String)

class PlayerViewModel(app: Application) : AndroidViewModel(app) {

    private val repository = MusicRepository(app)
    private val favoritesStore = FavoritesStore(app)
    private val statsStore = PlayStatsStore(app)
    private val sessionStore = SessionStore(app)
    private val playlistStore = PlaylistStore(app)
    private val settingsStore = SettingsStore(app)
    private val uiPrefs = app.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        PlayerUiState(favorites = favoritesStore.load(), stats = statsStore.load(), playlists = playlistStore.load(), settings = settingsStore.load(),
            recents = (app.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE).getString("recents", "") ?: "").split('\u001F').filter { it.isNotBlank() },
            view = runCatching { LibraryView.valueOf(uiPrefs.getString("view", "")!!) }.getOrDefault(LibraryView.LATEST))
    )
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    /** Ids of the songs currently queued in the player, in list order. */
    private var queueIds: List<Long> = emptyList()

    /** The exact on-screen list the queue was cut from, so a tap in the same list just seeks. */
    private var queueSource: List<Track>? = null

    /** Songs of the current list that did not fit in the player's window yet; appended as playback nears the end. */
    private var pending: List<Track> = emptyList()

    /** Hands the player a window of [tracks] around [index] and remembers the rest for [refillQueue]. */
    private fun loadQueue(c: Player, tracks: List<Track>, index: Int, positionMs: Long = 0L) {
        val from = (index - WINDOW_BEHIND).coerceAtLeast(0)
        val slice = tracks.subList(from, (from + WINDOW_SIZE).coerceAtMost(tracks.size))
        c.setMediaItems(slice.map(::toMediaItem), index - from, positionMs)
        queueIds = slice.map { it.id }
        pending = tracks.subList(from + slice.size, tracks.size)
    }

    /** Keeps a long list playing: when few songs remain, the next chunk joins the queue. */
    private fun refillQueue(c: Player) {
        if (pending.isEmpty()) return
        if (c.mediaItemCount - c.currentMediaItemIndex > REFILL_AT) return
        val chunk = pending.take(REFILL_CHUNK)
        pending = pending.drop(chunk.size)
        c.addMediaItems(chunk.map(::toMediaItem))
        queueIds = queueIds + chunk.map { it.id }
    }

    /** Library by id, so every player event finds the current song without scanning the list. */
    private var libraryById: Map<Long, Track> = emptyMap()

    private var sleepJob: Job? = null

    /** MediaStore generation of the last scan, so an unchanged library is not queried again. */
    private var lastGeneration = -1L

    private var restored = false
    private var countJob: Job? = null
    private var countedId = -1L

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer(player)
            if (events.containsAny(Player.EVENT_MEDIA_ITEM_TRANSITION, Player.EVENT_IS_PLAYING_CHANGED)) {
                scheduleCount(player)
                saveSession()
            }
        }

        private var errorsInRow = 0

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            // A file that was deleted or is damaged: skip it instead of stopping the music.
            val c = controller ?: return
            if (++errorsInRow > 5 || c.mediaItemCount < 2) return
            c.seekToNextMediaItem()
            c.prepare()
            c.play()
            showToast("Skipped a song that can't be played")
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            errorsInRow = 0
            countedId = -1L
            controller?.let(::refillQueue)

            // "End of song" sleep: the song finished on its own, so stop before the next one plays.
            if (_state.value.sleepAfterSong &&
                (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)
            ) {
                controller?.pause()
                controller?.seekTo(0L)
                _state.update { it.copy(sleepAfterSong = false) }
            }
        }
    }

    init {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(app, token).buildAsync().also { future ->
            future.addListener({
                val c = runCatching { future.get() }.getOrNull() ?: return@addListener
                controller = c
                c.addListener(playerListener)
                restoreSessionIfNeeded()
                syncFromPlayer(c)
                sendFx(Bundle.EMPTY, get = true)
            }, ContextCompat.getMainExecutor(app))
        }
    }

    /** Scans again even if the system says nothing changed. */
    fun rescan() {
        lastGeneration = -1L
        loadLibrary()
    }

    fun loadLibrary() {
        viewModelScope.launch {
            val generation = withContext(Dispatchers.IO) { repository.libraryGeneration() }
            if (generation != -1L && generation == lastGeneration && _state.value.library.isNotEmpty()) return@launch
            // Only show the spinner on first load; refreshes on resume stay silent.
            _state.update { it.copy(loading = it.library.isEmpty()) }
            val library = runCatching { repository.loadTracks(_state.value.settings.minSeconds * 1000L) }.getOrNull()
            if (library == null) {
                // A failed scan keeps whatever is already on screen.
                _state.update { it.copy(loading = false) }
                return@launch
            }
            lastGeneration = generation
            libraryById = library.associateBy { it.id }
            _state.update { it.arrangedWith(library = library).copy(loading = false) }
            restoreSessionIfNeeded()
            controller?.let { syncFromPlayer(it) }
        }
    }

    /** Puts the last queue back, paused, the first time the library and the player are both ready. */
    private fun restoreSessionIfNeeded() {
        val c = controller ?: return
        if (restored || libraryById.isEmpty()) return
        restored = true
        // The service is already playing something (app reopened while music runs): leave it alone.
        if (c.mediaItemCount > 0) return
        val saved = sessionStore.load() ?: return
        val all = saved.ids.mapNotNull { libraryById[it] }
        if (all.isEmpty()) return
        val wantedId = saved.ids.getOrNull(saved.index)
        val found = all.indexOfFirst { it.id == wantedId }
        c.shuffleModeEnabled = saved.shuffle
        c.repeatMode = if (saved.repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_ALL
        loadQueue(c, all, found.coerceAtLeast(0), if (found >= 0) saved.positionMs else 0L)
        queueSource = null
        c.prepare()
        _state.update { it.copy(playingFrom = saved.from) }
    }

    /** Remembers the queue and position; called when playback changes and when the app stops. */
    fun saveSession() {
        val c = controller ?: return
        val count = c.mediaItemCount
        if (count == 0) return
        val ids = ArrayList<Long>(count)
        for (i in 0 until count) c.getMediaItemAt(i).mediaId.toLongOrNull()?.let(ids::add)
        if (ids.isEmpty()) return
        sessionStore.save(
            SavedSession(
                ids = ids,
                index = c.currentMediaItemIndex,
                positionMs = c.currentPosition,
                shuffle = c.shuffleModeEnabled,
                repeatOne = c.repeatMode == Player.REPEAT_MODE_ONE,
                from = _state.value.playingFrom,
            )
        )
    }

    /** A song counts as played once it has been heard for 15 seconds. */
    private fun scheduleCount(p: Player) {
        val id = p.currentMediaItem?.mediaId?.toLongOrNull()
        if (!p.isPlaying || id == null) {
            countJob?.cancel()
            return
        }
        if (id == countedId) return
        countJob?.cancel()
        countJob = viewModelScope.launch {
            delay(15_000L)
            val c = controller ?: return@launch
            if (c.isPlaying && c.currentMediaItem?.mediaId?.toLongOrNull() == id) {
                countedId = id
                val next = statsStore.record(id, _state.value.stats)
                _state.update { it.arrangedWith(stats = next) }
            }
        }
    }

    fun setView(view: LibraryView) {
        uiPrefs.edit().putString("view", view.name).apply()
        _state.update { it.arrangedWith(view = view) }
    }

    fun setQuery(query: String) {
        _state.update { it.arrangedWith(query = query) }
    }

    private fun sourceLabel(s: PlayerUiState): String =
        if (s.query.isNotBlank()) "Search: ${s.query.trim()}" else s.view.label

    fun toggleFavorite(track: Track) {
        _state.update { s ->
            val next = if (track.id in s.favorites) s.favorites - track.id else s.favorites + track.id
            s.arrangedWith(favorites = next)
        }
        favoritesStore.save(_state.value.favorites)
    }

    /** Tap a song: queue the list as shown (Latest, Favorites, ...) and start from that song. */
    fun play(track: Track) {
        val c = controller ?: return
        val tracks = _state.value.tracks
        val index = tracks.indexOfFirst { it.id == track.id }
        if (index < 0) return
        // Reuse the running queue if it was cut from exactly the list on screen and holds this song.
        val local = if (queueSource === tracks && c.mediaItemCount == queueIds.size) queueIds.indexOf(track.id) else -1
        if (local >= 0) {
            c.seekTo(local, 0L)
        } else {
            loadQueue(c, tracks, index)
            queueSource = tracks
        }
        _state.update { it.copy(playingFrom = sourceLabel(it)) }
        c.prepare()
        c.play()
    }

    /** Play an explicit list (an album, an artist, a shuffled mix) starting from [start]. */
    fun playList(tracks: List<Track>, start: Track, from: String) {
        val c = controller ?: return
        val index = tracks.indexOfFirst { it.id == start.id }
        if (index < 0) return
        loadQueue(c, tracks, index)
        queueSource = null
        _state.update { it.copy(playingFrom = from) }
        c.prepare()
        c.play()
    }

    /** Long-press a song: it plays right after the current one (or now, if nothing is queued). */
    fun playNext(track: Track) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            play(track)
            return
        }
        c.addMediaItem(c.currentMediaItemIndex + 1, toMediaItem(track))
        // The queue no longer matches any list on screen; the next tap on a row rebuilds it.
        queueIds = emptyList()
        showToast("Playing next: ${track.title}")
    }

    /** Menu action: append a song to the end of the queue. */
    fun addToQueue(track: Track) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) {
            play(track)
            return
        }
        c.addMediaItem(toMediaItem(track))
        queueIds = emptyList()
        showToast("Added to queue: ${track.title}")
    }

    /** Tap a song in Up Next: jump straight to it. */
    fun jumpTo(entry: QueueEntry) {
        val c = controller ?: return
        if (entry.windowIndex < c.mediaItemCount) {
            c.seekTo(entry.windowIndex, 0L)
            c.play()
        }
    }

    private fun sendFx(args: Bundle, get: Boolean = false) {
        val c = controller ?: return
        val cmd = androidx.media3.session.SessionCommand(if (get) "fx_get" else "fx_set", Bundle.EMPTY)
        val f = c.sendCustomCommand(cmd, args)
        f.addListener({
            val r = runCatching { f.get() }.getOrNull()?.extras ?: return@addListener
            _state.update {
                it.copy(fx = Fx(
                    available = r.getBoolean("available"),
                    enabled = r.getBoolean("enabled"),
                    skip = r.getBoolean("skip"),
                    min = r.getInt("min", -1500),
                    max = r.getInt("max", 1500),
                    freqs = r.getIntArray("freqs")?.toList() ?: emptyList(),
                    levels = r.getIntArray("levels")?.toList() ?: emptyList(),
                ))
            }
        }, ContextCompat.getMainExecutor(getApplication<Application>()))
    }

    fun setEqEnabled(on: Boolean) = sendFx(Bundle().apply { putBoolean("enabled", on) })
    fun setSkipSilence(on: Boolean) = sendFx(Bundle().apply { putBoolean("skip", on) })
    fun setEqLevels(levels: List<Int>) = sendFx(Bundle().apply { putIntArray("levels", levels.toIntArray()) })

    /** Looks up file details for the Song info sheet. */
    fun showInfo(track: Track) {
        viewModelScope.launch {
            val rows = buildList {
                add("Title" to track.title)
                add("Artist" to track.artist)
                if (track.album.isNotBlank()) add("Album" to track.album)
                add("Length" to formatDuration(track.durationMs))
                addAll(repository.info(track))
            }
            _state.update { it.copy(info = rows) }
        }
    }

    fun hideInfo() = _state.update { it.copy(info = null) }

    private fun formatDuration(ms: Long): String {
        val s = ms / 1000
        return "%d:%02d".format(s / 60, s % 60)
    }

    /** Mixes the order of everything queued after the current song. */
    fun shuffleUpcoming() {
        val c = controller ?: return
        val from = c.currentMediaItemIndex + 1
        val n = c.mediaItemCount - from
        if (n < 2) return
        val mixed = List(n) { c.getMediaItemAt(from + it) }.shuffled()
        c.replaceMediaItems(from, c.mediaItemCount, mixed)
        queueIds = emptyList()
        showToast("Shuffled up next")
    }

    /** Removes everything queued after the current song. */
    fun clearUpcoming() {
        val c = controller ?: return
        val from = c.currentMediaItemIndex + 1
        if (from < c.mediaItemCount) c.removeMediaItems(from, c.mediaItemCount)
        pending = emptyList()
        queueIds = emptyList()
        showToast("Cleared up next")
    }

    /** Saves the songs now in the queue as a new playlist. */
    fun saveQueueAsPlaylist(name: String) {
        val ids = _state.value.upNext.map { it.track.id }
        val current = _state.value.current?.id
        val all = (listOfNotNull(current) + ids).distinct()
        if (all.isEmpty()) return
        val id = System.currentTimeMillis()
        val clean = name.trim().ifBlank { "Queue" }
        savePlaylists(_state.value.playlists + Playlist(id, clean, all), "Saved $clean")
    }

    /** Drops an upcoming song from the queue. */
    fun removeFromQueue(entry: QueueEntry) {
        val c = controller ?: return
        if (entry.windowIndex in 0 until c.mediaItemCount && entry.windowIndex != c.currentMediaItemIndex) {
            c.removeMediaItem(entry.windowIndex)
            queueIds = emptyList()
        }
    }

    /** Moves an upcoming song to play right after the current one. */
    fun moveToTop(entry: QueueEntry) {
        val c = controller ?: return
        if (entry.windowIndex in 0 until c.mediaItemCount && entry.windowIndex != c.currentMediaItemIndex) {
            val target = if (entry.windowIndex > c.currentMediaItemIndex) c.currentMediaItemIndex + 1 else c.currentMediaItemIndex
            c.moveMediaItem(entry.windowIndex, target)
            queueIds = emptyList()
            showToast("Playing next: ${entry.track.title}")
        }
    }

    /** Sets playback speed; pitch stays the same. */
    fun setSpeed(speed: Float) {
        controller?.setPlaybackParameters(androidx.media3.common.PlaybackParameters(speed))
        _state.update { it.copy(speed = speed) }
    }

    /** Steps through the speed choices: 1x, 1.25x, 1.5x, 2x, 0.75x, back to 1x. */
    fun cycleSpeed() {
        val steps = listOf(1f, 1.25f, 1.5f, 2f, 0.75f)
        val i = steps.indexOfFirst { kotlin.math.abs(it - _state.value.speed) < 0.01f }
        setSpeed(steps[(i + 1) % steps.size])
    }

    fun toggleRepeatOne() {
        val c = controller ?: return
        c.repeatMode = if (c.repeatMode == Player.REPEAT_MODE_ONE) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_ONE
    }

    /** Pause after [minutes]; 0 cancels. */
    fun setSleepTimer(minutes: Int) {
        sleepJob?.cancel()
        sleepJob = null
        if (minutes <= 0) {
            _state.update { it.copy(sleepAtMs = null, sleepAfterSong = false) }
            return
        }
        val at = System.currentTimeMillis() + minutes * 60_000L
        _state.update { it.copy(sleepAtMs = at, sleepAfterSong = false) }
        sleepJob = viewModelScope.launch {
            delay(minutes * 60_000L - FADE_MS)
            // Fade out over the last few seconds, pause, then restore the volume for next time.
            val c = controller
            if (c != null) {
                val steps = 20
                for (i in 1..steps) { c.volume = 1f - i / steps.toFloat(); delay(FADE_MS / steps) }
                c.pause()
                c.volume = 1f
            }
            _state.update { it.copy(sleepAtMs = null) }
        }
        showToast("Sleep timer: $minutes min")
    }

    fun setSleepAfterSong() {
        sleepJob?.cancel()
        sleepJob = null
        _state.update { it.copy(sleepAtMs = null, sleepAfterSong = true) }
        showToast("Stopping after this song")
    }

    /** Remembers a search the person actually used. */
    fun commitSearch(q: String) {
        val clean = q.trim()
        if (clean.length < 2) return
        val next = (listOf(clean) + _state.value.recents).distinct().take(8)
        uiPrefs.edit().putString("recents", next.joinToString("\u001F")).apply()
        _state.update { it.copy(recents = next) }
    }

    fun clearRecents() {
        uiPrefs.edit().remove("recents").apply()
        _state.update { it.copy(recents = emptyList()) }
    }

    fun updateSettings(change: (AppSettings) -> AppSettings) {
        val old = _state.value.settings
        val next = change(old)
        settingsStore.save(next)
        _state.update { it.copy(settings = next) }
        // The minimum length changes what a scan returns.
        if (next.minSeconds != old.minSeconds) rescan()
    }

    private fun savePlaylists(next: List<Playlist>, text: String? = null) {
        _state.update { it.copy(playlists = next) }
        playlistStore.save(next)
        text?.let(::showToast)
    }

    /** Makes a playlist (optionally starting with [first]) and returns its id. */
    fun createPlaylist(name: String, first: Track? = null): Long {
        val clean = name.trim().take(60).ifBlank { "Playlist" }
        val id = System.currentTimeMillis()
        savePlaylists(
            _state.value.playlists + Playlist(id, clean, listOfNotNull(first?.id)),
            if (first != null) "Added to $clean" else "Created $clean",
        )
        return id
    }

    fun renamePlaylist(id: Long, name: String) {
        val clean = name.trim().take(60)
        if (clean.isEmpty()) return
        savePlaylists(_state.value.playlists.map { if (it.id == id) it.copy(name = clean) else it })
    }

    fun deletePlaylist(id: Long) {
        val name = _state.value.playlists.firstOrNull { it.id == id }?.name ?: return
        savePlaylists(_state.value.playlists.filterNot { it.id == id }, "Deleted $name")
    }

    fun addToPlaylist(id: Long, track: Track) {
        val p = _state.value.playlists.firstOrNull { it.id == id } ?: return
        if (track.id in p.trackIds) { showToast("Already in ${p.name}"); return }
        savePlaylists(_state.value.playlists.map { if (it.id == id) it.copy(trackIds = it.trackIds + track.id) else it }, "Added to ${p.name}")
    }

    fun removeFromPlaylist(id: Long, track: Track) {
        val p = _state.value.playlists.firstOrNull { it.id == id } ?: return
        savePlaylists(_state.value.playlists.map { if (it.id == id) it.copy(trackIds = it.trackIds - track.id) else it }, "Removed from ${p.name}")
    }

    private var toastId = 0L

    private fun showToast(text: String) {
        val t = Toast(++toastId, text)
        _state.update { it.copy(toast = t) }
        viewModelScope.launch {
            delay(2_200L)
            _state.update { if (it.toast?.id == t.id) it.copy(toast = null) else it }
        }
    }

    /** Turns shuffle on and starts a random song from the list on screen. */
    fun shufflePlay() {
        val c = controller ?: return
        val tracks = _state.value.tracks
        if (tracks.isEmpty()) return
        c.shuffleModeEnabled = true
        // A random sample is as good as the whole library for shuffling, and far cheaper to queue.
        val mix = if (tracks.size > WINDOW_SIZE) tracks.shuffled().take(WINDOW_SIZE) else tracks
        loadQueue(c, mix, mix.indices.random())
        queueSource = null
        _state.update { it.copy(playingFrom = sourceLabel(it)) }
        c.prepare()
        c.play()
    }

    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() { controller?.seekToNextMediaItem() }

    /** A swipe to the previous page always goes back a song, never restarts this one. */
    fun skipBack() { controller?.seekToPreviousMediaItem() }

    fun previous() {
        val c = controller ?: return
        // Standard behaviour: restart the song if we're past 3s, otherwise go back.
        if (c.currentPosition > 3_000L) c.seekTo(0L) else c.seekToPreviousMediaItem()
    }

    fun seekTo(positionMs: Long) { controller?.seekTo(positionMs) }

    /** Jump forward or back inside the song, clamped to its length. */
    fun seekBy(deltaMs: Long) {
        val c = controller ?: return
        val end = c.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
        c.seekTo((c.currentPosition + deltaMs).coerceIn(0L, end))
        val seconds = kotlin.math.abs(deltaMs) / 1000
        showToast(if (deltaMs < 0) "Back $seconds s" else "Forward $seconds s")
    }

    fun currentPositionMs(): Long = controller?.currentPosition ?: 0L

    /**
     * Emits position updates only while the caller is collecting (screen on and
     * song playing), so there is no polling when the app is in the background.
     */
    suspend fun trackPosition(onPosition: (Long) -> Unit) {
        while (true) {
            onPosition(currentPositionMs())
            val c = controller
            delay(if (c?.isPlaying == true) 200L else 500L)
        }
    }

    private fun syncFromPlayer(p: Player) {
        val currentId = p.currentMediaItem?.mediaId?.toLongOrNull()
        _state.update { s ->
            s.copy(
                // Look in the whole library so the song stays "current" even when a filter hides it.
                current = currentId?.let { id -> libraryById[id] } ?: s.current,
                isPlaying = p.isPlaying,
                shuffle = p.shuffleModeEnabled,
                durationMs = p.duration.takeIf { it > 0 } ?: s.current?.durationMs ?: 0L,
                repeatOne = p.repeatMode == Player.REPEAT_MODE_ONE,
                speed = p.playbackParameters.speed,
                upNext = upNextOf(p),
                previous = neighbour(p, p.previousMediaItemIndex),
                next = neighbour(p, p.nextMediaItemIndex),
            )
        }
    }

    private fun neighbour(p: Player, index: Int): Track? {
        if (index == C.INDEX_UNSET || index < 0 || index >= p.mediaItemCount) return null
        return libraryById[p.getMediaItemAt(index).mediaId.toLongOrNull() ?: return null]
    }

    private val window = Timeline.Window()

    /** Walks the timeline in play order (shuffle included) from the current song, up to 40 songs. */
    private fun upNextOf(p: Player): List<QueueEntry> {
        val timeline = p.currentTimeline
        if (timeline.isEmpty) return emptyList()
        val out = ArrayList<QueueEntry>()
        var i = p.currentMediaItemIndex
        while (out.size < 40) {
            i = timeline.getNextWindowIndex(i, Player.REPEAT_MODE_OFF, p.shuffleModeEnabled)
            if (i == C.INDEX_UNSET) break
            val id = timeline.getWindow(i, window).mediaItem.mediaId.toLongOrNull() ?: continue
            libraryById[id]?.let { out += QueueEntry(it, i) }
        }
        return out
    }

    private fun toMediaItem(t: Track): MediaItem =
        MediaItem.Builder()
            .setMediaId(t.id.toString())
            .setUri(t.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(t.title)
                    .setArtist(t.artist)
                    .setAlbumTitle(t.album)
                    .setArtworkUri(t.artworkUri)
                    .build()
            )
            .build()

    override fun onCleared() {
        sleepJob?.cancel()
        countJob?.cancel()
        saveSession()
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controller = null
        super.onCleared()
    }

    private companion object {
        const val WINDOW_SIZE = 400
        const val WINDOW_BEHIND = 60
        const val FADE_MS = 4_000L
        const val REFILL_AT = 80
        const val REFILL_CHUNK = 200
    }
}
