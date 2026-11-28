# Run 3 emulator QA report

Date: 2026-11-27. Host AVD: `ssilencce-mcp` (Android 16 / API 36, x86_64,
540x1200 @ 210 dpi). Emulator started with default GPU (no swiftshader/angle,
no `-no-window`), `-no-snapshot-load`.
App: `com.ssilencce.debug` 1.4.0-beta.3.debug, installed from the green-gate
GithubDebug x86_64 APK, SHA-256
`6136045D2D9BC2DD239BD896831631A2587A724D4574B8B6A42AD97D05A11412`.
No source/docs changes; app data preserved. No build/lint was run.

Verdict: **FAILED** — screencast start crashes the app, and WMA/APE fixtures
show decode/container errors. Details below.

## 1. Decoder switch while playing — PASS for the UI/restart contract

- Playback → Advanced → Decoder lists **Automatic**, **Prefer system decoders**,
  **Prefer FFmpeg extension**. The explanatory row says changes take effect after
  restarting the app; current playback keeps the current decoder
  (`evidence/17-decoder-screen.png`).
- While `Long Test Chapter` was PLAYING (position 67.466 s), selecting
  **Prefer system decoders** updated the row summary and persisted
  `decoder_mode=System`; playback continued on the same item (position 70.467 s,
  state PLAYING, no crash) — `evidence/40-decoder-system-selected.png`.
- Toggling **Multi-threaded decoding** while playing persisted
  `media_codec_async_queueing=true`; playback continued (82.468 s, same item).
- Restart contract verified in logs: after restart with Extensions mode the
  service logged `DefaultRenderersFactory: Loaded FfmpegAudioRenderer.`
  (16:28:18.399); with System mode no extension renderer is built (no FFmpeg
  log), confirming the preference is read when the playback service creates its
  players. The WMA item tested in System mode failed earlier in `AsfExtractor`
  (see §2), which is a separate defect.
- Settings restored afterwards: `decoder_mode=Automatic`,
  `media_codec_async_queueing=false`.

## 2. APE / WMA fixtures — support shipped, two concrete failures

Support shipped per `ffmpeg-ape-wma/DOCS_DELTA`: APE/WMA v1/v2/Pro extractors
and decoders are in the APK (`lib/x86_64/libffmpegJNI.so` present).

| Fixture | Result | Evidence |
| --- | --- | --- |
| `luckynight.ape` (MAC 3990, 60.48 s) via external-audio mini player | **PARTIAL/FAIL** — extractor and FFmpeg decoder run and playback advances (0:03 → 0:41, AudioTrack 44.1 kHz stereo, 1:00 duration), but the first packets produce **35 × `ffmpeg_jni: Error in avcodec_send_packet: Invalid data found when processing input`** within ~60 ms; playback recovers. | `evidence/51-ape-after5s.png`; logcat 16:22:08 |
| `qa-wmav1.wma`, `qa-wmav2.wma` (FFmpeg-generated WMA v1/v2, 20 s) | **PASS** in Extensions mode — play to completion (`position=19999/20000`, no playback error); `Loaded FfmpegAudioRenderer.` | logcat 16:30:05; session state |
| `luckynight.wma` (real-world ASF/WMA sample) | **FAIL** — deterministic `ParserException: No supported ASF audio stream` at `AsfExtractor.kt:187`, media session `ERROR / Source error`. | `evidence/77-luckynight-play.png`; logcat 16:32:05 |

Note: the supplementary extra-format scanner logged `Indexed 0` even with APE
present (the file is not in MediaStore; scoped storage also blocked a direct
`file:///sdcard/...` read). APE was exercised through the app's external-audio
mini player from its internal files directory. This scanner behavior is recorded
as an observation, not counted as a pass.

## 3. Screencast EQ profile association — BLOCKED by app crash (FAIL)

- A presentation display was simulated with `overlay_display_devices`
  (`Overlay #1`, 960x540, `FLAG_PRESENTATION`); the legacy player menu exposed
  **Screencast to display** and the picker listed `Overlay #1`.
- Selecting **Overlay #1** crashes the app immediately:
  `FATAL EXCEPTION: main — java.lang.IllegalStateException: ViewTreeLifecycleOwner
  not found from androidx.compose.ui.platform.ComposeView` in
  `WindowRecomposer`/`AbstractComposeView.attachedToWindow`. Reproduced twice;
  crash screen captured.
  Evidence: `evidence/98-screencast-active.png`,
  `evidence/screencast-fatal.txt`.
- Because the presentation never starts, the equalizer profile
  “Use with this display: Overlay #1” row could not be reached or verified.
  This is a concrete app regression for the fixer, not a hardware gap; it
  blocks the required screencast EQ UI check.
- Additional UI gap: the Aurora player (default appearance) omits the
  `action_screencast` item entirely from its Compose overflow
  (`ui/screen/player/aurora/AuroraPlayerScreen.kt` 262-289). The test used the
  legacy player only after disabling Aurora; this omission is recorded for the
  fixer.
- Note: this is a simulated emulator display, not a physical TV/receiver.

## 4. Cast receiver — BLOCKED

No Cast receiver is available in this host. Receiver playback, seek/reconnect
and long-session behavior were not tested or claimed.

## Restored / cleanup

- `decoder_mode=Automatic`, `media_codec_async_queueing=false`,
  `aurora_appearance=true`, `minimum_song_duration=15`.
- `overlay_display_devices` deleted; internal APE fixture removed.
- Source and docs untouched. Test fixtures remain under
  `/sdcard/Music/QA` (`./runtime/verify/results/fixtures/QA` on the host).

## Fixer items

1. **Screencast crash (high):** `ScreencastPresentation`/ComposeView has no
   `ViewTreeLifecycleOwner` when attached to the presentation window. Needs a
   lifecycle owner (e.g. `ViewTreeLifecycleOwner.set`) and a lifecycle-aware
   recomposer before composing the Now Playing presentation.
2. **ASF/WMA parser (high):** real-world `luckynight.wma` yields
   `No supported ASF audio stream` at `AsfExtractor.readHeader` (line 187);
   FFmpeg-generated WMA v1/v2 play. Investigate stream-properties parsing /
   codec-tag selection for the real-world ASF layout.
3. **APE startup decode errors (medium):** `luckynight.ape` plays but the first
   packets fail in FFmpeg (`Invalid data found`). Check the synthesized packet
   header/extradata for the first frames.
4. **Aurora player menu (medium):** `action_screencast` is missing from
   `AuroraPlayerScreen` overflow; users on the default Aurora UI cannot start a
   screencast.
