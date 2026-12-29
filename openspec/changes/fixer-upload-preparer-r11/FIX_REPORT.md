# FIX_REPORT — fixer-upload-preparer-r11

Scope: only fresh QA C3.5a defect in `AudioUploadPreparer` (run-11 AI lyrics upload
preparation). Off-device source fix only; no emulator, device, adb, mock server, real
provider call or API key was used. Runtime validation is not claimed.

## Exact cause

- QA fixture: owned synthetic PCM WAV, `pcm_s16le`, stereo, 44100 Hz, 150 s,
  26,460,100 bytes (> 24,000,000), so `AudioUploadPreparer.prepare` selects
  `transcodeToM4a` -> `encodeMonoAac`.
- In `encodeMonoAac`, before any `Transformer` is created or started, the code built
  `ChannelMixingAudioProcessor` and looped `channels in 1..8` calling
  `ChannelMixingMatrix.createForConstantPower(channels, 1)`.
- In the pinned Media3 1.10.1 `androidx.media3.common.audio.ChannelMixingMatrix`
  (verified from the cached `common`/`transformer` AAR classes):
  `createForConstantPower` -> `createConstantPowerMixingCoefficients` ->
  `getConstantPowerCoefficientsToMono(int)` implements only input channel counts 1..6.
  Its default branch throws `UnsupportedOperationException("Default constant power
  channel mixing coefficients for 7->1 are not implemented.")` (and 8->1).
- The eager loop therefore throws synchronously at channels = 7 for every transcode,
  even for a 2-channel source. `transcodeToM4a` catches it as
  `AudioProcessingFailed("UnsupportedOperationException")`; `Transformer.start` is never
  reached, no m4a is written and the mock receives no request. QA's 2.42 s failure
  latency includes UI/provider setup; the preparation failure itself is immediate.
- This is the only `UnsupportedOperationException` candidate in the pinned Media3
  classes used by the method (QA probe and local `javap` of `ChannelMixingMatrix`,
  `ChannelMixingAudioProcessor`, `DefaultEncoderFactory`, `AudioEncoderSettings`,
  `Transformer`/`TransformerImpl` agree).

## Change (only `AudioUploadPreparer.kt`)

- Added `createMonoMixingMatrix(inputChannels)` used by the existing matrix loop:
  - for 1..6 channels: unchanged `ChannelMixingMatrix.createForConstantPower(channels, 1)`;
  - for 7..8 channels (Media3 does not implement constant power there): construct
    `ChannelMixingMatrix(inputChannels, 1, FloatArray(inputChannels) { 1 / sqrt(n) })`,
    an equal-weight power-preserving downmix to mono (same output channel count and
    16-bit/float PCM input support as the built-in matrices).
- Added `MEDIA3_MAX_CONSTANT_POWER_MONO_CHANNELS = 6` and `kotlin.math.sqrt` import.
- No other logic changed: original accepted-format <= 24 MB upload path, `MAX_UPLOAD_BYTES`,
  64 kbps mono AAC m4a output, `Dispatchers.Main.immediate` Transformer start/looper,
  `Dispatchers.IO` metadata/size/output checks, typed `TooLarge`/`AudioProcessingFailed`,
  stale temp sweep and release in `finally` (with `NonCancellable + IO`) on
  success/failure/cancel are all intact.

## Expected result after integration

- The 26,460,100-byte stereo WAV now reaches `Transformer.start`, is downmixed stereo ->
  mono by the 2->1 constant-power matrix and encoded to mono AAC (64 kbps) in an `.m4a`
  temp file in `cache/ai_upload`; because 150 s at 64 kbps is ~1.2 MB, it is under the
  24 MB limit and uploads as `audio.m4a` / `audio/mp4` with ftyp header. 7/8-channel sources
  no longer crash matrix setup; >8-channel sources still fail asynchronously with the
  existing typed failure (no matrix registered), as before.

## Verification

- Static investigation against pinned Media3 1.10.1 bytecode in the read-only QA probe
  cache (no writes to QA tree) and archived QA evidence read-only.
- `scripts/ktlint.ps1 format` on `AudioUploadPreparer.kt`: exit 0 (file already formatted,
  no diff).
- Serial shared one-slot build gate after BUILD_RELEASED, all exit 0 / `BUILD SUCCESSFUL`:
  - `:app:compileGithubDebugKotlin` — BUILD SUCCESSFUL in 2m 42s
  - `:app:compileFdroidDebugKotlin` — BUILD SUCCESSFUL in 2m 38s
  - `:app:compilePlaystoreDebugKotlin` — BUILD SUCCESSFUL in 2m 38s
- Focused self-review: `git diff f3791bc3... --stat` is one file, 14 insertions, 1 deletion;
  no debug code, unused imports, unrelated edits, strings, preferences, schema, dependency,
  version or test changes.
- Limitations: no runtime/emulator/device/mock/provider validation performed or claimed;
  fresh QA retest of C3.5 remains required to prove actual m4a creation, upload bytes,
  cancel/failure cleanup on device.
