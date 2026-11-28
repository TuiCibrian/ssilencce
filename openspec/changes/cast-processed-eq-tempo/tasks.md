# Tasks

- [x] Immutable EQ/tempo snapshots + process-wide bridge (`CastStreamAudioEffectsState`).
- [x] `EqualizerManager` publishes the effective chain (bands, bass boost, virtualizer, loudness,
      compressor, limiter) with live updates.
- [x] `PlaybackService` publishes the local playback parameters (global and per-song tempo).
- [x] Biquad software EQ + linked dynamics on the Cast WAV writer thread.
- [x] Media3 `SonicAudioProcessor` tempo/pitch stage in the same path.
- [x] Reset the stream DSP when the ring buffer drops audio (seek/replay generation counter).
- [x] Update the decode-on-device setting summary (English string only).
- [x] DOCS_DELTA with FEATURES/MISSING_FEATURES/CODE_MAP/AGENTS/ADR-069 amendments.
