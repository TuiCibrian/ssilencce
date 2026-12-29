# fixer-upload-preparer-r11 — fix mono AAC upload transcode crash

## Why

Fresh run-11 QA (C3.5a) found that a valid owned 26,460,100-byte stereo 44.1 kHz PCM WAV
(over the 24,000,000-byte upload limit) fails audio preparation before Media3 Transformer
even starts, with `UnsupportedOperationException`. The user-visible error is "Could not
prepare the audio file for transcription." / detail `UnsupportedOperationException`; no
m4a temp file is produced and the mock server receives zero requests.

Root cause: `AudioUploadPreparer.encodeMonoAac` eagerly registers a constant-power mono
mixing matrix for every input channel count `1..8` via
`ChannelMixingMatrix.createForConstantPower(channels, 1)`. In the pinned Media3 1.10.1
`ChannelMixingMatrix`, constant-power downmix to mono only implements input channel
counts 1..6; 7 and 8 (e.g. 7.1) throw `UnsupportedOperationException` synchronously from
`getConstantPowerCoefficientsToMono`. The loop therefore throws for every transcode
regardless of the actual source channel count (the 2-channel WAV never reaches
`transformer.start`).

## What Changes

- `AudioUploadPreparer.kt` only: keep `createForConstantPower(channels, 1)` for input
  channel counts 1..6 (Media3's supported range) and build an equal-weight power-preserving
  `ChannelMixingMatrix(inputChannels, 1, FloatArray(inputChannels) { 1 / sqrt(n) })` for
  wider layouts (7 and 8 channels). Matrix registration no longer throws, so Transformer
  runs the existing mono AAC 64 kbps m4a pipeline for oversized or unsupported-upload-format
  sources.
- Preserve all existing behavior: original-upload path, `MAX_UPLOAD_BYTES = 24,000,000`,
  bounded streaming upload, main/IO threading, typed `TooLarge`/`AudioProcessingFailed`
  errors, stale temp cleanup and success/failure/cancel cleanup. No dependencies, SDK,
  version, Room schema, tests, strings, translations, README, metadata or docs changes.
