# DOCS_DELTA — np-video-lyrics-v2-fw12g

Exact bullets for the maintained docs (docs agent applies them; feature worker does not edit
maintained docs). No ADR is required: this is a UI/behavior correction with no persistence,
schema, navigation or architecture change.

## Root causes found (items 4/6)

- **Navigation scroll over the former controls area (item 6, user POCO):** the Now Playing panel is
  a Material `BottomSheetBehavior`. Its single detected nested-scrolling child is the cover pager
  (`CoverPagerFragment`/`ViewPager`), whose Aurora bounds cover only the upper cover area; below
  those bounds `BottomSheetBehavior.isTouchingScrollingChild` is false and `ViewDragHelper`
  intercepted ACTION_MOVE before the navigation `LazyColumn` (swallowing upward drags / collapsing
  the sheet). Fix: `AbsSlidingMusicPanelActivity.setVideoLyricsSheetDragLock(locked)` (called from
  `AbsPlayerFragment.setupVideoLyricsOverlay` while the over-video lyrics surface is active) sets
  `bottomSheetBehavior.isDraggable = false`, and `updateBottomSheetDragGuard` respects the lock
  while expanded. Verified with swipes starting at y=950/880 over the former controls area.
- **Legacy vertical centering (item 4):** `LegacyVideoChromeController.updateControlsBounds` mixed
  window coordinates with root-local bounds while the legacy player root is padded by system bars
  (top 66 px / bottom 32 px), shifting the lyric center down. Fix: measure against the root's padded
  content box (`root.paddingLeft/Right/Top/Bottom`, origin `rootLocation + padding`).
- Faded chrome kept receiving touches and TalkBack focus: legacy only animated `alpha` (views stayed
  `VISIBLE`/focusable) and Aurora only faded with `graphicsLayer { alpha = 0 }`. Fix: legacy hides
  views with `View.INVISIBLE` + `IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS` and restores both;
  Aurora applies `clearAndSetSemantics {}` + a consuming `pointerInput` when chrome is inactive.
- Legacy hidden-chrome overlay (full-size `VideoHiddenTapCatcher`) was created after the video lyrics
  `ComposeView`, so it sat above lyrics/navigation in the old order; fix reorders creation so the
  video lyrics overlay stacks above it, and the hidden overlay is suppressed during navigation.
- `VideoNavigationLayout` root `pointerInput` loop removed and a sibling consuming layer placed
  behind the content so touches outside the list cannot fall through to player gestures/controls.
- Legacy lyric placement previously used no measured XML control bounds (overlap with XML controls);
  `LegacyVideoChromeController` now measures the real visible control views
  (`playbackControlsFragment`, `playbackControlsContainer`, `actionContainer`,
  `bottomActionContainer`, `actionGroup`, `titleContainer`) on global layout into
  `PlayerViewModel.videoLyricsControlsBounds`; Aurora publishes the measured
  `SongVideoScrimState` anchor bounds.

## Decisions

- One-line synced over-video lyrics always use the real active line index
  (`LyricsViewState.currentLineIndex`); blank lines/intro draw no text and set no TalkBack
  description. Navigation keeps `anchorLineIndex` (previous/next non-blank fallback) only as its
  scroll/highlight anchor.
- Placement centers in the free band (top of screen to measured controls top), clamped below the
  top-right button, animates 250 ms (0 ms when motion scale is 0), and centers on screen when
  chrome is hidden. Plain lyrics keep the scrollable block with free-band max height.
- The top-right show/hide lyrics button is a new reusable `VideoLyricsVisibilityButton` in the
  existing video lyrics overlay (no new preference); it only appears when the current song has
  displayable lyrics (`LyricsUiState.hasDisplayableLyrics()`, matching current song id).
- Fullscreen lyrics over video were removed (`FullscreenVideoLyricsSurface`,
  `videoBackdropExclusive` props/plumbing); non-video fullscreen lyrics unchanged. Entry points
  fall back to showing inline one-line lyrics, and active fullscreen video while fullscreen lyrics
  are open clears fullscreen and shows inline lyrics.
- No new preferences, no Room changes, no version/test/translated-string changes. English base
  strings removed as dead: `lyrics_video_expand`, `lyrics_video_collapse`,
  `lyrics_video_state_three_lines`, `lyrics_video_state_full`.

## docs/FEATURES.md

In section 7 (or the Song videos bullet in the Now Playing section) replace the fw12f over-video
lyrics description (the text from "The hidden state shows only a small one-line..." /
"Lyrics over video are restyled with no dark pills/panels..." through the fullscreen-video lyrics
sentences) with:

- **Lyrics over a fullscreen background video** - With synced lyrics only the current real active
  line is shown in one always-identical style (30 sp ExtraBold white, -0.01em, centered) with its
  translation below when enabled; blank active lines and the intro draw no text at all. A stronger
  double text shadow (.80/4 dp and .65/26 dp) is applied to the line, translation and navigation
  list with no box, panel, stroke or black scrim. The block is centered in the free band between
  the screen top and the top of the visible player controls (measured from the Aurora scrim anchor
  or the real legacy XML control views; never overlapping the controls or the top-right button)
  when the chrome is visible, and at screen center when the chrome is auto-hidden, animating the
  move in 250 ms (instant at animator scale 0 / reduced motion); landscape centers in the free
  area beside the controls column. Tapping the lyric or its full-width >=160 dp reserved area
  (also during a gap or with the chrome hidden) opens Navigation directly without revealing the
  chrome; tapping the video outside that area reveals hidden chrome or hides visible chrome
  without activating a control on the revealing tap. Navigation uses the shared top-right
  `LyricsTopControls` (three dots, then close; no fullscreen button; all menu entries work and
  hold auto-hide), the bottom play/pause + title + 2 dp progress bar, the "Back to current line"
  pill, line seek, blur/vignette and long-press selection; close/Back returns to the one-line view
  and restores the previous chrome visibility. Hidden/inactive chrome is fully inert to touch and
  TalkBack. Navigation dragging and flinging scroll the whole list down to the bottom bar
  (including a drag starting over the former player-controls area). With fullscreen video and
  lyrics not shown, a persistent top-right show-lyrics button (48 dp/floating size, icon shadow,
  safe insets, same corner as the lyrics top controls, below a legacy toolbar/quick-access row)
  stays visible even while chrome is auto-hidden and works on the first tap; when lyrics are shown
  a hide-lyrics button in the same spot fades with the chrome. The button is hidden when the
  current song has no displayable lyrics (nothing found, instrumental, loading) and updates
  reactively with song/lyrics changes; the overflow/action-row lyrics action stays in sync, and
  the one-line view no longer shows a three-dots/fullscreen/close row. Unsynchronized (plain)
  lyrics over video keep a scrollable text block with the new shadow and free-band height; tapping
  opens Navigation, dragging scrolls without opening it. There is no separate fullscreen-video
  lyrics surface: fullscreen-video lyrics entry points show the inline one-line view or Navigation,
  and activating a fullscreen video while non-video fullscreen lyrics are open returns to the
  inline view cleanly (fullscreen lyrics without video are unchanged).

## docs/CODE_MAP.md

Update entries:

- `ui/screen/lyrics/VideoOverlayLyrics.kt` — **Purpose:** one-line synced, plain and Navigation
  over-video lyrics over a fullscreen background video. **Responsibilities:** 30 sp ExtraBold
  current line + translation with stronger double shadow; real active index (blank/intro draw
  nothing, no empty TalkBack description); measured placement via
  `PlayerViewModel.videoLyricsControlsBounds` (free band above controls vs screen center, 250 ms
  animation, landscape free area, bounded height); >=160 dp full-width lyric tap opens Navigation
  without revealing chrome; Navigation uses `LyricsTopControls` (no fullscreen button, close label
  `lyrics_video_close_navigation`), bottom play/pause + title + thin progress, Back to current
  line, blur/vignette, line seek/long-press selection and a consuming touch blocker behind content;
  plain scrollable block with tap-to-navigate and drag-to-scroll; `VideoLyricsVisibilityButton`
  (reactive show/hide lyrics button, icon shadow, shared floating size/insets);
  `hasDisplayableLyrics()`, `rememberVideoLyricsTopLayout()`, `anchorLineIndex()`. **Outputs:**
  `PlayerViewModel.videoLyricsNavigation`, `setVideoLyricsControlsBounds` consumers; navigation
  open/close/seek/selection callbacks. **Related files:** `InlineLyrics.kt`,
  `InlineLyricsFullscreen.kt`, `LyricsTopControls.kt`, `AuroraPlayerScreen.kt`,
  `VideoChromeAutoHide.kt`, `AbsPlayerFragment.kt`, `PlayerViewModel.kt`.
- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — `setVideoLyricsSheetDragLock(locked)`
  disables `bottomSheetBehavior.isDraggable` while the over-video lyrics surface is active (called
  from `AbsPlayerFragment.setupVideoLyricsOverlay`), respecting the lock in
  `updateBottomSheetDragGuard` while expanded; fixes navigation/plain list scroll over the former
  controls area where the cover pager's nested-scrolling bounds do not cover.
- `ui/component/base/AbsPlayerFragment.kt` — add: hosts the over-video lyrics ComposeView (created
  after the legacy chrome/hidden overlay so it stacks above them) with `VideoOverlayLyrics` +
  top-right `VideoLyricsVisibilityButton` (`hasLyrics` gated on current song id +
  `hasDisplayableLyrics`, hide button `AnimatedVisibility` with chrome), `lyricsShownForUi`
  (`lyricsVisible || videoOnlyLyricsVisible`), `ensureVideoLyricsInlineShown`/`hideVideoLyrics`/
  `toggleVideoLyrics`, video-aware `NowPlayingAction.Lyrics`, fullscreen-video fallback in
  `showInlineLyricsFullscreen`/fullscreen collectors (clears fullscreen and shows inline), removed
  `FullscreenVideoLyricsSurface` plumbing/`videoBackdropExclusive`/`lyricsVideoBackdropExclusive`;
  menu state synced for both `playerToolbar` and inflated menu.
- `ui/screen/lyrics/InlineLyricsFullscreen.kt` — non-video fullscreen lyrics only; the
  transparent fullscreen-over-video surface (`FullscreenVideoLyricsSurface`) and its
  `videoBackdropExclusive` parameter are removed; `FullscreenLyricsTransport` no longer has
  video-only shadow/seeking plumbing.
- `ui/screen/lyrics/LyricsTopControls.kt` — optional `showFullscreenButton` (default true; false
  for video Navigation), `@StringRes closeContentDescriptionRes` (default
  `action_hide_lyrics`; `lyrics_video_close_navigation` for video Navigation), optional
  `onInteraction` (defaults to `noteVideoChromeInteraction`), and the Sync menu entry.
- `ui/screen/lyrics/InlineLyrics.kt` — passes `lyricsViewModel`, `onEditClick`, `onSyncClick` to
  `VideoOverlayLyrics` for the over-video Navigation menu.
- `ui/screen/player/PlayerViewModel.kt` — `videoChromeHideRequests`/`requestVideoChromeHide()`
  (tap-outside hides visible Aurora video chrome), `videoLyricsControlsBounds`/
  `setVideoLyricsControlsBounds` with `VideoLyricsControlsBounds`.
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` — publishes the measured scrim
  root/anchor bounds as `VideoLyricsControlsBounds` while a fullscreen video is active; fullscreen
  video tap catcher below overlays; remembers chrome visibility across lyrics navigation and
  restores it on close; collects `videoChromeHideRequests`; makes the chrome Box inert
  (`clearAndSetSemantics` + consuming pointer input) while `!videoControlsVisible ||
  lyricsNavigationActive`.
- `ui/screen/player/aurora/AuroraPlayerFragment.kt` — uses `lyricsShownForUi` for the action row
  and menu lyrics visibility.
- `ui/screen/player/video/VideoChromeAutoHide.kt` — `LegacyVideoChromeController` hides faded
  chrome views with `INVISIBLE` + `IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS` and restores
  both; measures real visible XML control views on global layout into
  `PlayerViewModel.videoLyricsControlsBounds` relative to the root's padded content box
  (`root.paddingLeft/Right/Top/Bottom` and padded origin; landscape right column detection);
  `setNavigationActive` remembers/restores hidden state; `hideNow()` for tapping visible video;
  hidden overlay suppressed during navigation; `setVideoLyricsSheetDragLock` hooks the over-video
  sheet drag lock.
- `res/values/strings.xml` — removed dead `lyrics_video_expand`, `lyrics_video_collapse`,
  `lyrics_video_state_three_lines`, `lyrics_video_state_full` (translated files untouched; keep
  fallback keys in base only if lint needs them — all four had no remaining references).
- `AGENTS.md` condensed code map: update the `ui/screen/lyrics/` and
  `ui/screen/player/video/VideoChromeAutoHide.kt` / `ui/screen/player/aurora/` entries to match
  the bullets above (one-line video lyrics, shared top-right navigation controls, show/hide button,
  video lyrics overlay order, inert hidden chrome, measured control bounds, removed
  fullscreen-video lyrics surface).

## docs/MISSING_FEATURES.md

No entry lists these behaviors as missing; no change required.

## docs/agents/domain.md

No ADR added (count unchanged, still ADR-001 through ADR-089).
