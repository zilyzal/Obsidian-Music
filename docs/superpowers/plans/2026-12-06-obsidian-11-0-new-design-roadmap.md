# Obsidian Music 11.0 — "Sleeve": New Design and Feature Roadmap

**Status:** roadmap only. No code, no release, no APK until the design is approved.
**Why:** 8.0 to 10.0 added motion and features on top of the 7.0 "Poster" look. The result still reads as the same app with more switches. 11.0 replaces the structure and the look together: new navigation, new home, new player, new components, new motion language, and the features that go with them.
**Device:** Redmi Note 14s, Android 16, one phone, no fallbacks.

---

## 0. What the research says

Sources read in December 2026:
- YouTube Music's 2026 player redesign: cover, controls and queue on one screen, queue revealed by swiping anywhere, thicker scrubber that grows while dragged.
- Apple Music 7.0 (Android, Liquid Glass): floating bottom bar with a detached mini player, artist pages tinted from the cover, page title and overflow on one line, edge-to-edge system bars.
- Android Police's local-player roundup: the apps people keep (Poweramp, Musicolet, Oto, AIMP, Pulsar) win on folders, tag editing, lyrics, equalizer depth, widgets, fade in/out, themes and speed. None of them looks designed.

What this means for Obsidian:
1. The one thing nobody in the local-player space does is a coherent visual identity. That is the opening.
2. Reachability matters on a 6.67 inch phone. Top tabs are the hardest place to reach; a bottom dock is better.
3. The player should hold cover, controls and queue together, not hide the queue behind a button.
4. Depth of features (folders, lyrics, tags, widgets) is what keeps local-music people. The design has to make room for them.
5. Your own rules still hold: flat solid colour, no liquid glass, no Material look, no spinning cover, no big empty title blocks, snappy.

---

## 1. Design direction: "Sleeve"

Every album is a record sleeve. The app is printed matter made from the cover you are playing: flat colour fields, big confident type, one strong grid, and the cover itself as the main graphic.

### 1.1 Principles
1. **The cover is the interface.** Each screen takes its palette from the current cover or the cover being browsed. Album, artist and playlist pages are tinted like sleeves.
2. **Flat fields, hard edges, few radii.** Colour blocks, no blur, no shadows, no gradients except one allowed: a cover-to-colour fade at the bottom of full-bleed art.
3. **Type does the decorating.** Large heavy titles, small quiet metadata, tabular numerals for all times and counts.
4. **One motion language.** Springs for things you move, short eases for things that appear, nothing that moves by itself.
5. **Thumb first.** Primary navigation, search and the player's main actions live in the lower half of the screen.
6. **Quiet by default.** Every shelf, badge and extra is optional and hideable. Nothing duplicates something else on screen.

### 1.2 Colour system
- Keep the cover-derived skin (bg, container, containerHigh, accent, accent2, onAccent).
- Add **three global themes** chosen in Settings: Cover (default), Midnight (true black plus accent, for OLED), Paper (warm light theme with cover accent).
- Add a **contrast guard**: accent text on containers must reach 4.5:1; if not, nudge value until it does (fixes pale-yellow and pink covers).
- Add an **accent lock** option: keep one accent for the whole app instead of following covers.
- Semantic colours for toast states (info, success, warning) kept neutral so they never fight the skin.

### 1.2b Skin tokens added
`ink` (text on bg), `inkDim`, `inkFaint`, `line` (1 dp separator, 8 percent ink), `scrim` (cover scrim 45 percent black), `focus` (2 dp accent outline for keyboard and TalkBack).

### 1.3 Type system
- Display: Sora ExtraBold (kept), tighter tracking, sizes 44 / 32 / 24 / 20.
- Text: Manrope (kept) 16 / 14 / 12.
- Numerals: Manrope with tabular figures for every time, count and size.
- New roles: `Hero` (44 sp, album and artist names), `Shelf` (20 sp shelf titles), `Meta` (12 sp caps-free metadata), `Tag` (11 sp chip text).
- Rule: no all-caps labels, no letter-spaced eyebrows.

### 1.4 Shape, grid, spacing
- 4 dp base unit, 20 dp side margin, 12 dp gutter in grids.
- Radius tokens: `none` 0 (full-bleed art, mini player), `s` 8 (chips, small art), `m` 16 (cards, buttons), `l` 28 (large cover, sheets).
- Touch targets 48 dp minimum, list rows 64 dp, dense rows 52 dp.

### 1.5 Iconography
- One icon family: Material Symbols Rounded, weight 500, optical size 24, filled state for active.
- No icon-in-circle except the scrim buttons over art.

### 1.6 Components (new or rebuilt)
Dock, Mini Player v2, Cover Card, Shelf, Chip, Segmented Switch, Slider (flat), Seek Bar v2 with waveform, Row v2, Sheet v2, Toast v2, Empty State, Section Header, Stat Tile, Cover Mosaic, Selection Bar, Context Popup.

---

## 2. Information architecture

### 2.1 Navigation: bottom dock
Flat solid dock at the bottom, four destinations, mini player sits directly above it:
- **Home**
- **Library** (Songs, Albums, Artists, Folders, Genres as a swipeable header)
- **Search**
- **Playlists**

Settings opens from a gear on Home and Library headers. The dock hides on scroll down and returns on scroll up (kept from 8.0) and on the player.

### 2.2 Home (new)
Quiet shelves, each hideable in Settings. Default shelves:
1. **Continue** one wide card: cover, title, position bar, resume button.
2. **Recently added** horizontal covers.
3. **Favourites** horizontal covers with a Play all chip.
4. **Playlists** horizontal mosaic cards.
5. **Most played this month** (off by default).
6. **Rediscover** songs not played for 60 days (off by default).
A single **Shuffle all** button sits in the header. No greeting, no clutter, no duplicate of what the dock already offers.

### 2.3 Library
Header shows the section name in Hero type with the count; a segmented switch below picks Songs / Albums / Artists / Folders / Genres. Songs keeps the view menu (Latest, A to Z, and so on) as one chip. A to Z letter scroller stays.

### 2.4 Search (own tab)
Opens with recent searches and filter chips (Songs, Albums, Artists, Playlists, Favourites). Results are grouped with the best match first. Keyboard action plays the top result.

### 2.5 Now Playing: three layers
1. **Sleeve** (default): large cover with 28 dp radius on the colour field, title and artist left-aligned in Display type, seek bar v2, controls row, and a pill row for Sound, Sleep, Lyrics, Queue.
2. **Queue and Lyrics tray**: swipe up anywhere to bring a tray over the lower half; tabs Up next / Lyrics / Info. The cover shrinks to a header strip while it is open.
3. **Immersive**: long-press the cover for full-bleed art with only the seek bar and play button.

---

## 3. Screen-by-screen plan

### Welcome
Logo on a colour field, one sentence, two permission rows, one button. Rows rise in sequence (kept). New: permission denied state shows what still works.

### Home
See 2.2. Pull to rescan with an accent ring.

### Songs list
Row v2: 52 dp cover, title, artist and a single meta fragment (duration or play count by view). Favourite star kept. Swipe right queues next, swipe left toggles favourite (new). Long-press starts multi-select.

### Albums
Grid with 2 or 3 columns (setting). Year under the name. Album page: tinted sleeve header with Hero title, artist link, year, track count, total time, Play / Shuffle / Add to queue, tracks with disc and track numbers.

### Artists
List with cover mosaic avatar. Artist page: tinted header, top songs, albums shelf.

### Playlists
Mosaic covers. Pinned playlists first. Auto playlists (Recently added, Most played, Never played) as read-only cards.

### Folders and Genres
Folders: breadcrumb path, tap to open, play folder. Genres: card grid.

### Now Playing
See 2.5. Seek bar v2 is a 6 dp bar that becomes 14 dp while touched, shows a waveform when available, and shows a time bubble.

### Queue
Drag handles, swipe to remove with undo, current song pinned at top, running time to the end, Save, Mix, Clear.

### Sound
Equalizer, bass boost, loudness, crossfade, fade in/out, speed, skip silence, mono, balance, output device.

### Sleep
Presets plus custom, end of song, end of album, fade length.

### Song info and tag editor
Info as in 10.0 plus edit title, artist, album, year, track, genre, cover, lyrics.

### Settings
Theme, accent lock, home shelves, grid size, density, haptics, motion level, scan rules (hidden folders, minimum length), crossfade, language, backup and restore, about.

### Mini player v2
Edge-to-edge bar above the dock, 64 dp, cover, title and artist with marquee, play and next, progress line on the top edge. Swipe left or right to skip, swipe up to open, swipe down to hide.

### Notification, lock screen, widgets
Notification with cover, previous, play, next, favourite. Four widgets: Now Playing 4x2, Mini 4x1, Favourites grid 4x2, Shuffle 2x1.

### Empty, loading and error states
One flat illustration style, one sentence, one action. Skeleton rows while scanning.

---

## 4. Motion language 2.0

Tokens (extends `MotionSpecs`): `press` 90 ms, `release` spring 0.6/600, `settle` spring 0.8/400, `playful` spring 0.55/300, `enter` 240 ms, `exit` 160 ms, `stagger` 45 ms, `shared` spring 0.85/350.

Signature moments:
1. Mini player to player is a shared-bounds morph of cover, title and play button.
2. Cover card to album page is a shared element (kept) plus the sleeve colour spreading from the cover.
3. Dock indicator slides between destinations with a spring.
4. Library header switch slides content in the direction of travel.
5. Seek bar grows on touch; the time bubble follows the thumb.
6. Queue tray follows the finger and settles by velocity; the cover shrinks in sync.
7. Drag to reorder lifts the row (scale 1.02, accent edge) and parts the neighbours.
8. Favourite toggles pop the star; double-tap on the cover bursts it.
9. Add to playlist: a small cover flies to the Playlists dock icon.
10. Delete: row collapses; Undo toast slides up from the mini player.
11. Long-press: row presses in, then the context popup grows from the row.
12. Sleep timer ring fills around the Sleep pill.
13. Equalizer bars react to real audio level (Visualizer API) in the playing row.
Rules: reduced-motion setting disables 4, 9, 13 and shortens the rest; nothing animates in a scrolling list except the playing row; all motion is transform or alpha.

---

## 5. Features

Playback: crossfade, gapless audit, ReplayGain, bass boost, loudness enhancer, fade in/out, A-B repeat, mono, balance, output picker, pitch lock, remember speed per album, seek ±10 s, long-press skip to seek, stop after this song, resume on headset connect.
Queue: drag reorder, swipe remove with undo, multi-select, history, smart shuffle, add album or artist, persistence of the unqueued tail.
Library: folders, genres, years, composers, hidden folders, minimum length, duplicates finder, tag editor, delete from device, ringtone, rescan with progress.
Playlists: reorder, duplicate, merge, mosaic covers, pinned, auto playlists, smart playlists, M3U import and export, share as text.
Search: history, grouping, filters, fuzzy match, diacritic and Persian folding (done in 10.0), voice search.
Lyrics: embedded tags, .lrc via document picker, synced scrolling, font size.
Stats: listening time, top songs, artists and albums by period, streaks, year in review card.
System: widgets, Quick Settings tile, launcher shortcuts, open files from other apps, backup and restore, Persian language and RTL.

---

## 6. Phases

| Phase | Name | Contents | Exit check |
|-------|------|----------|-----------|
| 0 | Approve | Mockups reviewed in the Claude page; open decisions answered | Written approval |
| 1 | Foundations | Tokens, type roles, radius scale, contrast guard, icon family, new components in a Kit v2 file, screenshot rig for every component | Kit v2 screenshots reviewed |
| 2 | Shell | Dock, mini player v2, hide-on-scroll, shared mini-to-player morph, settings skeleton | Navigation works end to end on device |
| 3 | Home and Library | Home shelves, Library switch, Row v2, album/artist/playlist pages as sleeves, folders, genres | Screenshots of every page |
| 4 | Player | Sleeve layout, tray (queue, lyrics, info), immersive mode, seek bar v2, sound sheet v2 | Player screenshots; gesture test on device |
| 5 | Features A | Lyrics, tag editor, crossfade, ReplayGain, bass boost, loudness, queue reorder and undo | Per feature test list |
| 6 | Features B | Stats, widgets, shortcuts, M3U, backup, Persian and RTL | Per feature test list |
| 7 | Polish | Motion pass, 120 Hz frame audit, baseline profile, accessibility pass | Checklist below |
| 8 | Release | One 11.0.0 release after approval of the full build | You say go |

### 6.1 Acceptance checklist
- Every screen has a screenshot test in the rig.
- No hard-coded colours or radii outside tokens.
- TalkBack labels on every control; font scale 200 percent holds.
- Cold start under 600 ms to first frame on the Redmi; scroll shows no dropped frames in the songs list of 5,000 tracks.
- No network permission.

### 6.2 Risks
- Foundations rewrite touches every file: do it behind Kit v2 so screens migrate one at a time.
- Shared-bounds morph depends on Compose shared-transition APIs; fallback is a cross-fade.
- Visualizer needs RECORD_AUDIO on some devices; if so, drop motion 13.
- Tag editing needs write access via MediaStore; Android 16 shows a system prompt per edit batch.
- Home shelves add queries; cache them in memory and refresh on library generation change.

---

## 7. Open decisions for you
1. Bottom dock (recommended) or keep top tabs?
2. Home tab with shelves, or open straight on Songs like now?
3. Add the Paper (light) theme, or stay dark only?
4. Persian language and RTL: wanted?
5. Widgets: which of the four?

---

## 8. Full change list (numbered)

### A. Design foundations
1. Introduce design tokens file (colour, type, shape, space, motion)
2. Replace ad-hoc dp values with spacing tokens
3. Radius scale none/s/m/l applied everywhere
4. `ink`, `inkDim`, `inkFaint` text tokens
5. `line` separator token
6. `scrim` token for text over art
7. `focus` outline token
8. Contrast guard for accent on container
9. Contrast guard for accent2 on bg
10. Warm-hue brightness table reviewed on 20 real covers
11. Midnight theme
12. Paper theme
13. Accent lock option
14. Theme switch animates as an ink-spread
15. Tabular numerals everywhere numbers appear
16. `Hero` type role
17. `Shelf` type role
18. `Meta` type role
19. `Tag` type role
20. Remove all-caps and spaced labels
21. Icon family unified to Material Symbols Rounded
22. Filled vs outlined rule for active icons
23. Icon sizes 20, 24, 28 only
24. Remove glass remnants (translucent scrims) from sheets
25. Sheet corner radius l (28)
26. Sheet handle 36 x 4
27. Sheet max height rules by content
28. Scrim opacity tokens for sheets
29. Toast v2 style
30. Toast position above dock and mini player
31. Chip component
32. Segmented switch component
33. Flat slider component
34. Switch component (from Sound sheet) generalised
35. Section header component
36. Stat tile component
37. Empty state component
38. Skeleton row component
39. Cover card component (square, radius s, title, subtitle)
40. Cover mosaic component (2x2)
41. Selection bar component
42. Context popup component
43. Progress ring component
44. Cover placeholder pattern generated from title hash
45. Cover placeholder colours from skin
46. Single elevation rule: none
47. Divider rules only in lists with letter headers
48. Safe-area handling audited on all screens
49. Edge-to-edge status and navigation bars audited
50. Dark navigation bar icons follow skin

### B. Navigation and shell
51. Bottom dock with four destinations
52. Dock indicator slides with spring
53. Dock hide on scroll down, show on scroll up
54. Dock hidden while player is open
55. Dock badges (new songs found)
56. Dock icon haptic on switch
57. Re-tap dock icon scrolls to top
58. Re-tap again pops to root
59. Mini player above dock
60. Mini player v2 height 64
61. Mini player marquee for long titles
62. Mini player swipe left skips next
63. Mini player swipe right skips previous
64. Mini player swipe down hides until next play
65. Mini player swipe up opens player
66. Mini player progress line on top edge
67. Mini player cover to player shared bounds
68. Mini player title to player title shared bounds
69. Mini player play button to player play button shared bounds
70. Mini player bump on song change (kept)
71. Mini player long-press quick menu (favourite, queue, sleep)
72. Back stack: artist to album to song
73. Predictive back across all pages
74. Settings entry on Home and Library headers
75. Header title and overflow on one line
76. Header hide-on-scroll kept for Library
77. Search tab keyboard opens on entry
78. Search tab keeps last query on return
79. Deep link to album
80. Deep link to artist
81. Deep link to playlist
82. Open audio files from other apps
83. Share to Obsidian from file managers
84. Launcher shortcut: Shuffle all
85. Launcher shortcut: Favourites
86. Launcher shortcut: Continue
87. Quick Settings tile: play/pause
88. Notification: favourite action
89. Notification: cover as large icon with accent colour
90. Lock screen controls verified

### C. Home
91. Home screen scaffold
92. Continue card
93. Continue card resume position
94. Continue card progress bar
95. Recently added shelf
96. Favourites shelf
97. Playlists shelf
98. Most played this month shelf
99. Rediscover shelf
100. Shelf show/hide settings
101. Shelf reorder settings
102. Shuffle all button in header
103. Pull to rescan with accent ring
104. Home empty state (no music)
105. Home first-run hints (one-time, dismissible)
106. Shelf item long-press menu
107. Shelf items rise in with stagger on first show only
108. Home remembers scroll
109. Settings gear in header
110. Last scan time shown in settings, not on Home

### D. Library: songs
111. Row v2 layout
112. Row meta fragment by view (duration, plays, date)
113. Swipe right: play next
114. Swipe left: toggle favourite
115. Swipe thresholds with haptic
116. Long-press: multi-select start
117. Selection bar actions: queue, next, playlist, favourite, delete
118. Select all in current list
119. Row density setting (52 or 64)
120. Playing row accent wipe (kept)
121. Playing row real equalizer bars
122. Favourite star in row (done 10.0)
123. Format badge (FLAC) in row meta
124. Letter scroller bubble
125. Letter headers for Persian and other scripts
126. A to Z ignores articles in more languages
127. Jump to playing song button
128. Sort direction toggle
129. View menu as a chip
130. Remember view per tab
131. Songs count and total time in header
132. Hidden folders respected
133. Minimum length filter respected
134. Duplicate marker in row
135. Unplayable file marker

### E. Library: albums
136. 2 or 3 column grid setting
137. Cover card with year
138. Sort albums: name, artist, year, date added
139. Album page sleeve header
140. Album page Hero title
141. Album page artist link
142. Album page year, track count, total time
143. Album page Play, Shuffle, Add to queue
144. Disc and track numbers in tracks
145. Multi-disc grouping
146. Album page menu: info, share
147. Album colour spreads from cover on open
148. Album page rise-in stagger for first 8 tracks
149. Album long-press menu on grid
150. Album artwork fetched at display size

### F. Library: artists, folders, genres
151. Artist list with mosaic avatar
152. Artist sort: name, song count
153. Artist page sleeve header
154. Artist top songs
155. Artist albums shelf
156. Artist page Play, Shuffle
157. Folders tab with breadcrumb
158. Folder row with count
159. Play folder
160. Folder long-press: hide
161. Genres tab with card grid
162. Genre page
163. Years view
164. Composers view
165. Album artist grouping

### G. Playlists
166. Playlists tab as dock destination
167. Mosaic covers
168. Pinned playlists
169. Auto playlist: Recently added
170. Auto playlist: Most played
171. Auto playlist: Never played
172. Auto playlist: Favourites
173. Smart playlist rules (artist, genre, year, play count)
174. Reorder songs by drag
175. Duplicate playlist
176. Merge playlists
177. Playlist description
178. Custom cover
179. Total time
180. Sort playlist
181. Remove duplicates
182. Add several songs at once
183. Add album to playlist
184. Add folder to playlist
185. Undo after delete
186. Export M3U
187. Import M3U
188. Share as text
189. Playlist shortcut on launcher
190. Cover flies to dock on add

### H. Search
191. Search tab layout
192. Recent searches
193. Clear recent
194. Filter chips
195. Grouped results
196. Best match first
197. Highlight matched text
198. Keyboard action plays first result
199. Fuzzy match for typos
200. Search suggestions from library
201. Voice search
202. Search inside playlist
203. Search inside queue
204. Empty-result state with tips
205. Result rows share Row v2

### I. Player: Sleeve
206. Sleeve layout
207. Cover radius l on colour field
208. Title Display, left aligned
209. Artist as link to artist page
210. Album line as link to album page
211. Seek bar v2
212. Seek bar waveform
213. Seek bar grows on touch
214. Seek time bubble
215. Seek haptic ticks every 10 percent
216. Remaining time toggle (done 10.0)
217. Controls row: shuffle, previous, play, next, repeat
218. Play button morph (kept)
219. Favourite as pill in pill row
220. Pill row: Sound, Sleep, Lyrics, Queue
221. Tray: swipe up anywhere
222. Tray tabs: Up next, Lyrics, Info
223. Cover shrinks to strip with tray
224. Tray follows finger, settles by velocity
225. Immersive mode on cover long-press
226. Double-tap cover favourite (done 10.0)
227. Double-tap left/right edge seek ±10 s
228. Cover swipe skip with parallax (kept)
229. Pull down to close with predictive back (kept)
230. Title cross-fade coupled to swipe
231. Background colour change as ink-spread (kept)
232. Landscape layout: cover left, controls right
233. Fold/tablet dual pane
234. One-hand mode: controls moved lower
235. Large text mode
236. Rating stars
237. Song sleep-after-this quick toggle
238. Share as image card
239. Format badge on cover corner
240. Track number and year line

### J. Queue and tray
241. Drag handles
242. Lift animation on drag
243. Swipe to remove
244. Undo toast
245. Multi-select in queue
246. Current song pinned
247. Time remaining to end
248. Save as playlist (done 10.0)
249. Mix upcoming (done 10.0)
250. Clear upcoming (done 10.0)
251. Queue history
252. Add album to queue
253. Add artist to queue
254. Smart shuffle: avoid same artist twice
255. Weighted shuffle by favourites
256. Play next stacks in order
257. Queue tail persistence
258. Jump to current
259. Auto-queue when queue ends (similar songs)
260. Repeat: off, all, one three-way

### K. Lyrics
261. Embedded lyrics from tags
262. .lrc via document picker
263. Synced line highlighting
264. Tap a line to seek
265. Font size setting
266. Lyrics tray tab
267. Lyrics edit in tag editor
268. No-lyrics state with action
269. Lyrics follow seek smoothly
270. Lyrics full-screen mode

### L. Sound
271. Equalizer (done 10.0)
272. Presets (done 10.0)
273. Save custom presets
274. Bass boost
275. Virtualizer
276. Loudness enhancer
277. Crossfade
278. Fade in on play, fade out on pause
279. ReplayGain
280. A-B repeat
281. Mono
282. Balance
283. Pitch independent of speed
284. Speed per album memory
285. Output device picker
286. Skip silence (done 10.0)
287. Gapless audit
288. Audio offload for screen-off battery
289. Resume on headset connect
290. Stop after this song

### M. Tags and files
291. Tag editor: title, artist, album, year, track, genre
292. Cover change
293. Batch edit
294. Delete from device
295. Set as ringtone
296. Song info extended (sample rate, channels)
297. Rescan progress
298. Hidden folders
299. Minimum length setting
300. Duplicates finder

### N. Stats and extras
301. Listening time per day
302. Top songs by period
303. Top artists by period
304. Top albums by period
305. Streaks
306. Year-in-review card
307. Number roll animation on stats
308. Stat tiles on a Stats page
309. Export stats
310. Reset stats

### O. Widgets and system
311. Widget: Now Playing 4x2
312. Widget: Mini 4x1
313. Widget: Favourites grid
314. Widget: Shuffle 2x1
315. Widget colours from cover
316. Widget tap targets
317. Quick Settings tile
318. Backup to a file
319. Restore from a file
320. Battery use report

### P. Settings
321. Settings page layout
322. Theme choice
323. Accent lock
324. Home shelves
325. Grid size
326. Row density
327. Haptics strength
328. Motion level (full, reduced)
329. Scan rules
330. Crossfade length
331. Language
332. About and licences
333. Version and changelog
334. Clear cache
335. Reset app

### Q. Motion
336. Motion token table 2.0
337. Dock indicator spring
338. Tab content directional slide
339. Library switch directional slide
340. Shared bounds mini to player
341. Sleeve colour spread on album open
342. Queue tray velocity settle
343. Drag lift and neighbour parting
344. Favourite star pop in row
345. Add-to-playlist fly
346. Delete collapse
347. Context popup grows from row
348. Sleep ring
349. Real audio level bars
350. Skeleton shimmer while scanning
351. Pull-to-rescan ring
352. Overscroll tinted by accent
353. Toast slide from mini player
354. Welcome logo spring (kept)
355. Reduced-motion variants of each
356. 120 Hz frame audit
357. Spring tuning debug screen
358. Motion docs page in repo

### R. Accessibility and language
359. TalkBack labels for every icon
360. Custom actions for swipes
361. 48 dp target audit
362. Font scale 200 percent check
363. High-contrast mode
364. RTL layout check
365. Persian translation
366. Number formatting by locale
367. Colour-blind check of accents
368. Haptics off switch

### S. Performance and quality
369. Baseline profile
370. Startup trace and lazy init
371. Artwork cache sizing
372. Decode covers at display size
373. Debounced library reload on resume
374. Background scan with WorkManager
375. 50,000-song test library
376. Recomposition counter in debug
377. Strong skipping audit
378. Crash log viewer
379. Deleted-file handling in queue (done 10.0)
380. Service restart recovery
381. Permission revoke handling
382. Unit tests: sorting, folding, playlists
383. Screenshot tests for every screen and sheet
384. Instrumented test for queue refill
385. R8 shrink check on release build
386. CI: lint and unit tests before release
387. Release notes generated from the change list

### Added on top (388+)
388. Dock replaces the top tab bar as the main navigation
389. Dock pill slides between destinations with a settle spring
390. Dock remembers the last destination across launches
391. Back from any destination returns to Home first
392. Home screen with Shuffle all, Continue card and shelves
393. Continue card shows live progress under the cover
394. Recently added, Favourites, Playlists, Most played and Rediscover shelves
395. Every shelf can be switched off in Settings
396. Library switch: Songs, Albums, Artists, Folders, Genres
397. Folders browser built from the media folder path
398. Genres browser built from the genre tag
399. Folder and genre detail pages reuse the playlist header
400. Search is its own destination with recent searches
401. Search shows matching artists and albums as chips
402. Recent searches saved only when a result is used
403. Playlists is its own destination
404. Settings screen from the Home gear
405. Settings: Cover or Midnight theme
406. Settings: lock the accent colour
407. Settings: album grid with 2 or 3 columns
408. Settings: compact song rows
409. Settings: haptics off switch
410. Settings: reduce motion switch
411. Settings: ignore songs shorter than 30 s, 1 min or 2 min
412. Settings: library stats tiles (hours, plays, favourites, playlists)
413. Settings: rescan library button
414. Mini player lifts above the dock
415. Lists pad themselves for dock plus mini player
416. Midnight theme uses a true-black tinted background
417. Settings stored in their own preferences file

---

## 9. Process promise
- This document is the plan. Phase 0 is your approval.
- I will not build or release anything until you say go.
- When you do say go, every phase ends with screenshots of what changed, and the release is one version, 11.0.0, after you have seen the full build.
