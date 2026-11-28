# DOCS_DELTA - cast-processed-eq-tempo

Implemented in `app/src/main` (snapshot bridge, equalizer publication, playback-parameter
publication) and `app/src/cast` (reader-side DSP). No new preferences and no Room changes.
fdroid behavior is unchanged: the equalizer snapshot collector and the tempo publication are gated
by `R.bool.enable_cast_playback` (false on fdroid), and the DSP classes only exist in the cast
source set.

## docs/FEATURES.md

Replace the **Cast decode on device** bullet in `## 8. Network & Integrations` (currently the
bullet after **Chromecast**) with:

- **Cast decode on device** - GitHub and Play Store only, opt-in and off by default
  (`Settings > Playback > Cast settings > Decode on device`). Instead of sending the source file URL,
  the embedded server exposes a live 16-bit PCM WAV stream fed by a transparent audio-sink tap after
  the balance, mono and ReplayGain processors. Before the PCM reaches the receiver, a software stage on
  the HTTP writer thread mirrors the active in-app equalizer chain with biquad filters: the graphic EQ
  bands use the current engine layout (device-specific bands for the Basic engine, the
  DynamicsProcessing band table with the same log-frequency resampling), and bass boost, virtualizer,
  loudness enhancer, compressor and limiter are gated exactly like the local engine (support, pro mode,
  enabled flags). Media3's `SonicAudioProcessor` applies the same playback speed and pitch as the local
  player, including per-song overrides. Snapshots update live when the profile, band count, effect
  toggles or tempo change, and the stage resets when the ring drops audio on a seek or replay. A sink
  mute keeps the phone silent while a local mirror decodes the same item as the receiver; the mirror
  follows play/pause, item changes and seeks (items are matched by media id, so shuffle order
  differences are safe) and only produces audio while the receiver has the item's stream open. Ring
  backpressure pauses decoding when a prefetched item runs ahead of the receiver, and the local player
  pauses at each track boundary until the next stream is read. Ring buffers are capped at four seconds
  (64 KiB minimum, 2 MiB maximum) and released when an item ends; capture, streams and mute stop on
  session end, server stop, service destroy or when the option is disabled. The equalizer and tempo are
  software approximations (the platform `AudioEffect`s process the output AudioTrack after the tap, an
  external system equalizer cannot be mirrored, and the DynamicsProcessing multiband compressor is
  reproduced as a linked wideband compressor); reverb is not mirrored. Audio offload must be off, and
  the live WAV has no duration or range support, so receiver-side seeking reconnects at the mirrored
  position (receiver positions are in stream time and are scaled back by the playback speed). Float
  output bypasses the custom sink chain, so the option then falls back to normal source-file casting.
  No Cast receiver was available in the run-2 QA host; receiver playback, seek/reconnect behavior and
  long-session memory remain unverified.

## docs/MISSING_FEATURES.md

Replace the **Chromecast** bullet in `## 12. Cast & Screencast (PRO)` with:

- **Chromecast** - implemented in the `github`/`playstore` flavors (see `docs/FEATURES.md` section 8);
  `fdroid` stays GMS-free and has no Cast support. The opt-in **decode-on-device** option is now
  implemented (processed PCM/WAV streaming with ReplayGain, balance, mono, a software mirror of the
  in-app equalizer chain and playback speed/pitch; the system equalizer and reverb are not mirrored).
  No Cast receiver was available in the run-2 QA host, so receiver playback, seek/reconnect and
  long-session memory remain unverified. Still missing vs Musicolet: the companion "cast plugin" app.

Remove nothing else from this section: the cast-plugin detection bullet in the Musicolet checklist
appendix stays.

## docs/CODE_MAP.md

### New entries (place next to the existing `playback/cast/` entries)

- `playback/cast/CastStreamAudioEffects.kt` — Immutable equalizer/tempo snapshots for the Cast PCM stream.
  - **Purpose:** Give the cast-only stream reader a process-wide, allocation-light view of the
    equalizer chain and playback tempo that must be reproduced in software.
  - **Responsibilities:** `CastStreamEqBand`, `CastStreamEqSettings` (bands, bass boost, virtualizer,
    loudness, compressor, limiter), `CastStreamCompressor`, `CastStreamLimiter`, `CastStreamTempo`
    (speed/pitch with sanitization) and the `CastStreamAudioEffectsState` volatile snapshot object.
  - **Inputs:** Snapshots built by `EqualizerManager` and playback parameters from `PlaybackService`.
  - **Outputs:** Volatile `eq`/`tempo` values read once per audio block by `CastStreamSoftwareEq` and
    `CastStreamAudioProcessor`; `CastDecodeMirror` reads the tempo to scale receiver positions.
  - **Dependencies:** Kotlin standard library only.
  - **Consumed by:** `CastStreamSoftwareEq.kt`, `CastStreamAudioProcessor.kt`, `CastDecodeMirror.kt`,
    `EqualizerManager.kt`, `PlaybackService.kt`.
  - **Related files:** `CastStreamSoftwareEq.kt`, `CastStreamAudioProcessor.kt`,
    `playback/equalizer/EqualizerManager.kt`.
  - **Notes:** Inert outside the decode-on-device WAV endpoint; the publisher collector skips fdroid.

- `app/src/cast/java/com/ssilencce/playback/cast/CastStreamAudioProcessor.kt` — Per-connection Cast WAV DSP stage.
  - **Purpose:** Apply the mirrored equalizer chain and playback tempo to the tapped PCM before it is
    written to the receiver, on the HTTP writer thread.
  - **Responsibilities:** Build a `CastStreamSoftwareEq` for the stream format, run its in-place EQ,
    drive a Media3 `SonicAudioProcessor` for speed/pitch, reuse bounded input/output buffers, reset on
    `CastPcmStream.resetGeneration` changes and drain the tempo tail at end of stream.
  - **Inputs:** 16-bit LE PCM chunks from `CastPcmStream`, `CastStreamAudioEffectsState`.
  - **Outputs:** Processed 16-bit LE bytes (`output`/`outputLength`) for `CastMediaServer`.
  - **Dependencies:** Media3 `SonicAudioProcessor`/`AudioProcessor.AudioFormat`.
  - **Consumed by:** `CastMediaServer.serveLivePcm` (one instance per HTTP connection).
  - **Related files:** `CastStreamSoftwareEq.kt`, `CastStreamAudioEffects.kt`, `CastMediaServer.kt`.
  - **Notes:** Runs only while a receiver has the live WAV open; no audio-thread work, no wake locks,
    no per-block allocations once buffers stabilize. Sonic stays bypassed at 1x/1x.

- `app/src/cast/java/com/ssilencce/playback/cast/CastStreamSoftwareEq.kt` — Software equalizer/dynamics mirror.
  - **Purpose:** Reproduce the in-app equalizer chain for the tapped Cast PCM with IIR/biquad filters.
  - **Responsibilities:** One peaking biquad per effective engine band (Q derived from log-frequency
    spacing), a 90 Hz low shelf for bass boost, a mid/side virtualizer approximation, loudness gain with
    a safety limiter, a linked wideband compressor and a peak limiter with the user's attack/release/
    ratio/knee/pre/post parameters; per-block smoothing of gains; in-place 16-bit LE processing.
  - **Inputs:** `CastStreamEqSettings` snapshots, PCM blocks, sample rate/channel count.
  - **Outputs:** Mutated PCM blocks; `false` when no section/dynamics is active.
  - **Dependencies:** Kotlin math only; no Android audio effects.
  - **Consumed by:** `CastStreamAudioProcessor`.
  - **Related files:** `CastStreamAudioEffects.kt`, `EqualizerManager.kt`.
  - **Notes:** Supports 1-16 channels (virtualizer only for stereo); filters are bypassed when their gain
    is below 0.05 dB, so a flat curve costs nothing. Resets filter state when a band is bypassed.

### Updated entries

- `playback/cast/CastPcmStream.kt` — **Responsibilities (append):** `resetGeneration` counter bumped by
  `reset()` and `clearBuffer()` so the reader-side DSP can drop stale tempo/EQ state on seek/replay.
  - **Notes (append):** The generation is read before each processed block; it is not bumped by
    backpressure pauses or by the item's natural end.

- `playback/cast/CastPcmAudioProcessors.kt` — **Notes (replace second sentence):** Off by default: one
  volatile read per buffer and a plain copy when not capturing. The tap sits after balance/mono/ReplayGain
  and before Media3's Sonic processor, so it captures source-rate PCM; the equalizer and tempo are applied
  afterwards by the cast reader in `CastStreamAudioProcessor`/`CastStreamSoftwareEq`.

- `app/src/cast/java/com/ssilencce/playback/cast/CastMediaServer.kt` — **Responsibilities (append):** wrap
  live PCM reads in a `CastStreamAudioProcessor`, reset it on `resetGeneration` changes, write processed
  chunks and drain the tempo tail before the end chunk.
  - **Notes (append):** DSP runs on the HTTP writer thread; the server still never blocks the audio
    thread, and live readers are cancelled on stop.

- `app/src/cast/java/com/ssilencce/playback/cast/CastDecodeMirror.kt` — **Responsibilities (append):** scale
  receiver positions from stream time to media time with the active stream tempo (speed, not pitch) before
  seeking the local player.
  - **Notes (replace):** The equalizer and playback speed are mirrored in the streamed PCM by the Cast
    reader, not by the local sink. The local sink is muted; no extra wake lock is taken. Only compiled in
    the github/playstore cast source set.

- `playback/equalizer/EqualizerManager.kt` — **Responsibilities (append):** publish an effective
  `CastStreamEqSettings` snapshot (engine-layout bands, bass boost, virtualizer, loudness, gated
  compressor/limiter) to `CastStreamAudioEffectsState` when Cast is compiled into the flavor.
  - **Dependencies (append):** `CastStreamAudioEffectsState` and the cast snapshot models.
  - **Notes (append):** The snapshot collector is gated by `R.bool.enable_cast_playback`; it is debounced
    and inert outside the decode-on-device stream. System-equalizer mode, bit-perfect and audio offload
    keep `EqState.isUsable` false, so no curve is mirrored then.

- `playback/PlaybackService.kt` — **Responsibilities (append):** publish the applied global/per-song
  playback parameters (speed and pitch) to `CastStreamAudioEffectsState` when Cast is compiled in.
  - **Notes (append):** The cast reader applies the same tempo to the streamed copy because the tap is
    before Media3's Sonic processor; the publication is gated by `R.bool.enable_cast_playback`.

### Flavor summary (line 8136 region)

Replace the `CastMediaServer.kt` summary bullet with:

- `app/src/cast/java/com/ssilencce/playback/cast/CastMediaServer.kt` — serves live decoded PCM as chunked
  `audio/wav` with unknown RIFF/data sizes and `Accept-Ranges: none`, processing each chunk through the
  software equalizer/tempo stage; cancels live readers/resources on stop.

Add after it:

- `app/src/cast/java/com/ssilencce/playback/cast/CastStreamAudioProcessor.kt` — per-connection WAV DSP
  stage (equalizer mirror + Sonic tempo/pitch) on the HTTP writer thread.
- `app/src/cast/java/com/ssilencce/playback/cast/CastStreamSoftwareEq.kt` — biquad EQ, bass shelf,
  virtualizer, loudness and linked compressor/limiter for the live stream.

## docs/agents/domain.md

Amend the ADR-069 sentence in the ADR-052...ADR-069 paragraph (do not change the ADR count):

- ADR-069 adds the opt-in Cast decode-on-device mode (tap + sink mute + local mirror + live PCM WAV
  stream, github/playstore only) and a reader-side software mirror of the in-app equalizer chain plus
  playback tempo using biquad filters and Media3 Sonic; its receiver-side verification is pending.

## AGENTS.md

- In the `playback/cast/` bullet of the Repository Code Map, append: "plus
  `CastStreamAudioEffects.kt` (equalizer/tempo snapshots), and the cast flavor adds
  `CastStreamAudioProcessor.kt` + `CastStreamSoftwareEq.kt` (biquad EQ, dynamics and Sonic tempo applied
  to the live WAV on the HTTP writer thread)."
- In the `playback/equalizer/EqualizerManager.kt` bullet, add: "publishes the effective chain to the Cast
  stream mirror when the flavor has Cast."
- In the `playback/PlaybackService.kt` bullet, add: "publishes global/per-song playback parameters to the
  Cast stream mirror."

## ADR amendment: docs/architecture/ADR-069-cast-decode-on-device.md

Do not renumber or create a new ADR. Apply these section edits.

### Status

Replace "Accepted, implemented at source. Receiver-side verification is pending; no Cast receiver was
available in the run-2 QA host." with:

Accepted, implemented at source. The equalizer/tempo stream mirror was added by
`cast-processed-eq-tempo`. Receiver-side verification is pending; no Cast receiver was available in
the run-2 or the follow-up QA host.

### Decision

After the existing "The preference is opt-in..." bullet, append:

- The tapped PCM is processed on the live WAV writer thread before it reaches the receiver, because
  platform `AudioEffect`s are attached to the output AudioTrack after the tap and cannot process the
  tee. `CastStreamSoftwareEq` mirrors the effective in-app chain with biquad peaking filters (engine band
  layout, including the DynamicsProcessing band-table resampling), a low-shelf bass boost, a mid/side
  virtualizer approximation, loudness gain with a safety limiter and the gated DynamicsProcessing
  compressor/limiter as linked wideband dynamics. `CastStreamAudioProcessor` wraps that EQ with Media3
  `SonicAudioProcessor` for speed/pitch.
- `EqualizerManager` publishes immutable snapshots of the effective chain, and `PlaybackService`
  publishes the applied playback parameters; both are gated by `R.bool.enable_cast_playback` and update
  live. The reader resets its DSP when `CastPcmStream.resetGeneration` changes on seek/replay.
- The stream is always 16-bit LE at the source sample rate; tempo and EQ do not change the format, and
  the stage stays bypassed at 1x/1x with a flat curve.

### Consequences

Replace the sentence "The phone decodes the item again in real time, so battery/CPU cost is higher while
casting. The equalizer (an output `AudioEffect`), tempo (Sonic, after the tap) and audio offload are not
supported in this mode; this is documented in the setting summary and FEATURES." with:

- The phone decodes the item again in real time, so battery/CPU cost is higher while casting. The
  equalizer and tempo are mirrored in software on the HTTP writer thread (user-selectable approximations:
  a linked wideband compressor instead of DynamicsProcessing's multiband compressor, a stereo widener in
  place of the platform virtualizer, and a low shelf in place of the platform bass boost). Audio offload
  remains unsupported in this mode, and the system equalizer/reverb cannot be mirrored; this is
  documented in the setting summary and FEATURES.
- The receiver plays a sped-up/slowed-down stream at 1x, so its timeline is stream time, not media time.
  Receiver positions are scaled back by speed (not pitch) before mirroring a seek to the local player;
  the mapping assumes the tempo has been constant (after a live tempo change it is approximate).
  While speed differs from 1x, the sender's seek bar/duration can still show receiver (stream) time, so
  a percentage seek is not a media percentage; this is a display/seek limitation of the live WAV.
- The software stage adds Sonic's small latency to the streamed copy (flushed on speed changes and
  seeks) and a few biquad operations per sample; it never runs on the audio thread and holds no wake
  lock.

### Remaining work (deferred)

Replace the bullet "Optional: apply the equalizer curve in software to the tapped copy, or move the tap
after Sonic with a dedicated sink chain, if the missing EQ/tempo becomes a blocker." with:

- Optional: mirror the environmental reverb and the external/system equalizer, which remain output-side
  `AudioEffect`s; a system equalizer curve is not readable by the app.
- Optional: implement the DynamicsProcessing multiband compressor per band instead of one linked
  wideband detector, and a measured-response bass boost/virtualizer instead of the approximations.

Keep the other remaining-work bullets unchanged.

## Decisions

- **Reader-side DSP instead of the audio-thread chain.** The stage runs on the existing HTTP writer
  thread. It does not add CPU to the playback thread, does not feed the ring twice through Sonic, keeps
  the source-rate PCM ring unchanged and matches the producer/consumer rate exactly (the tap produces
  `speed x` source PCM because the muted sink's Sonic consumes it at the same speed; the reader turns
  that back into a 1x stream).
- **Opt-in through the existing switch.** No new preference: the stage is only reachable through the
  live WAV endpoint of decode-on-device. The snapshot publishers are gated by
  `R.bool.enable_cast_playback`, so fdroid does not run them.
- **Approximation choices.** Peaking biquads with Q derived from the band spacing keep the curve
  faithful for 3/5/10/15/31-band layouts; a 0..12 dB low shelf at 90 Hz mirrors bass boost strength
  0..1000; the loudness enhancer applies its configured 0..40 dB with a safety peak limiter; the
  multiband compressor is one linked detector using the user's threshold/ratio/knee/attack/release/
  expander/pre/post values. All of them follow `EqualizerManager.applyEngine`'s gating exactly, so a
  disabled/unsupported effect stays off in the stream too.
- **Live updates.** The equalizer snapshot is debounced (60 ms) and rebuilt on the reader when the
  object identity changes; gains are smoothed per block. Tempo changes re-create the Sonic stage with
  the new speed/pitch. Both drop only a few milliseconds of buffered audio on change.
- **Seek handling.** `CastPcmStream` exposes a generation counter; the reader resets EQ state and Sonic
  when it changes, so audio from before a seek is never filtered with stale state. Receiver positions
  are stream time and are multiplied by speed for local seeks.

## Known limitations / deferred

- No Cast receiver was available in this QA host: receiver playback of the processed stream, live
  equalizer changes, tempo changes, seek mapping and long-session CPU are source-level only.
- Reverb and the external/system equalizer are still not in the stream.
- The DynamicsProcessing multiband compressor, platform virtualizer and platform bass boost are
  approximated; exact device-specific responses are not reproduced.
- The live WAV remains unseekable and has no duration; receiver-side seeking reconnects at the current
  position. The receiver's reported position is stream time (scaled in the mirror, but not displayed),
  so at non-1x speeds a seek-bar percentage is not a media percentage.
- The reader-side DSP adds CPU while a receiver has the stream open; no extra wake lock or polling loop
  is used, and the ring buffer remains the only large buffer.
