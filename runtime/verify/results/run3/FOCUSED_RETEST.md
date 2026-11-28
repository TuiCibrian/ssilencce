# Run 3 focused emulator retest

Date: 2026-11-27. AVD: `ssilencce-mcp` (Android 16 / API 36, x86_64,
540x1200 @ 210 dpi). Emulator started with DEFAULT GPU (no swiftshader/angle,
no `-no-window`), `-no-snapshot-load`. App data preserved.

APK installed in place: `ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`
SHA-256 `C8426BC2B00AB24D1F8834C473604B0384AC86AB6D88361170EAADBB57B1B456`
(rebuilt after the green assemble/lint gate).

Verdict: **DONE**. The two run-3 crashes/errors tested here are fixed; no new
regression found. `luckynight.wma` is WMA Lossless (tag 0x0163) and remains
intentionally unsupported; its rejection is expected, not a regression.

## Results

| Check | Result | Evidence |
| --- | --- | --- |
| APE `luckynight.ape` through external-audio Mini Player | **PASS** | `retest-03-ape-seek.png`; logcat |
| WMA v2 `qa-wmav2.wma` (Automatic mode) | **PASS** | `retest-30-wmav2-restart.png`; logcat |
| WMA v1 `qa-wmav1.wma` (Automatic mode) | **PASS** | `retest-08-wmav1.png`; logcat |
| Aurora exposes Screencast to display | **PASS** | `retest-10-aurora-menu.png` |
| Screencast starts/stops without lifecycle crash | **PASS** | `retest-27-picker-active.xml`; logcat |
| EQ “Use with this display” association UI | **PASS** | `retest-25-eq-assoc.png`, `retest-24-eq-saver.xml` |
| Cast receiver | **BLOCKED** | no receiver available |

## 1. APE — PASS

- Pushed `luckynight.ape` (MAC 3990, 44.1 kHz stereo, 60.48 s, 37 frames) to the
  app's internal files directory and opened it in the external-audio Mini Player
  (the `/sdcard` file URI is blocked by scoped storage).
- Playback UI advanced from 0:03 to **0:24** after ~26 s (`retest-02`), then a
  tap on the seek bar jumped to **0:59 / 1:00** (`retest-03-ape-seek.png`).
  AudioTrack was started at 44.1 kHz stereo.
- Logcat after the full test: **0** `Invalid data`, **0** `ffmpeg_jni: Error`.
  The only `ffmpeg_jni` lines are 13 debug lines about output-buffer growth
  (`Output buffer size ... reallocating buffer`), not decode errors.
- This matches the fixer's offline result (37/37 packets byte-identical to
  ffprobe). Seek also produced no decode errors.

## 2. WMA v1/v2 — PASS (supported fixtures)

- `qa-wmav2.wma`: after a fresh service start, media session was
  `PLAYING, position=3522 ms, buffered=20000`, metadata `qa-wmav2`; logcat
  showed `DefaultRenderersFactory: Loaded FfmpegAudioRenderer.`
  (19:12:20.769). No `No supported ASF`, no `Playback error`, no invalid data.
- `qa-wmav1.wma`: `PLAYING, position=3092 ms, buffered=20000`, metadata
  `qa-wmav1`; no ASF/playback/invalid-data errors (`retest-08-wmav1.png`).
- Both played through to the end / advanced to the next track normally.
- `luckynight.wma` is classified by the fixer as **WMA Lossless** (WAVE tag
  `0x0163`), which the bundled FFmpeg build deliberately does not enable. Its
  rejection is the expected classification, not a v1/v2 regression; it was not
  counted as a supported-fixture pass. WMA Pro has no fixture and remains
  **UNVERIFIED** (no encoder/host fixture).

## 3. Screencast — PASS

- Aurora player overflow now lists **Screencast to display**
  (`retest-10-aurora-menu.png`), immediately after the optional Cast item.
- Small simulated presentation display: `overlay_display_devices "480x270/120"`,
  `Overlay #1` (FLAG_PRESENTATION). Selecting it started the presentation with
  **no FATAL EXCEPTION and no `ViewTreeLifecycleOwner` crash**; the picker then
  showed **“Screencasting to Overlay #1”** (`retest-27-picker-active.xml`).
- Equalizer named-profile UI: the `ProfileSaverDialog` showed
  **“Use with this display: Overlay #1”**; the checkbox was checkable and was
  checked, a custom profile `QAOverlay` was entered and saved
  (`retest-25-eq-assoc.png`, `retest-24-eq-saver.xml`). After saving, the EQ
  screen showed the new `QAOverlay` profile.
- Dismissing the presentation through the picker stopped it without any crash
  (logcat: 0 FATAL, 0 lifecycle errors). After stop, the active profile reverted
  to the pre-presentation `Google sdk_gphone64_x86_64`; the saved `QAOverlay`
  profile remains available. This is the documented restore behavior.
- This was an emulator overlay display, not a physical TV/receiver; no physical
  display claim is made.

## 4. Cast receiver — BLOCKED

No Cast receiver is available in this host. Receiver playback, seek/reconnect
and long-session memory were not tested or claimed.

## Restored state

- `decoder_mode=Automatic`, `media_codec_async_queueing=false`,
  `aurora_appearance=true`, `minimum_song_duration=15`.
- `overlay_display_devices` deleted; internal `luckynight.ape` and temporary
  prefs/APE files removed from the device.
- The saved `QAOverlay` EQ profile remains in app data (test artifact; no source
  or docs changes).
- Source and docs untouched. `REPORT.md` is preserved as run-3 history. PNG
  evidence is capped at five useful captures: `retest-03-ape-seek.png`,
  `retest-08-wmav1.png`, `retest-10-aurora-menu.png`,
  `retest-25-eq-assoc.png`, `retest-30-wmav2-restart.png`.
