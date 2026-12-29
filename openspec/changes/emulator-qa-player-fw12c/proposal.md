# emulator-qa-player-fw12c — fresh QA chunk (player/video + seek cancel + cover/GIF)

## Why

Run 12 fix wave 3 changed Now Playing song-video handling (`song-video-fw12c`), cover decode
quality and the seek-drag cancel pill (`np-cover-seek-fw12c`, `fixer-mp4-delivery`). This fresh
QA session verifies the five assigned player/video cases on the final integration DebugApk from
`qa-artifacts/fw12c/apks.json` (Tree `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`, SHA256
`36787BD4...CDE8A`) using only the leased silent `ssilencce-mcp` AVD.

## What Changes

QA only, no source changes or fixes:
- Verify host/device APK hash, NO SOUND (stream 3 volume 0 + muted), preserve data.
- Case 1: 16:9 1280x720 MP4 in In cover mode fills the cover on Aurora and legacy, portrait and
  landscape, with screenshots for POCO visual checks.
- Case 2: Fullscreen background fills the panel, hides the cover, keeps title/actions/seek/
  controls readable over the gradient scrim in Aurora and legacy; global setting and Now Playing
  quick toggle persist across force-stop/relaunch.
- Case 3: 20 s clip vs 20.062 s song stays synced after seek, pause/resume and screen-off/on;
  a 6 s dissimilar clip keeps looping; muted video ExoPlayer releases on lyrics overlay and HOME.
- Case 4: releasing a seek drag on the cancel pill preserves playback position in Aurora
  (Compose slider) and legacy (MusicSlider), with accessible `Seek cancelled` announcement;
  normal release outside the pill still commits.
- Case 5: Now Playing cover remains sharp; GIF/MP4 sizing stays sane after switching modes and
  songs in In cover and fullscreen background modes.
- Restore exact captured baseline (Room DB + WAL/SHM, prefs, playback state, extra tags index),
  remove own fixtures/rescan, verify restoration, stop emulator with `-KillEmulator`.
