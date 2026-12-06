<p align="center"><img src="docs/banner.jpg" alt="Obsidian Music" width="720"></p>

<h1 align="center">Obsidian Music</h1>

<p align="center">
  A simple, beautiful local music player with a true liquid-glass interface, built for Android 16.<br>
  It plays the songs already on your phone, newest first, and stays out of your way.
</p>

<p align="center">
  <a href="https://github.com/zilyzal/Obsidian-Music/releases/download/10.0.0/ObsidianMusic.apk"><b>Download the APK</b></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/zilyzal/Obsidian-Music/releases">All releases</a>
</p>

## Install

1. Open the download link above on your phone and tap the file when it finishes.
2. Android asks once to allow installs from your browser. Allow it.
3. If Play Protect warns about an unknown developer, choose **Install anyway** (the APK is signed with a debug key).
4. Open Obsidian Music and allow access to your audio files and notifications. (Requires Android 16.)

## Features

- **Scans your phone's music automatically** through the system media library (no folder picking).
- **Latest first** by default, so new downloads are always at the top. A glass dropdown switches the list to Favorites, Oldest or Longest.
- **Favorites**: tap the star in the full player (right of the controls) to keep a song in the Favorites view.
- **Shuffle** from the home screen or the player; skips and auto-advance follow the shuffled order.
- **Auto-next**: a song ends, the next one starts. The queue loops at the end.
- **Background playback**, **lockscreen controls**, and a **media notification** (play/pause, next, previous, seek) via a Media3 `MediaSessionService`. Headset and Bluetooth buttons work too.
- **Search** titles, artists and albums; **Up Next** queue; **repeat one**; **sleep timer**.
- **Song menu**: long-press for Play next, Add to queue, Favorite and Share.
- **More views**: Recently played, Most played and A to Z.
- **Resumes** your last queue and position when you reopen the app.
- **Predictive back**: swipe back and the player shrinks toward the mini player.
- **True liquid glass**: floating controls refract, blur and saturate what's behind them, with a specular rim whose catch-light slides as you tilt the phone.
- **Glass UI** over a dark obsidian base, set in Sora and Manrope. Glow and accent colours follow the current album art.
- **Fluid motion**: glass that swells under your finger, the cover flying from the mini player into the full player, swipe the cover or the mini player to skip, a glass seek thumb that magnifies the bar, springy menus and view cross-dissolves.
- **Clear first launch**: a short screen explains the two permissions before Android asks for them.
- **Light on battery**: one media query on open, no polling in the background, position updates only while a song is playing and the screen is on, row artwork decoded at list size, and no looping animations except the small equalizer on the playing row.

## Build

Requires JDK 17 and the Android SDK (Android Studio handles both).

```bash
./gradlew assembleDebug      # debug APK
./gradlew assembleRelease    # minified APK, signed with the debug key so it installs directly
```

Output: `app/build/outputs/apk/`.

The app icon source is `docs/logo.png`; the launcher icon lives in `app/src/main/res/drawable-nodpi/`.

GitHub Actions builds the release APK on every push to `main` (see the **Actions** tab, artifact `ObsidianMusic-release`). Push any tag (for example `1.1.0`) and a new GitHub release is created with the APK attached; its description comes from `release-notes/<tag>.md`. To refresh the APK on an existing release, run the workflow manually and enter its tag name.

Android 16 (API 36) only. It is tuned for the Redmi Note 14S (Helio G99 Ultra) and has no compatibility fallbacks for older versions.

## Stack

Kotlin, Jetpack Compose, Material 3 (theme only), AndroidX Media3 1.11 (ExoPlayer + MediaSession), AndroidX Palette, [Kyant Backdrop](https://github.com/Kyant0/AndroidLiquidGlass) for liquid glass.

## Project layout

```
app/src/main/java/com/obsidian/music/
  MainActivity.kt          edge-to-edge host
  PlayerViewModel.kt       library state and a MediaController to the service
  data/                    Track model and MediaStore scanner
  playback/PlaybackService.kt   ExoPlayer + MediaSession (notification, lockscreen)
  ui/                      Theme, glass modifier, screens, motion helpers
app/src/main/res/font/     Manrope and Sora (variable fonts)
licenses/                  Font licenses (SIL Open Font License)
release-notes/             One markdown file per release tag
```

## Permissions

| Permission | Why |
| --- | --- |
| `READ_MEDIA_AUDIO` | Find your music |
| `POST_NOTIFICATIONS` | Show the playback notification |
| `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | Keep playing with the screen off |
| `WAKE_LOCK` | Keep the CPU awake only while playing |
