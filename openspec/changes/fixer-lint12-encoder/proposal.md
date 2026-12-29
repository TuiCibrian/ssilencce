# Fixer: run-12 encoder NewApi lint (minSdk 26)

## Why

App lint reports exactly 3 `NewApi` errors in
`app/src/downloads/java/com/ssilencce/data/download/LameMp3Transcoder.kt`
(lines 344, 345, 347): `MediaFormat.getInteger(String, int)` requires API 29,
while the app's `minSdk` is 26. Compiles fine because the call compiles
against the compile SDK, but it would crash on API 26-28 devices and fails
the lint gate.

## What Changes

- In `LameMp3Transcoder.readParams`, replace the three two-arg
  `getInteger(key, default)` reads with the API 26-safe
  `containsKey(key)`-guarded single-arg `getInteger(key)` equivalents
  (the pattern already used in `ReplayGainDecoder` and
  `EditMediaExporter`).
- Defaults are unchanged: sample rate and channel count fall back to
  `UNSET` (-1, rejected by the existing `<= 0` checks) and PCM encoding
  falls back to `AudioFormat.ENCODING_PCM_16BIT`.
- No lint suppression, no `minSdk`/version bump, no transcoder/decoding,
  format, native, dependency, cancellation or cleanup changes.

The same `src/downloads` source compiles for both `github` and `fdroid`;
`playstore` has no downloads source set and is unaffected.
