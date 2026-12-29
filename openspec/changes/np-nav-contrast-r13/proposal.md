# np-nav-contrast-r13 — Readable non-current lines in over-video lyrics Navigation

## Why
In the synced lyrics Navigation mode over a fullscreen background song video, non-current
lines are hard to read over very bright video. Adjacent lines used 60 % white and farther lines
40 %, and `VideoLyricLine` also scaled their shadows by the same low alpha, so on pure white or
light grey video their local shadow nearly vanished. On API 31+ the host blur only smooths the
frame (it does not darken a bright one); below API 31 the existing light radial vignette helps
only slightly.

## What Changes
- Raise synced Navigation non-current fill alphas: adjacent (`NAV_SIDE_ALPHA`) `.60 -> .86`,
  farther (`NAV_FAR_ALPHA`) `.40 -> .70`.
- Give non-current Navigation lines and their translations a dedicated full-strength soft local
  shadow (`tight` black .95 / 4 dp blur, `wide` black .82 / 26 dp blur) decoupled from the
  translucent fill through the new `VideoLyricLine(shadowAlpha = ...)` parameter; same geometry
  and no new layer. The current line keeps its 26 sp ExtraBold 100 % fill and base `.80/.65`
  shadow and stays clearly dominant.
- Keep everything else unchanged: one-line view, plain lyrics block and plain Navigation,
  current line, in-cover and non-video lyrics; no boxes, panels, strokes, full-panel scrim,
  strings, preferences, dependencies, schema, version or tests.
