# Obsidian Music 6.2: gestures, A-Z navigation, colour tuning

## Findings from 6.1 screenshots and use
- Warm covers (orange, yellow, red) give brown pages: same HSV value looks darker than blue or teal.
- The list is only tap and long-press; no quick gesture for the most common secondary action (play next).
- A-Z view is a flat list with no way to jump.
- The mini player only opens by tap; seeking gives no time feedback while dragging; long titles are cut off; loading is a bare spinner.

## Roadmap
1. **Colour:** perceptual correction for warm hues (lower saturation, higher value) on page and containers. Verify with orange, yellow, teal, purple.
2. **Rows:** swipe a song to the right to play it next (soft accent block with icon reveals, haptic on commit, row snaps back).
3. **A-Z:** letter headers in the list and a letter scroller on the right edge (drag or tap, haptic tick per letter).
4. **Mini player:** swipe up to open the full player.
5. **Seek bar:** time bubble above the handle while dragging.
6. **Titles:** long titles in the full player scroll slowly (marquee) instead of ellipsis.
7. **Loading:** skeleton rows with a soft pulse instead of the spinner.
8. **Verify and release 6.2.0.**

## Out of scope
Lyrics, equalizer, playback speed, widgets.
