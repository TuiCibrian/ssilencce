# fixer-h1-legacy-fw12e — legacy video scrim anchored to controls

## Why

`rereview-fw12e/REVIEW.md` left one H1 blocker: in the legacy player with a Fullscreen
background song video, legacy FullCover in landscape puts its title/artist/favorite/menu
row above the start of the fixed bottom scrim ramp (`0.36 h` -> `0.88` only at `~0.45 h`),
so the controls fall below WCAG AA on a white video frame.

## What Changes

- `SongVideoBackgroundHost` measures the top of the visible legacy playback controls block
  (`playbackControlsContainer`/`playbackControlsFragment`/action rows/expressive title
  container) relative to the scrim via `OnLayoutChangeListener` and `getLocationInWindow`
  (no per-frame work). The bottom band is anchored to that measured top: a 40 dp fade above
  it, then a 0.88 -> 0.94 alpha band below. Falls back to the existing fixed ramp when no
  anchor is available; landscape side-column styles keep the side band; top strip, compact
  Peek gradient, transparent centre (decision 3A) and Aurora are unchanged.
