# RUN12 fw12c QA player/video chunk — emulator-qa-player-fw12c

QA-only fresh session, five assigned cases, no source fixes or source edits. Evidence lives in
`runtime/verify/results/run12-fw12c/player/` (`evidence/`, `screenshots/`, `tools/`,
`fixtures/`).

## Verdict

| Case | Status | Short result |
|---|---|---|
| 1. 16:9 1280x720 MP4 in In cover fills the cover, Aurora + legacy, portrait + landscape | **PASS** (screenshots saved; **USER CHECKS ON POCO**) | Video rectangle exactly fills the cover in all four captures: Aurora portrait 466x466 at (37,174)-(502,639), landscape 334x334 at (191,58)-(524,391); legacy portrait 498x498 at (21,114)-(518,611), landscape 387x387 at (87,79)-(473,465). Quadrants reach all interior corners, white split lines and magenta centre marker are centred (dx/dy ≤ 0.5 px), no underlying cover-art pixels leak, animation changes between A/B screenshots. |
| 2. Fullscreen background fills panel, hides cover, readable UI over gradient scrim; global default + quick toggle persist | **PASS** | Aurora and legacy fullscreen fills the whole panel with video, cover hidden, scrim darkens from top to bottom. Aurora rendered contrast: title 16.7:1, artist 11.4:1, album 8.1:1, time labels 11.3–11.5:1, controls 16.5–20.2:1. Legacy light scrim: title 15.1:1, artist 4.5:1, time 4.3:1, prev 15.4:1, play icon white on blue 6.6:1 (small gray labels near AA; readable visually). Overflow quick toggle changed pref `song_video_display_mode` InCover↔FullscreenBackground and persisted across force-stop/relaunch; Settings › Appearance › Song videos › Song video display also changed it and persisted across relaunch in both directions. |
| 3. Same-length clip stays synced after seek/pause/resume/screen-on; dissimilar clip loops; muted player releases when hidden/lyrics | **PASS** | 20 s clip vs 20.062 s song: clip timeline tracked song position within measurement/latency ≤ ~0.5 s — playing 3.25 vs 3.34 s, seek 10.23 vs 10.73 s, paused 12.25 vs 12.36 s (identical in both paused captures 2.2 s apart), resumed 14.27 vs 14.44 s, screen-on resync 9.25 vs 9.73 s. 6 s dissimilar clip wrapped 5.26→1.76→4.24→0.99 s while song advanced 8.30→16.12 s. Opening lyrics released the clip ExoPlayer (`Release 552bc44`), hiding lyrics rebound (`Init efb1dd1`), HOME released it again (`Release efb1dd1`) while the music session stayed `PLAYING`. |
| 4. Releasing a seek drag on the cancel pill preserves position; accessible cancellation feedback (Aurora + legacy) | **PASS** | Aurora Compose slider: dark “× Release here to cancel” pill appeared on drag, turned white when armed; release on pill kept position 5995→5995 ms; normal release outside pill committed 11702 ms. Legacy MusicSlider: same pill behaviour; cancel kept 12240→12240 ms; normal release committed 19405 ms. Both emitted accessibility event `TYPE_ANNOUNCEMENT … Text: [Seek cancelled]` captured via `uiautomator events`. |
| 5. Full-size cover quality sharp; video/GIF sizing sane after switching modes/songs | **PASS** (with POCO visual checks) | Aurora portrait full-width cover shows crisp 1024 px artwork (gold border transition ~2–3 px, text edges max gradient 180, 1515 strong edge samples across cover interior) with no stale video overlay after leaving video/GIF songs. GIF In cover fills the 466x466 cover exactly (red/blue/green/yellow bands x=37..502, y=174..639) and animates (3.0% pixels change between frames 450 ms apart); Fullscreen GIF fills the panel (vivid bands at top y=120, darkened scrim at y=700/1040, animation visible) with correct UI overlay. |

No app-side **FAIL** was found. One **tooling/environment interruption** occurred (emulator
process exited unexpectedly once between legacy and Aurora steps; no app FATAL/ANR; same AVD
restarted, state verified persisted). No separate fixer hand-off requested.

## Environment and artifacts

- Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\emulator-qa-player-fw12c` (QA only).
- Device: only AVD `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36 x86_64, 540x1200
  @ 210 dpi (landscape 1200x540), launched with `scripts/mcp-emulator.ps1 start` (default GPU,
  `-no-audio`). Stopped with `scripts/mcp-emulator.ps1 stop -KillEmulator`; final `adb devices`
  empty and 0 emulator/qemu processes (`evidence/post-stop-adb-devices.txt`,
  `evidence/post-stop-processes.txt`).
- Supplied manifest: `C:/Users/geode/Documents/Repos/ssilencce-orchestra/qa-artifacts/fw12c/apks.json`
  (Tree `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`).
- DebugApk: `…\_integration12\app\build\outputs\apk\github\debug\ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`.
  Host SHA256 `36787BD4AFEF303557A33351C1465787E757AB7EE4F67BF3FCC93488C18CDE8A`; device
  `base.apk` SHA256 `36787bd4afef303557a33351c1465787e757ab7ee4f67bf3fcc93488c18cde8a`
  (`evidence/baseline-device-apk-sha256.txt`, `evidence/post-device-apk-sha256.txt`) — **MATCH**.
  No reinstall/uninstall/clear was performed.
- NO SOUND: `adb shell cmd audio set-volume 3 0` + `cmd audio adj-mute 3` before every
  launch/relaunch/playback and at end; final `STREAM_MUSIC muted=true speaker_volume=0`
  (`evidence/post-stream3-parsed.txt`). PC audio untouched.
- Own removable fixtures: five 20 s 32 kbps MP3s with embedded 1024 px covers in
  `/sdcard/Music/QA/PlayerFw12c` (only folder created/removed) + temporary internal clips
  `files/song_media/1797.mp4` (1280x720 10 s), `1798.mp4` (720x720 20 s synced marker clip),
  `1799.mp4` (720x720 6 s loop clip), `1800.gif` (720x480 8-frame GIF) (`fixtures/`,
  `evidence/fixture-song-media.txt`). No YouTube/download flow or forbidden ids were used.

## Case details

### Case 1 — PASS

Evidence: `evidence/case1-aurora-analysis.txt`, `evidence/case1-legacy-analysis.txt`,
`screenshots/case1-aurora-portrait-{a,b}.png`, `case1-aurora-landscape-{a,b}.png`,
`case1-legacy-portrait-{a,b}.png`, `case1-legacy-landscape-{a,b}.png`, MCP states
`case1-*-mcp.txt`, media sessions `case1-*.txt`.
Generated 1280x720 H.264 fixture has four bright quadrants, white centre cross, magenta centre
marker and black top/bottom/edge crop markers. Pixel analysis (`tools/analyze_coverfill.py`)
reconstructs the video rectangle and checks square edges, quadrant reach, symmetry and absence
of cover-art blue. All 4 captures passed (`RESULT=PASS`, see evidence files). Aurora/legacy
portrait and landscape screenshots supplied for POCO visual comparison.

### Case 2 — PASS

Evidence: `evidence/case2-aurora-fullscreen-*.txt`,
`evidence/case2-aurora-fullscreen-mcp.txt`, `evidence/case2-legacy-fullscreen-*.txt`,
`evidence/case2-global-*-prefs.txt`, `evidence/case2-case5-analysis.txt`,
`screenshots/case2-aurora-fullscreen-portrait-{a,b,controls}.png`,
`case2-aurora-fullscreen-after-relaunch.png`, `case2-global-fullscreen-after-relaunch.png`,
`case2-global-incover-after-relaunch.png`, `case2-legacy-fullscreen-portrait-{a,b}.png`,
`case2-legacy-incover.png`, `case2-aurora-cover-after-toggle-back.png`.
- Quick toggle: overflow items `Use fullscreen video background` / `Show song video in cover`
  flipped the persisted preference in Aurora and legacy; fullscreen state verified after
  force-stop/relaunch (video fills panel, title/controls bounds unchanged).
- Global setting: Settings › Appearance › Song videos › Song video display dialog changed
  `song_video_display_mode` to Fullscreen background then In cover; each persisted across a
  cold relaunch with the expected cover/fullscreen rendering.
- Scrim/readability: `tools/analyze_case2_case5.py` measured edge samples (video colours at
  panel edges), row luminance gradient over white/bright video (Aurora 158 top-lived → 26 → 7
  bottom; legacy light scrim), and per-region rendered contrast (numbers in verdict). Legacy
  small gray secondary labels are ~4.3–4.5:1 (near AA); visual check requested on POCO.

### Case 3 — PASS

Evidence: `evidence/case3-*-before/after/up-*.txt`,
`evidence/case3-sync-analysis.txt`, `evidence/case3-release-*-logcat.txt`,
`evidence/case3-release-*-mcp.txt`, `screenshots/case3-sync-*.png`,
`case3b-loop-*.png`, `case3c-loop-play-*.png`, `case3-release-video-active.png`,
`case3-release-lyrics.png`.
`tools/analyze_sync.py` measures the visible clip progress bar and computes song position from
`dumpsys media_session` + `/proc/uptime` snapshots bracketing each screenshot:
- Synced 20 s clip vs 20.062 s song: playing 3.25 vs 3.34 s; seek-to-10 s 10.23 vs 10.73 s;
  paused twice 2.2 s apart clip frozen at 12.25 s / song 12.36 s both times; resumed 14.27 vs
  14.44 s; screen-off 2.5 s + wake + keyguard dismiss 9.25 vs 9.73 s. All within the ±3 s clip
  match rule and practically tracking with ~0.1–0.5 s negative measurement/render offset.
- Dissimilar 6 s clip vs 20.062 s song while playing: clip timeline 5.26 → 1.76 → 4.24 → 0.99 s
  (wraps modulo 6 s) while song position 8.30 → 10.95 → 13.53 → 16.12 s. With default
  `Pause video with music=true`, the clip freezes when music is paused (observed while paused at
  00.0 s), so looping was verified during playback.
- Release: after clearing logcat on the active synced clip, overflow → `Show lyrics` produced
  `ExoPlayerImpl … Release 552bc44` with the lyrics overlay visible (`case3-release-lyrics.png`);
  hiding lyrics produced `Init efb1dd1`; HOME produced `Release efb1dd1` while the media session
  stayed `PLAYING(3)` (`case3-release-home-media-session.txt`). Clip ExoPlayers are constructed
  with `videoOnlyTrackSelector`, volume 0, no audio focus/wake mode (code inspection).

### Case 4 — PASS

Evidence: `evidence/case4-aurora-a11y-events.txt`, `case4-aurora-*-media-session.txt`,
`case4-legacy-a11y-events.txt`, `case4-legacy-*-media-session.txt`,
`screenshots/case4-aurora-{before,dragging,pill-armed,after-cancel,after-commit}.png`,
`case4-legacy-{before,dragging,pill-armed,after-cancel,after-commit}.png`.
- Aurora (Compose non-squiggly `SeekCancelableSliderRow`): baseline paused 5995 ms; drag right
  showed the dark pill; moving onto pill turned it white; release on pill kept media session at
  position 5995 ms and emitted `TYPE_ANNOUNCEMENT … Text: [Seek cancelled]`; a subsequent normal
  drag release in the row moved position to 11702 ms (commit sanity).
- Legacy (`MusicSlider` + window overlay pill): baseline paused 12240 ms; pill appeared above
  slider row, turned white when armed; release on pill kept 12240 ms and emitted
  `TYPE_ANNOUNCEMENT … Text: [Seek cancelled]`; normal drag release committed 19405 ms.
- Note: the legacy `uiautomator events` capture temporarily takes over accessibility from the
  MCP helper (state dump failed during capture); state dumps resumed after killing the events
  process. No layout clipping of the pill was seen in screenshots; POCO touch/visual check
  requested for the Aurora pill position over the lower action row spacing.

### Case 5 — PASS

Evidence: `evidence/case2-case5-analysis.txt`,
`screenshots/case5-gif-incover-{a,b}.png`, `case5-gif-fullscreen-{a,b}.png`,
`case5-cover-aurora.png`, `case5-cover-aurora-b.png`, MCP states `case5-*.txt`.
- Cover: no-video high-res artwork renders sharp at full cover width (466 px view; border
  transition 2–3 px in row scan, text strong edges, 1515 strong interior gradient samples);
  no stale GIF/MP4 overlay after switching from video/GIF songs. Fixture limitation: all 5
  fixture songs shared album "QA Player Album", so the visible no-video artwork is the
  album-shared 1024 px cover from the first track (not stale page state).
- GIF In cover: colored bands occupy exactly the cover rectangle (x=37..502, y=174..639),
  center-cropped as expected for 720x480 → square, rounded corners intact; two frames 450 ms
  apart differ in 3.0% pixels (moving dot animation).
- GIF Fullscreen: fills the full panel behind scrim (top row vivid red/blue/green/yellow,
  y=700 dark scrim ~22, y=1040 ~3–14), UI title/actions/seek unaffected; quick toggle back to
  In cover restored the cover square; pref verified InCover.

## User visual checks requested on POCO

- Case 1: compare the four screenshots (`case1-aurora-portrait-a.png`,
  `case1-aurora-landscape-a.png`, `case1-legacy-portrait-a.png`,
  `case1-legacy-landscape-a.png`) for crop/edge feel at POCO resolution/density.
- Case 2: verify Aurora/legacy fullscreen scrim readability, especially legacy secondary gray
  artist/time labels (~4.3–4.5:1 on this AVD); `case2-legacy-fullscreen-portrait-a.png`.
- Case 4: real-touch cancel pill feel and placement (`case4-aurora-pill-armed.png`,
  `case4-legacy-pill-armed.png`).
- Case 5: cover crispness and GIF sizing at POCO resolution (`case5-cover-aurora.png`,
  `case5-gif-incover-a.png`, `case5-gif-fullscreen-a.png`).

## Cleanup / state restoration

- Own fixture folder `/sdcard/Music/QA/PlayerFw12c` removed; deleted-file MediaStore scans sent
  for all five files; own thumbnails none found; MediaStore audio rows back to **58** and 0
  `QA Player` rows (`post-mediastore-audio-count.txt`, `post-mediastore-qa-player.txt`);
  `/sdcard/Music/QA` matches baseline five directories (`post-music-qa-ls.txt` vs
  `baseline-music-qa-ls.txt`). Internal `files/song_media` removed (absent at baseline).
- Six captured baseline files restored from start-of-session captures and verified SHA256
  byte-identical (`post-restore-hashes.txt`): `databases/music_database.db` (`bfaef8fa…2513`),
  `-wal` (`9ca926b6…676d6`), `-shm` (`224b61e4…3950`), `shared_prefs/com.ssilencce.debug_preferences.xml`
  (`1a6d65ea…b1f`), `shared_prefs/playback_state.xml` (`7c0a522d…99d`),
  `files/extra_tags_index.json` (`25615106…8006`). All match=True.
- Removed baseline-absent `files/datastore/playback_state_v1.json`. Residual derived cache
  change disclosed: `files/datastore/appWidgetLayout-2/-3` (Glance widget layout DataStore)
  changed from 248/258 to 948/803 bytes during widget updates; baseline binary contents were not
  captured, only sizes in `baseline-datastore-ls.txt` (`post-datastore-ls.txt`).
- Device settings unchanged from baseline: `accelerometer_rotation=1`, `user_rotation=0`,
  `screen_off_timeout=2147483647`, `show_ime_with_hard_keyboard=null`
  (`post-settings-system.txt`). App force-stopped (pid empty); final stream 3 volume 0 + muted.
  APK sha256 unchanged; package data preserved.
- Emulator stopped with `scripts/mcp-emulator.ps1 stop -KillEmulator`; final `adb devices`
  empty and no emulator/qemu processes (`post-stop-*`).

## Evidence index (`runtime/verify/results/run12-fw12c/player/`)

- Tools: `tools/qa.ps1`, `tools/nav.ps1`, `tools/capture-baseline.ps1`,
  `tools/make_fixtures.py`, `tools/analyze_coverfill.py`, `tools/analyze_sync.py`,
  `tools/analyze_case2_case5.py`, `tools/restore-and-verify.ps1`, per-case scripts
  `tools/case1_*.ps1`, `case2_*.ps1`, `case3*.ps1`, `case4_*.ps1`, `case5_gif_cover.ps1`.
- Baseline/device: `evidence/baseline-*`, `evidence/post-*`, `evidence/restore-log.txt`.
- Cases: `evidence/case1-*`..`case5-*`, `screenshots/case1-*`..`case5-*`,
  `screenshots/legacy-*`, `screenshots/after-reboot-*`.
- Crash check: `evidence/qa-logcat-crash-check.txt` (empty: no FATAL/ANR/AndroidRuntime crash for
  `com.ssilencce.debug` during the session).
