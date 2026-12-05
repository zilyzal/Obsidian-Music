# Obsidian Music 6.0 ground-up overhaul

**Why:** 5.0.0's carousel + dock player was hand-rolled gesture code that shipped unseen, and felt worse and broken. Root cause: no way to see the UI before release, and too much custom machinery.

## Principles
1. See it before shipping: CI renders screens with Paparazzi to PNGs (branch `shots`); review before every release.
2. One design system: flat solid colour blocks derived from the cover (Skin: bg, container, containerHigh, accent, accent2, onAccent). No glass, no gradients as decoration.
3. Standard parts over custom gestures: `HorizontalPager` for swiping songs (mini + full player), `BottomSheet` for every menu.
4. Colour is read in the draw phase (`skinBlock`), so a song change repaints instead of recomposing.
5. Motion only where it answers a touch: jelly press, stretching tab block, cookie/circle play button, wavy seek bar, ink-spread background, shared cover transition, equalizer.

## Screens
- Library: top bar (view picker, shuffle, search), tab strip, flat lazy lists/grid, detail pages.
- Mini player: one accent block, pager swipe, progress line.
- Full player: header, cover pager, title, wavy seek, controls (shuffle, prev, play, next, star), repeat/sleep/up-next chips, pull-down to close.
- Sheets: view picker, song menu, up next, sleep timer. Welcome and empty states on the same blocks.

## Performance
Windowed queue, cached covers, no per-row animation, lazy lists with keys + content types, baseline profile.

## Risks
Pager re-centre flicker (mitigated with `requestScrollToPage` in the same frame); unverified on device until the user tries it.
