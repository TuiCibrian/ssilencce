# DOCS_DELTA — fixer-h1-legacy-fw12e

## Root cause

Legacy `SongVideoBackgroundHost` used a fixed bottom gradient starting at `0.36 h` and
reaching 0.88 alpha only at about `0.45 h`, which assumes controls sit in the lower half.
Legacy FullCover landscape has a bottom-anchored ~246–258 dp control block, so its top row
(title/artist/favorite/menu) sits at about `0.34–0.40 h` and fell outside/at the transparent
start of that ramp on white frames.

## docs/CODE_MAP.md

- `ui/screen/player/video/SongVideoBackgroundHost.kt` — **Responsibilities:** add layout-based
  control-block measurement (`OnLayoutChangeListener` + `getLocationInWindow`, cleared on
  release) for the visible legacy controls views (`playbackControlsContainer`,
  `playbackControlsFragment`, `actionContainer`, `bottomActionContainer`, `actionGroup`,
  `titleContainer`); the non-side-band bottom gradient is anchored to the measured top with
  a 40 dp fade above and 0.88→0.94 alpha below, falling back to the fixed 0.36 h ramp when
  unmeasured; compact Peek, top strip, landscape side band and Aurora are unchanged.
  **Related files:** `ui/screen/player/cover/CoverPagerFragment.kt`.

## docs/FEATURES.md / docs/MISSING_FEATURES.md / AGENTS.md / docs/agents/domain.md

- No changes required.

## ADR

- No new ADR required (follows existing decision 3A and ADR-087/ADR-080 song-video chrome).

## Decisions

- Landscape styles that already use the right-side control band (`sideControls` and
  `w > h`, i.e. every legacy landscape style except FullCover) keep their existing band and
  fixed bottom ramp because their controls live in the right column and were already AA;
  anchored bottom bands apply in portrait for all legacy styles and in FullCover landscape.
