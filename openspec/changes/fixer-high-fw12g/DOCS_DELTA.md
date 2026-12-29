# DOCS_DELTA — fixer-high-fw12g

Focused fixes for the `review-fw12g` findings H1 (brief H1), H2 (brief M2), H3, H4,
M1 and M2. No schema, preference, string, version, test, manifest or Gradle change; no new ADR.
`maintained docs were not edited by this worker.

## Root causes found

- **H1 — legacy landscape free-area classification / tap area:** `LegacyVideoChromeController.
  updateControlsBounds` unioned the visible XML control views and classified a landscape side
  column with fixed width fractions (and the placement recomputed `rightColumn` again). In
  addition the one-line reserved tap layer was always full-width, so in legacy Default
  landscape the lyric's tap layer covered the whole controls column (a tap on "When the song
  ends" opened lyrics Navigation instead of the control; reproduced on device). Fix:
  `updateControlsBounds` now clamps the measured control rect to the padded content box and
  picks the free area from geometry (landscape, right-anchored block, usable left band and
  larger free-area side than top band); it publishes `rightColumn` + `freeAreaOnly`.
  `rememberVideoLyricsPlacement` drops the decorative top-button clearance when the free band
  would otherwise collapse (never 1 px), confines the legend side-column lyric/tap area to the
  free band (`tapLeftPx`/`tapWidthDp`, no overlap with the controls column), and leaves
  portrait/Aurora behavior unchanged. The on-device Default landscape screenshot at a
  non-blank line shows the lyric beside the controls; tapping the lyric opens Navigation and
  tapping a control still activates the control.
- **H2 (brief M2) — light-theme navigation controls over video:** `InlineLyricsControls` tinted
  legacy Navigation buttons with `MaterialTheme.colorScheme.onSurface` (dark in a light theme).
  Fix: `LyricsTopControls`/`InlineLyricsControls` gain `overVideo: Boolean = false`;
  `VideoOverlayLyrics.VideoNavigationLayout` passes `overVideo = true`, which uses
  `AuroraDesign.foreground` (same over-video white as Aurora) with the existing icon shadow.
  No-video lyrics controls keep their theme colors; the corner show/hide button and hidden
  bottom bar were already white with the icon shadow (verified in light-theme proof).
- **H3 — wide shadow clipped on translucent lines:** `VideoLyricLine` wrapped lines with
  `graphicsLayer { alpha = alpha }` when `alpha < 1f`, which clips drawing (including the
  26 dp wide shadow) to the layer bounds. Fix: removed the alpha layer; line and shadow
  colors now carry the alpha (`Color.White.copy(alpha = alpha)` and shadow alpha multiplied by
  `alpha`), so translation, plain lines and non-current Navigation lines keep the full
  unclipped shadow. Opaque one-line output is unchanged.
- **H4 — Expressive landscape ignored system bars/cutout/navigation ribbon for the over-video
  overlay:** `AbsPlayerFragment` added the video lyrics overlay, legacy hidden overlay and
  `LegacyVideoChromeController` to the unpadded fragment root while Expressive landscape pads
  its inner `insetsConsumer` container (the overlay assumed the root handled insets and did
  not apply safe-drawing insets). Fix: `videoOverlayHost(root)` selects
  `R.id.insetsConsumer` when present (Expressive landscape), and the controller plus video
  lyrics/hidden overlays are hosted there, matching the padded Default/Plain/M3 roots
  (`insetsConsumer` is absent in portrait and all other players, so their hosts are
  unchanged). The corner button, lyric placement and hidden play/pause bar now respect the
  content box/cutout/navigation bar in Expressive landscape. Additionally, rotating to
  legacy Expressive landscape crashed before the overlay could render:
  `MaterialButtonGroup` in `layout-land/fragment_expressive_player.xml` (`actionGroup`,
  `overflowMode="wrap"`) throws "wrap overflow mode is not compatible with wrap_content layout
  width" when ConstraintLayout measures it with an AT_MOST spec through the unconstrained
  inner `insetsConsumer`; the inner container is now constrained to the parent and the
  landscape `actionGroup` no longer requests wrap overflow (the six 48 dp buttons fit the
  right column; narrower widths fall back to the default overflow menu). This is a minimal
  layout fix required for the Expressive landscape proof and for users to open Expressive in
  landscape at all.
- **M1 — sheet drag lock reset by panel callbacks:** `AbsSlidingMusicPanelActivity.
  onPanelExpanded` unconditionally set `bottomSheetBehavior.isDraggable = true`, dropping the
  over-video lyrics drag lock; the lock was also applied to the one-line view. Fix: the lock
  is applied only while the over-video lyrics surface is scrollable (Navigation or plain
  block), `onPanelExpanded` re-applies `!videoLyricsSheetDragLocked`, and normal sheet dragging
  works when no video lyrics are shown and in the one-line video lyrics view.
- **M2 — plain lyrics bottom inset and short-text centering:** the plain block ignored the
  hidden bottom bar / safe bottom / navigation-ribbon inset when chrome was hidden and did not
  vertically center short text inside its 160 dp viewport because `verticalScroll` measured
  the column unbounded. Fix: `rememberVideoLyricsPlacement` takes `bottomInsetPx`, reserves
  `safeDrawing` bottom + navigation-ribbon inset + the 50 dp hidden bottom bar (plain hidden
  band), keeps the visible plain block above the bottom inset in landscape side columns, and
  centers the plain block in the available band; `PlainVideoLyrics` now uses a 160 dp
  `heightIn(min,max)` viewport Box with `contentAlignment = Center` around the scrollable
  Column, so short plain lines are vertically centered and the 160 dp tap area matches the
  viewport.

## Stale lines to update in maintained docs

### docs/FEATURES.md

In the **Song videos and GIFs** bullet (the fw12g over-video lyrics sentences) replace/update:

- Replace "(the alpha graphics layer is skipped for fully opaque lines)" with: translucency
  for translation lines, plain lines and non-current Navigation lines is applied in the text
  and shadow colors (no `graphicsLayer` alpha), so the wide 26 dp shadow is never clipped on
  any line.
- Remove "landscape centers in the free area beside the controls column in Aurora (legacy
  Default landscape is a known inherited limitation: the full-height XML controls column can
  be treated as a bottom block and leave the one-line lyric undrawn, while the hidden
  play/pause bar still renders there)" and state: landscape legacy styles classify the visible
  XML controls by geometry (right-anchored side column vs bottom block, clamped to the padded
  content box); controls visible centers the lyric in the free area beside the side column or
  above the bottom block, chrome hidden centers it on the screen, and a short band drops the
  decorative top clearance instead of collapsing to 1 px. Legacy Expressive landscape hosts
  the video overlay/controller in its padded `insetsConsumer`, so the lyric, corner button and
  hidden play/pause bar respect system bars, cutout and navigation ribbon on every legacy
  landscape layout.
- Tap area sentence: "Tapping the lyric or its full-width >=160 dp centered reserved area ..."
  → keep full-width for portrait/Aurora; in legacy landscape side columns the reserved tap
  area is confined horizontally to the same free band as the lyric so it never covers the XML
  controls column (including during gaps), while portrait/Aurora keep the full-width reserved
  area.
- Sheet drag sentence "(the Now Playing bottom-sheet drag is locked while over-video lyrics
  are active)" → locked only while the over-video lyrics surface is scrollable (Navigation or
  plain block); the lock is re-applied after panel collapse/expand, and normal sheet dragging
  still works when no video lyrics are shown or while the synced one-line view is shown.
- Plain lyrics sentence: add that the plain block reserves the safe bottom inset, the
  navigation-ribbon inset and the 50 dp hidden bottom bar when chrome is hidden, stays above
  the bottom inset in landscape side columns, and vertically centers short plain text inside
  its 160 dp viewport.
- Navigation top controls sentence: add that legacy Navigation three-dots/close icons are
  white (`AuroraDesign.foreground`, 60 % alpha) with the icon shadow over fullscreen video in
  light and dark themes; no-video lyrics controls keep the theme onSurface color.

### docs/CODE_MAP.md

- `ui/screen/player/video/VideoChromeAutoHide.kt` — update `LegacyVideoChromeController`:
  `updateControlsBounds` clamps measured visible control rects to the padded content box and
  classifies the free area from geometry (`rightColumn` + `freeAreaOnly`: landscape,
  right-anchored controls block, usable left width >= 15 %, left-band area >= top-band area;
  no fixed 0.30/0.75 heuristics).
- `ui/screen/player/PlayerViewModel.kt` — `VideoLyricsControlsBounds` gains `freeAreaOnly:
  Boolean = false` (legacy side columns confine lyric/tap area to the free band).
- `ui/screen/lyrics/VideoOverlayLyrics.kt` — update: `VideoLyricsPlacement` adds `tapLeftPx`
  and `tapWidthDp`; `rememberVideoLyricsPlacement` never collapses the visible band
  (`effectiveVisibleTopPx` drops the top-button clearance when the raw band is shorter than
  `LYRIC_TAP_MIN_HEIGHT`), confines the legacy side-column tap layer to the free band
  (`freeAreaOnly`), accepts `bottomInsetPx`, reserves `safeDrawing` bottom +
  `navigation-ribbon + 50 dp hidden bottom bar` for plain lyrics (`HIDDEN_VIDEO_BAR_RESERVED_
  HEIGHT`) in both the visible side column and hidden band, centers short plain text;
  `PlainVideoLyrics` wraps the scrollable Column in a 160 dp `heightIn` viewport Box with
  `contentAlignment = Center` (tap/onSizeChanged on the Box, verticalScroll on the Column);
  `VideoLyricLine` applies alpha in text/shadow colors (no `graphicsLayer` alpha layer);
  `VideoNavigationLayout` calls `LyricsTopControls(overVideo = true)`.
- `ui/screen/lyrics/LyricsTopControls.kt` — update: new `overVideo: Boolean = false` on
  `LyricsTopControls`/`InlineLyricsControls`; `overVideo` uses `AuroraDesign.foreground` at
  60 % alpha with `iconShadow` for legacy over-video Navigation (no-video lyrics keep
  `onSurface` / Aurora behavior).
- `ui/component/base/AbsPlayerFragment.kt` — update: `videoOverlayHost(root)` finds
  `R.id.insetsConsumer` (Expressive landscape) and hosts the legacy video chrome controller,
  `setupLegacyHiddenOverlay` and `setupVideoLyricsOverlay` there (other players unchanged);
  over-video sheet drag lock is `active && (videoNavigation || lyricsState is
  LyricsUiState.Plain)` instead of `active`.
- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — update: `onPanelExpanded` sets
  `bottomSheetBehavior.isDraggable = !videoLyricsSheetDragLocked` so the over-video lyrics
  drag lock survives panel collapse/expand.
- `InlineLyrics.kt` / `LyricsTopControls.kt` notes: the compact tint sentence "(Aurora/
  fullscreen `AuroraDesign.foreground`, legacy `onSurface`)" gains "over-video Navigation
  (`overVideo`) also uses `AuroraDesign.foreground` in legacy light/dark themes".

### AGENTS.md (condensed code map)

- `ui/component/base/AbsPlayerFragment.kt` / `ui/component/base` bullet: video lyrics overlay,
  legacy hidden overlay and `LegacyVideoChromeController` are hosted in
  `R.id.insetsConsumer` when present (Expressive landscape) so they respect system bars,
  cutout and navigation ribbon; sheet drag lock is scoped to scrollable over-video lyrics
  (Navigation/plain).
- `ui/screen/player/video/VideoChromeAutoHide.kt` / `player/` bullet: `updateControlsBounds`
  classifies the legacy free area from clamped geometry (side column vs bottom block) and
  publishes `freeAreaOnly`.
- `ui/screen/lyrics/VideoOverlayLyrics.kt` / `lyrics/` bullet: remove "legacy Default landscape
  one-line lyric is a known inherited limitation: full-height controls column can be treated
  as bottom block and leave it undrawn"; state geometry-based legacy landscape free-area
  placement, `freeAreaOnly` tap-area confinement, never-collapse band guard, alpha in
  text/shadow colors for all translucent lines, white over-video Navigation controls, and
  plain block bottom inset + short-text centering.
- `ui/screen/player/PlayerViewModel.kt` / `player/` bullet: `VideoLyricsControlsBounds` adds
  `freeAreaOnly`.
- `AbsSlidingMusicPanelActivity` (base bullet): `onPanelExpanded` honors the video lyrics sheet
  drag lock.

### docs/agents/domain.md

- Last paragraph (ADR-080/ADR-087 fw12g summary): replace "known inherited limitation: legacy
  Default landscape one-line lyric can be undrawn while the hidden playback bar works" with
  "legacy landscape free-area classification is geometry-based (`rightColumn`/`freeAreaOnly`)
  with the tap layer confined to the free band, legacy Expressive landscape hosts the video
  overlay/controller in its padded `insetsConsumer`, over-video Navigation controls use the
  white Aurora tint, translucent shadows apply alpha in colors, the sheet drag lock is scoped
  to scrollable lyrics and re-applied on panel expand, and plain lyrics reserve the hidden
  bottom bar/navigation-ribbon inset and center short text".

### docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md

- Decision paragraph "stronger double shadow ... (no `clipToBounds()`, ... `VideoLyricLine`
  skips the alpha `graphicsLayer` at `alpha >= 1f`)" → replace the parenthetical with:
  translucency goes into text and shadow colors for every line (translation, plain,
  non-current Navigation), no `graphicsLayer` alpha is used, so the wide shadow is never
  clipped.
- Decision "Placement is measured ... legacy `LegacyVideoChromeController` measuring the real
  visible XML controls against the root's padded content box ... Landscape centers in the free
  area beside the right controls column ... A full-width >=160 dp ... reserved tap layer"
  → update: bounds are clamped to the padded content box (Expressive landscape hosts the
  controller/overlays in the padded `insetsConsumer`); the side column vs bottom block is
  chosen by geometry and published as `rightColumn`/`freeAreaOnly`; the visible band never
  collapses to 1 px; the reserved tap layer is confined to the free band on legacy side
  columns (portrait/Aurora keep full width).
- Decision "While over-video lyrics are active `AbsSlidingMusicPanelActivity.
  setVideoLyricsSheetDragLock(true)` disables the Now Playing bottom-sheet drag..." → scope it
  to scrollable over-video lyrics (Navigation or plain block), note `onPanelExpanded`
  re-applies the lock after collapse/expand, and normal sheet dragging remains available
  without video lyrics and in the synced one-line view.
- Decision "Plain lyrics keep a scrollable 20 sp SemiBold 88 % block with the new shadow and
  free-band height" → add the safe-bottom/navigation-ribbon/hidden-bottom-bar reservation and
  short-text vertical centering.
- Decision Navigation top controls sentence: add the `overVideo` white
  (`AuroraDesign.foreground`) tint with icon shadow for legacy light/dark themes; no-video
  controls keep theme colors.
- Consequences/evidence paragraph lines ~313-316 "Honest limits: legacy Default landscape
  inherited one-line lyric placement yields a 1 px max height (full-height right controls
  column treated as a bottom block) so the lyric is not drawn there ... queued for focused
  wave review": replace with resolved status and the new fixer proof (legacy Default landscape
  lyric visible beside controls, tap area confined, control taps work, navigation scroll after
  collapse/expand, Expressive landscape hidden bar/corner button bounds, light-theme white
  navigation icons, translation/plain scrolled shadow proof, plain hidden/visible).

### docs/architecture/ADR-080-song-videos-and-edits-export.md

- Status/summary line "Over-video text uses the unclipped shadow, measured free band above
  visible controls (or screen center with chrome hidden)..." → add: geometry-based legacy
  landscape side-column/bottom-block free area with tap layer confined to the free band,
  white over-video Navigation controls, alpha-in-colors translucent shadows, Expressive
  landscape padded overlay host, scoped/re-applied sheet drag lock, and plain-block
  bottom-inset/short-text centering.

## Decisions

- Added `freeAreaOnly` to `VideoLyricsControlsBounds` with default `false` so Aurora keeps
  its existing full-width lyric/tap behavior while legacy side columns confine the tap area to
  the measured free band.
- `overVideo` is an explicit opt-in on `LyricsTopControls`; no-video and fullscreen non-video
  paths keep their existing tint logic.
- Scope of M1: the drag lock is active only for scrollable over-video lyrics (Navigation or
  plain block), and `onPanelExpanded` re-applies the current lock; collapsed sheet dragging
  remains enabled.
- No new ADR: corrections inside ADR-080/ADR-087 behavior with no architecture, persistence,
  navigation, preference or dependency change; ADR count remains 89.
- Expressive landscape `insetsConsumer` is constrained to the parent and its `actionGroup`
  drops `overflowMode="wrap"`; without it Material 1.14's `MaterialButtonGroup` crashes the
  activity during rotation measurement, blocking the H4 proof and Expressive landscape use.
  The packet includes `res/layout-land/fragment_expressive_player.xml` and should be mentioned
  in the ADR-087 H4 evidence note.

## Verification

- Final own Debug APK x86_64 SHA-256
  `FDC198844AD5E5E996B221F625388C00BE4054765232814775C8B4F75A64B130`; serial shared gate:
  `:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
  `:app:compilePlaystoreDebugKotlin`, `:app:assembleGithubDebug` all BUILD SUCCESSFUL; ktlint
  clean on six Kotlin files.
- Silent `ssilencce-mcp` proof (own populated baseline tar `87c12162...17d3` / manifest
  `9414efe9...f04d` / 30 files captured and restored byte-identically; logical ordered+full
  dump match; MediaStore 58 rows hash unchanged; rotation restored; guest sync; graceful stop
  actual qemu exit `2026-12-22 12:34:37.861`; `adb devices` empty; `.orchestra/DEVICE_RELEASED`):
  - H1 legacy Default landscape visible lyric beside controls (`[66,168][495,378]`), hidden
    centered lyric, lyric tap opens Navigation, control tap opens Repeat options instead of
    Navigation (`final-h1-*.png`).
  - H2/H3 legacy light Navigation white icons (`final-h2-light-navigation.png`), hidden bar
    white (`final-h2-light-hidden-bar.png` / `final-h2-light-portrait-visible.png`), no-video
    theme colors (`final-h2-light-novideo-lyrics.png`), translation/scrolled Navigation shadow
    without rectangles (`final-h3-translation-*.png`), Aurora translation/scrolled Navigation
    (`final-aurora-portrait.png`, `final-h3-aurora-nav*.png`).
  - H4 Expressive landscape renders without the MaterialButtonGroup crash; corner show-lyrics
    button `[1121,112][1195,186]`, hidden play bar `[77,442][140,505]`
    (`final-h4-expressive-*.png`).
  - M1 one-line sheet drag collapses normally; expand + Navigation scroll works after
    collapse/expand (`final-m1-*.png`).
  - M2 plain visible/hidden block bottom `1102` = hidden bar top (`final-m2-plain-*.png`);
    short plain 160 dp viewport centered (`final-m2-short-plain-*.png`).
- Evidence root: `runtime/verify/results/run12-fw12g/fixer-high-fw12g/`; see `QA_REPORT.md`.
