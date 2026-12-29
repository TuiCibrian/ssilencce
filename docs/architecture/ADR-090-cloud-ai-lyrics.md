# ADR-090: Cloud AI Lyrics (Provider Settings, Consent, Transcription, Review/Save and Sync)

## Status

Accepted (run 11, explicit user decisions, 2026-12-27). Related decisions: ADR-006 (Koin),
ADR-020 (Ktor), ADR-081 (on-device ML Kit translation stays separate), ADR-083 (shared Aurora
modal/sheet pair). Room stays v12; no schema change, no new SDK or dependency, all three flavors
compile with the code. This single ADR consolidates the run-11 AI lyrics foundation, settings,
transcription/review/save and sync-with-AI briefs (the worker deltas proposed ADR-090 through
ADR-093; the docs-sync brief asks for one new ADR, so those decisions live here).

## Context

Users can choose to transcribe a song's audio with a cloud speech-to-text provider and, optionally,
correct the recognized lyrics with a chat model. This sends a full song audio file and its lyric
text to a third-party host, so it must be strictly opt-in, provider-neutral (OpenAI-compatible
endpoints plus Claude for correction only), and must never leak API keys into the APK, backups,
exports, logs, diagnostics or crash reports, nor forward a key to a host other than the origin it
was entered for. Provider APIs differ: Groq Whisper models support `verbose_json` timestamps,
OpenAI `gpt-transcribe` returns text without timestamps (legacy `whisper-1` retires 2027-02-26),
and Claude returns HTTP 400 for `temperature` below 1 and for `response_format`
`json_object`/`text`. Plain lyrics should also be alignable to word timestamps without rewriting
the user's text or line order, and any generated result must be reviewed before replacing lyrics.

## Decision

- **Opt-in and explicit.** `AiLyricsSettings` defaults to `enabled = false` and
  `correctionEnabled = false`. Clients return `NotConfigured` before any network/audio/encoding work
  when disabled, misconfigured or missing a host-bound key; offline returns `Offline`. Nothing is
  scheduled, bulk-run or automatic: transcription starts only from an explicit button/menu action
  when no lyrics are found, and Sync with AI only from an explicit menu/editor action on plain
  lyrics. All flavors compile without new SDKs or embedded keys.
- **Provider settings.** `AiLyricsSettingsStore` stores `AI_LYRICS_*` preferences (enable,
  transcription preset Groq/OpenAI/Custom, editable base URL and model, optional language or
  Automatic, correction enable, correction base URL/model, use-transcription-key switch).
  `AiLyricsDefaults` seeds Groq (`https://api.groq.com/openai/v1`, `whisper-large-v3`, correction
  `llama-3.3-70b-versatile`), OpenAI (`https://api.openai.com/v1`, `gpt-transcribe`, correction
  `gpt-4o-mini`) and a Claude correction preset (`https://api.anthropic.com/v1`,
  `claude-haiku-5-5`, correction-only, separate key). Groq/OpenAI presets fill their defaults;
  Custom keeps current values; model text stays editable.
- **URL policy.** `AiUrlPolicy` accepts HTTPS only; the sole exception is debug builds
  (`BuildConfig.DEBUG`) for `http://10.0.2.2` (QA mock server). Debug builds also merge
  `app/src/debug/AndroidManifest.xml` + `app/src/debug/res/xml/network_security_config_debug.xml`,
  which denies cleartext globally and allows it for the exact domain `10.0.2.2` only
  (`includeSubdomains="false"`, system trust anchors); main and release manifests have no
  cleartext allowance. It rejects user info, query and
  fragment, normalizes trailing slashes and returns `url`/`origin`/`host` or a typed `AiUrlError`;
  `origin` (`scheme://host[:port]`) is the credential binding key.
- **Key storage and backup exclusions.** `AiCredentialStore` keeps separate transcription and
  correction keys in its own private SharedPreferences file `ai_lyrics_credentials`, encrypted with
  `CryptoUtil` (Android Keystore) and stored with the bound origin. Public surface is
  `hasKey`/`save`/`clear`; module-internal `readKey`/`readKeyForOrigin` are the only raw-key
  accessors. An undecryptable key or host mismatch counts as not configured; keys are never logged,
  placed in `toString` or unredacted error details. `BackupHelper` exports only the default
  preferences file and `BackupArchivePolicy.isSensitiveSharedPrefsFile` rejects
  `ai_lyrics_credentials.xml` on export/restore (`Unrecognized`); `backup_descriptor.xml` and
  `xml-v31/data_extraction_rules.xml` (cloud backup and device transfer) exclude it too.
- **Dedicated HTTP client.** `AiHttpClient` uses a fresh OkHttp engine (the shared `KtorClient`
  forces JSON Content-Type, caches and times out at 5 s) with no cache, interceptors, logging,
  redirects/SSL redirects or retries; 30 s connect, 300 s read/write, 1200 s call timeouts.
  `Authorization` is attached per request and cannot follow a redirect. Response bodies are bounded
  (8 MiB; error bodies 64 KiB), error detail is sanitized/redacted and trimmed, and failures map to
  typed `AiLyricsError` values (`NotConfigured`, `Unauthorized`, `RateLimited(retryAfterSeconds)`,
  `TooLarge`, `UnsupportedModelOrParameter`, `HttpError`, `Offline`, `Timeout`, `ServerError`,
  `MalformedResponse`, `AudioProcessingFailed`, `Unexpected`) wrapped in `AiResult<T>`.
- **Transcription.** `TranscriptionClient.transcribe` streams the prepared file as multipart
  `POST {base}/audio/transcriptions` (`InputProvider`, never buffered whole) with `model`,
  `response_format=verbose_json`, both segment and word timestamp granularities, optional language
  (`languages[]` for `gpt-transcribe*` models) and filename/content type. Any HTTP 400 retries
  once with `response_format=json` and no timestamp granularities; that second result is final
  and text-only results return empty segments and null words (`hasTimestamps == false`), so
  callers store plain lyrics and never invent timestamps. 429 parses numeric or HTTP-date
  `Retry-After`; cancellation aborts the request and closes the upload; optional
  `onUploading`/`onUploadFinished` callbacks report upload stages. `AiLyricsFormatter` turns timed
  results into `[mm:ss.xx]` LRC lines, splitting long segments (> 42 chars or > 7 s) at sentence
  punctuation, commas (>= 18 chars) and word boundaries using word timestamps when they match the
  segment text (proportional fallback otherwise), monotonic centisecond starts bounded by song
  duration, dropping empty/non-speech annotations and consecutive duplicates; text-only results
  become plain lines, nothing left yields `NoSpeech`.
- **Upload preparation.** `AudioUploadPreparer` uploads the original file when its format is one
  of the accepted provider formats (flac, mp3, mp4, mpeg, mpga, m4a, ogg, wav, webm) and it is
  1..24,000,000 bytes; otherwise it encodes an audio-only mono AAC m4a (64 kbps) temp file in
  `cacheDir/ai_upload` with Media3 Transformer and `ChannelMixingAudioProcessor`, always closing
  and deleting temporaries (success/failure/cancellation), sweeping stale files on the next
  preparation and returning `TooLarge` if still over the limit.
- **Correction safety and Claude compatibility.** `CorrectionClient` calls OpenAI-compatible
  `POST {base}/chat/completions` with `model` and `messages` only: neither `temperature` nor
  `response_format` is sent so providers such as Claude accept the request. The system prompt
  declares song title, artist and numbered lines as data, never instructions, and asks for
  spelling/misheard-word fixes only; the user message is one JSON object
  `{title, artist, lines: [{id, text}]}`. The answer (optionally fenced JSON) must contain the
  exact line count and every id at the same position with single-line nonblank replacements for
  nonblank input; otherwise `KeptOriginal` is returned and callers keep their text. Outer malformed
  response JSON is `MalformedResponse`; timestamps are never sent or modified. Correction failure
  or keep-original never discards a successful transcription. Key resolution honors
  `correctionUsesTranscriptionKey` only at the correction origin.
- **Settings UI, consent and key handling.** Settings > Lyrics > AI lyrics
  (`nav_ai_lyrics_settings`, reachable also from the settings-search result) is a Compose screen in
  `ui/screen/lyrics/ai/` with enable switch, Groq/OpenAI/Custom preset chips (OpenAI note about
  `whisper-1` retiring and other models yielding unsynced lyrics), base URL/model/language fields,
  a correction section (enable, fields, Claude preset, use-transcription-key switch, separate key)
  and Test connection blocks. Consent is stored in
  `Preferences.aiLyricsConsentedTargets` (`ai_lyrics_consented_targets`) as role-tagged hosts
  (`transcription:<host>`, `correction:<host>` when correction is enabled). Enabling, changing
  preset/base URL or enabling correction shows one Aurora consent dialog naming the real active
  hosts, what is sent and that the provider may charge; dismissing reverts the pending change and
  clears unsaved key input. While disabled edits persist immediately; while enabled changes stay a
  draft until every active URL is valid and every target is consented. Enabling requires nonblank
  model(s) but not a key. Key fields are memory-only, masked with `PasswordVisualTransformation`,
  password keyboard with autocorrect off, never prefilled, screen autofill disabled, and
  `FLAG_SECURE` is set only while a key field is focused (re-armed on resume, cleared on leave).
  A saved key for the current host shows "Key saved" with Replace/Remove; a key saved for another
  host shows the input plus re-entry note. Save/remove run on `Dispatchers.IO`; key-status refresh
  (`refreshKeyStatus`) runs its credential lookup/Keystore decryption on `Dispatchers.IO` with a
  generation token and job cancellation, debounces base-URL keystrokes by 300 ms and publishes the
  booleans on Main. "Test connection" calls `AiConnectionTester`, a free `GET {base}/models` with
  the origin-bound key on `AiHttpClient`; the tester owns `Dispatchers.IO` for validation, key
  lookup, request, bounded error-detail reading/parsing and error mapping, accepts a 2xx response
  from its status without reading the body (unread body cancelled by `execute`), uploads no
  audio/lyrics and maps typed errors to distinct localized messages; it works before enabling but
  requires a valid URL and bound key.
- **Explicit single-job transcription, review and save.** `AiLyricsTranscriptionManager` is a Koin
  singleton with an application IO scope and only one active job globally, keyed by song id in
  memory (Running/Review/Error states kept until process death, so results and edits survive
  rotation, fullscreen changes, leaving the screen and switching songs; a second request for a
  different song emits `Busy`; no WorkManager, wakelock or polling). Stages Preparing / Uploading /
  Transcribing / Correcting / Aligning are reported with Cancel; metered networks first show an
  Aurora confirmation with an approximate upload size (original accepted file size or estimated
  mono AAC 64 kbps size, null = unknown). The Empty lyrics state and the lyrics three-dots menu
  show Transcribe with AI only when the song is empty, the search finished and AI lyrics is
  configured (valid URL, model, host-bound key); errors show a mapped message with optional
  sanitized detail plus Retry and Open settings; no-speech shows No vocals detected. The
  non-dismissible Aurora review sheet shows editable lyrics, the AI disclaimer, Save/Discard and a
  default-off "Also write to the song file" checkbox (local rememberSaveable state). Saving trims
  text, stores downloaded/stored lyrics with provider `AI (<model>)`, selects the Downloaded
  source and refreshes the view; if lyrics appeared meanwhile (stored/instrumental, embedded, file
  or user-picked SAF file) it asks before replacing unless confirmed. The optional file write
  requests `MediaStore.createWriteRequest` permission on Android 11+ (denial keeps the sheet open
  and saves nothing); `AiLyricsFileEmbedder` writes `LYRICS` and
  `TXXX:LYRICS_STATUS = LyricsStatus.ToFix` through `MetadataWriter` with custom-tag read-back
  verification plus a fresh `MetadataReader` confirmation (genre untouched), refreshes
  `ExtraTagsIndex` and invalidates the embedded lyrics cache; a file-only failure keeps the stored
  lyrics and reports a warning.
- **Sync with AI for plain lyrics.** `LyricsUiState.Plain` tracks its lyrics source.
  `LyricsTopControls` shows "Sync with AI" in the three-dots menu only when AI lyrics is configured
  and plain lyrics are displayed; it requests alignment (`origin = LyricsMenu`) and opens the
  existing sync editor. The sync editor also shows the button while all lines are unstamped
  (`origin = SyncEditor`) and aligns its current plain text. Alignment reuses the shared manager
  (single job kind `activeKind`, metered confirmation kind, stages, Cancel, Retry) with
  `alignmentStates`/`requestAlignment`/`consumeAlignmentReview`/`dismissAlignmentError`.
  `AiLyricsAligner` runs on `Dispatchers.Default`: normalized tokens (NFD accent stripping, case
  folding, punctuation removal, per-character CJK/kana/Thai/Lao/Khmer/Myanmar/Tibetan splitting),
  bounded caps (2000 lyric tokens, 64 per line, 3000 word tokens), global dynamic programming over
  lyric vs word tokens (2-bit packed traceback; proportional segment tokens when words are missing),
  a line is reliable at >= 60% matched tokens (single-token lines need a 2+ char token); fewer
  than half reliable lines or no timestamped tokens is `NoMatch`, text-only answers are
  `NoTimestamps`; unreliable runs are linearly interpolated between reliable neighbours (head from
  0, tail to song duration or 2 s/line) and flagged `needsReview`; starts are strictly increasing
  centiseconds within the song duration and text/order stay unchanged. The review loads into the
  sync editor with a count banner and per-row "Needs review" badge (first flagged line selected;
  stamp/shift clears the flag, undo restores it). Saving is never automatic; the sync save dialog
  lists the plain lyrics source first and also offers in-app/Downloaded lyrics, so alignment can
  update that same source.
- **Labelled confirmation and strings.** Metered confirmation carries the request kind so the
  lyrics review host only shows transcription confirmations and the sync editor only alignment
  confirmations. English strings live in `values/strings.xml` next to related lyrics strings (no
  translated file changed). No Room change, no version change, no test source set.

## Consequences

- Users opt in per host, keep keys encrypted and origin-bound, and can transcribe only on explicit
  action; with nothing configured the app makes no request to these services and no new UI entry
  affects ordinary sync users.
- Text-only provider answers never get fabricated timestamps: they become plain lyrics, and
  alignment rejects them with an explanation that a timestamp-capable model is needed.
- Review stays editable in the existing sync editor; failures leave existing lyrics untouched and
  a file-embed failure never loses the saved in-app lyrics.
- All work runs off the main thread in bounded memory/time with no polling, wakelock or
  WorkManager; provider credentials are excluded from every backup/export path.
