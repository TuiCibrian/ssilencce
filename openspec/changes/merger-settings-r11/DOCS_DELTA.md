# merger-settings-r11 DOCS_DELTA

## Scope

Merge-only integration of `ai-settings-r11` (patch
`C:/Users/geode/Documents/Repos/ssilencce-orchestra/patches/ai-settings-r11.patch`) onto the
integrated core + transcription tree (`a55051f8`). All inherited `ai-core-r11` and
`ai-transcribe-r11` source and reports are preserved; this folder records only the merge
resolutions and verification. The original worker reports remain authoritative and unchanged.

## Patch manifest verification

All 17 files in the patch manifest are present. 14 match the patch post-image byte-for-byte:
`AiLyricsSettings.kt`, `AiConnectionTester.kt`, `CorrectionClient.kt`,
`AiLyricsSettingsController.kt`, `AiLyricsSettingsFragment.kt`, `AiLyricsSettingsScreen.kt`,
`PreferencesScreenFragment.kt`, `Preferences.kt`, `graph_settings.xml`,
`preferences_screen_lyrics.xml`, and the four `openspec/changes/ai-settings-r11/` files.

The three intentional deviations are:
- `AiLyricsModule.kt` — conflict resolved by combining both sides (see below).
- `values/strings.xml` — duplicate resource names resolved by combining both sides (see below).
- `AiLyricsText.kt` — one line changed for the shared rate-limit string (see below).

Beyond those files, the diff against `a55051f8` contains only the new
`openspec/changes/merger-settings-r11/` folder; every inherited core/transcription file is
untouched, and no maintained docs, `.opencode/`, `.orchestra/`, metadata, README, version,
Room schema, test configuration or non-English strings file was modified.

## Resolutions

- **`AiLyricsModule.kt` Koin overlap.** The patch added the `AiConnectionTester` singleton at the
  end of `aiLyricsKoinModule`, where the integrated tree already registered
  `AiLyricsTranscriptionManager`. Both bindings are kept: `AiCredentialStore`,
  `AiLyricsSettingsStore`, `AiHttpClient`, `AudioUploadPreparer`, `TranscriptionClient`,
  `CorrectionClient`, `AiConnectionTester`, `AiLyricsTranscriptionManager`.
- **`values/strings.xml` duplicate `ai_lyrics_error_*` keys.** Transcription and settings each
  added 10 identical names (`ai_lyrics_error_not_configured`, `_unauthorized`,
  `_rate_limited`, `_too_large`, `_http`, `_offline`, `_timeout`, `_server`, `_malformed`,
  `_unexpected`). Resource XML cannot define a key twice, so the 10 duplicate lines from the
  settings block were removed and the integrated transcription definitions kept for the shared
  names. Settings-only keys remain: `ai_lyrics_error_rate_limited_retry`,
  `_bad_parameter`, `_bad_parameter_detail`, `_http_detail`, `_audio_processing`,
  `_unexpected_detail`, plus all settings screen/consent strings. Shared format contracts stay
  valid (`_http` and `_server` take `%1$d` in both blocks; `_rate_limited` keeps `%1$d` for the
  transcription call site).
- **`AiLyricsText.kt` rate-limit compatibility.** Settings `AiLyricsText.toUiText()` maps
  `RateLimited` with no `retryAfterSeconds` to the existing
  `ai_lyrics_error_rate_limited_no_wait` string (no format args) and keeps
  `ai_lyrics_error_rate_limited_retry` (`%1$d`) when seconds are present, matching the kept
  shared definitions. Every typed error still renders a distinct message.
- **`CorrectionClient.kt` Claude compatibility.** Applied: `temperature` is no longer sent (the
  core build never sent `response_format`), so correction requests contain neither field as
  required by the run-11 brief; JSON stays requested in the prompt and validated as before.
  `AiLyricsSettings.kt` adds `CLAUDE_BASE_URL` / `CLAUDE_CORRECTION_MODEL`.
- **`Preferences.kt`.** Compatible without conflict: core's `AI_LYRICS_*` settings keys and
  settings' `AI_LYRICS_CONSENTED_TARGETS` / `aiLyricsConsentedTargets` coexist.
- **`AiLyricsSettings.kt` / `PreferencesScreenFragment.kt` / navigation / lyrics preferences
  XML.** Applied cleanly; no transcription-side changes existed there.

## Docs reconciliation (for the docs agent)

Both `ai-settings-r11` and `ai-transcribe-r11` reports propose ADR-091. Resolve the collision
as follows (the transcription report itself allows adjusting the number if settings claims one
first):

- **ADR numbering:** ADR-090 = cloud AI lyrics foundation (`ai-core-r11`), ADR-091 = AI lyrics
  settings/consent/key handling (`ai-settings-r11`), ADR-092 = AI lyrics transcription/review/
  save flow (`ai-transcribe-r11`). Write the transcription ADR as
  `docs/architecture/ADR-092-ai-lyrics-transcription-review-save.md` with heading
  `# ADR-092: AI Lyrics Transcription, Review and Save Flow`; keep the rest of that report's
  suggested text. Write the settings ADR as
  `docs/architecture/ADR-091-ai-lyrics-settings-and-consent.md` unchanged.
- **`docs/agents/domain.md`:** the current file says `89 ADRs, ADR-001 through ADR-089`; after
  all three briefs the final value is `92 ADRs, ADR-001 through ADR-092` (not 90 or 91 as the
  individual reports say sequentially). Append the ADR-090, ADR-091 and ADR-092 summary
  paragraphs from the three reports in that order, renumbering the transcription paragraph
  from ADR-091 to ADR-092.
- **Stale core text superseded by settings:** `ai-core-r11/DOCS_DELTA.md` describes
  `CorrectionClient` as sending `{model, temperature: 0, messages: [...]}`. The merged code
  sends neither `temperature` nor `response_format`; use the settings report's
  CorrectionClient wording (`POST {base}/chat/completions`, model + messages only, Claude
  compatible; JSON requested in prompt and strictly validated).
- **`docs/CODE_MAP.md`:**
  - `AiLyricsModule.kt`: registers `AiCredentialStore`, `AiLyricsSettingsStore`, `AiHttpClient`,
    `AudioUploadPreparer`, `TranscriptionClient`, `CorrectionClient`, `AiConnectionTester` and
    `AiLyricsTranscriptionManager`.
  - `CorrectionClient.kt`: no `temperature`/`response_format` fields; Claude-compatible
    correction.
  - `AiLyricsSettings.kt`: `AiLyricsDefaults` also exposes `CLAUDE_BASE_URL`
    (`https://api.anthropic.com/v1`) and `CLAUDE_CORRECTION_MODEL` (`claude-haiku-5-5`).
  - `Preferences.kt`: add `AI_LYRICS_CONSENTED_TARGETS` (`ai_lyrics_consented_targets`) and
    `aiLyricsConsentedTargets` to the AI lyrics settings keys note.
  - Include the settings report's new entries (`AiConnectionTester.kt`,
    `AiLyricsSettingsFragment.kt`, `AiLyricsSettingsScreen.kt`,
    `AiLyricsSettingsController.kt`, `AiLyricsText.kt`, updated `PreferencesScreenFragment.kt`,
    `preferences_screen_lyrics.xml`, `graph_settings.xml`) alongside the transcription entries.
- **`docs/FEATURES.md`:** apply the core foundation, settings screen and transcription/review/
  save bullets under section 3 (Lyrics), combining the settings and transcription UI
  descriptions (all three are user-facing).
- **`AGENTS.md`:** apply all three reports' code-map deltas; final `data/remote/ai/` bullet
  includes `AiConnectionTester`, no `temperature`/`response_format` in `CorrectionClient`,
  and `AiLyricsModule` registering both `AiConnectionTester` and
  `AiLyricsTranscriptionManager`; `ui/screen/lyrics/ai/` covers both settings and
  transcription UI.

## Decisions

- Shared error-string keys keep the integrated transcription wording; settings' distinct
  wording for the 10 duplicate names is dropped and settings-only detail strings are kept. The
  no-seconds rate-limit case uses the existing `ai_lyrics_error_rate_limited_no_wait` key.
- No feature expansion or source rewrites beyond those two compatibility fixes.

## Verification

- Patched files formatted with `scripts/ktlint.ps1 format` (ktlint 1.8.0) on all 10 touched
  Kotlin files; clean.
- Serial shared one-slot compile gates (JDK 21): `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` — all exit 0,
  `BUILD SUCCESSFUL` (github 6m26s, fdroid 4m02s, playstore 3m50s).
- XML resource checks: `values/strings.xml`, `navigation/graph_settings.xml` and
  `xml/preferences_screen_lyrics.xml` are well-formed; no duplicate string names remain; every
  `R.string.ai_lyrics_*` and `@string/ai_lyrics_*` reference resolves.
- No emulator, adb, provider calls or API keys were used; no maintained docs were edited.
