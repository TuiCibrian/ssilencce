# np-video-seek-r13 QA / verification report

**PASS_COUNT = 22, FAIL_COUNT = 0, BLOCKED_COUNT = 1.**
The blocked item is only the on-device spoken `stateDescription` readback (the MCP screen-state
tool does not expose `AccessibilityNodeInfo.stateDescription` and no TalkBack speech capture was
possible); the time-as-state is implemented in source and the adjustable SeekBar node itself was
verified on device. Everything else in the BRIEF was checked on the granted silent lease.

## Environment, build and fixtures

- Build/format (before lease): touched Kotlin formatted with `scripts/ktlint.ps1` (project
  ktlint 1.8.0, check exit 0). Three serial one-slot gate calls all `BUILD SUCCESSFUL` exit 0:
  `:app:compileGithubDebugKotlin` (2m47s), `:app:compileFdroidDebugKotlin` (2m48s),
  `:app:compilePlaystoreDebugKotlin` (2m55s), then `:app:assembleGithubDebug` (1m).
- Own measurement APK installed with `adb -s emulator-5554 install -r` (no clear/uninstall):
  `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`,
  SHA-256 `1D0B0209BD5696496D3F759B82942B1AE91DF9EE270A83CFF41C16127A0A3C0E`.
- Silent lease: AVD `ssilencce-mcp` (`ro.boot.qemu.avd_name=ssilencce-mcp`,
  `sdk_gphone64_x86_64`, Android 16/API 36), started with own helper copy
  `runtime/verify/results/run13/np-video-seek-r13/tools/emulator.ps1`
  (`-avd ssilencce-mcp -no-snapshot -no-boot-anim -no-audio`, default GPU); stream 3 volume 0 +
  adj-mute before playback and after every app launch/relaunch. Every adb command used
  `-s emulator-5554`. No Gradle ran during the lease.
- Disposable fixture: original generated non-musical 6 s testsrc2 MP4
  (`fixtures/np_seek_430.mp4`, 594,088 B) copied into app data `files/song_media/430.mp4` with
  app-format `song_video_config.json` `{"430":{"displayMode":"FullscreenBackground"}}` for the
  existing Rock One song (id 430, adjacent synced LRC fixture at `/sdcard/Music/QA7Rock`).
  Unknown-duration guard fixture: own generated streaming-header Ogg with last-page granule -1
  (`fixtures/unknown_ogg_patched_long.ogg`, MediaStore id 1997, duration reported huge/NULL)
  + adjacent LRC + same MP4 copied as `1997.mp4`, placed under own disposable
  `/sdcard/Music/QA_R13_NP/` and removed/rescanned afterwards. No original library file was
  modified.

## Evidence root
`runtime/verify/results/run13/np-video-seek-r13/` — `tools/` (reproducible serial scripts and
own helper copies), `baseline/`, `evidence/`, `restore/`, `fixtures/`.

## Assertions

| # | Case / assertion | Result | Evidence |
|---|---|---|---|
| 1 | **Hidden bar first-touch tap seeks once on release (Aurora fullscreen video, paused).** Tap at 50 % (x=270, y=1040, hidden SeekBar bounds [74,1010,540,1073]) changed position 14199/after-pause baseline -> 89851 ms (expected 90018, ±2.5 s), state remained PAUSED. | PASS | `evidence/hidden_04_tap50.json`, `hidden-04-after-tap.png`, `evidence/run_hidden_nav.log` |
| 2 | **Hidden bar drag previews target without seeking before release.** DOWN at 25 % (x=135) -> MOVE x=175 -> MOVE x=405 (75 %), hold 0.5 s: position unchanged 89851 ms; screenshot shows enlarged line and target-time pill `2:14`; release -> 134860 ms (expected 135027). | PASS | `evidence/hidden_05_06_drag.json`, `hidden-05-drag-preview.png`, `hidden-06-drag-release.txt` |
| 3 | **Hidden bar release-to-cancel reuses shared pill.** Drag to x=40 % then up to armed pill (270,1004): hover screenshot shows white "Release here to cancel" pill; release left position unchanged 134860 ms (no seek). | PASS | `evidence/hidden_07_08_cancel.json`, `hidden-07-cancel-pill-hover.png` |
| 4 | **Hidden bar touch target geometry.** Node class `SeekBar` desc `Playback position` bounds [74,1010,540,1073] = 63 px high (48 dp at density 210), x starts 74 px (56 dp = 8 dp padding + 48 dp play/pause button; play/pause bounds [11,1007,74,1070], no area overlap), bottom 1073 px above Aurora navigation ribbon starting 1074/1075 px; invisible at rest, line grows to 5 dp only while dragged. | PASS | `evidence/hidden_02_state.txt/json`, `hidden-05-drag-preview.png`, `hidden-07-cancel-pill-hover.png` |
| 5 | **Hidden-bar seek has no side effects.** Before/after tap/drag/cancel: no visible chrome controls (no Previous/Next/Equalizer/Sound settings), lyrics Navigation stayed closed (no Close lyrics navigation/Back to current line), Now Playing sheet stayed expanded at same bounds, current song stayed Rock One / active item id 0 (no swipe/song change). Hidden pause tap also worked first-touch without revealing chrome. | PASS | `hidden_02_state.json`, `hidden_03_paused.json`, `hidden_04_tap50.json`, `hidden_05_06_drag.json`, `hidden_07_08_cancel.json`, `run_hidden_nav.log` |
| 6 | **Legacy hidden bar shares the seekable line.** Legacy Default fullscreen video hidden state (paused), SeekBar bounds [74,1105,540,1168] (63 px, height inside app window above system nav bar); tap at 75 % (x=405) changed 90017 -> 134860 ms; legacy chrome markers stayed hidden. | PASS | `evidence/legacy_hidden_tap.json`, `evidence/run_legacy_hidden.log` |
| 7 | **Lyrics Navigation bottom bar first-touch tap.** Navigation opened from one-line lyrics; bottom bar SeekBar bounds [74,1010,540,1073], `Playback position`; tap at 50 % (x=270) changed 134860 -> 89851 ms; Navigation stayed open (Close lyrics navigation present), chrome stayed hidden, same song. | PASS | `evidence/nav_01_tap50.json`, `nav-01-after-tap.png`, `evidence/run_nav.log` |
| 8 | **Lyrics Navigation bottom bar drag preview/release.** DOWN x=135 -> MOVE x=175 -> MOVE x=405, hold 0.5 s: position unchanged 89851 ms; `nav-02-drag-preview.png` shows enlarged line + target-time `2:14` pill + blurred Navigation list; release -> 134860 ms; Navigation still open. | PASS | `evidence/nav_02_03_drag.json`, `nav-02-drag-preview.png` |
| 9 | **Lyrics Navigation bottom bar release-to-cancel.** Drag to 40 % then up to pill at (270,1005): hover screenshot shows armed white pill at `1:29`; release left position unchanged 134860 ms; Navigation still open; chrome hidden. | PASS | `evidence/nav_04_05_cancel.json`, `nav-04-cancel-hover.png`, `run_nav.log` |
| 10 | **Visible Aurora normal seek bar first touch + 4.8 s drag hold keeps chrome.** Tap at (270,953): 134860 -> 90017 ms, controls still visible. Drag DOWN x=160 -> MOVE 250 -> MOVE 378, hold 4.8 s: position unchanged 90017 ms, `Previous/Next/Sound settings/Equalizer` nodes still visible during hold; release -> 140199 ms, chrome still visible. | PASS | `evidence/aurora_visible_tap.json`, `aurora_visible_drag.json`, `aurora-visible-drag-hold.png`, `aurora-visible-drag-release.png`, `evidence/run_aurora_drag.log` |
| 11 | **Aurora thumb-only ON keeps meaning on normal bar.** Track tap at x=200, y=953 ignored (position unchanged 14199 ms, chrome visible); drag starting at computed thumb x=104 to x=270 sought 14199 -> 95708 ms; chrome visible. | PASS | `evidence/thumb_01_track_tap.json`, `thumb_02_thumb_drag.json`, `thumb-02-thumb-drag.png`, `evidence/run_aurora_thumbonly.log` |
| 12 | **Legacy Default visible normal seek bar first touch + 4.8 s drag hold keeps chrome.** MusicSlider SeekBar node bounds [73,660,467,723]; tap at (270,692): 14199 -> 90017 ms, repeatButton/nextButton chrome markers still visible. Drag DOWN x=160 -> MOVE 250 -> MOVE 378, hold 4.8 s: position unchanged 90017 ms, chrome visible during hold; release -> 147885 ms, chrome visible. | PASS | `evidence/legacy_visible_tap.json`, `legacy_visible_drag.json`, `legacy-visible-01.png`, `legacy-visible-03-drag-hold.png`, `evidence/run_legacy_visible.log` |
| 13 | **Legacy thumb-only ON keeps meaning on normal MusicSlider.** Track tap at x=270, y=691 ignored (position unchanged 14199 ms, chrome visible); drag starting at thumb-computed x=104 to x=270 sought 14199 -> 90017 ms; chrome visible. | PASS | `evidence/legacy_thumb_track_tap.json`, `legacy_thumb_thumb_drag.json`, `evidence/run_legacy_thumbonly.log` |
| 14 | **TalkBack adjustable progress control present (hidden + Navigation, and legacy hidden).** Accessibility tree exposes node class `SeekBar`, content-desc `Playback position`, focusable/enabled, at the 48 dp touch area in Aurora hidden, Navigation and legacy hidden states; class `SeekBar` comes from `progressBarRangeInfo` + `setProgress` semantics (source: `VideoThinSeekBar`). | PASS | `evidence/hidden_02_state.txt`, `nav_00_state.json`, `evidence/screen_state_raw_hidden_legacy.txt`, `node_details_seek.txt` |
| 15 | **TalkBack state text "time as state".** Source sets `stateDescription = shownProgress.asReadableDuration()` and updates it on every progress/drag state recomposition (paused/playing values reflected in `0:14`/`2:14`/`1:29` UI labels). MCP node list/details do not expose `AccessibilityNodeInfo.stateDescription`, and no TalkBack spoken-output capture was available, so spoken state wording was not observed on device. | BLOCKED (only spoken state readback; source + adjustable node verified) | source `ui/screen/player/video/VideoThinSeekBar.kt` lines 150-235; `node_details_seek.txt` |
| 16 | **Unknown duration not seekable (hidden + Navigation).** Generated streaming Ogg id 1997 (`unknown_ogg`, MediaStore duration huge/NULL, ExoPlayer reports total 0:00) with fullscreen video active: hidden state shows pause only and **zero** `Playback position`/SeekBar nodes; hidden-line tap at (270,1040) caused no seek (paused position 12485 unchanged) and fell through to reveal chrome as display-only; after opening Navigation there were zero Exchange SeekBar nodes; nav-line tap left position 12485 unchanged and Navigation open. | PASS | `evidence/unknownfull_hidden.json/.txt`, `unknownfull_nav.json/.txt`, `unknownfull-01-hidden.png`, `unknownfull-02-after-hidden-tap.png`, `unknownfull-03-nav.png`, `evidence/run_unknown_full.log` |
| 17 | **Seeking is single-commit on release (touch path).** All tap/drag assertions show position unchanged at hold snapshot and one final jump at UP; release over armed cancel pill changes nothing. Shared `SeekCancelableSliderRow` supplies the existing pill/haptic/announced cancel path; `VideoThinSeekBar` calls `PlayerViewModel::seekTo` (method reference passed by both callers; no second seek implementation). | PASS | `hidden_05_06_drag.json`, `nav_02_03_drag.json`, `aurora_visible_drag.json`, `legacy_visible_drag.json`, source |
| 18 | **No new polling/timers.** Source adds no loop/timer; progress/duration come from existing lifecycle-aware StateFlow collection; pointer work is a suspending `awaitEachGesture` scope and sheet lock is a state flag. | PASS | source review `VideoThinSeekBar.kt`, `AbsSlidingMusicPanelActivity.kt` |
| 19 | **Pre-fix cause / baseline source evidence.** Baseline `VideoThinProgressLine` was display-only Canvas (no pointer input): hidden-state touches fell through to `VideoHiddenTapCatcher` (revealed chrome) and Navigation's consuming blocker swallowed them; normal seek bar path had no `videoPointerDown` equivalent in legacy chrome controller. RUN11 APK pre-fix device repro was not run (not required to complete post-fix device cases); this is source-level pre-fix evidence plus post-fix device results above. | PASS (source evidence; no RUN11 device footage) | source `VideoChromeAutoHide.kt` pre-change, `VideoHiddenControls.kt`, `VideoOverlayLyrics.kt` |
| 20 | **Build gates.** ktlint format/check clean; three serial one-slot compiles + own measurement `assembleGithubDebug` exit 0. | PASS | `openspec/changes/np-video-seek-r13/PROGRESS.md`, `ssilencce-orchestra/logs/np-video-seek-r13.log` |
| 21 | **Exact complete populated baseline capture before mutation.** `app_data_full.tar` 47,621,632 B SHA-256 `D78BCB224C06540643CD76210EF602BBB3D5F803B061B21E56FCD12402C0CE22`; DB/WAL/SHM SHA-256 `FDD6CAF0...` / `75C72167...` / `6AE3D0EB...`; 172 app-data file hashes; logical dump `f3b8de0ec6c8a27b5a8579a79d61be97af2cc84cdaa7afd929d0aa2da4cab4ce` (11 NamedQueue, 129 NamedQueueItem, 2 Playlist, 56 History, 52 PlayCount, 220 PlayEvent, 4 Song, integrity ok, v12); 58 MediaStore audio rows; original APK 71,908,241 B SHA-256 `FDC198844AD5E5E996B221F625388C00BE4054765232814775C8B4F75A64B130`; system settings + library snapshots. | PASS | `baseline/`, `baseline/app_data_file_hashes.txt`, `baseline/logical_tables.json`, `baseline/mediastore/audio_media_all.txt` |
| 22 | **Exact baseline/APK/settings/library restoration + sync + actual emulator exit.** After force-stop removed only app data dirs and extracted the exact captured tar twice (before/after `install -r` of captured original APK): restored 172-file hash manifest equals baseline (`tree_hashes_equal=True`, no missing/extra/different); raw DB/WAL/SHM SHA-256 exact; ordered logical JSON exact (`logical_json_equal=True`, SHA `f3b8...`); device APK SHA-256 exact original; settings system diff 0, secure diff 0, global only natural `Phenotype_boot_count` 143->144 (system boot counter, not touched); MediaStore audio rows 58 and ids equal; own `/sdcard/Music/QA_R13_NP` and `/data/local/tmp/np_*` removed; app pid empty; audio stream 3 volume 0 muted true; guest `sync` printed `synced`; MCP server stopped, forward removed, `adb -s emulator-5554 emu kill` OK; actual emulator/qemu processes exited at 2026-12-28 11:13:41 -08:00 after 22 s, remaining process count 0, `adb -s emulator-5554 get-state` returns device not found; `.orchestra/DEVICE_RELEASED` written with `baseline_restored=true emulator_stopped=true` + proof paths/hashes. | PASS | `restore/restore_verify.txt`, `restore/final_stop.txt`, `.orchestra/DEVICE_RELEASED` |
| 23 | **Restored tar archive hash note.** Re-pulled tar SHA differs (`d670e6...`) from original tar (`d78bcb...`) because re-tar directory mtime/archive metadata differs; extracted 172-file content hashes and raw DB/WAL/SHM bytes are identical (`tree_hashes_equal=True`). | PASS (content hashes exact; archive metadata differs) | `restore/restore_verify.txt` |

## Notes / limitations
- MCP accessibility screen-state output does not include `stateDescription`; only the class
  `SeekBar`/desc `Playback position` and bounds are exposed. That single spoken-state readback is
  reported as BLOCKED above rather than claimed; all other TalkBack/geometry/unknown-duration
  assertions are device-verified.
- No RUN11 pre-fix APK repro footage was captured; the pre-fix defect is documented from the
  baseline source (display-only Canvas, no pointer input, fallthrough/blocker behavior) and the
  post-fix behavior is fully device-checked on the own measurement APK.
- The normal-bar tests used the fullscreen background video + synced lyrics (Rock One) in
  Aurora and legacy Default style; both thumb-only OFF and ON were exercised. Tapping the
  navigation-line bottom bar never moved/closed the sheet, and navigation/sheet locks were
  verified via unchanged Navigation state/nodes and unchanged player bounds.
- Only the current BRIEF seek scope was checked; no queue-drag, Spanish, backup or other brief
  checks were performed.
