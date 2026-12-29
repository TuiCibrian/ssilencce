# Docs delta - lyrics-controls

## docs/FEATURES.md

### Update in place

- Line "**Inline lyrics controls**" - replace the glass-button description with:

  - **Inline lyrics controls** - The inline layer has a single top-end row of subtle ghost controls
    (overflow with a vertical-dots glyph, expand/collapse and close) with no chips, backgrounds or
    borders. Icons are 20 dp at 60 % alpha inside 40 dp touch targets with 12 dp gaps and an 8 dp
    top/end inset. Compact over-the-cover lyrics and fullscreen lyrics share the same row, anchor,
    icon size and alpha; only the expand icon swaps to collapse. Content top padding keeps the first
    lyric line clear of the row.

## docs/CODE_MAP.md

### Update in place

- `ui/screen/lyrics/InlineLyrics.kt` entry:
  - **Responsibilities:** replace "top-end translucent glass overflow/expand/close buttons with 48 dp
    targets and content descriptions" with "single top-end row of shared subtle overlay controls
    (20 dp R2-rounded ghost icons at 60 % alpha, 40 dp touch targets, 12 dp gaps, 8 dp inset; overflow,
    expand/collapse and close)".
  - **Related files:** add `res/drawable/ic_lyrics_more_24dp.xml`,
    `res/drawable/ic_lyrics_expand_24dp.xml`, `res/drawable/ic_lyrics_collapse_24dp.xml`,
    `res/drawable/ic_lyrics_close_24dp.xml`.
  - **Notes:** add "The controls use the same row, anchor, icon size and tint in compact and fullscreen
    lyrics; 64 dp top content padding keeps the first lyric line clear of the row."
- `ui/screen/lyrics/InlineLyricsFullscreen.kt` entry: in **Related files**, replace
  `res/drawable/ic_close_fullscreen_24dp.xml` with `res/drawable/ic_lyrics_collapse_24dp.xml` (the
  fullscreen surface now renders the shared subtle row).
- Change summary around line 8527 (`ui/screen/lyrics/InlineLyrics.kt`, ...): replace "inline cover
  lyrics with a top-end glass tool row and overflow" with "inline cover lyrics with a shared top-end
  subtle ghost tool row (20 dp icons, 40 dp targets, 60 % alpha) and overflow", and add
  `res/drawable/ic_lyrics_more_24dp.xml`, `ic_lyrics_expand_24dp.xml`, `ic_lyrics_collapse_24dp.xml`,
  `ic_lyrics_close_24dp.xml` to the file list.

### Add

- `res/drawable/ic_lyrics_more_24dp.xml` - R2-rounded vertical-dots glyph for the inline lyrics
  overflow control (24 dp viewport, white tint, round joins).
- `res/drawable/ic_lyrics_expand_24dp.xml` - R2-rounded outward corner-bracket glyph for expanding
  inline lyrics to fullscreen.
- `res/drawable/ic_lyrics_collapse_24dp.xml` - R2-rounded inward corner-bracket glyph for collapsing
  fullscreen lyrics.
- `res/drawable/ic_lyrics_close_24dp.xml` - R2-rounded X glyph for hiding lyrics.

## docs/MISSING_FEATURES.md

- No change. This is a visual refinement of an existing feature.

## AGENTS.md

- Repository Code Map, `ui/screen/lyrics/` entry: no change required (the condensed map does not name
  the control style); optionally note that the inline lyric controls are subtle ghost icons shared by
  compact and fullscreen.

## ADR

- No architectural decision. Visual-only refinement of the existing inline lyrics layer (ADR-074).

## Decisions

- "Same place" is implemented as the same anchor relative to each lyrics surface (top-end, 8 dp inset)
  with one shared row composable, as the brief defines it. The compact surface is the cover area and
  the fullscreen surface is the fullscreen overlay; both use the identical row, icon size and alpha,
  so the row does not shift or restyle when the icon swaps or the layout changes.
- The compact lyrics tint follows the existing appearance split: Aurora and fullscreen use
  `AuroraDesign.foreground`, legacy over-the-cover lyrics keep the player theme's `onSurface`, both at
  60 % alpha. This preserves the legacy player styles' legibility without changing their behavior.
- The 64 dp content top padding is retained (row ends at 48 dp, leaving 16 dp clearance) instead of
  changing the lyrics scroll geometry.
- The old `ic_close_fullscreen_24dp` drawable is left in place (it was added for the previous glass row)
  to avoid unrelated resource deletions; the new control uses its own R2-rounded glyph.
- The subtle row is implemented privately in `InlineLyrics.kt` (the lyrics lane) following the shared
  visual contract; no cross-lane Compose component is introduced so parallel lanes stay independent.
