# ADR-069: Opt-in Cast Decode-on-Device PCM Streaming

## Status

Accepted, implemented at source. The equalizer/tempo stream mirror was added by
`cast-processed-eq-tempo`. Receiver-side verification is pending; no Cast receiver was available in
the run-2 or the follow-up QA host.

## Context

Casting previously sent the source file URL, so the receiver bypassed the phone's ReplayGain,
balance, mono and other processing. Musicolet parity also lists a decode-on-device option. The
existing playback pipeline already installs custom `AudioProcessor`s in `DefaultAudioSink`, and the
Cast flavor already owns an embedded LAN HTTP server. The app must not add unbounded memory or
extra wake locks, and fdroid must stay GMS-free.

## Decision

- Add two transparent processors at the end of the main player's audio chain: a PCM tap after
  balance/mono/ReplayGain and a sink mute last. They are inert unless the Cast mirror enables
  capture, so local playback and all other flavors keep the previous behavior.
- The tap copies 16-bit little-endian PCM into one ring buffer per media item, bounded to four
  seconds (64 KiB-2 MiB); the audio thread drops the oldest complete frames instead of blocking.
- `CastDecodeRegistry` (main) is the handshake: the mirror selects the current item, capture is
  active only while a remote session is playing, and a stream starts producing only after the
  receiver opens that item's HTTP request (reader attach). A reader detach stops production, and
  ring high/low watermarks pause/resume the producer when a prefetched item runs ahead.
- `CastMediaServer` serves each decoded item as a live `audio/wav` response: RIFF/data sizes
  0xFFFFFFFF, chunked transfer, no range support. A new connection replaces the old reader.
- `CastDecodeMirror` (cast flavor) drives the raw local `ExoPlayer` from the session player:
  preparation, play intent, item changes and seeks, matching items by media id. The local item is
  the audio boundary; ring backpressure pauses decoding when a prefetched item runs ahead, and an
  item without an open stream stays paused at its start. The local sink is muted, so only the
  receiver is audible.
- The preference is opt-in (default off) and exists only in the Cast flavors. Session end, server
  stop and service destroy stop the mirror, clear the streams and unmute the sink.
- The tapped PCM is processed on the live WAV writer thread before it reaches the receiver, because
  platform `AudioEffect`s are attached to the output AudioTrack after the tap and cannot process the
  tee. `CastStreamSoftwareEq` mirrors the effective in-app chain with biquad peaking filters (engine
  band layout, including the DynamicsProcessing band-table resampling), a low-shelf bass boost, a
  mid/side virtualizer approximation, loudness gain with a safety limiter and the gated
  DynamicsProcessing compressor/limiter as linked wideband dynamics. `CastStreamAudioProcessor`
  wraps that EQ with Media3 `SonicAudioProcessor` for speed/pitch.
- `EqualizerManager` publishes immutable snapshots of the effective chain, and `PlaybackService`
  publishes the applied playback parameters; both are gated by `R.bool.enable_cast_playback` and
  update live. The reader resets its DSP when `CastPcmStream.resetGeneration` changes on
  seek/replay.
- The stream is always 16-bit LE at the source sample rate; tempo and EQ do not change the format,
  and the stage stays bypassed at 1x/1x with a flat curve.

## Consequences

- The receiver receives ReplayGain/balance/mono-processed music plus the software equalizer/tempo
  mirror, and no new server-side file exposure is introduced.
- The phone decodes the item again in real time, so battery/CPU cost is higher while casting. The
  equalizer and tempo are mirrored in software on the HTTP writer thread (user-selectable
  approximations: a linked wideband compressor instead of DynamicsProcessing's multiband
  compressor, a stereo widener in place of the platform virtualizer, and a low shelf in place of the
  platform bass boost). Audio offload remains unsupported in this mode, and the system
  equalizer/reverb cannot be mirrored; this is documented in the setting summary and FEATURES.
- The receiver plays a sped-up/slowed-down stream at 1x, so its timeline is stream time, not media
  time. Receiver positions are scaled back by speed (not pitch) before mirroring a seek to the
  local player; the mapping assumes the tempo has been constant (after a live tempo change it is
  approximate). While speed differs from 1x, the sender's seek bar/duration can still show receiver
  (stream) time, so a percentage seek is not a media percentage; this is a display/seek limitation
  of the live WAV.
- The software stage adds Sonic's small latency to the streamed copy (flushed on speed changes and
  seeks) and a few biquad operations per sample; it never runs on the audio thread and holds no
  wake lock.
- The live WAV has no duration or range support; receiver-side seeking reconnects at the mirrored
  position. The receiver's own buffering can repeat a few milliseconds at a track boundary.
- Float output bypasses the custom processor chain in `DefaultAudioSink`, so the option is ignored
  (source-file casting continues) in that configuration. Zeroing the mirrored player volume is a
  second line of defense for the local output.
- No new wake locks or polling loops are introduced; the existing playback wake lock covers the
  mirror. fdroid never compiles the mirror and hides the preference.
- Runtime coverage is incomplete: the preference/default and Cast-settings toggle were present in
  QA, but no receiver was available. Chunked WAV playback, seek/reconnect behavior and
  long-session memory remain unverified; this must not be reported as a fully verified feature.

## Decisions

- The category is placed in the existing Playback settings screen (titled "Cast settings") instead
  of a new navigation destination, because there is only one option. fdroid removes the category
  at runtime and the settings search skips it.
- Configured through `resValue("bool", "enable_cast_playback", ...)` per flavor, matching the
  existing flavor bools, so no flavor-specific XML is needed.
- The mirror reuses the main player (not a second ExoPlayer) so the true playback pipeline,
  AudioTrack and audio session are the ones being captured; the sink mute keeps the phone silent.
- Capture starts only after the receiver's HTTP GET attaches, which avoids a large decoder lead and
  makes track boundaries follow the receiver. Reader detach pauses production to save battery, and
  ring high/low watermarks pace a prefetched item instead of overflowing.
- Changing the option during a cast session stops capture/mute immediately; enabling it during a
  session takes effect for the next session because the queue URLs were already sent. The summary
  says "Applies to new cast sessions".

## Remaining work (deferred)

- Device/receiver verification: chunked WAV playback, seek/reconnect behavior and long-session
  memory are not runtime-tested.
- Optional: mirror the environmental reverb and the external/system equalizer, which remain
  output-side `AudioEffect`s; a system equalizer curve is not readable by the app.
- Optional: implement the DynamicsProcessing multiband compressor per band instead of one linked
  wideband detector, and a measured-response bass boost/virtualizer instead of the approximations.
- Optional: write the item duration into the WAV header/MediaInfo to make the receiver's seek bar
  meaningful; currently the live stream is unseekable and reconnects on seek.
- Optional: propagate phone audio-focus loss to the Cast receiver while mirroring. The producer is
  paced by ring backpressure; the drop-oldest path remains a safety net for a stalled reader.

## Related

- ADR-014 (audio processing pipeline), ADR-053 (flavor-scoped Chromecast), ADR-055 (coordinated
  playback volume and gapless). The tap sits after the balance/mono/ReplayGain processors from
  ADR-014.
- `openspec/changes/cast-decode-on-device/`, `openspec/changes/cast-processed-eq-tempo/`.
