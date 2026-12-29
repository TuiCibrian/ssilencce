# DOCS_DELTA - docs-sync-fw12g

Documentation sync for BOTH fw12g briefs (`np-video-lyrics-v2-fw12g` and
`np-video-pause-fw12g`), reconciled against current parent `_integration12` source
(`6cfae158`), both feature `DOCS_DELTA.md`/`QA_REPORT.md` records and the pause patch.
Docs-only role: edits applied directly to `docs/CODE_MAP.md`, `docs/FEATURES.md`, `AGENTS.md`,
`docs/agents/domain.md` and existing ADR-080/ADR-087 notes; no app source, resource,
configuration, version, test, README, metadata, contributor, translated string or history file
was touched, and no device, emulator or app rebuild was used.

## Applied maintained-doc delta

- `docs/FEATURES.md` - Song videos and GIFs bullet (section 7) updated for both features:
  fullscreen-video lyrics kept auto-hide; hidden state shows the 2 dp progress line plus a
  persistent bottom-left play/pause button (48 dp target, 28 dp white shaded icon, existing
  Play/Pause strings, real playback state) and `Title - Artist` only when lyrics are off
  (button + progress line only while lyrics shown); button rendered once in the shared topmost
  over-video overlay for Aurora/legacy, same `VideoPlaybackToggleButton` geometry as Navigation
  (8 dp start above progress), safe-drawing + navigation-ribbon insets, 200 ms/instant fade,
  hidden-only (no duplicate when chrome visible), tapping toggles playback first-tap without
  revealing chrome or opening Navigation. One-line lyric block unclipped so the wide 26 dp
  shadow fades on all sides (alpha layer skipped at full opacity). Navigation list starts below
  shared top-right `LyricsTopControls` with top inset `topClearance + floatingCircleSize +
  8 dp`, 32 dp top alpha fade on synced/plain lists, and compensated synced active-line anchor
  (current line keeps its vertical position); bottom bar uses shared play/pause button + title
  + 2 dp progress. Aurora landscape free-area placement documented; known inherited legacy
  Default landscape limitation documented honestly (full-height XML controls column treated as
  bottom block can leave the one-line lyric undrawn, while hidden play/pause bar renders).
  First ten-item behavior kept accurate (one-line synced view identical with chrome
  visible/hidden, gaps/intro draw nothing, measured free-band/screen-center placement,
  lyric-area >=160 dp tap to Navigation, show/hide-lyrics button, plain scrollable block,
  no fullscreen-video lyrics surface).
- `docs/CODE_MAP.md` - Updated canonical/updated entries:
  - `ui/screen/player/video/VideoHiddenControls.kt` NEW full canonical entry (Purpose /
    Responsibilities / Inputs / Outputs / Dependencies / Consumed by / Related files / Notes):
    `VideoPlaybackToggleButton`, `VideoHiddenBottomBar`, real `isPlayingFlow`, 48 dp/28 dp
    shadowed icon, `action_play`/`action_pause`, 8 dp horizontal padding, optional
    `VideoHiddenTitle` only when `showTitle`, `VideoThinProgressLine`, clears semantics when
    disabled; reused by Navigation bottom bar and hidden bottom bar.
  - `ui/screen/lyrics/VideoOverlayLyrics.kt` entry: one-line block without `clipToBounds()`,
    `VideoLyricLine` skips alpha graphics layer at `alpha >= 1f`, `NAVIGATION_TOP_GAP =
    8.dp`, `NAVIGATION_TOP_FADE_HEIGHT = 32.dp`, `videoNavigationListTopPadding(topLayout) =
    topClearance + floatingCircleSize + 8 dp`, `videoNavigationListFade()` top `DstIn` alpha
    mask (`CompositingStrategy.Offscreen`), `VideoNavigationLayout` top padding, synced
    `anchorOffsetPx` compensation, plain spacer adjustment, shared `VideoPlaybackToggleButton`;
    dependencies/related files updated; plain block keeps its own `clipToBounds()`.
  - `ui/component/base/AbsPlayerFragment.kt` entries (canonical light-UI/fw12f/fw12g): shared
    `setupVideoLyricsOverlay` hidden bottom bar (`VideoHiddenBottomBar`, `showTitle =
    !lyricsShown`, enabled only `videoActive && chromeHidden && !videoNavigation && !fullscreen`,
    `onTogglePlayPause`, hidden title/artist formula with album-artist preference +
    `TagWebsiteFilter`), `AnimatedVisibility`/`fadeMillis`, safe-drawing + navigation-ribbon
    insets, z-order above lyric area/tap catcher; `setupLegacyHiddenOverlay` reduced to
    consuming `VideoHiddenTapCatcher` only.
  - `ui/screen/player/aurora/AuroraPlayerScreen.kt` entries: hidden branch renders only
    `VideoHiddenTapCatcher`; removed duplicate hidden title/progress rendering/imports.
  - `ui/screen/player/video/VideoChromeAutoHide.kt`: helper consumption note by
    `VideoHiddenControls.kt`/shared overlay; related files updated.
  - Light video-lyrics UI section and fw12f updated entries amended to remove stale hidden-bar
    wording and add second-feature details.
  - fw12g section intro/root causes updated for both briefs plus new
    `#### Second fw12g feature: np-video-pause-fw12g` subsection with new-file/updated entries,
    root causes (clipped shadow, navigation header collision/status-bar hard cut, missing
    hidden playback toggle) and `#### Verification (np-video-pause-fw12g)` recording inherited
    build/device proof and honest limits.
- `AGENTS.md` - Condensed code map updated: `ui/component/base` (AbsPlayerFragment shared
  hidden bottom bar with insets/fade/gating, legacy overlay tap-catcher-only),
  `player/` (new shared `VideoHiddenControls.kt` details, unclipped one-line shadow,
  hidden-state play/pause + title rule + first-tap toggle without reveal/Navigation, safe/nav
  insets, same fade, second fw12g changelog note), `player/aurora/` (tap-catcher-only hidden
  branch; bottom bar in shared overlay), `lyrics/` (unclipped shadow, navigation list safe top
  inset/32 dp fade/anchor compensation, shared `VideoPlaybackToggleButton` in bottom bar,
  hidden-state play/pause first-tap behavior, known legacy Default landscape limitation).
- `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` - Status, Decision and
  Consequences updated for both fw12g features (unclipped shadow, navigation safe top
  inset/fade/anchor compensation, shared hidden bottom bar/play-pause with title rule, safe
  insets, fade, first-tap priority, deduped shared overlay, known legacy Default landscape
  limitation, inherited evidence for both QA reports and honest proof limits). Related list
  adds `openspec/changes/np-video-pause-fw12g/`.
- `docs/architecture/ADR-080-song-videos-and-edits-export.md` - Status and Lifecycle decision
  updated for the second fw12g feature alongside the first ten items (hidden-state play/pause
  button, title rule, unclipped shadow, navigation safe top inset/top fade/anchor).
- `docs/agents/domain.md` - ADR-087 summary and remaining-changes paragraph updated for both
  fw12g features and known legacy Default landscape limitation; ADR count remains **89**
  (ADR-001..ADR-089).

## Decisions

- No new ADR: both changes are UI/behavior corrections extending ADR-080/ADR-087 with no Room
  schema, preference key, navigation, persistence, dependency or architectural change (Room
  stays v12; ADR count remains 89).
- Source reconciliation against current parent `_integration12` (`6cfae158`): confirmed
  `VideoHiddenControls.kt`, `VideoPlaybackToggleButton` shared by
  `VideoOverlayLyrics.VideoNavigationLayout` and `VideoHiddenBottomBar`,
  `AbsPlayerFragment.setupVideoLyricsOverlay` hidden bottom bar (`showHiddenChrome`,
  `hiddenArtist`, `hiddenBarInsetModifier`, `AnimatedVisibility` + `fadeMillis`,
  `VideoHiddenBottomBar` with `showTitle = !lyricsShown`, `enabled = showHiddenChrome`,
  `onTogglePlayPause = { playerViewModel.togglePlayPause() }`), tap-catcher-only
  `setupLegacyHiddenOverlay`, tap-catcher-only `AuroraPlayerScreen` hidden branch,
  `VideoOverlayLyrics` unclipped one-line block (`alphaModifier` only when `alpha < 1f`),
  `videoNavigationListTopPadding`, `videoNavigationListFade`, `anchorOffsetPx`, plain spacer
  adjustment, and no new/changed preference/string/Room schema in the pause patch.
- Docs describe actual behavior and honest proof limits: the known inherited legacy Default
  landscape one-line lyric placement (1 px max height; lyric not drawn) is recorded as a
  reported limitation queued for the one focused wave review and is **not** claimed passed;
  the hidden play/pause bar in landscape is documented as working (safe content bounds/dump).
  Reduced-motion instant fade is noted as source-path verified (`rememberAnimationsEnabled` ->
  `fadeMillis = 0`), playing-state UI dump unavailable (`uiautomator` idle-state error), and no
  physical POCO validation is claimed anywhere.

## Inherited evidence (not run by docs worker)

- Second feature (`np-video-pause-fw12g`): own all3 flavor compiles
  (`:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
  `:app:compilePlaystoreDebugKotlin`) and `:app:assembleGithubDebug` succeeded through serial
  one-slot JDK21 gate; ktlint check clean on 4 touched Kotlin files; own Debug APK x86_64
  SHA-256 `427D364B…1F3D` / universal `7298AB25…AE14`; silent `ssilencce-mcp` (API 36 x86_64,
  540x1200 @210 dpi, default GPU `-no-audio`, stream 3 volume 0 + mute) Aurora and legacy
  Default proof for hidden play/pause toggle staying hidden, lyrics on/off title rule, outside
  tap reveal, unclipped shadow smooth fade pairs, navigation header safe top/fade with active
  line preserved, Aurora landscape hidden bar + toggle, legacy landscape hidden bar bounds;
  own raw baseline tar SHA-256 `87c12162…17d3` restored byte-identically with logical equality
  and 30/30 device file hashes; actual qemu exit `2026-12-22 10:31:50.959`; `.orchestra/
  DEVICE_RELEASED`.
- First feature (`np-video-lyrics-v2-fw12g`): earlier silent `ssilencce-mcp` proof and
  limitations inherited and kept in the fw12g CODE_MAP/ADR-087 verification (no physical POCO
  validation; plain lyrics block drag/tap and no-displayable-lyrics hidden-button code-reviewed
  only; API <31 vignette not device-tested).
- This docs pass ran no build, lint, device or emulator.

## Verification

- Scope diff: only `docs/CODE_MAP.md`, `docs/FEATURES.md`, `AGENTS.md`,
  `docs/agents/domain.md`, `docs/architecture/ADR-080-song-videos-and-edits-export.md`,
  `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` and
  `openspec/changes/docs-sync-fw12g/`. `git diff --check` reported no whitespace errors.
- Read-back greps confirmed the maintained docs describe the unclipped one-line shadow,
  navigation safe top inset/32 dp fade/anchor compensation, shared `VideoHiddenControls.kt` /
  `VideoPlaybackToggleButton`, hidden-only bottom-left play/pause with title rule and first-tap
  priority, safe/nav insets and 200 ms/instant fade on Aurora/legacy, removal of duplicate
  hidden bars, and no longer claim old hidden title/progress-only or fullscreen-video lyrics
  surface behavior; known legacy Default landscape limitation and no-POCO validation recorded.
- No source, resource, configuration, version, test, README, metadata, contributor, translated
  string or device/emulator operation was used by this docs-only role.
