# QA_REPORT — fixer-high-fw12g

## Scope

Focused fixes for `review-fw12g`: H1 (brief H1), H2 (brief M2), H3, H4, M1 and the
addendum M2. Silent emulator proof on `ssilencce-mcp` (`emulator-5554`) with the worker's own
`GithubDebug` APK, exact baseline capture/restore and actual qemu exit.

## Environment and build

- Sole AVD `ssilencce-mcp`, Android 16 API 36 x86_64, 540x1200 @210dpi, default GPU, `-no-audio`.
  Audio stream 3 volume 0 + muted before launch and after every relaunch; no PC audio changes.
- Final own Debug APK:
  `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`,
  SHA-256 `FDC198844AD5E5E996B221F625388C00BE4054765232814775C8B4F75A64B130`; installed with
  `adb -s emulator-5554 install -r`, device `base.apk` hash matched.
- Build gate (serial, one Gradle call per gate, JDK 21 selected by `.orchestra/build-gate.ps1`):
  - `:app:compileGithubDebugKotlin` — BUILD SUCCESSFUL (exit 0)
  - `:app:compileFdroidDebugKotlin` — BUILD SUCCESSFUL (exit 0)
  - `:app:compilePlaystoreDebugKotlin` — BUILD SUCCESSFUL (exit 0)
  - `:app:assembleGithubDebug` — BUILD SUCCESSFUL (exit 0)
  (first serial run after the Kotlin changes: 2m09s / 2m11s / 2m07s / 52s; after the final
  layout-only Expressive fix: 12s / 12s / 12s / 20s; logs copied to `evidence/build-*.log`).
  No Gradle ran while the emulator was running.
- `ktlint format` clean on the six touched Kotlin files.
- Evidence root: `runtime/verify/results/run12-fw12g/fixer-high-fw12g/` (`screenshots/`,
  `evidence/`, `tools/`).

## Baseline and restoration

- Fresh populated baseline captured before any mutation (overwrites and matches the original
  archive): tar SHA-256 `87c121625ecba52b08bee9678be0a1ed866aa1cd37b29fdcf6b91b9ed6a017d3`,
  tree manifest `9414efe91037988a9d8b25116e4b05b9fe4939e2f696f4807006abf79924f04d`, 30 files /
  6 dirs, 11 named queues / 129 items / 2 playlists / 56 history / 52 play counts / 220 play
  events / 58 MediaStore audio rows / setup complete.
- Owned disposable fixtures (all removed before restore): `/sdcard/Music/QAFW12G/np_gap_song.wav`
  + `.lrc`, `np_plain_song.wav` + `.lrc`, `np_nolyrics_song.wav`, `np_short_plain_song.wav` +
  `.lrc` (MediaStore ids 1958/1960/1962/1963); app-private `files/song_media/<id>.mp4` (kit
  color-bar clip SHA-256 `9536e187262d0c4c24ad0964da5180ac883fca8d0f751cb20df0d67b7aee8100`
  uploaded via push+cp after the stdin upload truncated it) and `song_video_config.json`;
  `files/lyrics_translations/<id>_es.json`; plain lyrics injected as `LyricsEntity` rows for
  the two plain fixtures (the fixture `.lrc` plain text is not parsed as plain lyrics by the
  app; stored/embedded plain lyrics are the code path). Rotation overrides set to landscape
  during proof and restored.
- Restore (`-Label restored`, 12:33:57): raw tar SHA-256 equals baseline; manifest equals
  baseline; `logical_ordered_and_dump_match_original=True`; `verify_restore.py` 30/30 device
  file hashes match; MediaStore 58 rows normalized SHA-256
  `6398a6337b73cd0f2eab1b815d2bf4aa2ff17bb87cc4eba96c5f4cd54c240fbf` equals baseline;
  rotation `accelerometer_rotation=1`, `user_rotation=0`; settings diff only global
  `Phenotype_boot_count` (+1 emulator boot), secure/system diff empty; guest sync; stream 3
  volume 0 + muted; graceful own-helper `stop-final.ps1 -KillEmulator` exit at
  `2026-12-22 12:34:37.861` after 18s, no emulator/qemu processes, `adb devices` empty.
  `.orchestra/DEVICE_RELEASED` written.

## Findings, fixes and proof

### H1 — Legacy landscape one-line lyric / reachable band / tap area

- `LegacyVideoChromeController.updateControlsBounds` now clamps the union of visible XML
  control rects to the padded content box and derives the side-column vs bottom-block free
  area from geometry (`rootWidth > rootHeight`, right edge >= 85 % width, free left width >=
  15 % width, left free area >= top free area) and publishes `rightColumn` + `freeAreaOnly`.
- `rememberVideoLyricsPlacement` drops the decorative top-button clearance when the raw free
  band is shorter than `LYRIC_TAP_MIN_HEIGHT` (never silently collapses to 1 px) and confines
  the legacy side-column lyric/tap layer (`tapLeftPx`/`tapWidthDp`) to the free band. Portrait
  and Aurora keep their previous placement/tap behavior (`freeAreaOnly` default false).
- Proof on final APK (legacy Default, landscape, paused at 0:00, first line active):
  - visible chrome: `final-h1-default-landscape-visible.png`; lyric drawn beside the right
    column, UI node `First line before the silent gap` bounds `[66,168][495,378]` (left band
    only, ends at the controls column x=495); controls visible.
  - hidden chrome (auto-hide): `final-h1-default-landscape-hidden.png`; lyric centered on the
    content screen (node `[419,168][848,378]`), hidden play button at safe `[77,442][140,505]`.
  - lyric tap opens Navigation: `final-h1-landscape-navigation-open.png` (top controls `More`
    `[1031,38][1105,112]`, `Close lyrics navigation` `[1121,38][1195,112]`).
  - control tap is not stolen: after close/reveal, tapping the repeat button at (569,299)
    opened the **Repeat options** dialog (`final-h1-landscape-control-tap-result.png`), not
    Navigation. (Pre-fix reproduction on the integrated tree: the same tap opened Navigation.)

### H2 (brief M2) — Legacy light-theme Navigation controls over video

- `LyricsTopControls`/`InlineLyricsControls` gained `overVideo: Boolean = false`;
  `VideoNavigationLayout` passes `overVideo = true`, using `AuroraDesign.foreground` (white
  Aurora tint) at 60 % alpha with the existing `songVideoIconShadow`; no-video paths keep
  theme colors. The show/hide corner button and hidden bottom bar already use
  `Color.White` + icon shadow independent of theme.
- Proof: `final-h2-light-navigation.png` (legacy Default, light theme, over video, navigation
  open: three dots + close are white with shadow; bottom bar white);
  `final-h2-light-hidden-bar.png` (hidden state, white bottom play icon over video);
  `final-h2-light-novideo-lyrics.png` (no-video lyrics overlay keeps theme colors).

### H3 — Wide shadow clipped on translucent lines

- `VideoLyricLine` no longer wraps lines in `graphicsLayer { alpha }`; translucency is applied
  to the text color and both shadow colors (`alpha` and `shadow.alpha * alpha`), so the 26 dp
  shadow is not clipped to a layer on translation, plain or non-current Navigation lines.
- Proof: `final-h3-translation-visible.png` (legacy translation enabled, shadow around the
  translation), `final-h3-translation-nav.png` / `final-h3-translation-nav-scrolled.png`
  (translation enabled, scrolled Navigation showing non-current lines/translations with soft
  wide shadow, no rectangular cut), `final-h3-aurora-nav.png` /
  `final-h3-aurora-nav-scrolled.png` and `final-aurora-portrait.png`, plus
  `final-m2-plain-visible.png` / `final-m2-plain-hidden.png` (plain lines with translations).

### H4 — Legacy Expressive landscape insets + pre-existing layout crash

- `AbsPlayerFragment.videoOverlayHost(root)` selects `R.id.insetsConsumer` when present
  (Expressive landscape); the controller, legacy hidden overlay and video lyrics overlay are
  hosted there, matching padded roots (`insetsConsumer` is absent in portrait/all other
  players). `rememberVideoLyricsTopLayout`/`videoOverlayApplyWindowInsets` keep their
  existing values because the ComposeView is now inset by the padded container.
- Rotation to Expressive landscape crashed on the integrated tree with
  `MaterialButtonGroup`: "The wrap overflow mode is not compatible with wrap_content layout
  width" (landscape `actionGroup` `overflowMode=wrap` measured with AT_MOST through the
  unconstrained inner `insetsConsumer`). Minimal layout fix:
  `layout-land/fragment_expressive_player.xml` constrains `insetsConsumer` to the parent
  (0dp top/bottom/start/end) and removes `overflowMode="wrap"` from the landscape
  `actionGroup` (six 48 dp buttons fit the column; default overflow menu covers narrower
  widths). Portrait landscape-less attributes untouched.
- Proof on final APK: `final-h4-expressive-portrait.png`,
  `final-h4-expressive-landscape-visible.png` (no crash; controls inside safe content) and
  `final-h4-expressive-landscape-hidden.png`: corner show-lyrics button bounds
  `[1121,112][1195,186]` (content top 37 + 57 dp clearance, end 4 dp) and hidden play/pause
  button bounds `[77,442][140,505]` (content left 66 + 8 dp, above nav bar), versus the
  pre-fix un-inset physical corner. Lyric placement in Expressive landscape uses the same
  padded controller coordinates as the proven legacy Default landscape case.

### M1 — Sheet drag lock re-applied after panel callbacks / scoped

- `AbsPlayerFragment` applies the lock only for `active && (videoNavigation || lyricsState is
  LyricsUiState.Plain)`; `AbsSlidingMusicPanelActivity.onPanelExpanded` sets
  `bottomSheetBehavior.isDraggable = !videoLyricsSheetDragLocked` (collapsed stays draggable).
- Proof: `final-m1-collapsed-one-line.png` (dragging down in one-line over-video lyrics
  collapses normally — previously locked), `final-m1-nav-before-scroll.png` and
  `final-m1-nav-scrolled-after-collapse-expand.png` (after expanding again and opening
  Navigation, swipe (270,950)->(270,450) scrolled the list from active line y~500 to y186,
  `Back to current line` shown). Back-key collapse/expand cycle also succeeded and Navigation
  scroll still moved the active line to y186. Navigation mode itself remains drag-locked so a
  direct drag cannot collapse the sheet while Navigation is open (the lock is applied through
  `onPanelExpanded` for any panel callback cycle).

### M2 (addendum) — Plain block bottom inset and short plain centering

- `rememberVideoLyricsPlacement` takes `bottomInsetPx` and reserves
  `safeDrawing bottom + navigation-ribbon inset + 50 dp hidden bottom bar` for plain lyrics
  (hidden band, centered inside that band) and keeps the visible plain block above the bottom
  inset in landscape side columns. `PlainVideoLyrics` now has a 160 dp `heightIn(min, max)`
  viewport Box (`contentAlignment = Center`, tap/semantics/onSizeChanged on the viewport) with
  the scrollable Column inside, so short plain text is vertically centered in the reserved
  160 dp area.
- Proof: `final-m2-plain-visible.png` (long plain block ends at controls top y=638),
  `final-m2-plain-hidden.png` (plain block bounds `[0,66][540,1102]`, hidden play bar begins
  `[11,1102][74,1165]` — exactly above the bar, no overlap), and short plain
  `final-m2-short-plain-visible.png` (node `[0,247][540,457]`, text centered in the 160 dp
  viewport) / `final-m2-short-plain-hidden.png` (node `[0,512][540,722]`, hidden bar
  `[11,1102][74,1165]`).

### Regression screenshots (final APK)

- Legacy Default portrait with over-video lyrics: `final-legacy-portrait.png`.
- Aurora portrait with translation enabled: `final-aurora-portrait.png`; Aurora scrolled
  Navigation: `final-h3-aurora-nav-scrolled.png`.

## Honest limits

- In Expressive landscape the Show-lyrics corner button bounds and hidden bottom bar were
  verified; lyrics were not displayed in that run (lyrics showed as Show-lyrics in the launcher
  state), so Expressive lyric placement is covered by the shared padded-host geometry plus the
  Default landscape lyric proof rather than a separate Expressive lyric screenshot.
- The plain fixtures used `LyricsEntity` stored plain text because a plain `.lrc` is ignored
  by the File source in current code; no production code change was made for that.
- The Android 31+ soft-keyboard/video clip behavior was exercised on API 36 x86_64; visual
  feel on the user's POCO remains the user check.
