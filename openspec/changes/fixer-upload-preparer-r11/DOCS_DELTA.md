# DOCS_DELTA — fixer-upload-preparer-r11

## Decisions

- **Root cause:** in pinned Media3 1.10.1, `ChannelMixingMatrix.createForConstantPower(n, 1)`
  supports only `n = 1..6`; the preparer pre-registered matrices for `1..8`, so `n = 7` threw
  `UnsupportedOperationException` synchronously inside `encodeMonoAac` before `Transformer`
  started, failing every transcode regardless of source channel count.
- **Fix:** keep Media3's constant-power matrix for 1..6 input channels and use an equal-weight
  power-preserving `ChannelMixingMatrix(n, 1, 1/sqrt(n) each)` for 7 and 8 channels (Media3
  has no built-in constant-power coefficients there). All behavior, limits, threading, typed
  errors and temp cleanup are unchanged. Only `AudioUploadPreparer.kt` was edited.
- **Docs scope:** the existing maintained docs already describe the upload preparation
  contract accurately; no maintained doc edit is required. One optional precision note is
  listed below for `docs/CODE_MAP.md` only if the docs agent wants to record the supported
  channel range. No ADR, FEATURES, MISSING_FEATURES, AGENTS or domain.md change is justified.
- **Limitations:** ktlint and all three serial debug Kotlin compile gates passed after
  BUILD_RELEASED; no runtime validation performed or claimed; fresh QA retest of C3.5 is
  required.

## Optional wording (not required)

- `docs/CODE_MAP.md`, `data/local/lyrics/ai/AudioUploadPreparer.kt` entry: after
  "through Media3 Transformer with `ChannelMixingAudioProcessor`" optionally add
  " (constant-power mono matrices for 1–6 input channels and equal-weight power-preserving
  mono matrices for 7–8 channels, since Media3's `createForConstantPower` only implements
  1–6)".

## docs/FEATURES.md, docs/MISSING_FEATURES.md, AGENTS.md, docs/agents/domain.md, ADRs

- No change.
