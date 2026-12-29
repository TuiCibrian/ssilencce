# ai-core-r11 — AI lyrics foundation (cloud transcription, correction, upload prep)

## Why

The AI lyrics feature needs a shared, opt-in foundation: provider settings, Keystore-backed
credentials bound to their host, a dedicated streaming transcription client, a correction client
that validates numbered-line answers, and an upload preparer that transcodes oversized or
unsupported audio to mono AAC m4a before upload. Everything defaults to off and makes no network
request until the user configures a provider and presses an explicit action.

## What Changes

- `AiLyricsSettings` model + `AiLyricsSettingsStore` (SharedPreferences keys in `Preferences.kt`):
  enabled switch, transcription preset (Groq / OpenAI / Custom), base URL, editable model,
  language (Automatic or code), correction switch, correction base URL/model, use-transcription-key.
  URL validation is HTTPS-only (debug builds also allow `http://10.0.2.2`), trailing slash normalized.
- `AiCredentialStore`: separate transcription/correction keys encrypted with `CryptoUtil` (Android
  Keystore) in its own preferences file (`ai_lyrics_credentials`), bound to the base URL origin.
  Exposes `hasKey`, `save`, `clear`; raw key readable only by clients in-module; undecryptable keys
  count as not configured; host mismatch returns not configured. Excluded from `BackupHelper`,
  scheduled backups and Android full-backup/data-extraction rules.
- `TranscriptionClient`: dedicated Ktor/OkHttp client (no cache, no logging, no redirects, long
  timeouts, fresh OkHttp instance without the shared JSON interceptor), streamed multipart upload
  from disk or content Uri, bounded response, typed errors including 429 `Retry-After`, verbose_json
  with one json retry returning text only, cancellation aborts the request.
- `CorrectionClient`: OpenAI-compatible `POST {base}/chat/completions`, numbered-line JSON input,
  strict id + line-count validation (keeps original text on mismatch/invalid answer), song data
  treated as data, timestamps never touched.
- `AudioUploadPreparer`: original upload when accepted format and <= 24 MB, else mono AAC m4a temp
  file in `cacheDir/ai_upload` through Media3 Transformer; temp cleanup on success/failure/cancel and
  stale cleanup on next use; typed too-large error if the result still exceeds the limit.
- Koin module `aiLyricsKoinModule` and `DOCS_DELTA.md` with interfaces, docs bullets and ADR text.
