# ai-settings-r11 DOCS_DELTA

## Decisions

- **Consent storage.** Consent is stored in the default preferences under the new key
  `ai_lyrics_consented_targets` (`Preferences.aiLyricsConsentedTargets`) as a set of role-tagged
  hosts: `transcription:<host>` and (when correction is enabled) `correction:<host>`. Enabling,
  changing a preset/base URL, or enabling correction shows the single Aurora consent dialog only
  when one of the current role/host targets has not been consented to yet; the dialog names the
  real transcription host and, when correction is enabled, the correction host, and states that
  the provider may charge the user. Dismissing reverts the pending change and clears any unsaved
  key input. Previously consented targets stay remembered; a new host always asks again.
- **Enabled edits.** While AI lyrics are off, edits are stored immediately. While enabled, the
  stored settings are only updated when every active base URL is valid and every active target
  is consented; otherwise the edit remains a draft until the consent dialog is accepted or focus
  leaves the base URL field (a validation error is shown for invalid URLs). The API key is not
  required to enable the switch (clients still return `NotConfigured` until a key bound to the
  host is saved), and no request is ever made while disabled. Enabling also requires non-blank
  model name(s).
- **Key fields.** Key inputs live only in memory, are masked with
  `PasswordVisualTransformation`, use the password keyboard type with autocorrect off, are never
  prefilled with the stored key, and the settings `ComposeView` sets
  `importantForAutofill = IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS`. A saved key for the
  current host shows "Key saved" with Replace and Remove; a key saved for a different host shows
  the input with a note that the key must be entered again for the current host. Saving/removing
  keys runs off the main thread. `FLAG_SECURE` is added to the activity window while a key field
  is focused (re-armed on resume) and cleared when focus/screen leaves.
- **Test connection.** The explicit "Test connection" button calls a new `AiConnectionTester`
  that performs `GET {base}/models` with `Authorization: Bearer <key>` on the dedicated
  `AiHttpClient` (no cache/log/redirects), reads a bounded body, never uploads audio or lyrics,
  and maps failures to the existing typed `AiLyricsError` values; the screen renders a distinct
  localized message per typed error (unauthorized, rate limited with Retry-After seconds, HTTP
  status/detail, offline, timeout, server, malformed, not configured, unexpected). Testing works
  before enabling the feature, but still requires a valid base URL and a key bound to that host.
- **Correction / Claude.** `CorrectionClient` sends neither `temperature` nor `response_format`
  (the previous `temperature: 0` was removed) because some providers reject them (Claude returns
  400 below 1 and for `response_format` `json_object`/`text`); JSON is requested in the prompt
  and validated by the existing strict id/line-count parser. `AiLyricsDefaults` adds
  `CLAUDE_BASE_URL` (`https://api.anthropic.com/v1`) and `CLAUDE_CORRECTION_MODEL`
  (`claude-haiku-5-5`). The correction section's "Claude preset" fills those and turns off "Use
  the transcription key" because Claude is correction-only and needs its own host-bound key.
- **Entry and search.** The entry is a plain Preference (`ai_lyrics_settings`) at the top of
  `preferences_screen_lyrics.xml`; its summary is dynamic ("On · preset · model" when enabled).
  Settings search finds it through the existing XML index; when the Lyrics screen is opened from
  a search result for this key it navigates straight to the AI lyrics destination. Label/icon are
  `ai_lyrics_title` / `ic_cloud_24dp`. All new strings are in English `values/strings.xml` next
  to the existing lyrics settings strings. No Room, version or test changes.

## docs/FEATURES.md — add under `## 3. Lyrics`

- **AI lyrics settings (all flavors, opt-in)** - Settings > Lyrics > AI lyrics opens a Compose
  screen with an enable switch (off by default), a Groq (default) / OpenAI / Custom preset
  picker, editable base URL, model and language fields, and a correction section (off by
  default) with editable base URL/model, a Claude correction preset, a "use the transcription
  key" switch and a separate correction key. The OpenAI preset shows a note that timestamped
  `whisper-1` is retired on 2027-02-26 and other models return unsynced lyrics. Enabling and
  host/correction-target changes show one consent dialog naming the real host(s) (song audio to
  the transcription host; title, artist and lyrics text to the correction host when enabled),
  warning that the provider may charge; consent is remembered per role-tagged host and asked
  again for a new host. Key fields are masked, never prefilled, exclude autofill/suggestions and
  keep `FLAG_SECURE` while focused; a stored key shows "Key saved" with Replace and Remove. "Test
  connection" performs a free `GET {base}/models` on the dedicated AI client and shows the typed
  error (never uploads audio). The entry is searchable from settings search, uses 48 dp targets,
  TalkBack labels and an IME-safe scrolling form. `CorrectionClient` omits `temperature` and
  `response_format` so OpenAI-compatible providers including Claude accept correction requests.

## docs/MISSING_FEATURES.md — no change

No listed gap is implemented/removed by the settings brief (transcription action and lyric UI
remain with their own briefs).

## docs/CODE_MAP.md — add entries

- `data/remote/ai/AiConnectionTester.kt` — free provider connectivity check (`testTranscription`,
  `testCorrection`) via `GET {base}/models` with the origin-bound key from `AiCredentialStore`,
  dedicated `AiHttpClient`, bounded response, no audio/lyrics upload, typed `AiLyricsError`
  mapping; uses `Transcription` key kind for shared correction keys and `Correction` for
  separate ones.
  - **Inputs:** `AiLyricsSettings`, Koin context/http client/credential store.
  - **Outputs:** `AiResult<Unit>`. **Consumed by:** `AiLyricsSettingsController`.
- `ui/screen/lyrics/ai/AiLyricsSettingsFragment.kt` — hosts `AiLyricsSettingsScreen` in a
  `ComposeView`; disables autofill for the screen; adds/clears `FLAG_SECURE` while a key field is
  focused (re-armed on resume, cleared on stop/destroy view); creates and closes the controller.
- `ui/screen/lyrics/ai/AiLyricsSettingsScreen.kt` — Compose A11y/IME-safe settings screen:
  enable switch + privacy note, transcription preset chips (Groq/OpenAI/Custom) with the OpenAI
  `whisper-1`/unsynced note, base URL/model/language fields, key cards (saved state with
  Replace/Remove, masked input, host-mismatch note), correction card (switch, fields, Claude
  preset, use-transcription-key switch, shared-key status or separate correction key) and Test
  connection blocks; AuroraModal consent dialog naming real hosts; AuroraSwitchRow/FilterChip/
  Material 3 text fields with 48 dp targets, headings and live-region test results.
- `ui/screen/lyrics/ai/AiLyricsSettingsController.kt` — state holder: draft vs saved settings,
  per-role host consent target computation (`transcription:<host>`, `correction:<host>`),
  consent prompt lifecycle (enable/preset/host change/field commit), auto-persist rules, in-memory
  key inputs, save/remove key coroutines off main, typed test-connection states with generation
  guards, key-status refresh via `AiCredentialStore.hasKey`.
- `ui/screen/lyrics/ai/AiLyricsText.kt` — `AiUiText` resource-id message holder + `@Composable
  resolve()`, `AiTranscriptionPreset.labelRes()`, `AiUrlError.messageRes()` and
  `AiLyricsError.toUiText()` mapping every typed error to its English string.
- Update `data/remote/ai/CorrectionClient.kt`: request body no longer sends `temperature` (and
  never sent `response_format`); document why (Claude/providers reject them; JSON stays requested
  in the prompt and validated strictly).
- Update `data/local/lyrics/ai/AiLyricsSettings.kt`: `AiLyricsDefaults.CLAUDE_BASE_URL`
  (`https://api.anthropic.com/v1`) and `CLAUDE_CORRECTION_MODEL` (`claude-haiku-5-5`).
- Update `data/remote/ai/AiLyricsModule.kt`: register `AiConnectionTester`.
- Update `util/Preferences.kt`: add `AI_LYRICS_CONSENTED_TARGETS` and
  `aiLyricsConsentedTargets` (role-tagged host consent set, default empty).
- Update `ui/screen/settings/PreferencesScreenFragment.kt` (`LyricsPreferencesFragment`): wire the
  `ai_lyrics_settings` entry to `nav_ai_lyrics_settings`, update its summary on resume, and open
  the AI lyrics destination when arriving from a settings-search result for that key.
- Update `res/xml/preferences_screen_lyrics.xml` (AI lyrics Preference entry) and
  `res/navigation/graph_settings.xml` (`nav_ai_lyrics_settings` destination to
  `AiLyricsSettingsFragment`).

## AGENTS.md — condensed code map additions

Under `data/remote/ai/` bullet append:

`AiConnectionTester (free GET {base}/models connectivity check with origin-bound key, typed AiLyricsError, no upload).`

Update the `CorrectionClient` phrase to note it sends no `temperature`/`response_format` and works with Claude correction.

Under `ui/screen/lyrics/` (or near the lyrics bullet) add:

`ui/screen/lyrics/ai/ — AI lyrics settings (Settings > Lyrics > AI lyrics, nav_ai_lyrics_settings): AiLyricsSettingsFragment (ComposeView, no autofill, FLAG_SECURE while key field focused), AiLyricsSettingsScreen (enable switch + per-host consent AuroraModal naming real hosts, Groq/OpenAI/Custom preset chips with OpenAI whisper-1 retirement/unsynced note, base URL/model/language fields, masked never-prefilled key fields with Key saved/Replace/Remove, correction section with Claude preset/use-transcription-key/separate key, Test connection GET {base}/models with typed errors, 48 dp/TalkBack/IME-safe), AiLyricsSettingsController (draft/persisted settings, role-tagged host consent targets transcription:<host>/correction:<host>, key save/remove off main, test states), AiLyricsText (typed error/URL error string mapping). Settings search opens the destination from the ai_lyrics_settings entry; Preferences.aiLyricsConsentedTargets stores consent targets.`

## docs/agents/domain.md — exact edits

- After applying ai-core-r11, change `90 ADRs, ADR-001 through ADR-090` to
  `91 ADRs, ADR-001 through ADR-091`.
- Append to the ADR summary paragraph: `ADR-091 adds the AI lyrics settings UI with per-host
  consent targets, masked never-prefilled Keystore-backed key management with FLAG_SECURE while
  typing, free GET {base}/models test connection with typed errors, and Claude-compatible
  correction requests (no temperature/response_format).`

## ADR text (docs/architecture/ADR-091-ai-lyrics-settings-and-consent.md)

```markdown
# ADR-091: AI Lyrics Settings, Host Consent and Key Handling

## Status

Accepted (run 11, 2026-12-27). Related: ADR-006 (Koin), ADR-020 (Ktor), ADR-083 (Aurora
modal/sheet pair), ADR-090 (cloud AI lyrics foundation). No Room schema change (stays v12).

## Context

Users configure cloud AI lyrics providers themselves: a transcription provider (Groq default,
OpenAI or a custom OpenAI-compatible endpoint) and an optional correction provider (which may be
Claude, correction-only). Sending a song's audio or lyrics to a third-party host needs explicit
per-host consent, keys must never be exposed by the form or by backups, and a free connection
test must not upload audio. Provider APIs differ on request parameters: Claude returns HTTP 400
for `temperature` below 1 and for `response_format` `json_object`/`text`.

## Decision

- **Settings entry and screen.** Settings > Lyrics > AI lyrics (`ai_lyrics_settings`) opens a
  Compose screen in `ui/screen/lyrics/ai/` (Aurora modal for consent, shared rows/switches,
  AuroraFeedback). It has an enable switch (off by default), Groq/OpenAI/Custom preset chips,
  editable base URL/model/language, a correction section (off by default) with editable base
  URL/model, a Claude preset (`https://api.anthropic.com/v1`, `claude-haiku-5-5`), a
  use-transcription-key switch and separate key support. The OpenAI preset notes that timestamped
  `whisper-1` retires on 2027-02-26 and other models yield unsynced lyrics. The entry is indexed
  by the existing XML settings search; selecting its result opens the destination.
- **Per-host consent.** Consent is stored in `Preferences.aiLyricsConsentedTargets`
  (`ai_lyrics_consented_targets`) as role-tagged hosts (`transcription:<host>`,
  `correction:<host>` when correction is enabled). Enabling, picking a preset, enabling
  correction or committing a base URL change shows one Aurora modal naming the real active
  hosts, stating that song audio is sent for transcription, title/artist/lyrics text for
  correction if enabled, and that the provider may charge. Missing consent keeps the change as a
  draft; dismissing reverts it. Previously consented targets stay remembered; a new host asks
  again.
- **Key handling.** Key inputs are in-memory only, masked with `PasswordVisualTransformation`,
  password keyboard type with autocorrect off and screen-wide autofill disabled. Stored keys are
  never prefilled; a saved key for the current host shows "Key saved" with Replace and Remove.
  `FLAG_SECURE` is set only while a key field is focused and cleared on leave/stop/resume as
  appropriate. Save/remove run on `Dispatchers.IO` through `AiCredentialStore` (origin-bound,
  Keystore-encrypted, still excluded from backups).
- **Test connection.** `AiConnectionTester` issues `GET {base}/models` with the origin-bound key
  on the dedicated no-cache/no-log/no-redirect `AiHttpClient`, bounds the response, uploads no
  audio/lyrics and maps failures to the typed `AiLyricsError` values; the UI shows a distinct
  localized message per error type.
- **Correction compatibility.** `CorrectionClient` sends neither `temperature` nor
  `response_format`; JSON is requested and validated through the prompt. Claude and other
  providers that reject those fields work without a provider-specific client.

## Consequences

- No network request occurs while the feature is off or before an explicit action; consent is
  revocable by clearing app data (or disabling the feature) and new hosts re-prompt.
- Keys remain bound to the base URL origin; changing the host requires re-entering the key and
  re-consenting.
- The settings screen is independent of the transcription action UI, which reuses the same
  settings store and consent targets.
```
