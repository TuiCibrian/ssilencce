# Lyrics top controls on the screen corner

## Why

The inline and fullscreen lyrics rows are anchored to the lyrics container. In Now Playing the
inline container is the square cover area, so the overflow/expand/close ghost controls float in
the middle of the screen instead of the top-right corner. The user wants them at the screen's
top-right corner in both modes, just below the status bar inset and aligned with the other
floating top controls.

## What Changes

- Move the lyrics top controls (overflow, expand/collapse, close) out of `InlineLyricsLayer`
  into a reusable `LyricsTopControls` host that renders the same ghost row and owns the
  source picker and translation editor.
- Host that row at the player root as a top-end overlay for inline lyrics, and inside the
  fullscreen lyrics surface for fullscreen lyrics, both using `WindowInsets.safeDrawing`
  (top + horizontal) with the 4 dp end / 1 dp top insets of the floating header circles.
- Keep the 56 dp (`AuroraDesign.floatingCircleSize`) targets, 24 dp icons at 60 % alpha,
  12 dp gaps and the existing content descriptions.
- Keep "Select lyrics" working from the moved row through a shared selection request so the
  active lyrics layer opens the selection sheet.
- Do not change the lyrics content position (72 dp content top padding still clears the row).
