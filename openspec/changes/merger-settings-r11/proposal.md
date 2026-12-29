# merger-settings-r11 — merge ai-settings-r11 into core + transcription tree

## Why

The integrated tree (`a55051f8`, ai-core-r11 + ai-transcribe-r11) already contains the cloud AI
lyrics foundation and the transcription flow. The `ai-settings-r11` patch was exported from a
core-only baseline (`9086d6e3`), so its shared-file overlaps (Koin module and strings) must be
combined with the integrated transcription code without dropping either side.

## What Changes

- Apply the complete `ai-settings-r11.patch` manifest (17 files: Claude/default constants,
  `CorrectionClient` request fix, `AiConnectionTester`, settings controller/fragment/screen/text,
  Settings entry + navigation, `Preferences` consent targets, English strings, openspec files).
- Resolve `AiLyricsModule.kt`: register both `AiConnectionTester` (settings) and
  `AiLyricsTranscriptionManager` (transcription).
- Resolve `values/strings.xml`: remove the 10 duplicate `ai_lyrics_error_*` keys shared by the
  transcription and settings briefs, keeping the transcription definitions for shared names and
  the settings-only keys; map the settings no-seconds rate-limit message to the existing
  `ai_lyrics_error_rate_limited_no_wait`.
- Record documentation reconciliation (ADR numbering, CorrectionClient payload, module bindings).
