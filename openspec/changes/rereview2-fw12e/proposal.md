# Proposal — rereview2-fw12e

## Why

`rereview-fw12e/REVIEW.md` left one H1 blocker: in the legacy player with a fullscreen
background song video, legacy FullCover landscape put its title/artist/favorite/menu row
above the fixed bottom scrim ramp (`0.36 h`, reaching 0.88 only at `~0.45 h`), so the
controls fell below WCAG AA on a white video frame. `fixer-h1-legacy-fw12e` changed only
`app/src/main/java/com/ssilencce/ui/screen/player/video/SongVideoBackgroundHost.kt`
(plus its four openspec records). This worker performs one read-only re-review of that
single-file delta, with no source edits, no device and no build.

## What Changes

- Inspect the fixer-h1-legacy delta against the `rereview-fw12e` tree (only
  `SongVideoBackgroundHost.kt` changed in app source).
- Verify the legacy bottom band anchors to the measured visible controls top for every
  legacy style in portrait and landscape, including FullCover landscape.
- Verify WCAG AA contrast math over a worst-case white frame, centre transparency
  (decision 3A), no per-frame work and no listener leaks, and that Aurora is untouched.
- Write `REVIEW.md` with an explicit PASS/FAIL, plus `tasks.md`, `DOCS_DELTA.md` and
  `STATUS`. No source/resource/docs/build changes.
