# QA_REPORT — review-fw12g (review-only evidence checks)

No builds, devices, emulators or source edits were performed by this reviewer. Evidence was
read from `C:\Users\geode\Documents\Repos\ssilencce-orchestra\qa-artifacts\fw12g\` and the kit
full-gate log.

## Gate evidence

- `FULL5_INITIAL.json`: ExitCode 0, tasks `assembleGithubDebug`, `lintGithubDebug`,
  `assembleFdroidDebug`, `assemblePlaystoreDebug`, `assembleGithubRelease
  -PallowDebugSigning=true`; native log `logs/fw12g-5task-20261222-104334.log` ends
  `BUILD SUCCESSFUL in 8m 46s` (368 tasks).
- Worker compile/assemble receipts exist for both features; no build overlapped the emulator
  according to the reports.

## Screenshot inspection (read-only)

- `np-video-lyrics-v2-fw12g/.../final-aurora-{a,b,c,d,e,f,g,h,i}.png` and
  `final-legacy-{a,b,e}.png`: one-line 30 sp white text, gap blank, navigation from hidden gap
  tap, scroll from y=950, top-right controls, show/hide button, menu; legacy Default portrait
  placement and scroll.
- `np-video-pause-fw12g/.../aurora-shadow-hidden-lyrics.png` vs `aurora-shadow-hidden-nolyrics.png`
  and `legacy-shadow-hidden-lyrics.png` vs `legacy-shadow-hidden-nolyrics.png`: wide shadow fades
  smoothly on all sides of the opaque one-line text (no rectangular band) — 09:45 finding fixed
  for the opaque line; translation/plain/nav non-opaque lines still use the clipping alpha
  `graphicsLayer` (H3).
- `aurora-nav2-2-scrolled-up.png`: scrolled list starts/fades below the three-dots/close row, no
  collision, active line preserved; `legacy-nav-scrolled.png`: same header clearance on legacy
  Default, but the three-dots/close are dark over the video on the light theme (H2).
- `aurora-1..9`, `aurora-landscape-*`, `legacy-1..11`, `legacy-landscape-0/3`: hidden play/pause
  button at the same position as the navigation bottom bar, first-tap toggle without revealing,
  outside tap reveal, title hidden when lyrics shown, 48 dp semantics (`Play` node bounds
  63x63 px), progress line, safe/nav insets on Aurora/Default; legacy Default landscape lyric
  not demonstrated (H1) and `landscape-visible-1.png` was captured in the 3-13 s gap.

## Reports/restoration

- `np-video-lyrics-v2-fw12g.md`: raw baseline archive SHA-256 `7960f2e0...7799` restored
  byte-identically, logical ordered/dump match, 30/30 device file hashes, graceful stop actual
  emulator/qemu exit, `DEVICE_RELEASED`.
- `np-video-pause-fw12g.md`: raw baseline archive SHA-256 `87c12162...17d3` restored
  byte-identically, manifest/logical match, 30/30 file hashes, rotation settings restored,
  graceful stop actual exit at 10:31:50.959, `DEVICE_RELEASED`.
- Pause report limitation explicitly records legacy Default landscape one-line lyric invisible
  (1 px max-height) and that the new hidden bar renders there; the reviewer confirmed the
  1 px math in `rememberVideoLyricsPlacement` and the bounds heuristic in
  `LegacyVideoChromeController.updateControlsBounds`.

## Review result

See `REVIEW.md`: `VERDICT: FAIL`, `HIGH_COUNT: 4` (H1 legacy landscape lyric, H2 legacy
light-theme navigation tint, H3 residual shadow clipping on alpha<1 lines, H4 legacy Expressive
landscape overlay/hidden-bar insets). Three MEDIUM and two LOW observations recorded without
expanding scope.
