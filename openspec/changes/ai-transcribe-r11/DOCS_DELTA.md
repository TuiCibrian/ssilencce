# ai-transcribe-r11 DOCS_DELTA

## Published interfaces (for QA, docs and follow-up briefs)

- `data/local/lyrics/ai/AiLyricsFormatter.kt` — pure conversion of
  `data.remote.ai.TranscriptionResult` to reviewable lyrics:
  `AiLyricsLine(text, startMs)`, `AiFormattedLyrics(lines, synchronized)` with `render()`,
  `AiLyricsFormatResult.Formatted(lyrics)` / `NoSpeech`,
  `AiLyricsFormatter.format(result, songDurationMs)`. Timed results become LRC lines
  `[mm:ss.xx] text`; lines are split at sentence punctuation, commas (>= 18 chars) and word
  boundaries when > 42 chars or > 7 s, using word timestamps when they match the segment text
  (proportional fallback otherwise). Starts are monotonic in centiseconds and bounded by the
  song duration; empty, non-speech annotations (`[BLANK_AUDIO]`, `[Music]`, `(applause)`,
  `[Silence]`, punctuation/music symbols) and consecutive duplicate lines (case/punctuation
  insensitive) are dropped. Text-only results become plain lines (no timestamps invented).
  Nothing left -> `NoSpeech`.
- `data/local/lyrics/ai/AiLyricsFileEmbedder.kt` — `AiLyricsFileEmbedder.embed(context, song,
  lyrics)`: writes `LYRICS` and `TXXX:LYRICS_STATUS = LyricsStatus.ToFix` through
  `MetadataWriter` (`EditTarget.song`, custom-tag read-back verification) and additionally
  reads back the file with `MetadataReader` to confirm both values; genre is untouched.
- `data/local/lyrics/ai/AiLyricsTranscriptionManager.kt` — Koin singleton application-scoped
  single-job manager. Public: `states: StateFlow<Map<Long, AiSongTranscriptionState>>`,
  `pendingMetered: StateFlow<AiMeteredUploadConfirmation?>`, `configured: StateFlow<Boolean>`,
  `events: SharedFlow<AiLyricsTranscriptionEvent>`, `requestTranscription(song,
  confirmedMetered = false)`, `confirmMeteredTranscription()`, `cancelMeteredTranscription()`,
  `cancel(songId)`, `updateReviewText(songId, text)`, `discardReview(songId)`,
  `requestSave(songId, text, writeToFile, overwriteExisting = false)`.
  `AiTranscriptionStage`: Preparing, Uploading, Transcribing, Correcting.
  `AiTranscriptionFailure`: NoSpeech, NotConfigured, Provider(AiLyricsError).
  `AiSongTranscriptionState`: Running(songId, stage) / Review(songId, song, model, lyrics,
  synchronized, revision, saving) / Error(songId, song, failure).
  `AiLyricsTranscriptionEvent`: Saved(songId, song, fileWritten, fileWriteFailed),
  OverwriteRequired(songId, writeToFile), SaveFailed(songId), Busy(requestedSongId,
  activeSongId).
- `data/local/repository/LyricsRepository.kt` — added
  `saveStoredLyrics(song, lyrics, provider): Boolean` and
  `invalidateEmbeddedLyricsCache(songId)` (RealLyricsRepository upserts `LyricsEntity`
  with the provider, evicts the Downloaded cache / Embedded cache).
- `data/remote/ai/TranscriptionClient.kt` — `transcribe(...)` gained optional callbacks
  `onUploading: (() -> Unit)? = null` and `onUploadFinished: (() -> Unit)? = null` (called when
  each request attempt starts streaming and when its upload stream reaches EOF) for stage
  reporting; default null preserves prior behavior.
- `ui/screen/lyrics/ai/AiLyricsEmptyContent.kt` — `AiLyricsEmptyContent(lyricsViewModel, song,
  contentColor, modifier)` used by the Empty lyrics state; `openAiLyricsSettings(context)`
  navigates to `R.id.nav_settings` via `goToDestination`.
- `ui/screen/lyrics/ai/AiLyricsReviewHost.kt` — `AiLyricsReviewHost(lyricsViewModel, song)`
  hosted only by the active `InlineLyricsLayer` (inline layout when not fullscreen, Fullscreen
  layout when fullscreen, and the over-video lyrics layer when active); owns the metered
  confirmation modal, the non-dismissible review sheet and the overwrite confirmation modal.
- `LyricsViewModel` — new flows `aiLyricsStates`, `aiLyricsConfigured`, `aiLyricsPendingMetered`,
  `aiLyricsEvents`, `aiLyricsMessage` (one-shot string-res snackbars) and methods
  `requestAiTranscription(song)`, `confirmAiMeteredStart()`, `cancelAiMeteredStart()`,
  `cancelAiTranscription(songId)`, `updateAiReviewText(songId, text)`,
  `discardAiReview(songId)`, `saveAiReview(songId, text, writeToFile, overwriteExisting)`.
  It collects manager `Saved`/`SaveFailed`/`Busy` events; `Saved` calls `updateSong` for the
  matching song and shows `ai_lyrics_saved` or `ai_lyrics_saved_file_failed`.
- `InlineLyricsContent` now takes `lyricsViewModel` and `song` before `playerViewModel`;
  `LyricsTopControls` adds the AI menu item (Transcribe with AI / Cancel transcription) only
  when the song is non-empty, `uiState.id == song.id`, `uiState is LyricsUiState.Empty` and
  `aiLyricsConfigured` is true.

## Decisions

- Configured = `enabled` + valid transcription base URL (`AiUrlPolicy`) + non-blank model +
  decryptable transcription key bound to that base URL's origin. Correction only runs when
  `correctionEnabled`, correction model non-blank and `isCorrectionKeyReady`; correction
  failures or `KeptOriginal` never discard the transcription, which proceeds to review
  uncorrected.
- One active job globally (not one per song). Second taps/requests for the running song are
  ignored silently; a request for a different song while a job is active emits `Busy` and UI
  shows `ai_lyrics_busy`; no second request starts. Finished Running/Review/Error entries are
  kept in a per-song-id map for the process lifetime so unreviewed results survive leaving
  the screen and changing songs (multiple pending reviews can coexist). Starting a new request
  for a song replaces that song's previous Error/Review state.
- Metered network = active network lacks `NET_CAPABILITY_NOT_METERED` (offline when no
  `NET_CAPABILITY_INTERNET`). Before a metered request, `pendingMetered` holds
  `approxBytes`: accepted-format source size when it is 1..24,000,000 bytes, otherwise
  estimated mono AAC 64 kbps (`durationMs / 1000 * 8000 + 2048`, capped at 24,000,000) with
  `OpenableColumns.SIZE`/asset length fallback; null shows the unknown-size message. Confirm
  starts with `confirmedMetered = true`; Cancel clears the pending confirmation.
- Formatter thresholds: max line 42 chars, max line duration 7000 ms, comma/semicolon break
  when the line is at least 18 chars; sentence-ending punctuation always breaks. Word tokens
  are used only when their joined normalized text matches the segment text exactly (case
  insensitive, whitespace collapsed); otherwise proportional segment splitting preserves the
  segment's punctuation. Consecutive duplicate fingerprint is case-insensitive letters/digits
  only.
- Review sheet is non-dismissible (confirmValueChange rejects Hidden; `onDismissRequest` is
  ignored); edits update the manager on every change; text survives rotation/fullscreen
  toggle/leaving the screen via manager memory, while the "also write to the song file"
  checkbox is `rememberSaveable` local state (default off, resets off after leaving/re-entering
  the sheet). Process death drops the memory state.
- Save trims outer whitespace, writes stored lyrics with provider `AI (<model>)` (the
  transcription model captured when the job started), and sets the song's lyrics source
  selection to `Downloaded` so the lyrics view refreshes to the AI result at once via the
  `Saved` event. Overwrite check runs before saving against stored/instrumental lyrics,
  embedded lyrics, found lyrics files and a user-picked SAF lyrics file; when any exists and
  `overwriteExisting` is false, nothing is saved and `OverwriteRequired` is emitted for the UI
  confirmation modal (Replace calls save with `overwriteExisting = true`).
- The optional file write first requests missing write permission on Android 11+ with
  `MediaStore.createWriteRequest` (denial shows `ai_lyrics_permission_denied`, keeps the sheet
  open and saves nothing so the user can uncheck); on API 26-29 it writes directly like the
  existing tag editor. Stored lyrics are saved before the optional embed. If embedding/read-back
  fails, stored lyrics remain saved, the review closes and `Saved(fileWriteFailed = true)`
  shows `ai_lyrics_saved_file_failed`; if storing fails, the review stays open (`saving` false)
  and `ai_lyrics_save_failed` is shown. `ExtraTagsIndex` is invalidated/refreshed after an
  embedded write; embedded lyrics cache is invalidated.
- "Open settings" in the error view navigates to the Settings root (`R.id.nav_settings`) via
  the existing `goToDestination` helper (collapse player panel then launchSingleTop), so it
  works before/after the settings brief adds the AI lyrics entry; no hard dependency on an
  ai-settings destination id. Error view shows Retry and Open settings; NoSpeech shows "No
  vocals detected" plus the Transcribe button; non-NoSpeech errors show "No lyrics found",
  mapped error text, optional sanitized detail, Retry and Open settings.
- `LyricsTopControls` menu item label switches between Transcribe with AI and Cancel
  transcription while `Running`; it is hidden outside the Empty + configured + finished-search
  state. The over-video `VideoLyricsVisibilityButton`/`hasDisplayableLyrics` gating is
  unchanged, so the corner show-lyrics button still stays hidden without lyrics. The over-video
  `VideoLyricsStatusPill` empty placeholder was left unchanged.

## docs/FEATURES.md — add under `## 3. Lyrics`

- **AI transcription, review and save (all flavors, explicit, opt-in)** - When AI lyrics is
  enabled and configured (valid transcription URL, model and host-bound API key), the Empty
  lyrics state (inline cover and inline fullscreen) shows **Transcribe with AI** and the lyrics
  three-dots menu offers the same action; Loading, Instrumental and non-empty states never show
  it. The action runs in the application-scoped single-job `AiLyricsTranscriptionManager` on
  IO (no WorkManager, wakelock or polling): only one request can run, a second tap cannot start
  another paid request (a request for another song while busy reports that a transcription is
  in progress), it keeps running after leaving the lyrics screen or changing songs and never
  blocks playback. Stages **Preparing audio… / Uploading audio… / Transcribing audio… /
  Correcting lyrics…** are shown with **Cancel**; a metered network first asks for confirmation
  with an approximate upload size (original accepted file <= 24 MB, otherwise an estimated
  mono AAC 64 kbps size, unknown fallback). Successful results are converted to standard LRC
  `[mm:ss.xx]` (long segments split into singable lines using word timestamps when they match
  the segment text, proportional split otherwise; strictly monotonic starts within the song
  duration; empty, non-speech annotations and consecutive duplicate lines dropped); text-only
  responses become plain lyrics and no-speech responses show **No vocals detected** without
  saving anything. Errors show a clear mapped message (with sanitized provider detail when
  present) and offer **Retry** and **Open settings**. A non-dismissible Aurora review sheet
  shows editable lyrics, the disclaimer “generated by AI, may contain errors”, **Save** /
  **Discard** and an optional default-off **Also write to the song file** checkbox; the
  unreviewed result and edits survive rotation, fullscreen switches and leaving the screen
  until process death. Saving stores the lyrics as downloaded/stored lyrics with provider
  `AI (<model>)`, selects the Downloaded lyrics source and refreshes the lyrics screens at once;
  if any lyrics appeared meanwhile (stored, embedded, file or SAF-picked file) it asks before
  replacing them. The optional file write requests MediaStore write permission on Android 11+,
  embeds the lyrics and `TXXX:LYRICS_STATUS = LyricsStatus.ToFix` through the existing
  `MetadataWriter` with read-back verification of both values (never touching the genre), and
  reports a warning if the app-saved lyrics succeeded but the file could not be updated.
  Room stays v12; no new preference keys or strings outside `values/strings.xml`.

## docs/MISSING_FEATURES.md — no change

AI transcription is an ssilencce-only feature (not a Musicolet gap); no listed gap closes.

## docs/CODE_MAP.md — add entries

- `data/local/lyrics/ai/AiLyricsFormatter.kt` — pure transcription-to-lyrics conversion:
  `AiLyricsLine`, `AiFormattedLyrics.render()` (`[mm:ss.xx] text` or plain), `AiLyricsFormatResult`
  and `AiLyricsFormatter.format(result, songDurationMs)`. Word-time segment splitting (42 chars /
  7 s / sentence / comma), proportional fallback, monotonic centisecond starts bounded by song
  duration, non-speech and consecutive duplicate filtering, text-only plain lyrics, `NoSpeech`.
  - **Inputs:** `TranscriptionResult`, `songDurationMs`. **Outputs:** formatted lines or `NoSpeech`.
  - **Consumed by:** `AiLyricsTranscriptionManager`.
- `data/local/lyrics/ai/AiLyricsFileEmbedder.kt` — `embed(context, song, lyrics)` writes
  `LYRICS` and `TXXX:LYRICS_STATUS = LyricsStatus.ToFix` via `MetadataWriter` (`EditTarget.song`,
  custom-tag read-back) and confirms both with a fresh `MetadataReader`; genre untouched.
  - **Inputs:** Context, Song, reviewed lyrics text. **Outputs:** Boolean. **Dependencies:**
    `MetadataWriter`, `MetadataReader`, `LyricsStatus`, `CustomTagRules`.
  - **Consumed by:** `AiLyricsTranscriptionManager.performSave` (after UI write permission).
- `data/local/lyrics/ai/AiLyricsTranscriptionManager.kt` — Koin singleton app-scoped single-job
  manager `AiLyricsTranscriptionManager(context, settingsStore, credentialStore,
  transcriptionClient, correctionClient, repository, extraTagsIndex, preferences)`. Per-song
  `states` map (Running/Review/Error), `pendingMetered`, `configured` (pref/credential listeners
  + IO check), `events` SharedFlow; request guard/one active job, stage callbacks, metered size
  estimate, formatter + optional CorrectionClient mapping, review text/discard, save with
  overwrite check, stored lyrics + `Downloaded` selection, optional embedder + index refresh,
  cancel; all work on `Dispatchers.IO`; no Room change.
  - **Inputs:** Song, review text, confirm flags. **Outputs:** state/event flows.
  - **Consumed by:** `LyricsViewModel`, `AiLyricsReviewHost`, `AiLyricsEmptyContent`,
    `LyricsTopControls`; registered in `aiLyricsKoinModule`.
- `ui/screen/lyrics/ai/AiLyricsEmptyContent.kt` — Compose empty-lyrics AI state:
  Transcribe with AI button when configured, Running stage + progress + Cancel, NoSpeech
  message + button, error message/detail + Retry + Open settings; `openAiLyricsSettings`.
  - **Consumed by:** `InlineLyricsContent` Empty branch.
- `ui/screen/lyrics/ai/AiLyricsReviewHost.kt` — active-layer host for the metered confirmation
  (`AuroraModal`), non-dismissible review sheet (`AuroraSheet` with editable `OutlinedTextField`,
  disclaimer, file-write checkbox with `MediaStore.createWriteRequest` permission flow, Save /
  Discard, saving progress), overwrite confirmation (`AuroraModal`) and event collection for
  `OverwriteRequired`.
  - **Consumed by:** `InlineLyrics.kt` (`InlineLyricsLayer`, active layout only).
- Update `data/remote/ai/TranscriptionClient.kt` — `transcribe` optional `onUploading` /
  `onUploadFinished` callbacks and EOF-observing stream wrapper for upload stage reporting.
- Update `data/remote/ai/AiLyricsModule.kt` — registers `AiLyricsTranscriptionManager`.
- Update `data/local/repository/LyricsRepository.kt` — `saveStoredLyrics(song, lyrics, provider)`
  (upserts `LyricsEntity`, evicts Downloaded cache) and `invalidateEmbeddedLyricsCache(songId)`.
- Update `ui/screen/lyrics/LyricsViewModel.kt` — takes `AiLyricsTranscriptionManager`; exposes
  AI state/pending/configured/events and message channel; delegates request/confirm/cancel/
  review edit/discard/save; collects manager events to refresh the current song after save and
  show saved/save-failed/busy/partial-file-write feedback.
- Update `ui/screen/lyrics/InlineLyrics.kt` — observes `aiLyricsMessage`; passes
  `lyricsViewModel`/`song` to `InlineLyricsContent`; hosts `AiLyricsReviewHost` only on the
  active layout (`(layout == Fullscreen) == playerViewModel.lyricsFullscreen`).
- Update `ui/screen/lyrics/InlineLyricsContent.kt` — takes `lyricsViewModel` and `song`;
  Empty branch delegates to `AiLyricsEmptyContent`.
- Update `ui/screen/lyrics/LyricsTopControls.kt` — collects AI states/configured; adds the
  Transcribe with AI / Cancel transcription overflow item under the Empty + configured +
  matching-song condition.
- Update `MainModule.kt` — passes `aiTranscriptionManager = get()` to `LyricsViewModel`.
- Update `res/values/strings.xml` — adds the `ai_lyrics_*` English strings near the lyrics
  strings (stages, errors, metered prompt, review sheet, overwrite, saved/file warning, Retry,
  Open settings, Busy, Transcribe/Cancel).

## AGENTS.md — update condensed Repository Code Map

Under `data/local/lyrics/` add:

`- data/local/lyrics/ai/ — AI lyrics foundation (settings, URL policy, Keystore credential store, upload preparer) plus the transcription flow: AiLyricsFormatter (TranscriptionResult to [mm:ss.xx] LRC with word-time segment splitting, proportional fallback, monotonic starts within song duration, non-speech/consecutive duplicate filtering, plain text for timestamp-less results, NoSpeech), AiLyricsTranscriptionManager (Koin singleton app-scoped single active job keyed by song id: Preparing/Uploading/Transcribing/Correcting stages with Cancel, metered confirmation + approximate size, configured state from prefs/credential listeners, per-song Running/Review/Error states kept until process death, review edit/discard, save as Downloaded lyrics provider "AI (model)" with overwrite confirmation and Downloaded source selection, optional file embed through AiLyricsFileEmbedder: Lyrics + TXXX:LYRICS_STATUS ToFix via MetadataWriter with read-back, genre untouched, permission requested by the sheet), and LyricsRepository.saveStoredLyrics/invalidateEmbeddedLyricsCache.`

Under `ui/ screen/lyrics/` add/modify:

`- ui/screen/lyrics/ai/ — AiLyricsEmptyContent (Transcribe with AI button only when configured + Empty + finished search; stages with Cancel; mapped errors with Retry/Open settings; No vocals detected) and AiLyricsReviewHost (metered confirmation modal, non-dismissible Aurora review sheet with editable text/disclaimer/Save/Discard/default-off file-write checkbox and MediaStore write permission request, overwrite confirmation); LyricsTopControls adds Transcribe/Cancel in the three-dots menu; InlineLyrics hosts the review sheet on the active layout; video corner show-lyrics gating unchanged.`

Under `data/remote/ai/` append: `TranscriptionClient transcribe() accepts optional onUploading/onUploadFinished callbacks for stage reporting.`

## docs/agents/domain.md

- If a new ADR is assigned to this brief, increment the count (`91 ADRs, ADR-001 through ADR-091`
  after ai-core-r11's ADR-090; adjust if ai-settings-r11 adds one first) and append:
  `ADR-091 documents the explicit AI transcription/review/save flow: an application-scoped single-job manager keyed by song id (no WorkManager/wakelock/polling), stage reporting with Cancel and metered confirmation, LRC conversion with word-time splitting and monotonic/speech filtering, plain lyrics for timestamp-less results, non-dismissible review sheet with in-memory persistence until process death, save as downloaded lyrics provider AI (<model>) with overwrite confirmation, and optional MetadataWriter embedding of lyrics + TXXX:LYRICS_STATUS ToFix with write permission and read-back verification; Room stays v12.`
  (If docs-sync prefers one cloud-AI ADR, fold this text into ADR-090 instead and keep the count
  unchanged.)

## Suggested ADR text (assign next free number; ADR-091 if ai-core-r11 ADR-090 is the only cloud-AI ADR)

```markdown
# ADR-091: AI Lyrics Transcription, Review and Save Flow

## Status

Accepted (run 11, 2026-12-27). Builds on ADR-090 (cloud AI lyrics foundation). Room stays v12.

## Context

Transcription is slow and may be billed per request, can produce hallucinated repeats or
non-speech annotations on silence, and providers differ on whether they return timestamps.
The result must be reviewed before it replaces a song's lyrics, must not be lost on rotation or
when the user leaves the lyrics screen, and must not block playback or run implicitly.

## Decision

- **Explicit, single, application-scoped job.** `AiLyricsTranscriptionManager` is a Koin
  singleton with an application IO scope. Only one request can run; a second tap cannot start
  a second paid request. State is kept per song id (Running/Review/Error) in memory, so the job
  and unreviewed results survive leaving the screen, switching songs, rotating and fullscreen
  changes until process death. No WorkManager, wakelock or polling. Cancel cancels the job and
  clears the upload temp files; metered networks require confirmation with an approximate
  upload size first.
- **Deterministic formatting.** `AiLyricsFormatter` turns timed results into `[mm:ss.xx]` LRC:
  long segments are split at sentence/word boundaries (42 chars / 7 s) using word timestamps
  when they match segment text, otherwise proportionally within the segment; starts are
  strictly monotonic centiseconds clamped to the song duration; empty, known non-speech
  annotations and consecutive duplicate lines are dropped. Results without timestamps become
  plain lyrics without invented timestamps; no speech yields "No vocals detected" and nothing
  is saved. Optional correction (when configured) maps corrected text back by line id and
  keeps timestamps; correction failures keep the transcription.
- **Review before saving.** The non-dismissible review sheet shows editable text, the AI
  disclaimer and Save/Discard. Save stores downloaded/stored lyrics with provider
  `AI (<model>)`, selects the Downloaded source so views refresh immediately, and asks before
  replacing any lyrics that appeared meanwhile. Optional default-off file write asks for
  MediaStore write permission and embeds lyrics plus `TXXX:LYRICS_STATUS = ToFix` through
  `MetadataWriter` with read-back verification (genre untouched); a file-only failure reports a
  warning after the stored lyrics are saved.
```

## Verification notes

- Touched Kotlin files formatted with `scripts/ktlint.ps1 format` (ktlint 1.8.0).
- Compile gates (shared one-slot gate, JDK 21, serial): `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` all green.
- No lint, assemble, emulator/device, or real AI provider call was run by this worker. No API
  keys were requested or used.
