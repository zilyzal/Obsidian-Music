# Obsidian Music 7.0: from Material blocks to a typographic "poster" design

## What the user said
Too many useless things at the top; the Latest/Favorites chip line duplicates the top bar; everything looks the same and too Material. Wants a more modern design, researched.

## Research (Dec 2026)
- muz.li "Mobile App Design Trends 2026": dark-first palettes with 4+ surface levels, depth from luminance steps and borders rather than shadows, thumb-zone primary actions, bottom sheets for secondary content, haptics tied to gestures, subtle parallax.
- daisyUI "Bold and experimental UI": hard grids, exposed structure, flat fills, big/condensed type, high contrast, saturated colour.
- Editorial/brutalist music player references (Spotify neubrutalist concepts, Apple Music editorial voice): cover-forward, big heavy type, few containers, sharp or small radii.

## Diagnosis of 6.2
Every element is a pill or a rounded tonal block (the Material 3 Expressive look). Nothing has hierarchy: header pill, tab pill, chip pills, summary, two big buttons all compete before the first song.

## Direction: "Poster"
Typography and the cover do the work; containers only where they carry meaning.
- Type: Sora ExtraBold for headings (tight tracking), Manrope for lists.
- Shape: small radii (8-14dp) and straight edges; circles only for artists. No cookie shapes, no pill rows.
- Colour: still the song's cover colour, one flat page colour, one bright accent. No decorative circles.
- Depth: full-bleed cover, edge-to-edge accent mini bar, luminance steps.
- Icons are bare glyphs, not buttons-in-circles. Active = accent tint.

## Screens
1. **Header:** one line. Typographic tabs "Songs  Albums  Artists" (26sp, selected is bright with an accent underline that grows), search icon at right. Nothing else. No chips, no shuffle icon, no view pill up here.
2. **Songs list header (scrolls with list):** `Latest v   15 songs · 57 min          shuffle  PLAY` on one line; the view name opens the view sheet. Replaces pill, chips, summary, two buttons.
3. **Rows:** square 10dp-radius covers, no row containers; the playing row is a full-width accent bar with equalizer; swipe right = play next.
4. **Albums:** 2-column grid, straight-ish covers, bold names. **Artists:** circles.
5. **Mini player:** edge-to-edge accent bar docked to the screen bottom (extends behind the nav bar), thin progress line on its top edge, square cover, swipe title to skip, swipe up to open.
6. **Full player:** full-bleed square cover at the top with rounded bottom edge, close/queue floating on the cover, heavy title below, thin straight seek bar, bare-icon controls with a single accent play block (circle when paused, squircle when playing), text-and-icon utility row.
7. **Sheets:** straight list rows with accent selection and check mark, no tonal fills.
8. **Welcome/empty states:** same rules.

## Keep
Pager swiping, swipe-to-queue, A-Z scroller, seek bubble, marquee, skeleton loading, warm-hue colour fix.

## Verify
Paparazzi screenshots of library, albums, player, welcome in two accent colours; release 7.0.0.
