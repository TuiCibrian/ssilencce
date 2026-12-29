# fixer-high-fw12g — fw12g review fixes

## Why

`review-fw12g` failed the fw12g wave with four HIGH findings and the coordinator added the
scoped MEDIUM follow-ups:

- H1: legacy landscape over-video one-line lyric can collapse to 1 px / tap area spans the
  controls column. Make the legacy controls geometry (side column vs bottom block)
  geometry-based, never collapse a free band silently, and confine the lyrics tap area to the
  free area on legacy side columns.
- H2 (brief M2): legacy light-theme lyrics navigation icons over fullscreen video render dark;
  they must be white (over-video tint) with icon shadow while no-video lyrics keep theme colors.
- H3: wide lyric shadow is clipped on translucent text (translation, plain lines, non-current
  navigation lines) by the `graphicsLayer` alpha layer; move alpha into text/shadow colors.
- H4: legacy Expressive landscape hosts video overlays on the unpadded root, ignoring system
  bars, cutout and navigation ribbon; host them inside the padded `insetsConsumer`.
- M1: re-apply the video lyrics sheet drag lock after panel collapse/expand and scope it to
  scrollable lyrics surfaces so normal sheet dragging still works.
- M2: plain block bottom inset and short plain vertical centering (clear of hidden bottom bar,
  navigation ribbon and safe bottom inset).

## What Changes

- `ui/screen/player/video/VideoChromeAutoHide.kt`: geometry-based free-area classification
  (`freeAreaOnly`), padded content coordinates.
- `ui/screen/lyrics/VideoOverlayLyrics.kt`: never-collapse allowed band, tap area confined to the
  free band on legacy side columns, alpha in text/shadow colors (no alpha layer),
  safe/hidden-bar bottom reserve + centered short plain viewport, over-video flag for the
  navigation controls.
- `ui/screen/lyrics/LyricsTopControls.kt`: `overVideo` tint override (`AuroraDesign.foreground`).
- `ui/component/base/AbsPlayerFragment.kt`: host video overlays/controller in the padded
  `insetsConsumer` when present (Expressive landscape), scope sheet drag lock to scrollable
  lyrics, pass over-video flag.
- `ui/component/base/AbsSlidingMusicPanelActivity.kt`: re-apply sheet drag lock on panel
  callbacks.
- `ui/screen/player/PlayerViewModel.kt`: add `freeAreaOnly` to `VideoLyricsControlsBounds`.

No schema, preferences, strings, versions, tests, or maintained docs (DOCS_DELTA.md only).
