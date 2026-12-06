# Obsidian Music 8.0: motion and interaction roadmap

Status: 7.0.0 is the "poster" design (typographic header, flat rows, full-bleed player). The user likes it and wants further improvement, especially animation, planned thoroughly rather than as a quick update.

## 1. Where we are (audit of 7.0.0, 2,593 lines of UI code)

### What exists
| Area | Motion today |
|---|---|
| Press feedback | `bouncyClick`: jelly scale (spring damping 0.32) on buttons, tabs, sheet rows |
| Lists | rows: `riseIn` for first 10 rows, alpha dip while pressed, swipe-right to queue, equalizer bars on the playing row |
| Tabs | grow-in accent underline, label brightness spring, directional page slide with spring |
| Header | crossfade between tabs and search field |
| Mini player | slides up with spring, pager swipe, play/pause icon pop |
| Full player | shared cover from mini, pager swipe, title slide/fade, play button radius morph + ring pulse, star pop + ring, seek handle grow + time bubble, marquee, pull-down to close |
| Sheets | scrim fade, spring slide up |
| Misc | toast drop-in, skeleton pulse, background ink-spread on song change |

### Gaps and problems found
1. **No motion vocabulary.** 14 different spring specs scattered through the code (damping 0.32 to 0.88, stiffness 260 to 520). Things feel related but not the same; tuning one means hunting.
2. **Jelly is too bouncy for its size.** Damping 0.32 on every button, including big surfaces, wobbles for ~600 ms. Research below says bounce should be 0.1-0.3 equivalent and reserved for playful elements (damping ~0.55+).
3. **Press and release are symmetric.** Good practice is slow-in/fast-out (press 90 ms, release spring).
4. **Haptics on only 8 call sites.** None on: tab change, play/pause, skip, shuffle/repeat toggles, star, mini player, pager settle, pull-to-close threshold.
5. **No predictive back.** Android 16's back-swipe preview is unused; the player just disappears. The manifest already opts in (`enableOnBackInvokedCallback`).
6. **Dismiss is distance-only.** Pull-down uses a 150 dp threshold; a quick flick that stops short does nothing. Should use flick velocity too, with rubber-band damping.
7. **Sheets cannot be dragged away**, only tapped out or backed out.
8. **Library detail has no spatial continuity.** Tapping an album fades/slides to a new page; the cover does not travel.
9. **Header is always on screen.** Modern lists hide chrome on scroll down and bring it back on scroll up, giving more room for songs.
10. **Becoming the current song is abrupt.** The accent bar pops in with no transition.
11. **Opening the player is one block.** Everything appears at once; no choreography.
12. **Play/pause on the cover gives no feedback** other than the button.
13. **Mini player is static on song change** (only the pager slide).
14. **Welcome and grids have no entrance choreography** (albums, artists appear instantly).
15. **Sheet rows appear all at once.**

### Cost audit (keep these true)
- All new motion runs in graphicsLayer or draw lambdas; no per-frame recomposition outside leaf composables.
- Only one infinite animation on screen at a time (the equalizer bars of the playing row).
- Per-row animation state only for the single current row.

## 2. Research
- **Frequency decides whether to animate** (Emil Kowalski's animation standards): things done tens of times a day (scrolling lists, tapping rows) get little or none; occasional things (sheets, player open) get standard motion; rare things (welcome) can delight.
- **Durations:** press feedback 100-160 ms; small UI under 300 ms; sheets/drawers 200-500 ms. Stagger 30-80 ms and never block input.
- **Easing:** enter/exit ease-out; on-screen movement ease-in-out; constant motion linear. Springs for gestures and interruptible motion, with low bounce (0.1-0.3); bounce reserved for drag-to-dismiss and playful bits.
- **Gestures:** dismiss on flick velocity rather than distance; damp past boundaries; ignore extra touches.
- **Press:** scale 0.95-0.98, never scale(0).
- **Spotify heart (spotify.design):** motion tied to the music's rhythm, capped at 500 ms, tested on real devices, native haptics rather than custom patterns.
- **Android docs:** shared elements need a `SharedTransitionScope` plus an `AnimatedVisibilityScope`, with several scopes passed through a CompositionLocal; the modifier order matters (anything before `sharedElement` is not shared). `PredictiveBackHandler` (activity-compose 1.9.3 is in use) exposes a progress flow for custom back animations.
- **Trend sources:** muz.li 2026 mobile trends (gesture + haptics pairing, subtle parallax, bottom sheets for secondary content, depth by luminance).

## 3. Principles for 8.0
1. **One vocabulary.** All motion uses named specs in one file (`MotionSpecs`).
2. **Match intensity to frequency.** Rows and scrolling: quiet. Player, sheets, shared elements: expressive.
3. **Every gesture has a haptic**, native types only.
4. **Everything interruptible.** Springs for anything a finger can grab; no animation that blocks input.
5. **Cheap.** Transform/alpha/draw only, one infinite animation max.
6. **Never longer than 500 ms** for a single transition.

## 4. Motion specs (the vocabulary)
| Name | Definition | Used for |
|---|---|---|
| `Press` | tween 90 ms ease-out to scale 0.96 | press-in |
| `Release` | spring damping 0.6, stiffness 600 | press release, small pops |
| `Settle` | spring damping 0.8, stiffness 400 | positions that move to rest (sheets, bars, tab labels) |
| `Playful` | spring damping 0.55, stiffness 300 | play button, star, cover squish |
| `Fade` | tween 160 ms, cubic-bezier(0.23, 1, 0.32, 1) | fades in/out |
| `Enter` | tween 240 ms same curve | content entering |
| `Exit` | tween 160 ms | content leaving |
| `Stagger` | 45 ms per item, max 8 items | entrance choreography |

## 5. Work plan

### Phase 1: vocabulary and library
1. `MotionSpecs` object; `bouncyClick` moved to Press/Release (less wobble, asymmetric).
2. **Hide-on-scroll header:** tabs bar slides up and fades as you scroll down, returns on scroll up, snaps to fully shown or hidden when scrolling stops; reset on tab change. Implemented with a nested-scroll connection and a layout lambda (no recomposition).
3. **Current-song wipe:** the accent bar sweeps in from the left in ~160 ms when a song becomes current; text colour follows once past 35%.
4. **Album and artist shared cover:** the cover flies from the grid/row into the detail header and back. Scope passed with a CompositionLocal.
5. **Entrance choreography** for album grid and artist rows (first 8 items, 45 ms stagger, once per tab visit).
6. **Sheets:** drag the header to dismiss (velocity + distance), rows stagger in at 45 ms.
7. **Haptics:** tab change (SegmentTick), shuffle/repeat (ToggleOn/ToggleOff), mini play/pause and skip, pager settle, sheet confirm.

### Phase 2: player
1. **Predictive back** for the player: while the back swipe is held the player scales to 0.92 with growing corner radius and slides; releasing commits; cancel springs back.
2. **Velocity-aware pull-down** (draggable with flick detection, rubber-band damping, haptic at the threshold) replacing the distance-only pointer handler.
3. **Open choreography:** title, seek bar, controls and utility row rise in with 45 ms stagger after the shared cover lands.
4. **Play/pause flash** on the cover: a large translucent glyph scales 0.7 to 1.15 and fades in 450 ms.
5. **Mini player bump:** on song change the bar does a quick 1.0 to 1.03 to 1.0 scale spring.
6. **Cover/title coupling:** while swiping the cover, the title block slides a fraction in the same direction and fades, so text and picture feel connected.
7. **Welcome choreography:** logo springs in, ask-rows stagger, button rises last.
8. **Pull-down feedback:** player scales slightly (to 0.97) with the pull and gets a haptic when the dismiss threshold is crossed.

### Phase 3: verify and release
- Compile and render screenshots of settled states (library, albums, player, welcome, plus a sheet).
- Review the code for per-frame recomposition (all new state read in draw/layout/graphicsLayer).
- Release 8.0.0 with notes.

## 6. Acceptance checks
| Item | How it is checked |
|---|---|
| Single vocabulary | grep shows no raw `spring(dampingRatio` outside `MotionSpecs` in new/changed code |
| No per-frame recomposition | new animated values are read only inside graphicsLayer/drawBehind/layout lambdas, or in leaf composables |
| Haptics present | each gesture in the list above calls the planned type |
| Predictive back | player closes through `PredictiveBackHandler`; cancel restores state |
| Visual regressions | CI screenshots match the 7.0 layout |
| Build | CI green, APK published |

## 7. Risks
- Shared elements between AnimatedContent pages can flicker with lazy items; mitigated by sharing only the cover and falling back to no sharing if the scope is missing (tests).
- Hide-on-scroll can fight the A-Z scroller; the scroller is unaffected because it scrolls the list directly, and the header re-shows on tab change.
- Predictive back needs the device back gesture enabled; otherwise the system back button still closes the player through the same handler.
- Motion cannot be fully proven in static screenshots; the user's feedback on feel decides tuning.

## 8. Out of scope
Lyrics, audio-reactive visuals (the player exposes no audio data), widgets, equalizer UI.
