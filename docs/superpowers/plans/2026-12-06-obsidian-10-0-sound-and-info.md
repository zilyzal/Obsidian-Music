# Obsidian Music 10.0 — Sound, Song Info and Sorting Roadmap

> **For agentic workers:** implement phase by phase; compile on CI after each (`git push origin ui100:screens`).

**Goal:** Give the player real sound control (equalizer, skip silence, one Sound sheet for speed too), show what a song actually is (format, bitrate, size, folder), and make sorting correct for non-English titles.

**Architecture:** Audio effects must attach to the ExoPlayer's audio session, which lives in `PlaybackService`. The service exposes two session commands (`fx_get`, `fx_set`); the ViewModel's `MediaController` sends them and mirrors the result in `PlayerUiState.fx`. Settings persist in service-side SharedPreferences so they apply before the UI connects. Song info is a one-off MediaStore query.

**Tech stack:** Media3 1.11.1 session commands, `android.media.audiofx.Equalizer`, MediaStore, `java.text.Collator`.

**Spec:** `2026-12-06-obsidian-9-0-playlists-and-control.md` (constraints and design rules carry over).

## Global constraints
- Android 16 / SDK 36 only; flat solid design; no new dependencies; no signing material in the repo.
- New sheets reuse `BottomSheet`/`SheetRow`; rows use `riseIn`; transform/alpha animations only.

## Ground-up audit of 9.0.0
| # | Finding | Severity | Fix in |
|---|---------|----------|--------|
| 1 | No equalizer or tone control | High (feature) | A |
| 2 | No skip-silence (gaps in live/ambient albums, audiobooks) | Medium | A |
| 3 | Speed has its own util item; the row is full, so more sound controls have no home | Medium | B |
| 4 | Song menu cannot show format, bitrate, size or folder | Medium | C |
| 5 | A–Z sort compares lower-cased code points: accents and non-Latin titles (e.g. Persian) sort wrongly | Medium (bug) | D |
| 6 | Tab and header spacing verified in 9.0 screenshots: fine | — | — |

## Phase A — Service effects
- `fx_get` returns band count, level range, centre frequencies, current levels, enabled, skip-silence.
- `fx_set` accepts `enabled`, `levels` (millibels), `skip`; applies and persists.
- The equalizer is re-attached when `onAudioSessionIdChanged` fires; a failure to create it is swallowed (EQ simply unavailable).
- `MediaSession.Callback.onConnectAsync` grants the two commands.

## Phase B — Sound sheet
- Player util row: Repeat · Sound · Sleep · Up next. "Sound" shows the speed when it is not 1x.
- Sheet: speed chips (0.75/1/1.25/1.5/2), Skip silence switch row, Equalizer switch, preset chips (Flat, Bass, Vocal, Treble, Loud), one slider per band with its frequency.

## Phase C — Song info
- `MusicRepository.info(track)`: mime type, bitrate, size, folder, year.
- Song menu row "Song info" opens a sheet listing title, artist, album, duration, format, bitrate, size, folder.

## Phase D — Sorting
- A–Z uses a `Collator` for the default locale; letter headers use the same base letter rule for Latin and keep `#` for the rest.

## Phase E — Verification and release
- CI compile per phase; screenshots of library, albums, playlists, player, welcome; new Sound sheet if the rig can show it.
- Release 10.0.0: versionCode 31, notes, README link, merge, confirm asset.

## Review focus
1. Device without Equalizer support → sheet shows "Equalizer not available" instead of crashing.
2. Audio session id changes (player rebuilt) → effect re-attached with saved levels.
3. Preset applied to a device with a different band count → levels computed from band position, not fixed indexes.
4. Song info for a file whose columns are empty → rows skipped.
5. Collator on mixed scripts → no exception; ties keep library order (stable sort).
