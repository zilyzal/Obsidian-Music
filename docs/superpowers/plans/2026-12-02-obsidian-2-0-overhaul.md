# Obsidian Music 2.0 Overhaul Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Ship Obsidian Music 2.0.0: a faster, more fluid liquid-glass player built only for one phone (Redmi Note 14S, Helio G99 Ultra / Mali-G57 MC2, 120 Hz AMOLED, Android 16), with no compatibility fallbacks.

**Architecture:** Same Compose + Media3 + Kyant Backdrop app. Raise the platform floor to API 36 and delete every `SDK_INT` branch. Spend the GPU budget on a few high-value glass surfaces and replace expensive per-frame effects (80 dp runtime blur, recomposing animations) with precomputed or draw-phase equivalents. Add features that cost no battery (play stats, resume, scan skipping).

**Tech Stack:** Kotlin 2.3.10, Compose BOM 2026.02.00 (kept: Backdrop 1.0.6 is built against it), Media3 1.11.1 (was 1.5.1), Kyant Backdrop 1.0.6 (2.x is a rewrite; not taken), AGP 8.13.0.

**Spec:** User request, 2026-12-02: "Overhaul obsidian music repo. Plan a new ui, features, animations and optimization … only runs on my redmi note 14s … android 16 … no need for fallback." Standing requests from earlier sessions: true liquid glass is the main priority; fluid, subtle animation; minimal battery; uncluttered; no group headings/tiles/explanatory text in the view menu; star only in the full player; mini player must not show list text through it.

## Global Constraints

- `minSdk = targetSdk = compileSdk = 36`; no `Build.VERSION` checks anywhere in `app/src`.
- Nothing animates forever except the equalizer on the playing row; sensors and observers run only while the app is STARTED.
- Release version `2.0.0`, `versionCode = 7`, notes in `release-notes/2.0.0.md`, APK asset name `ObsidianMusic.apk` (CI already does this on push to `main`).
- Keep: Sora/Manrope type, obsidian palette, artwork-driven accent, existing view menu look, launcher icon.
- Builds cannot run locally (no Android SDK, no network); GitHub Actions `Build APK` is the compiler and must be green before the release is reported.

## Review Focus

- Library empty / permission revoked while the app is open: list must not crash on stale queue ids.
- Restored session whose files were deleted: must skip them, not show a broken player.
- Song with no artwork, no artist, or a very long title in the new context menu and player.
- Rapid next/previous/swipe spam while a sheet or predictive-back gesture is running.
- Process death with the player expanded: relaunch must land on the home list with the mini player, paused.

## Task 1: Platform floor and Android 16 behaviour

**Files:**
- Modify: `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml`
- Modify: `ui/LiquidGlass.kt`, `ui/ObsidianApp.kt`, `ui/NowPlaying.kt`, `ui/Artwork.kt`, `data/MusicRepository.kt`

**Interfaces:**
- Produces: `TrueGlassSupported` removed; `liquidGlass(...)` always uses refraction.

- [ ] Set SDK 36 everywhere, `versionName "2.0.0"`, `versionCode 7`; add `androidx.profileinstaller`; bump `media3` to `1.11.1`.
- [ ] Manifest: drop `READ_EXTERNAL_STORAGE`; `android:enableOnBackInvokedCallback="true"` on the application.
- [ ] Delete the frosted fallback branch in `liquidGlass`, the `blurOk` branch in `PlayerBackground`, the `< Q` MediaStore branch, the `MediaMetadataRetriever` artwork fallback, and the `>= 33` permission branches.
- [ ] Verify: `grep -rn "SDK_INT\|VERSION_CODES" app/src` prints nothing.

## Task 2: Performance for Helio G99

**Files:**
- Modify: `ui/Artwork.kt`, `ui/NowPlaying.kt`, `ui/HomeScreen.kt`, `ui/LiquidGlass.kt`, `data/MusicRepository.kt`, `PlayerViewModel.kt`
- Create: `app/src/main/baseline-prof.txt`

**Interfaces:**
- Produces: `ArtworkLoader.ambient(context: Context, track: Track): Bitmap?`, a 32 px copy of the cover used as a smooth full-screen background (drawn upscaled with bilinear filtering: free blur).
- Produces: `MusicRepository.libraryGeneration(): Long` (MediaStore generation); `loadLibrary()` skips the query when it is unchanged.

- [ ] Replace `Modifier.blur(80.dp)` in `PlayerBackground` with the `ambient` bitmap drawn full-screen, crossfaded over 500 ms on song change.
- [ ] `Equalizer`: read the animated bar heights inside `graphicsLayer {}` so bars no longer recompose every frame.
- [ ] Lower `GlassStyle` cost: smaller `blur` and `refractionHeight` on `Pill`/`Panel`; one shared backdrop layer per screen (already true; keep).
- [ ] Row `animateItem`: fade only (no placement spring) to cut layout work while scrolling.
- [ ] Skip redundant rescans via `MediaStore.getGeneration`.
- [x] Baseline profile: not hand-written (a malformed rule fails the build and cannot be tested here); `profileinstaller` installs the profiles that Compose and Media3 already ship.

## Task 3: Library and playback features

**Files:**
- Create: `data/PlayStatsStore.kt`, `data/SessionStore.kt`
- Modify: `data/LibraryView.kt`, `PlayerViewModel.kt`, `ui/HomeScreen.kt`

**Interfaces:**
- Produces: `PlayStatsStore.record(id: Long)`, `.counts(): Map<Long, Int>`, `.lastPlayed(): Map<Long, Long>`.
- Produces: `SessionStore.save(ids: List<Long>, index: Int, positionMs: Long, shuffle: Boolean, repeatOne: Boolean)` and `.load(): SavedSession?`.
- Produces: `LibraryView` gains `RECENT("Recently played")`, `MOST_PLAYED("Most played")`, `AZ("A to Z")`; `arranged()` takes the stats.

- [ ] Count a play when a song passes 15 s or finishes.
- [ ] Save the session on pause, on song change and when the app stops; restore it paused on launch, skipping ids no longer in the library.
- [ ] Verify: empty stats make Recent/Most played show the existing empty card, not a crash.

## Task 4: Interaction and haptics

**Files:**
- Modify: `ui/LiquidGlass.kt`, `ui/NowPlaying.kt`, `ui/MiniPlayer.kt`, `ui/ObsidianApp.kt`, `ui/HomeScreen.kt`
- Create: `ui/TrackMenu.kt`

**Interfaces:**
- Produces: `TrackMenu(track, favorite, accent, onPlayNext, onQueueEnd, onFavorite, onShare, onDismiss)`; long-press on a row opens it.

- [ ] Replace every `TextHandleMove` with the right semantic haptic: `SegmentFrequentTick` while scrubbing every 5 %, `GestureThresholdActivate` when a swipe passes its skip threshold, `Confirm` on favorite and menu picks, `ToggleOn`/`ToggleOff` for shuffle and repeat.
- [ ] Player collapse uses `PredictiveBackHandler`: the player shrinks and slides toward the mini player as the back gesture progresses; sheets use the same handler.
- [ ] Double-tap the left or right half of the cover to seek -10 s / +10 s.
- [ ] Long-press menu: Play next, Add to queue, Favorite, Share (`ACTION_SEND`, `audio/*`).

## Task 5: Liquid glass and motion polish

**Files:**
- Modify: `ui/HomeScreen.kt`, `ui/LiquidGlass.kt`, `ui/NowPlaying.kt`
- Create: `ui/Tilt.kt`

**Interfaces:**
- Produces: `rememberTilt(enabled: Boolean): () -> Offset` (low-passed accelerometer, -1..1, sensor registered only while `enabled` and the lifecycle is STARTED).

- [ ] Glass catch-light follows phone tilt on the player controls (rim gradient shifts in the draw phase).
- [x] Dropped: a top bar that scales on scroll would transform the parents of live glass layers, which the backdrop library does not guarantee to sample correctly.
- [ ] Seek thumb and play lens get slightly stronger refraction while pressed.

## Task 6: Release

**Files:**
- Create: `release-notes/2.0.0.md`
- Modify: `README.md` (stack, platform, features, download link)

- [ ] Push to `main`; confirm the `Build APK` run succeeds; confirm release `2.0.0` has `ObsidianMusic.apk`.
- [ ] Verify: `https://github.com/zilyzal/Obsidian-Music/releases/download/2.0.0/ObsidianMusic.apk` responds.
