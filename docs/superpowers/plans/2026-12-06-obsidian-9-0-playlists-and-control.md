# Obsidian Music 9.0 — Playlists, Queue Control and Playback Roadmap

> **For agentic workers:** implement phase by phase; each phase ends with a CI compile (`git push origin ui90:screens`).

**Goal:** Turn the player from a good library browser into a complete daily music app: your own playlists, a queue you can edit, a queue that never runs dry, and finer playback control.

**Architecture:** Same single-activity Compose app and one `PlayerViewModel`. New persisted data goes in a small `PlaylistStore` (JSON in SharedPreferences, like favourites). UI reuses `BottomSheet`/`SheetRow`/`BlockButton` and the Poster design (flat colour, Sora headings).

**Tech stack:** Kotlin 2.3, Compose BOM 2026.02, Media3 (MediaController), org.json. No new dependencies.

**Spec:** `2026-12-06-obsidian-8-0-motion-roadmap.md` (motion principles still apply to every new surface).

## Global constraints
- Android 16 / SDK 36 only; no fallbacks; no signing material in the repo.
- Flat solid colour, no glass; no spinning or reshaping of covers.
- Animate transform/alpha only; new rows use `riseIn`; no animation on frequently scrolled rows beyond the existing set.
- Release APK link format `…/releases/download/<ver>/ObsidianMusic.apk`.

## Ground-up audit (what a full read of the app found)
| # | Finding | Severity | Fix in |
|---|---------|----------|--------|
| 1 | Only the first 400 songs of a list are queued; after the window the queue loops back instead of continuing | High (bug) | A1 |
| 2 | No playlists; favourites is the only way to keep songs | High (feature) | B |
| 3 | Queue cannot be edited (no remove, no move to top) | Medium | A2 |
| 4 | No playback speed | Medium | A3 |
| 5 | Sleep timer cuts audio abruptly | Medium | A4 |
| 6 | Song menu has no "add to playlist" and no way to reach album/artist | Medium | B, C |
| 7 | Empty states for new data (no playlists) missing | Low | B |
| 8 | Player utility row has room for one more control | Low | A3 |
| 9 | Album and artist pages cannot be reached from the song menu / player | Medium | C |

## Phase A — Engine (PlayerViewModel)
- **A1 Endless queue:** `loadQueue(c, tracks, index, pos)` stores the unqueued remainder as `pending`; when fewer than 80 songs remain after the current one, append the next 200. All four queue builders use it.
- **A2 Queue editing:** `removeFromQueue(entry)`, `moveToTop(entry)` (play next), surfaced in the Up next sheet.
- **A3 Speed:** `setSpeed(Float)` with chips 0.75 / 1 / 1.25 / 1.5 / 2 cycling from a player utility item; state `speed`.
- **A4 Sleep fade:** last 4 s of the timer fade the volume to 0, pause, restore volume.

## Phase B — Playlists
- **B1 Data:** `Playlist(id, name, trackIds)`, `PlaylistStore` (load/save JSON). VM: create, rename, delete, add, remove; ids of deleted songs are ignored at display time.
- **B2 Playlists tab:** fourth home tab; list rows with first-song cover, count; "New playlist" action; empty state.
- **B3 Playlist page:** header + Play / Shuffle; remove a song from the long-press menu; rename and delete from the playlist menu sheet.
- **B4 Add to playlist:** song menu row opens a picker sheet (existing playlists + "New playlist"); toast confirms.
- **B5 Name sheet:** text field sheet used for create and rename (IME-aware).

## Phase C — Navigation shortcuts
- Song menu: "Go to album", "Go to artist" (opens the page on the right tab).
- Player: tapping the artist line goes to the artist page (closes player).

## Phase D — Verification
- Compile on CI after each phase; screenshots of library, albums, player, welcome plus new Playlists tab.
- Static layouts of existing screens must not change (new params have defaults).
- Release as 9.0.0: bump versionCode 30 / "9.0.0", release notes, README link, merge, confirm asset.

## Review focus (inputs that could bite)
1. Playlist with deleted songs → rows skipped, count uses only existing songs.
2. Duplicate playlist names → allowed; ids are unique (timestamp-based).
3. Empty / whitespace name → create button disabled; rename keeps old name.
4. Adding the same song twice → ignored with toast "Already in …".
5. Queue refill while shuffle is on → appended items join the shuffle order (Media3 handles).
6. Removing the song that is playing from the queue sheet → only upcoming entries are removable.
