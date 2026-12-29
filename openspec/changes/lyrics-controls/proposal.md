# Subtle lyrics overlay controls

## Why

Run 7 replaces the inline lyrics layer's three translucent glass circle buttons with the shared
"Subtle overlay controls" language: ghost icons at 60 % alpha, no chips, backgrounds or borders, so
the lyrics stay the visual focus in Now Playing. The compact (over the cover) and fullscreen lyrics
layers must look and behave identically.

## What Changes

- Replace the overflow / expand-collapse / close glass buttons with one top-end row of ghost icons:
  40 dp touch targets, 20 dp R2-rounded icons, 12 dp gaps, 8 dp top/end inset and 60 % alpha.
- Keep the row order more (vertical dots), expand/collapse, close; only the expand glyph swaps to
  the collapse glyph when fullscreen. The overflow menu, expand/collapse and hide actions are kept.
- Share the exact same row, anchor, icon size and tint between the compact cover overlay and the
  fullscreen lyrics surface so switching sizes does not move or restyle the controls.
- Keep 64 dp top content padding in both layouts so the first lyric line clears the control row.
- Add R2-rounded vector drawables for the four glyphs (more, expand, collapse, close).
