# review-fw12g — focused fw12g review (both briefs, 11 items)

- **Reviewer:** `review-fw12g` (read-only; no source/resource/build/maintained-doc edits, no
  builds, no device/emulator, no internal subagents).
- **Wave baseline:** `ab16fd18f45edf59a41540e533239d744a5de175`; integrated tree
  `4012197d2a2f1900bf75d17c8ef2e6a46c6c2147` (both feature briefs + docs-sync).
- **Reviewed delta:** `VideoOverlayLyrics.kt`, `InlineLyrics.kt`, `InlineLyricsFullscreen.kt`,
  `LyricsTopControls.kt`, `VideoHiddenControls.kt`, `VideoChromeAutoHide.kt`,
  `AbsPlayerFragment.kt`, `AbsSlidingMusicPanelActivity.kt`, `AuroraPlayerScreen.kt`,
  `AuroraPlayerFragment.kt`, `PlayerViewModel.kt`, `values/strings.xml` plus docs-sync files
  and worker openspec folders. No schema, version, test, manifest, Gradle or translated-string
  changes.
- **Evidence reused:** kit `qa-artifacts/fw12g/FULL5_INITIAL.json` + native log
  `logs/fw12g-5task-20261222-104334.log` (BUILD SUCCESSFUL 8m46s, all 5 tasks incl. lint);
  worker reports and screenshots under `qa-artifacts/fw12g/workers/<slug>/`.

## VERDICT: FAIL

**HIGH_COUNT: 4**

The main Aurora paths and most legacy portrait paths work and are well proven (one-line
typography, gaps, measured placement, lyric-area priority, navigation scroll lock, top-right
controls, hidden play/pause, removal of the fullscreen-video surface, no-video/In-cover
unchanged), and the opaque one-line shadow clipping and navigation header collision are fixed.
Four items still fail the brief/director requirements below.

---

## HIGH

### H1 — Legacy Default landscape: one-line over-video lyric is not drawn (broken item 4/1; director 10:50)

- **Files/lines:**
  - `app/src/main/java/com/ssilencce/ui/screen/player/video/VideoChromeAutoHide.kt:413-471`
    (`LegacyVideoChromeController.updateControlsBounds`, right-column heuristic at 455-459).
  - `app/src/main/java/com/ssilencce/ui/screen/lyrics/VideoOverlayLyrics.kt:618-675`
    (`rememberVideoLyricsPlacement`: `rightColumn`, `topButtonBottomPx`,
    `visibleAllowedHeightPx = (visibleAllowedBottomPx - visibleAllowedTopPx).coerceAtLeast(1f)`),
    consumed at `:530-567` (`SyncedOneLineLyrics`, `heightIn(max = placement.maxHeightDp)`).
- **Impact:** as recorded by the pause worker (`np-video-pause-fw12g` QA_REPORT limitation
  lines 134-137) and the 10:50 director finding, in legacy Default landscape the full-height XML
  right controls column is classified as a bottom block; with `applyWindowInsets=false` the
  top-right button clearance exceeds the control top, `visibleAllowedHeightPx` collapses to
  `1f`, and the one-line lyric receives a 1 px max height and is invisible. This is original
  item 4 ("legacy players use their real controls bounds", "fix the known legacy-player overlap
  of lyrics and XML controls"); a broken brief item is HIGH. The existing landscape proof
  (`landscape-visible-1.png`, `legacy-landscape-0-hidden-paused.png`) was captured at 0:03 in
  the fixture's 3-13 s gap, so it does not show a visible lyric and does not clear the failure.
- **Minimum fix:** make legacy landscape right-column control bounds classification robust for
  the actual padded/inset root and landscape XML layouts, and guarantee a usable free-band height
  (never coerce a real overlap to 1 px silently). Add a legacy Default landscape screenshot with
  a non-blank active line proving the lyric is drawn beside the controls.

### H2 — Legacy light theme: navigation three-dots/close render dark over fullscreen video (director 10:50; item 7)

- **Files/lines:**
  - `app/src/main/java/com/ssilencce/ui/screen/lyrics/LyricsTopControls.kt:269-273`
    (`InlineLyricsControls` tint: `fullscreen || isAuroraAppearance -> AuroraDesign.foreground`,
    else `MaterialTheme.colorScheme.onSurface`).
  - `app/src/main/java/com/ssilencce/ui/screen/lyrics/VideoOverlayLyrics.kt:1197-1216`
    (`VideoNavigationLayout` calls `LyricsTopControls` with `layout = InlineLyricsLayout.Inline`,
    `iconShadow = true`, `showFullscreenButton = false`).
- **Impact:** in legacy appearance with a light theme, the navigation three-dots and close are
  tinted `onSurface` (dark) over the video; screenshot `legacy-nav-scrolled.png` shows dark
  controls over the colour bars. The 10:50 director finding requires them white with the icon
  shadow over fullscreen video, as on Aurora, while no-video lyrics keep their theme colours.
- **Minimum fix:** pass an explicit over-video/light-tint flag from `VideoNavigationLayout`
  through `LyricsTopControls` to `InlineLyricsControls` and use white (`AuroraDesign.foreground`)
  when over fullscreen video; leave the no-video path unchanged. Verify with a legacy light-theme
  navigation screenshot.

### H3 — Wide shadow still clipped on translation, plain and non-current navigation lines (item 2; residual of director 09:45)

- **Files/lines:**
  - `app/src/main/java/com/ssilencce/ui/screen/lyrics/VideoOverlayLyrics.kt:1239-1245`
    (`VideoLyricLine`: `if (alpha < 1f) Modifier.graphicsLayer { this.alpha = alpha }`).
  - Translation in one-line `:557-563` (`alpha = .82f`); navigation side/far lines `:798-847`
    (`alpha = .60f/.40f`, translations `alpha * .8f`); plain lines `:1023-1038`
    (`PLAIN_ALPHA = .88f`, translation `.65f`).
- **Impact:** the pause fix removed `clipToBounds()` and the alpha layer only for fully opaque
  (`alpha == 1f`) lines, which fixes the main one-line text. Any `graphicsLayer { alpha < 1f }`
  implicitly clips drawing to the layer bounds (Android/Compose offscreen layer), so the 26 dp
  wide shadow is still cut in a straight horizontal line at the top/bottom of the translation,
  each plain-lyrics line and every non-current navigation line/translation — producing the same
  dark-rectangle/box artefact the director finding forbids. Item 2 explicitly requires the shadow
  on "the line, the translation and the navigation list". The worker's shadow screenshots only
  exercise the opaque one-line text with translation off.
- **Minimum fix:** apply translucency without a bounds-clipping layer for shadowed text (e.g.,
  alpha on the text/shadow colours, or a layer/outsets that keeps the full 26 dp blur); verify
  Aurora and legacy screenshots with translation enabled, plain lyrics and scrolled navigation.

### H4 — Legacy Expressive landscape: over-video overlay and hidden play/pause bar ignore system bars/cutout/navigation ribbon (items 11/8/4)

- **Files/lines:**
  - `app/src/main/java/com/ssilencce/ui/screen/lyrics/VideoOverlayLyrics.kt:186-195`
    (`rememberVideoLyricsTopLayout`: `rootHandlesInsets = !aurora && screen != Gradient && screen != FullCover`,
    so Expressive gets `applyWindowInsets = false`).
  - `app/src/main/java/com/ssilencce/ui/component/base/AbsPlayerFragment.kt:1757-1760, 1795-1800`
    (`videoOverlayApplyWindowInsets` excludes Expressive; hidden bar only adds `navigationHeight`).
  - `app/src/main/java/com/ssilencce/ui/screen/player/styles/expressivestyle/ExpressivePlayerFragment.kt:138-145`
    and `app/src/main/res/layout-land/fragment_expressive_player.xml:22` (in landscape the root is
    not padded; the inner `insetsConsumer` is).
- **Impact:** in legacy Expressive landscape the fragment root is unpadded and the overlay is a
  full-screen sibling, but the video overlay assumes the root handles insets. The hidden
  play/pause bar is placed at the physical bottom-left of the screen instead of the safe content
  bottom-left (overlapping the landscape display cutout and navigation bar), and the top-right
  lyrics button/lyric placement use un-inset coordinates. Item 11 requires Aurora and all legacy
  players, portrait and landscape, to respect system bars and the navigation ribbon; item 8
  requires safe insets for the top-right button.
- **Minimum fix:** make the overlay/hidden-bar inset rule match the real padded root (e.g.,
  apply safe-drawing insets for Expressive landscape or host the overlay inside the padded
  `insetsConsumer`), and verify Expressive landscape hidden bar/button placement.

---

## MEDIUM (recorded, not blocking)

- **M1 — Sheet drag lock reset by panel callbacks:** `AbsSlidingMusicPanelActivity.onPanelCollapsed`
  and `onPanelExpanded` set `bottomSheetBehavior.isDraggable = true` unconditionally
  (`AbsSlidingMusicPanelActivity.kt:1113,1124`) while `videoLyricsSheetDragLocked` stays true;
  the non-Aurora path does not re-run `updateBottomSheetDragGuard`, and the lock is keyed on
  `active` (lyrics surface shown), not on scrollable navigation/plain mode. A collapse/expand
  cycle while lyrics stay visible can drop the lock for legacy appearance; locking in the
  one-line view also disables sheet dragging there. Re-apply the lock in those callbacks and/or
  scope it to navigation/plain scroll.
- **M2 — Plain lyrics verification gap and bottom inset:** the plain block drag/tap path
  (`PlainVideoLyrics`, `VideoOverlayLyrics.kt:864-1044`) was code-reviewed only (QA report
  limitation; the fixture `.lrc` was not parsed as plain lyrics). When chrome is hidden,
  `limitMaxHeightWhenHidden` uses `rootHeightPx - safeTopPx * 2` without applying the bottom
  navigation-ribbon/safe inset, so a long plain block can extend behind the hidden bottom bar /
  navigation ribbon. `verticalArrangement = Center` also does not vertically center short plain
  text inside the 160 dp viewport because `verticalScroll` measures the child unbounded.
- **M3 — Non-observed style preferences in top layout:** `rememberVideoLyricsTopLayout` reads
  `Preferences.isAuroraAppearance` / `Preferences.nowPlayingScreen` directly; a style/appearance
  change while the player view stays alive can keep stale clearance/inset values until the
  overlay recomposes for another reason.

## LOW (recorded)

- **L1 — Legacy bounds stale while hidden:** `LegacyVideoChromeController.updateControlsBounds`
  skips `!control.isShown` views, so a layout change while chrome is hidden clears bounds until
  the next layout pass after reveal. No visual failure observed in the normal flow.
- **L2 — Known QA limits:** legacy styles other than Default were not device-exercised; API <31
  vignette and reduced-motion instant paths were code-inspected only; POCO visual feel remains
  the user check.

---

## Verified OK (no finding)

- **Item 1 / 3:** one-line view uses `ONE_LINE_CURRENT_SIZE = 30.sp`, `ExtraBold`, `-0.01em`,
  centered white; translation below only when enabled; no reading variant/crossfade; real
  `currentLineIndex` used so intro (`-1`) and blank lines draw nothing and `announcement` is null
  (no empty TalkBack description). Navigation keeps `anchorLineIndex` only as scroll anchor.
- **Item 2 (main line) / 09:45 shadow finding:** `SyncedOneLineLyrics` no longer has
  `clipToBounds()`; opaque current line has no `graphicsLayer`; new Aurora and legacy shadow
  screenshots (`aurora-shadow-hidden-lyrics.png` vs `...nolyrics.png`,
  `legacy-shadow-hidden-lyrics.png` vs `...nolyrics.png`) show a smooth fade (worker pixel ratios
  and screenshot inspection confirm no rectangular band on the main line). H3 covers the
  remaining translucent cases.
- **Item 4 (Aurora + legacy portrait):** placement uses measured Aurora `SongVideoScrimState`
  bounds / legacy real XML control bounds, free-band center vs screen center, 250 ms animation
  (0 ms at motion scale 0), clamped below top-right button, bounded height; QA measured Aurora
  portrait 376 vs 373.5, hidden 602.5 vs 600; legacy portrait 355 vs 352 and 620 vs 617.
- **Item 5:** full-width >=160 dp lyric/reserved tap area exists in gaps and hidden state; tap
  opens navigation without revealing chrome; outside taps reveal/hide without triggering a
  control (Aurora + legacy QA); `lyrics_video_navigation_open` label present; lyric tap layer is
  above the legacy hidden catcher and the Aurora tap catcher (overlay creation order / separate
  topmost ComposeView).
- **Item 6:** navigation scroll lock via `setVideoLyricsSheetDragLock` fixes `BottomSheetBehavior`
  interception below the cover; QA verified swipes starting at y=950/880 scroll in Aurora and
  legacy and reverse swipe restores; list viewport starts below top controls with 32 dp DstIn
  top fade; active-line anchor compensated; hidden/faded chrome is inert (Aurora
  `clearAndSetSemantics` + consuming pointerInput; legacy `INVISIBLE` +
  `NO_HIDE_DESCENDANTS`); navigation consuming layer blocks touches outside content.
- **Item 7:** shared `LyricsTopControls` top-right (three dots then close, no fullscreen button),
  top-left close removed; Close/Back set `navigation=false` only and restore pre-navigation
  chrome visibility in both Aurora and legacy; menu entries (edit, sync, translation, source,
  select lines) present; navigation/auto-hide holds; bottom bar, Back-to-current pill, seek,
  long-press selection, blur/vignette retained. H2 covers legacy light-theme tint.
- **Item 8:** top-right show/hide button (`VideoLyricsVisibilityButton`, floating 56 dp, white
  icon + shadow, safe-inset/top-layout placement) is reactive on `hasDisplayableLyrics()`
  (loading/empty/instrumental hidden; synced/plain shown), persistent when lyrics are off even
  with chrome hidden, hide button fades with chrome, menu/action state stays in sync; one-line
  view has no three-dots/close row. H4 covers Expressive landscape insets.
- **Item 9:** `FullscreenVideoLyricsSurface`/`videoBackdropExclusive` plumbing removed;
  `showInlineLyricsFullscreen`, `onVideoBackdropChanged`, the `lyricsFullscreen` collector and
  Lyrics action all redirect to inline/navigation; fullscreen lyrics without video unchanged;
  dead English strings removed with no dead references.
- **Item 10:** plain block keeps vertical scroll, new shadow, free-band max height while chrome
  visible, tap opens navigation and drag scrolls (code review; M2 verification gap).
- **Item 11:** `VideoPlaybackToggleButton` extracted and reused by navigation bottom bar and
  hidden bar; 48 dp target, 28 dp shadowed white icon, existing Play/Pause strings, real
  `isPlayingFlow`; hidden bar rendered once in topmost overlay above tap catcher and lyric area;
  tap toggles without reveal/navigation; title hidden when lyrics shown; hidden-only gating;
  200 ms/instant fade; safe/nav insets on Aurora/Gradient/FullCover and padded legacy roots;
  Aurora portrait/landscape and legacy Default portrait/landscape QA verified (H1/H4 cover
  legacy landscape lyric/insets failures).
- **Lifecycle/performance/constraints:** ContentObserver and accessibility listeners unregister;
  handler callbacks cancel; overlay disposal resets video states and sheet lock; no polling
  added; frame-driven smooth position existed before; no new per-frame recomposition outside the
  intended 250 ms placement animation; no schema/version/test/manifest/translated-string changes;
  full 5-task gate (assemble github/fdroid/playstore debug, lintGithubDebug, debug-signed release)
  passed.
