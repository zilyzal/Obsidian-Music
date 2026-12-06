# Obsidian Music 8.1 — Motion Part 2 and UI Polish Roadmap

**Goal:** Finish the motion items deferred from 8.0 and make the player and first-run feel as considered as the library.

**Spec:** `2026-12-06-obsidian-8-0-motion-roadmap.md` (principles, `MotionSpecs`).

## Global Constraints
- Android 16 only, Compose BOM 2026.02.00, no new dependencies, flat solid design.
- Animate transform/alpha only; UI motion under 300 ms; springs with low bounce; frequent surfaces (rows, scrolling) stay quiet.
- Entrances run once per composition and never block input.

## Audit of 8.0.0 (what still feels flat)
1. Play/pause in the full player changes only the button; nothing confirms it on the cover.
2. Changing song changes the mini player content with no sign of life on the bar itself.
3. Cover swipe moves the cover only; neighbours slide at the same speed (no depth).
4. First-run screen appears all at once; it is the first impression and the only unanimated screen.
5. Tab labels have no press feedback.
6. Mini player progress line jumps in steps with the position poll.

## Plan
| # | Item | File | Spec |
|---|------|------|------|
| 1 | Cover flash on play/pause | NowPlaying.kt | Dark circle with glyph scales 0.7→1.1, fades out in 450 ms; skipped on first composition |
| 2 | Mini bump on song change | MiniPlayer.kt | Bar scaleY 1→1.04→1 spring (`playful`), keyed to track id |
| 3 | Cover parallax | NowPlaying.kt | `parallax = true` on the player pager |
| 4 | Welcome choreography | Welcome.kt | Logo springs in from 0.6 scale; title, body, rows, button rise with 45 ms stagger via `riseIn` |
| 5 | Tab press feedback | TopBar.kt | `bouncyClick` on tab labels |
| 6 | Mini progress smoothing | MiniPlayer.kt | Line drawn from the live position already; keep, verify no layout cost |

## Acceptance
- Build and screenshots succeed; static layouts unchanged (`LocalRiseIn=false` in tests).
- No new recomposition of the library on song change.
- Release as 8.1.0 with notes and README link.

## Risks
- Flash must not fire when the player opens already playing → guard with a first-run flag.
- Parallax needs the pager offset; reuse the existing `parallax` branch in TrackPager.
