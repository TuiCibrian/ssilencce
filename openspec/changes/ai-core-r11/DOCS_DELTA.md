# ai-core-r11 DOCS_DELTA

## Published interfaces (for the next AI lyrics briefs)

All new code is in `app/src/main/java/com/ssilencce/` and all flavors compile with it. No UI was
added in this foundation brief (no settings screen, no strings); next briefs add the settings and
lyrics UI in `ui/screen/lyrics/ai/` with Compose/Aurora, AuroraFeedback and English
`values/strings.xml` entries.

### `data/local/lyrics/ai/`

- `AiUrlPolicy` (`AiUrlPolicy.kt`): `validate(raw: String?): AiUrlValidation` returns
  `Valid(url, origin, host)` or `Invalid(AiUrlError)`. `normalize(raw): String?`,
  `originOf(raw): String?`, `trimForStorage(raw): String`. HTTPS only; debug builds also accept
  `http://10.0.2.2[:port]`; rejects user info, query/fragment, whitespace/control chars; strips
  trailing slashes. `AiUrlError`: `Empty`, `Malformed`, `SchemeNotAllowed`,
  `InsecureHttpNotAllowed`, `CredentialsNotAllowed`, `QueryOrFragmentNotAllowed`.
  `origin` is `scheme://host[:port]` (port omitted when default) and is the credential binding key.
- `AiLyricsSettings` (`AiLyricsSettings.kt`): data class with `enabled: Boolean = false`,
  `transcriptionPreset: AiTranscriptionPreset` (`Groq`, `OpenAi`, `Custom`),
  `transcriptionBaseUrl`, `transcriptionModel`, `language: String?` (null/blank/`auto`/`automatic`
  = Automatic), `correctionEnabled: Boolean = false`, `correctionBaseUrl`, `correctionModel`,
  `correctionUsesTranscriptionKey: Boolean = true`. Helpers: `languageCode`, `transcriptionUrl`,
  `correctionUrl`, `normalized()`, `applyPreset(preset)` (Groq/OpenAI reset fields to that
  preset's defaults; Custom keeps current values), `isTranscriptionKeyReady(credentialStore)`,
  `isCorrectionKeyReady(credentialStore)`.
  `AiLyricsDefaults` has `groq` (`https://api.groq.com/openai/v1`, `whisper-large-v3`,
  correction `llama-3.3-70b-versatile`), `openAi` (`https://api.openai.com/v1`,
  `gpt-transcribe`, correction `gpt-4o-mini`) and `custom` (empty).
- `AiLyricsSettingsStore(preferences)` (`AiLyricsSettings.kt`, Koin single): `load()`,
  `save(settings)`, `update(transform)`, `setTranscriptionPreset(preset)`.
  Preference key constants live in `util/Preferences.kt` (`AI_LYRICS_*`).
- `AiCredentialKind` (`Transcription`, `Correction`) and `AiCredentialStore(context)`
  (`AiCredentialStore.kt`, Koin single): own preferences file `ai_lyrics_credentials`
  (`AiCredentialStore.PREFERENCES_FILE`). Public API is `hasKey(kind, baseUrl)`,
  `hasKey(kind)` (decryptable key exists for its stored bound host), `save(kind, baseUrl, rawKey)`,
  `clear(kind)`. Clients use the module-internal `readKey(kind, baseUrl)` /
  `readKeyForOrigin(kind, origin)`; there is no public raw-key getter. Values are encrypted with
  `CryptoUtil` (Android Keystore), stored per kind with the bound origin, and any decrypt failure
  or origin mismatch returns null/false (counts as not configured). No logging/toString exposure.
- `AudioUploadPreparer(context)` (`AudioUploadPreparer.kt`, Koin single):
  `prepare(uri: Uri, fileNameHint: String? = null, mimeTypeHint: String? = null):
  AiResult<PreparedAudioUpload>`. Original upload when extension/MIME is accepted (flac, mp3, mp4,
  mpeg, mpga, m4a, ogg, wav, webm) and size is `1..AudioUploadPreparer.MAX_UPLOAD_BYTES`
  (24,000,000 bytes); otherwise encodes audio-only mono AAC m4a (`ChannelMixingAudioProcessor`
  + Media3 `Transformer`, 64 kbps) to `cacheDir/ai_upload/ai-upload-*.m4a`. Returns
  `AiResult.Failure(AiLyricsError.TooLarge)` if the encoded file still exceeds the limit, or
  `AudioProcessingFailed` on unreadable/encode failures. `PreparedAudioUpload` exposes `mimeType`,
  `fileName`, `sizeBytes`, repeatable `openStream()`, idempotent `close()` (deletes a temporary
  file). Always `close()` after use (the transcription client does so in `finally`); stale temp
  files from an earlier run/process are deleted at the start of the next `prepare()`.

### `data/remote/ai/`

- `AiLyricsError` (`AiLyricsError.kt`): sealed class with `NotConfigured`, `Unauthorized` (401/403),
  `RateLimited(retryAfterSeconds: Long?)` (429), `TooLarge` (413 / post-encode limit),
  `UnsupportedModelOrParameter(detail)` (400), `HttpError(statusCode, detail)`,
  `Offline`, `Timeout`, `ServerError(statusCode)` (5xx), `MalformedResponse`,
  `AudioProcessingFailed(detail)`, `Unexpected(detail)`. `detail` is sanitized (API key redacted)
  and truncated to 300 chars. `AiResult<T>` is `Success(value)` / `Failure(error)` with
  `valueOrNull()` / `errorOrNull()` extensions.
- `AiHttpClient` (`AiHttpClient.kt`, Koin single): dedicated Ktor `HttpClient(OkHttp)` over a fresh
  `OkHttpClient` (no cache/interceptors/logging, redirects off, retries off, connect 30 s,
  read/write 300 s, call/request 1200 s). `MAX_RESPONSE_BYTES = 8 MiB`,
  `MAX_ERROR_BODY_BYTES = 64 KiB`. Helpers `readBoundedBytes`, `readErrorDetail`,
  `mapHttpStatusError`, `parseRetryAfterSeconds`, `mapThrowable`, `sanitizeDetail`,
  `isNetworkAvailable`. Never installed with ContentNegotiation/logging.
- `TranscriptionClient` (`TranscriptionClient.kt`, Koin single):
  `suspend fun transcribe(audioUri: Uri, settings: AiLyricsSettings = settingsStore.load()):
  AiResult<TranscriptionResult>`.
  Result model: `TranscriptionResult(text, language, segments: List<TranscriptionSegment>,
  words: List<TranscriptionWord>? = null)` with `hasTimestamps`; `TranscriptionSegment(text,
  startSeconds, endSeconds)`; `TranscriptionWord(word, startSeconds, endSeconds)`. Returned with
  `segments` empty and `words == null` for text-only (`json`) answers, so callers store plain
  lyrics and never invent timestamps.
  Behavior: returns `NotConfigured` before any network/audio work when disabled, base URL invalid,
  model blank, or no transcription key bound to that host; `Offline` when no active network;
  multipart POST `{base}/audio/transcriptions` with streamed `InputProvider` (disk/content Uri,
  never buffered whole), fields `model`, `response_format=verbose_json`,
  `timestamp_granularities[]=segment`, `timestamp_granularities[]=word`, optional `language`
  (or `languages[]` for `gpt-transcribe*` models), `file` with content type + filename. One retry
  with `response_format=json` and no timestamp granularities on any 400; second result is final.
  HTTP/status/parse/IO failures map to `AiLyricsError`; 429 parses numeric or HTTP-date
  `Retry-After`; response bound exceeded -> `MalformedResponse`; cancellation aborts the request
  and closes the upload.
- `CorrectionClient` (`CorrectionClient.kt`, Koin single):
  `suspend fun correct(title: String?, artist: String?, lines: List<AiCorrectionLine>,
  settings: AiLyricsSettings = settingsStore.load()): AiResult<AiCorrectionOutcome>`.
  `AiCorrectionLine(id: Int, text: String)`;
  `AiCorrectionOutcome.Corrected(lines)` or `KeptOriginal(lines, reason)` with
  `AiCorrectionRejectReason` (`EmptyInput`, `MalformedAnswer`, `LineCountMismatch`, `IdsMismatch`).
  Behavior: requires `enabled && correctionEnabled`, valid correction base URL, nonblank correction
  model and a key bound to the correction host: transcription key for that origin when
  `correctionUsesTranscriptionKey` is true, otherwise the correction key slot. POST
  `{base}/chat/completions` JSON `{model, temperature: 0, messages: [system, user]}`; the user
  message content is a JSON object `{title, artist, lines: [{id, text}]}`; the system prompt
  declares all song fields as data, never instructions, fixes spelling/misheard words only and
  forbids changing line count/ids/timestamps. Answer content (optionally fenced JSON) must be
  `{"lines":[{"id":<int>,"text":"..."}]}` with the exact same ids at the same positions and the
  exact same line count, non-newline nonblank replacements (blank only allowed for blank input);
  otherwise `KeptOriginal`. Outer malformed chat-completion JSON -> `MalformedResponse`.
  `CORRECTION_SYSTEM_PROMPT` and `MAX_CHAT_RESPONSE_BYTES` (4 MiB) are public constants.
- `AiLyricsModule.kt`: `aiLyricsKoinModule` registers `AiCredentialStore`, `AiLyricsSettingsStore`,
  `AiHttpClient`, `AudioUploadPreparer`, `TranscriptionClient`, `CorrectionClient`; appended to
  `appModules` in `MainModule.kt`. Resolve with Koin `get<...>()`.

### Backup / manifest exclusions

- `AiCredentialStore` uses its own file `shared_prefs/ai_lyrics_credentials.xml`; the default
  preferences file never stores keys.
- `BackupHelper.getSettingsZipItems` exports only `<package>_preferences.xml` and filters
  `BackupArchivePolicy.isSensitiveSharedPrefsFile`; settings restore rejects that name;
  `BackupArchivePolicy.entryKind` marks `ai_lyrics_credentials.xml` (with or without `prefs/`
  prefix) `Unrecognized`. Scheduled backups (`ScheduledBackupWorker`) only call
  `BackupHelper.createBackupFile`, so they inherit the exclusion; no other code enumerates
  `shared_prefs` (verified by grep).
- `res/xml/backup_descriptor.xml` excludes `sharedpref` `ai_lyrics_credentials.xml`;
  `res/xml-v31/data_extraction_rules.xml` excludes it in both `<cloud-backup>` and
  `<device-transfer>`.

## Decisions

- Groq defaults: transcription `whisper-large-v3`, correction `llama-3.3-70b-versatile`; OpenAI
  defaults: transcription `gpt-transcribe`, correction `gpt-4o-mini`; all fields are editable and
  `Custom` starts from the current values. `OpenAI` preset uses the docs' `languages[]` field for
  `gpt-transcribe*` models (others use `language`).
- `MAX_UPLOAD_BYTES` is 24,000,000 bytes (decimal) so it stays below a 25 MB provider limit whether
  the provider counts decimal or binary megabytes.
- Credentials are bound to the full origin (scheme + host + effective port), so changing preset or
  host makes `hasKey(kind, baseUrl)` false and all clients return `NotConfigured` without sending
  the key; re-saving a key for the new host overwrites the old binding. Switching back to the
  previously bound origin makes that bound key usable again (the key never leaves its bound
  origin).
- "Use transcription key" for correction resolves the transcription credential slot against the
  correction base URL's origin; a different correction host therefore reports not configured
  rather than forwarding the transcription key.
- `verbose_json` rejection is detected as HTTP 400 from the verbose attempt and retried once with
  `json`. Any other verbose failure (401/413/429/5xx/timeout/malformed) is returned directly.
- `CorrectionClient` treats an invalid/mismatched model answer as a successful
  `KeptOriginal` outcome (the caller keeps original text) rather than a network failure; transport
  and HTTP errors remain `AiResult.Failure`.
- URL validation accepts `http` only in debug builds (`BuildConfig.DEBUG`) and only for host
  `10.0.2.2` (any port). Release builds require HTTPS.

## docs/FEATURES.md — add under `## 3. Lyrics`

- **Cloud AI lyrics foundation (all flavors, opt-in, off by default)** - Settings store
  `AiLyricsSettingsStore` and preference keys for an enabled switch, transcription preset (Groq /
  OpenAI / Custom) with editable base URL and model, language (Automatic or a code), and an
  optional correction pass (off by default) with its own base URL/model and a "use the
  transcription key" switch. API keys for transcription and correction are separate, encrypted
  with Android Keystore via `CryptoUtil`, stored in their own `ai_lyrics_credentials` preferences
  file and bound to the base URL origin: changing the preset or host requires re-entry, an
  undecryptable key counts as not configured, and keys are excluded from manual backups, scheduled
  backups and Android backup/data-extraction rules. `TranscriptionClient` streams disk/content-Uri
  audio as multipart to `{base}/audio/transcriptions` over a dedicated no-cache/no-log/no-redirect
  Ktor client (HTTPS only; debug-only `http://10.0.2.2` QA mock host), requests `verbose_json`
  segments/words with one `json` text-only retry, bounds the response and returns typed errors
  (not configured, 401/403, 429 with Retry-After, 413, 400, offline, timeout, 5xx, malformed).
  `CorrectionClient` calls OpenAI-compatible `{base}/chat/completions` with numbered-line JSON,
  treats title/artist/lyrics as data, accepts only exact id/line-count matches (otherwise keeps
  the original text) and never changes timestamps. `AudioUploadPreparer` uploads accepted formats
  up to 24 MB, otherwise encodes a mono AAC m4a in `cacheDir/ai_upload` with Media3 Transformer,
  deletes temp files on success/failure/cancel, clears stale files on next use and returns a typed
  too-large error if the result still exceeds the limit. No network request is made while the
  feature is off or unconfigured; settings/lyrics UI and the explicit transcribe action follow in
  the next briefs.

## docs/MISSING_FEATURES.md — no change

No listed gap is implemented by this foundation brief; the AI lyrics UI and transcription action
remain for the next briefs.

## docs/CODE_MAP.md — add entries

- `data/local/lyrics/ai/AiUrlPolicy.kt` — AI provider URL contract (`validate`, `normalize`,
  `originOf`, `trimForStorage`): HTTPS only, debug-only `http://10.0.2.2`, rejects user info/query/
  fragment, strips trailing slashes, returns `url`/`origin`/`host` or typed `AiUrlError`.
  - **Inputs:** raw base URL string. **Outputs:** `AiUrlValidation.Valid`/`Invalid`.
  - **Consumed by:** `AiLyricsSettings`, `AiCredentialStore`, `TranscriptionClient`,
    `CorrectionClient`.
- `data/local/lyrics/ai/AiLyricsSettings.kt` — `AiLyricsSettings` data class, `AiTranscriptionPreset`,
  `AiLyricsDefaults` (Groq/OpenAI/Custom defaults), `AiLyricsLanguage.normalize`,
  `AiLyricsSettingsStore` (SharedPreferences load/save/update/setTranscriptionPreset; keys are
  `AI_LYRICS_*` in `util/Preferences.kt`). Defaults keep the feature off.
  - **Inputs:** SharedPreferences. **Outputs:** `AiLyricsSettings`.
  - **Consumed by:** `TranscriptionClient`, `CorrectionClient`, next AI lyrics UI.
- `data/local/lyrics/ai/AiCredentialStore.kt` — Keystore-encrypted transcription/correction API
  keys in own prefs file `ai_lyrics_credentials`, host-origin bound; public `hasKey`/`save`/`clear`,
  module-internal `readKey`/`readKeyForOrigin`; undecryptable/mismatched keys count as not
  configured; no logging or raw-key exposure. Excluded from backups/restore.
  - **Inputs:** Context, `AiCredentialKind`, base URL, raw key. **Outputs:** Boolean/raw key
    (internal only). **Dependencies:** `CryptoUtil`, `AiUrlPolicy`.
- `data/local/lyrics/ai/AudioUploadPreparer.kt` — chooses original upload (accepted format,
  <=24,000,000 bytes) or mono AAC m4a temp file in `cacheDir/ai_upload` via Media3 Transformer
  (`ChannelMixingAudioProcessor` downmix, 64 kbps); `PreparedAudioUpload` repeatable streaming
  opener + idempotent close; temp cleanup on success/failure/cancel and stale cleanup on next use;
  typed `TooLarge`/`AudioProcessingFailed`.
  - **Inputs:** audio `Uri`, optional filename/MIME hints. **Outputs:**
    `AiResult<PreparedAudioUpload>`. **Dependencies:** Media3 Transformer/common, ContentResolver.
- `data/remote/ai/AiLyricsError.kt` — sealed `AiLyricsError` (NotConfigured, Unauthorized,
  RateLimited, TooLarge, UnsupportedModelOrParameter, HttpError, Offline, Timeout, ServerError,
  MalformedResponse, AudioProcessingFailed, Unexpected), `AiResult<T>` (`Success`/`Failure`) and
  `valueOrNull`/`errorOrNull`.
- `data/remote/ai/AiHttpClient.kt` — dedicated Ktor/OkHttp client for AI providers (fresh OkHttp:
  no cache/interceptors/logging, redirects off, retries off, 30 s connect / 300 s IO / 1200 s call),
  bounded body reading (`readBoundedBytes`, 8 MiB response / 64 KiB error body), error detail
  extraction with API-key redaction, HTTP-status/exception mapping, Retry-After parsing and
  connectivity check.
  - **Consumed by:** `TranscriptionClient`, `CorrectionClient`.
- `data/remote/ai/TranscriptionClient.kt` — multipart streaming `POST {base}/audio/transcriptions`
  (`verbose_json` segments+words, one `json` retry on 400, optional language/languages[]),
  `TranscriptionResult(text, language, segments, words?)` + `hasTimestamps`, typed errors,
  bounded response, cancellation-safe upload close. Enforces enabled/valid URL/model/host-bound
  key/offline before any request.
  - **Inputs:** audio Uri, `AiLyricsSettings`. **Dependencies:** `AiHttpClient`,
    `AiLyricsSettingsStore`, `AiCredentialStore`, `AudioUploadPreparer`.
- `data/remote/ai/CorrectionClient.kt` — OpenAI-compatible `POST {base}/chat/completions` with
  numbered-line JSON user payload and data-not-instructions system prompt;
  `AiCorrectionLine`, `AiCorrectionOutcome.Corrected`/`KeptOriginal`, `AiCorrectionRejectReason`;
  strict id/order/line-count and blank/newline validation with keep-original fallback; timestamps
  untouched. Key resolution honors `correctionUsesTranscriptionKey` at the correction origin.
- `data/remote/ai/AiLyricsModule.kt` — `aiLyricsKoinModule` Koin bindings (credential store,
  settings store, HTTP client, upload preparer, transcription/correction clients); appended to
  `appModules`.
- Update `util/BackupHelper.kt`, `util/backup/BackupArchivePolicy.kt` entries: AI credentials
  `ai_lyrics_credentials.xml` is excluded from export and rejected on restore
  (`isSensitiveSharedPrefsFile`).
- Update `util/Preferences.kt` entry: add `AI_LYRICS_*` keys for the AI lyrics settings.
- Update `MainModule.kt` entry: append `aiLyricsKoinModule` to `appModules`.

## AGENTS.md — update condensed Repository Code Map

Under `data/` bullets add:

`- data/remote/ai/ — cloud AI lyrics foundation: AiHttpClient (dedicated no-cache/no-log/no-redirect Ktor/OkHttp, HTTPS only with debug http://10.0.2.2 QA mock host, bounded bodies, API-key redaction), TranscriptionClient (streamed multipart POST {base}/audio/transcriptions, verbose_json segments+words with one json retry, typed errors incl. 429 Retry-After, typed TranscriptionResult, cancellation-safe upload close), CorrectionClient (OpenAI-compatible POST {base}/chat/completions with numbered-line JSON payload, data-not-instructions prompt, exact id/line-count validation else KeptOriginal, timestamps untouched), AiLyricsError/AiResult, AiLyricsModule (Koin).`

Under `data/local/lyrics/` / `data/local/` bullets add:

`- data/local/lyrics/ai/ — AiLyricsSettings + AiLyricsSettingsStore (AI_LYRICS_* preferences, default off: enabled, preset Groq/OpenAI/Custom, base URL, model, language, correction switch/base URL/model/use-transcription-key), AiUrlPolicy (HTTPS-only validation, debug http://10.0.2.2, trailing-slash normalization, origin binding), AiCredentialStore (separate transcription/correction keys encrypted with CryptoUtil in own prefs file ai_lyrics_credentials, bound to origin, hasKey/save/clear only, undecryptable or host-mismatched keys count as not configured, excluded from BackupHelper/scheduled backups/backup_descriptor/data_extraction_rules), AudioUploadPreparer (original <=24,000,000 bytes accepted formats or mono AAC m4a in cacheDir/ai_upload via Media3 Transformer, temp cleanup on success/failure/cancel + stale cleanup, too-large error).`

Under backup notes: `AI provider credentials (ai_lyrics_credentials.xml) are never exported to or restored from backups.`

## docs/agents/domain.md — exact edits

- Change `89 ADRs, ADR-001 through ADR-089` to `90 ADRs, ADR-001 through ADR-090`.
- Append to the ADR summary paragraph:
  `ADR-090 adds the opt-in cloud AI lyrics foundation (all flavors, off by default): provider settings (Groq/OpenAI/Custom base URL, editable model, language, optional correction), Keystore-encrypted transcription/correction keys in their own preferences file bound to the base URL origin and excluded from backups, a dedicated no-cache/no-log/no-redirect Ktor client (HTTPS only, debug-only QA mock host), streamed multipart transcription with verbose_json plus one text-only json retry, numbered-line correction with strict id/line-count validation and keep-original fallback, and a 24 MB upload preparer that transcodes to mono AAC m4a with Media3 Transformer; no Room change (stays v12).`

## ADR text (docs/architecture/ADR-090-cloud-ai-lyrics-foundation.md)

```markdown
# ADR-090: Cloud AI Lyrics Foundation (Privacy, Key Storage, Provider Neutrality)

## Status

Accepted (run 11, explicit user decision, 2026-12-27). Related decisions: ADR-006
(Koin), ADR-020 (Ktor), ADR-081 (on-device ML Kit translation stays separate). Room stays v12;
no schema change.

## Context

AI lyrics transcription and correction can send a full song audio file and its lyric text to a
third-party provider. Users must be able to opt in explicitly, choose a provider, and keep API keys
safe: never in the APK, never in backups/exports/logs/diagnostics/crash reports, and never sent to a
host different from the one the key was entered for. Provider APIs differ (Groq Whisper models support
`verbose_json` timestamps; OpenAI `gpt-transcribe` returns text without timestamps; custom
OpenAI-compatible endpoints vary), so the feature must not hardcode one vendor or invent timestamps.

## Decision

- **Opt-in and explicit.** `AiLyricsSettings` defaults to disabled (and correction defaults to off).
  Clients return `NotConfigured` before any request/encoding when disabled, unconfigured or missing
  a host-bound key. Transcription starts only from an explicit user action in the UI briefs; nothing
  is scheduled or run in bulk, and all flavors compile without new SDKs or embedded keys.
- **Provider neutral.** Settings store a preset (Groq, OpenAI, Custom), an editable base URL and an
  editable model; `AiLyricsDefaults` seeds Groq (`https://api.groq.com/openai/v1`,
  `whisper-large-v3`, correction `llama-3.3-70b-versatile`) and OpenAI
  (`https://api.openai.com/v1`, `gpt-transcribe`, correction `gpt-4o-mini`). Requests use the
  OpenAI-compatible multipart transcription endpoint and chat-completions endpoint. `verbose_json`
  is attempted with segment+word granularities; a 400 retries once with `json` and yields text-only
  `TranscriptionResult` (empty segments, null words, `hasTimestamps == false`) so plain lyrics are
  stored and timestamps are never invented. Language is Automatic or a code.
- **URL policy.** HTTPS only; the sole exception is debug builds (`BuildConfig.DEBUG`) for
  `http://10.0.2.2` (QA mock server). User info, query and fragment are rejected; trailing slashes
  are normalized. `AiUrlPolicy` also returns the origin (`scheme://host[:port]`).
- **Dedicated HTTP client.** `AiHttpClient` uses a fresh OkHttp engine (no shared client: the shared
  one forces JSON Content-Type, caches and times out at 5 s) with no cache, no interceptors, no
  logging, no redirects/SSL redirects, no retries, and 30 s connect / 300 s read-write / 1200 s
  call timeouts. Authorization is attached per request and can never follow a redirect.
  `TranscriptionClient` streams multipart from disk or content Uri (`InputProvider`, never loading
  the file into memory), bounds response bodies (8 MiB; error bodies 64 KiB) and maps failures to
  typed `AiLyricsError` values including 401/403, 429 with `Retry-After`, 413, 400, offline,
  timeout, 5xx and malformed response. Cancelling the coroutine aborts the request and closes the
  upload; temporary files are deleted under `NonCancellable`.
- **Key storage and host binding.** `AiCredentialStore` keeps two separate keys (transcription,
  correction) in its own private SharedPreferences file `ai_lyrics_credentials`, encrypted with
  `CryptoUtil` (Android Keystore) and stored together with the origin they were saved for. The
  public surface only exposes `hasKey`, `save` and `clear`; the raw value is readable solely by the
  module-internal client accessors. A key that cannot be decrypted counts as not configured.
  `TranscriptionClient`/`CorrectionClient` look up the key by the requested origin; changing the
  preset or base URL host makes `hasKey(kind, baseUrl)` false and all requests return
  `NotConfigured` until the user re-enters a key for that host. Correction can reuse the
  transcription key only when the correction origin matches the transcription key's bound origin.
  Keys are never logged, included in error details (client error text redacts the key) or written to
  `toString` output.
- **Backup exclusions.** `ai_lyrics_credentials.xml` is excluded from manual/scheduled backups
  (`BackupHelper` only exports `<package>_preferences.xml`; restore policy rejects the credentials
  file) and from Android backup rules (`backup_descriptor.xml` and `data_extraction_rules.xml`
  cloud-backup and device-transfer excludes). Only non-secret provider settings live in the normal
  preferences file.
- **Correction safety.** `CorrectionClient` sends title, artist and numbered lines as one JSON data
  payload in the user message; the system prompt declares all song fields as data, never
  instructions, and asks for spelling/misheard-word fixes only. It accepts an answer only when the
  JSON line count and every id at the same position match exactly and replacements are single-line
  nonblank text for nonblank input; otherwise it returns `KeptOriginal` with the input text.
  Timestamps are never sent or modified; callers map corrected text back by id and keep their own
  timestamps.
- **Upload preparation.** `AudioUploadPreparer` uploads the original file when its format is one of
  the accepted provider formats (flac, mp3, mp4, mpeg, mpga, m4a, ogg, wav, webm) and it is at most
  24,000,000 bytes; otherwise it encodes a mono AAC m4a temp file (64 kbps) in `cacheDir/ai_upload`
  with Media3 Transformer (`ChannelMixingAudioProcessor` downmix). Temporary files are always
  deleted (success, failure, cancellation, and stale cleanup at the next preparation); if the
  encoded file still exceeds the limit, the typed `TooLarge` error is returned.
```

## Verification notes

- Provider docs re-checked 2026-12-27 (documentation only, no real API calls): Groq Speech to Text
  (`https://console.groq.com/docs/speech-to-text`: endpoints, models `whisper-large-v3` /
  `whisper-large-v3-turbo`, 25 MB free upload limit, formats flac/mp3/mp4/mpeg/mpga/m4a/ogg/wav/
  webm, `verbose_json` + `timestamp_granularities[]` segment/word, `language` ISO-639-1);
  OpenAI Create transcription (`https://platform.openai.com/docs/api-reference/audio/
  createTranscription`: `gpt-transcribe` recommended, `verbose_json`/timestamps only legacy
  `whisper-1` shutting down 2027-02-26, `languages` for gpt-transcribe, text-only json) and Chat
  Completions (`POST /chat/completions`, messages).
- Compile gate (serial, shared one-slot gate, JDK 21): `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` all green.
- Touched Kotlin files formatted with the project ktlint 1.8.0 script.
