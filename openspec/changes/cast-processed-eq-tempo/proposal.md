# Cast: processed equalizer and tempo in the decode-on-device stream

## Why

The run-2 **Decode on device** Cast mode streams a WAV copy of the tapped PCM signal, but the
platform equalizer and Media3's Sonic stage run after the tap. Receivers therefore hear raw
ReplayGain/balance/mono audio: no graphic EQ, bass boost, virtualizer, loudness enhancer,
compressor, limiter, or playback speed.

## What Changes

- New software DSP stage on the live Cast WAV writer thread (`src/cast`). The tapped 16-bit PCM is
  processed before it is sent to the receiver:
  - a biquad graphic EQ that mirrors the active in-app engine layout (Basic device bands or
    DynamicsProcessing band table, GEs including the band-count resampling already done by the
    manager);
  - a low-shelf bass boost, mid/side virtualizer approximation, loudness gain with a safety
    limiter, a linked wideband compressor and a peak limiter, each gated exactly like
    `EqualizerManager.applyEngine` (engine support, pro mode);
  - Media3 `SonicAudioProcessor` for playback speed/pitch.
- `EqualizerManager` publishes an immutable snapshot of the effective chain to
  `CastStreamAudioEffectsState`; changes (profile edits, band-count changes, effect toggles, device
  associations) are applied live while a receiver is streaming.
- `PlaybackService` publishes the same playback parameters it applies locally (global and per-song
  tempo), so the receiver hears the same speed/pitch.
- The stream processor is reset when the ring buffer drops audio on seek/replay
  (`CastPcmStream.resetGeneration`).
- The decode-on-device setting summary no longer claims that the equalizer and speed are excluded.

## Scope

- Opt-in through the existing **Decode on device** switch; nothing is processed when it is off or
  when the receiver plays the source file.
- github/playstore only: the DSP classes live in `src/cast`; fdroid has no Cast implementation and
  behavior is unchanged.
- No new preferences, no Room changes, no extra wake locks, bounded per-connection buffers.
