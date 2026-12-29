# DOCS_DELTA — np-video-pause-fw12g

Exact bullets for the maintained docs (a later docs agent applies them; this worker did not edit
maintained docs). No ADR is required: no persistence, schema, navigation or architecture change.

## Root causes found

- **Clipped one-line lyric shadow:** `SyncedOneLineLyrics` wrapped the lyric block in
  `.clipToBounds()`. The 26 dp wide shadow was drawn inside that text-height layer, producing the
  dark rectangular band with straight horizontal cuts at the top/bottom of the text. The
  `graphicsLayer { alpha = alpha }` wrapper was also unnecessary for fully opaque lines. Fix:
  remove the block `clipToBounds()` and only apply the alpha graphics layer when `alpha < 1f`
  (`VideoOverlayLyrics.kt`); the shadow now fades smoothly to zero in every direction.
- **Navigation lines colliding with the top controls / hard cut at the status bar:** the
  navigation `LazyColumn` filled the whole inset content area from the status bar down, so scrolled
  lines passed under the three-dots/close row and were clipped abruptly at the list viewport edge.
  Fix: reserve a top inset of `topClearance + AuroraDesign.floatingCircleSize + 8 dp` in
  `VideoNavigationLayout` (applies to synced and plain navigation lists), compensate the synced
  active-line anchor by that same inset so the current line stays at its previous vertical
  position, and apply a `32 dp` top alpha fade mask (`CompositingStrategy.Offscreen` +
  `BlendMode.DstIn`) on both navigation `LazyColumn`s.

## Decisions

- One hidden-state bottom bar owns the button, optional title and 2 dp progress line, rendered once
  in the topmost shared over-video overlay (`AbsPlayerFragment.setupVideoLyricsOverlay`, present on
  Aurora and all legacy players). It is gated on
  `videoActive && chromeHidden && !videoNavigation && !fullscreen`, uses the same safe-drawing +
  navigation-ribbon inset rule as the lyrics navigation bottom bar, and fades in/out with the
  existing `fadeMillis` (`VIDEO_CHROME_FADE_MS` 200 ms, 0 ms when animations are disabled /
  reduced motion). The old hidden title/progress code in `AuroraPlayerScreen` and the legacy hidden
  overlay was removed so there is a single source and no duplicate hidden bar.
- `VideoPlaybackToggleButton` is extracted to `ui/screen/player/video/VideoHiddenControls.kt` and
  reused unchanged by the lyrics navigation bottom bar and the hidden bar: 48 dp target, 28 dp
  icon with `songVideoIconShadow`, white tint, existing `action_play`/`action_pause` strings,
  icon driven by `isPlayingFlow`. Position matches the navigation bottom bar (8 dp start, above
  the 2 dp progress line). The hidden button is above the hidden tap catcher and lyric area in
  z-order; its tap only toggles playback (no `noteVideoChromeInteraction`, no reveal, no lyrics
  navigation).
- When lyrics are shown (`lyricsShown`), the hidden title is omitted (button + progress line
  only); when lyrics are off, the existing `VideoHiddenTitle` sits next to the button in the
  same 48 dp row and vertically centred like the navigation bar title.
- No new preferences, strings, Room changes, tests or version changes. In-cover video and
  non-video players are unchanged.
- Observed inherited limitation (not modified): in legacy Default landscape,
  `LegacyVideoChromeController.updateControlsBounds` treats the full-height right controls column
  as a bottom control block, so the one-line over-video lyric gets a 1 px height allowance and is
  not drawn; the new hidden play/pause bar itself renders correctly there (48 dp target at safe
  content bottom-left). Aurora landscape lyric + hidden bar both render correctly.

## docs/FEATURES.md

In the Now Playing / Song videos section, update the fullscreen-video lyrics + hidden-chrome
bullet(s) (the fw12g text added by docs-sync-fw12g) with these additions/changes:

- **Over-video lyrics shadow, navigation header and hidden play/pause (fw12g second feature):**
  The one-line lyric's wide shadow is no longer clipped (no box/rectangular band). In lyrics
  navigation, the scrolling line list starts below the top-right three-dots/close controls with
  a short top fade so lines never collide with those controls or are cut hard at the status bar
  (the active line keeps its previous vertical position; drag/fling still works over the former
  player-controls area). While the fullscreen background video chrome is auto-hidden, a persistent
  play/pause button (48 dp target, 28 dp icon with icon shadow, TalkBack Play/Pause from the
  existing strings, icon following real playback state) appears at the bottom left next to the
  thin progress line, reusing the lyrics navigation bottom-bar button at the same position. When
  lyrics are visible only the button + progress line show (title stays hidden); when lyrics are
  off the existing "Title - Artist" title sits next to the button. Tapping the button toggles
  playback without revealing the chrome or opening lyrics navigation; tapping elsewhere still
  reveals; the button exists only in the hidden state (no duplicate when chrome is visible) and
  fades in/out with the 200 ms fade (instant at animator scale 0 / reduced motion). Works on
  Aurora and legacy players, portrait and landscape, respecting system bars (including landscape
  cutout) and the Aurora navigation ribbon; in-cover video and non-video players unchanged.

## docs/CODE_MAP.md

Add/update entries:

- `ui/screen/player/video/VideoHiddenControls.kt` — **Purpose:** shared hidden-state playback
  controls for the fullscreen background song video. **Responsibilities:** `VideoPlaybackToggleButton`
  (48 dp circle target, 28 dp play/pause icon with `songVideoIconShadow`, white, existing
  `action_play`/`action_pause` semantics, optional `enabled`), reused by the lyrics navigation
  bottom bar and the hidden bar; `VideoHiddenBottomBar` collects `progressFlow`/`durationFlow`/
  `isPlayingFlow`, shows the button + optional `VideoHiddenTitle` (`showTitle = !lyricsShown`) in
  a 48 dp row with 8 dp horizontal padding and `VideoThinProgressLine`, and clears semantics when
  disabled. **Dependencies:** `PlayerViewModel`, `VideoChromeAutoHide.kt`. **Related files:**
  `VideoOverlayLyrics.kt`, `AbsPlayerFragment.kt`, `AuroraPlayerScreen.kt`.
- `ui/screen/lyrics/VideoOverlayLyrics.kt` — update: one-line lyric block no longer uses
  `clipToBounds()` (wide shadow fades on all sides); `VideoLyricLine` skips the alpha graphics
  layer at `alpha >= 1f`; `videoNavigationListTopPadding(topLayout)` =
  `topClearance + floatingCircleSize + 8 dp`; `videoNavigationListFade()` top 32 dp DstIn alpha
  mask on the synced and plain navigation `LazyColumn`s; `VideoNavigationLayout` pads the list
  viewport top by that inset; synced active-line scroll target subtracts it (`anchorOffsetPx`) so
  the current line keeps its position; navigation bottom bar uses shared `VideoPlaybackToggleButton`.
- `ui/component/base/AbsPlayerFragment.kt` — update: `setupVideoLyricsOverlay` renders the single
  hidden bottom bar (`VideoHiddenBottomBar` with `showTitle = !lyricsShown`, enabled only while
  `videoActive && chromeHidden && !videoNavigation && !fullscreen`) in an `AnimatedVisibility`
  fade matching `fadeMillis`, inside a safe-drawing + navigation-ribbon inset Box (same inset rule
  as the lyrics overlay), after the lyrics layer/visibility button so it has touch priority;
  title artist follows the Aurora hidden-title formula; `setupLegacyHiddenOverlay` now only hosts
  `VideoHiddenTapCatcher` (hidden title/progress moved to the shared overlay above it).
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` — update: hidden-state branch renders only
  `VideoHiddenTapCatcher`; hidden title/progress moved to the shared over-video overlay (dedupe).
- `ui/screen/player/video/VideoChromeAutoHide.kt` — update note: existing `VideoHiddenTitle`,
  `VideoThinProgressLine`, `VideoHiddenTapCatcher` are now consumed by `VideoHiddenControls.kt` /
  the shared overlay rather than Aurora/legacy hidden overlays separately.

## AGENTS.md condensed code map

- `ui/screen/lyrics/`: update `VideoOverlayLyrics.kt` summary to include un-clipped one-line
  shadow, navigation top inset/fade mask with anchor compensation and shared
  `VideoPlaybackToggleButton` in the navigation bottom bar; note top controls clearance.
- `ui/screen/player/video/`: add `VideoHiddenControls.kt` (shared `VideoPlaybackToggleButton` +
  `VideoHiddenBottomBar` for the hidden fullscreen-video chrome: button + optional title + thin
  progress line, 200 ms/instant fade, safe/nav insets, hidden-only).
- `ui/component/base/AbsPlayerFragment.kt`: note hidden bottom bar rendered once in the topmost
  over-video overlay (with insets/fade) and legacy hidden overlay reduced to `VideoHiddenTapCatcher`.
- `ui/screen/player/aurora/AuroraPlayerScreen.kt`: hidden state keeps the tap catcher only (title/
  progress/button live in the shared overlay).

## docs/MISSING_FEATURES.md

No entry lists these behaviors as missing; no change required.

## docs/agents/domain.md

No ADR added (count unchanged, still ADR-001 through ADR-089).
