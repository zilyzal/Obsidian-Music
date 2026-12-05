# Obsidian Music 6.1: richer UI, harmonious colour

## Diagnosis (from the 6.0.0 screenshots)
1. **Colour clash.** `accent2` (hue +55°) rendered lime next to a peach accent: Shuffle looked pasted on. Two unrelated brights on one screen read as a mistake.
2. **Too simple.** Everything is one tone, one radius, one layout: a plain list, a plain player column. No depth, no hierarchy beyond the single bright block, little to look at between taps.

## Design rules for 6.1
- One bright colour (accent). Second tone is an *analogous* tint (hue +18°, softer), used only for small marks (star, active chips), never for large buttons.
- Secondary buttons are **tonal**: raised container fill, accent icon and label.
- Depth through layering, not effects: stacked plates, overlapping shapes, scale/parallax, varied corner shapes.
- Personality through shape: covers alternate cookie / squircle / round (stable per song), as on albums.
- Information density: quick filters, counts, durations, album line.

## Roadmap
### A. Colour system
- accent2 -> analogous tint; add `tonal` button style (container fill, accent ink).
- Shuffle/Play row: Play = bright, Shuffle = tonal. Chips on: accent. Star on: accent2.
- Bolder background: larger lighter shapes, one ring outline, in the page tone.

### B. Library
- Quick filter chips under the tabs (Latest, Favorites, Recent, Most played, A-Z, Oldest, Longest) with icons; replaces the need for the view sheet (pill still opens it).
- Songs summary line ("42 songs · 2 h 51 min") above Play/Shuffle.
- Row covers in varied shapes; playing row gets an accent block (kept).
- Tab strip gets icons.
- First 10 rows stagger in on screen entry; rows afterwards stay plain for speed.
- Album grid: staggered second column, varied cover shapes; artist rows keep circles.

### C. Full player
- Cover pager shows neighbours peeking at the sides, scaled and dimmed by distance (parallax), swipe unchanged.
- Two stacked plates behind the cover (container tones, rotated) for depth.
- Album line under the artist; track info row with duration chip.
- Star tap: spring pop + ring burst.
- Play button: expanding ring pulse on tap.
- Seek thumb squishes while dragging (already grows).

### D. Mini player
- Cover uses the same varied shapes; bump on song change via pager already.

### E. Verification
- Paparazzi renders library, albums, player, welcome with real-looking data and 3 accent colours; review each before release.
- Release 6.1.0.

## Out of scope
Fast scroller, lyrics, real audio visualiser (no audio-session data is exposed by the player).
