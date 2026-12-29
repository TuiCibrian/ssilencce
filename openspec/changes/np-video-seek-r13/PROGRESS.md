# np-video-seek-r13 progress

- 2026-12-28: Source preparation while `.orchestra/BUILD_HELD` is present (no Gradle/adb yet):
  inspected hidden bar, lyrics Navigation bar, SeekCancelPill/SeekCancelableSliderRow,
  PlayerViewModel.seekTo, normal seek bars and chrome auto-hide (Aurora + legacy).
- 2026-12-28: Implemented shared `ui/screen/player/video/VideoThinSeekBar.kt` (2 dp rest / 5 dp
  active, floating target time, 48 dp touch area right of the 56 dp play/pause inset, tap +
  horizontal drag, single seek on release via `PlayerViewModel::seekTo`, reused
  `SeekCancelableSliderRow` release-to-cancel pill/haptics with new optional `pillCenterShift`,
  consumed touches, TalkBack adjustable progress with formatted time state, unknown duration not
  seekable/no polling). Replaced the display-only thin line in `VideoHiddenBottomBar` and
  `VideoOverlayLyrics.VideoNavigationLayout`; added `setVideoSeekDragLock` combined with the
  existing lyrics sheet lock and applied from `AbsPlayerFragment` hidden bar; added legacy
  `LegacyVideoChromeController` window pointer-down hold and `canAutoHide(ignorePointerDown)`.
  Formatted touched Kotlin with `scripts/ktlint.ps1`. Wrote proposal/tasks/DOCS_DELTA/QA_REPORT.
- 2026-12-28: BUILD_HELD removed (`BUILD_RELEASED`): three serial one-slot compile gates passed
  (`:app:compileGithubDebugKotlin` 2m47s, `:app:compileFdroidDebugKotlin` 2m48s,
  `:app:compilePlaystoreDebugKotlin` 2m55s), then own measurement `:app:assembleGithubDebug`
  passed (1m). APKs under `app/build/outputs/apk/github/debug/`:
  x86_64 `ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`
  SHA-256 `1D0B0209BD5696496D3F759B82942B1AE91DF9EE270A83CFF41C16127A0A3C0E`;
  universal `ssilencce-1.4.0-beta.3.debug-github-universal.apk`
  SHA-256 `003E6520E769B1591422DD25DCAF2C86309A435DC4343943714E4ECAF1F8CC43`.
- 2026-12-28: READY_FOR_DEVICE — source/compile/self-review done; only the granted silent
  emulator repro/check + baseline restore remain. No adb/emulator used while no
  `DEVICE_LEASE.md` exists; yield without DONE.
- 2026-12-28 device phase (silent lease GRANTED, -s emulator-5554, AVD ssilencce-mcp, no
  Gradle): started own helper from `runtime/verify/results/run13/np-video-seek-r13/tools/`;
  captured complete populated baseline BEFORE mutation under
  `runtime/verify/results/run13/np-video-seek-r13/baseline/` (app_data_full.tar 47,621,632 B
  SHA256 `D78BCB224C06540643CD76210EF602BBB3D5F803B061B21E56FCD12402C0CE22`; raw DB/WAL/SHM
  SHA256 `FDD6CAF0...`/`75C72167...`/`6AE3D0EB...`; 172 app-data files hashed;
  logical_tables.json: 11 queues / 129 queue items / 2 playlists / 56 history / 52 play counts /
  220 play events / 4 songs / integrity ok / v12; 58 MediaStore audio rows; original debug APK
  71,908,241 B SHA256 `FDC198844AD5E5E996B221F625388C00BE4054765232814775C8B4F75A64B130`;
  system settings/library snapshots). Installed own measurement x86_64 APK `1D0B0209...`.
  Fixture: generated non-musical `np_seek_430.mp4` attached to existing Rock One id 430 with
  fullscreen background config (app data only, no library/Music edits).
  Completed and passing device cases (evidence in `runtime/verify/results/run13/np-video-seek-r13/evidence/`):
  hidden fullscreen-video bar tap 50% -> 89851 ms, drag preview/no-seek-until-release -> 134860 ms,
  release-to-cancel on armed pill unchanged 134860 ms, no chrome/Navigation/sheet/song side
  effects; bounds [74,1010,540,1073] (63 px = 48 dp high, x starts 74 px = 56 dp right of
  play/pause, bottom 1073 px above nav ribbon 1074+); lyrics Navigation same tap/drag/cancel
  (89851/134860/unchanged) keeping Navigation open; visible Aurora normal bar first-touch tap
  90017 ms and 4.8 s pointer hold keeping chrome visible, release drag 140199 ms; Aurora
  thumb-only ON track tap ignored and thumb drag 95708 ms; legacy Default visible normal bar
  first-touch tap 90017 ms, 4.8 s drag hold chrome visible, release 147885 ms; legacy thumb-only
  ON track tap ignored and thumb drag 90017 ms; legacy hidden bar tap 75% -> 134860 ms with chrome
  hidden. Semantics node observed as class SeekBar desc `Playback position` in both hidden and
  Navigation bars (48 dp). Remaining: unknown-duration guard attempt, then exact baseline/APK/
  settings/library restore, hash+logical verification, sync, graceful stop and DEVICE_RELEASED.

- 2026-12-28: Unknown-duration guard verified with own streaming-header Ogg fixture (MediaStore
  id 1997, ExoPlayer total 0:00): hidden and Navigation bars exposed no SeekBar node, line taps
  did not seek (paused position 12485 unchanged; hidden tap fell through to reveal chrome,
  Navigation stayed open). Exact baseline/APK restored after removing fixtures (tree_hashes_equal=True,
  raw DB/WAL/SHM hashes exact, logical JSON exact, device APK SHA FDC19884..., settings diffs 0/0
  plus natural Phenotype_boot_count, MediaStore 58 ids equal, pid empty), guest sync succeeded,
  MCP stopped/forward removed, emu kill graceful, actual emulator/qemu exited 11:13:41 -08:00
  (process count 0, adb device not found). .orchestra/DEVICE_RELEASED written with
  baseline_restored=true emulator_stopped=true. QA_REPORT: PASS_COUNT=22 FAIL_COUNT=0
  BLOCKED_COUNT=1 (spoken stateDescription readback not exposed by MCP; source + SeekBar node
  verified). No further device work remains; lease not reacquired.

