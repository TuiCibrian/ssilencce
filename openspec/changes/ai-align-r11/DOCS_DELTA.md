# ai-align-r11 DOCS_DELTA

## Published interfaces

- `data/local/lyrics/ai/AiLyricsAligner.kt`: pure off-main-thread alignment.
  `AiAlignedLine(text, startMs, needsReview)`, `AiAlignmentOutcome.Aligned(lines, matchedLines,
  totalLines)` / `NoTimestamps` / `NoMatch`, `AiLyricsAligner.plainLines(text)` and
  `AiLyricsAligner.align(plainLyrics, result: TranscriptionResult, songDurationMs): AiAlignmentOutcome`.
  Tokenization normalizes Unicode NFD (strips accents/combining marks, case folds, removes
  punctuation, splits CJK/kana/Thai/Lao/Khmer/Myanmar/Tibetan per character). Bounded caps:
  2000 lyric tokens (64 per line), 3000 word tokens; global DP over flattened lyric tokens vs word
  tokens (2-bit packed traceback, two score rows); words preferred, segment text with proportional
  token times used when only segments exist. A line is reliable when >=60% of its tokens matched
  (single-token lines need a 2+ character token). Fewer than half of the lines matching (or no
  timestamped tokens) returns `NoMatch`; text-only results return `NoTimestamps`. Unreliable runs
  are linearly interpolated between reliable neighbours (head from 0, tail to the song duration or
  2 s/line when duration is unknown) and flagged `needsReview`; all times are strictly increasing
  centiseconds (multiples of 10 ms) below the song duration when known. Line text/order are
  preserved (trimmed, blank lines dropped like `LrcTools.parseLines`).
- `data/local/lyrics/ai/AiLyricsAlignmentState.kt`: `AiRequestKind { Transcription, Alignment }`,
  `AiAlignmentOrigin { LyricsMenu, SyncEditor }`, `AiAlignmentFailure { NotConfigured, NoTimestamps,
  NoMatch, Provider(AiLyricsError) }`, `AiSongAlignmentState.Running(songId, stage, lyricsText,
  source, origin)` / `Review(songId, song, model, lyricsText, source, origin, lines, revision)` /
  `Error(songId, song, failure, lyricsText, source, origin, revision)`.
- `data/local/lyrics/ai/AiLyricsTranscriptionManager.kt`: adds `alignmentStates:
  StateFlow<Map<Long, AiSongAlignmentState>>`, `requestAlignment(song, lyricsText, source, origin,
  confirmedMetered = false)`, `consumeAlignmentReview(songId, revision)`,
  `dismissAlignmentError(songId)`. Reuses the one-active-job lock, `activeKind`, network status
  (Offline / metered confirmation), single active job, cancellation (also clears Running alignment
  state), stage callbacks (`AiTranscriptionStage.Aligning` added) and the `configured` state.
  `pendingMetered` entries now carry `kind` and pending alignment requests are remembered for
  `confirmMeteredTranscription()`; `AiLyricsTranscriptionEvent.Busy` carries `alignment: Boolean`.
  Running alignment calls `TranscriptionClient.transcribe(...)` (already requests verbose_json
  segment+word timestamps) and runs `AiLyricsAligner.align` on `Dispatchers.Default`.
- `ui/screen/lyrics/ai/AiMeteredConfirmationModal.kt`: shared `AiMeteredConfirmationModal(metered,
  onConfirm, onCancel)` used by `AiLyricsReviewHost` (transcription kind only) and the sync editor
  (alignment kind only).
- `ui/screen/lyrics/LyricsUiState.kt`: `LyricsUiState.Plain` gains `source: LyricsSource`
  (default `Downloaded`) populated by `LyricsViewModel` with the source the displayed plain lyrics
  came from (Embedded or Downloaded).
- `ui/screen/lyrics/LyricsViewModel.kt`: exposes `aiLyricsAlignmentStates`; adds
  `requestAiAlignment(song, lyrics, source, origin)`, `cancelAiAlignment(songId)`,
  `consumeAiAlignmentReview(songId, revision)`, `dismissAiAlignmentError(songId)`; Busy events with
  `alignment = true` show `ai_align_busy`.
- `ui/screen/lyrics/LyricsTopControls.kt`: three-dots menu item "Sync with AI" shown only when the
  current song has `LyricsUiState.Plain`, AI lyrics is configured (`aiConfigured`) and the song
  matches. Tapping requests alignment from the menu origin and opens the existing sync editor
  (`onSyncClick`, startInSync).
- `ui/screen/lyrics/LyricsSyncEditor.kt`: `SyncLineState.needsReview`, `SyncTapUndo.
  previousNeedsReview`, `LyricsSyncState.applyAligned(lyricsText, alignedLines)`; saved-state
  serialization adds the review flag (backward-tolerant restore); new parameters `aiConfigured`,
  `aiAlignmentState`, `preferredSource`, `onSaveDownloaded`, `onAiSyncClick`, `onAiCancelClick`,
  `onAiRetryClick`. Shows the "Sync with AI" button only when configured and all lines are
  unstamped; running stage + Cancel; typed error block + Retry; review count banner and per-row
  "Needs review" marker; stamp/shift clear the flag (undo restores it); save dialog offers
  Embedded, Downloaded (in-app) and .lrc file options with the source the lyrics came from first.
- `ui/screen/lyrics/LyricsEditorScreen.kt`: collects alignment/configured/metered flows, shows the
  alignment metered modal, syncs the editor source + plain text from `Running`/`Error` states,
  applies `Review` into `LyricsSyncState.applyAligned`, switches to Sync mode, consumes the review
  and shows `ai_align_done`; routes embedded/downloaded/file saves through
  `saveSyncedLyricsInSource`; shows `aiLyricsMessage` feedback.
- `ui/screen/lyrics/ai/AiLyricsText.kt`: adds `AiTranscriptionStage.labelRes()`,
  `AiAlignmentFailure.toUiText()`. `AiLyricsEmptyContent` uses the shared stage label mapping.
- `res/values/strings.xml`: `ai_align_sync_with_ai`, `ai_align_stage_aligning`,
  `ai_align_error_no_timestamps`, `ai_align_error_no_match`, `ai_align_done`,
  `ai_align_review_notice`, `ai_align_needs_review`, `ai_align_busy`,
  `lyrics_sync_save_downloaded`.

## Decisions

- "Sync with AI" from the three-dots menu starts the alignment request (origin `LyricsMenu`) and
  immediately opens the existing sync editor with `startInSync = true`. The same job manager keeps
  running/loaded states per song id, so the editor shows the running stages, metered confirmation,
  errors and applies the review result; leaving the editor while running does not cancel the job
  and a pending `Review` is reused instead of paying for a duplicate request.
- "Sync with AI" inside the sync editor (origin `SyncEditor`) aligns the sync editor's current
  plain text (`sourceContent`) against the selected source; it works for any source with plain
  lyrics but only while every line is unstamped (`lines.none { timestamp != null }`).
- Review stays in the existing sync editor: the result replaces the sync lines with the user's
  exact text/order plus timestamps; lines that were interpolated are marked `needsReview` and
  highlighted ("Needs review" badge + banner count) with the first flagged line selected; editing
  a line's time (stamp or shift) clears its flag. Saving offers the source the lyrics came from
  first; an in-app lyrics destination (Downloaded) was added to the sync save dialog so alignment
  of AI-transcribed plain lyrics can update that same source. No automatic save happens; the user
  saves from the existing sync editor Save button.
- Text-only provider results (`TranscriptionResult.hasTimestamps == false`, including after the
  verbose_json -> json retry) are rejected as `NoTimestamps` with an explanation that a
  timestamp-capable model is needed. Provider verbose_json answers with segments but no words
  still align using proportional tokens inside each segment.
- Metered confirmations carry `AiRequestKind`: the lyrics-screen review host only shows
  transcription confirmations and the sync editor shows alignment confirmations, avoiding
  duplicate modals when both screens are composed. No existing preference key was changed; no
  Room schema change, no new preference keys, no new dependencies.
- Alignment line reliability threshold is 60% of normalised tokens per line; fewer than half of the
  lines reliable rejects the whole result (`NoMatch`, nothing saved/loaded into the lines).
  Start times are forced to strictly increasing 10 ms centiseconds strictly below the song
  duration when the duration is known; if a pathological duration has fewer centisecond slots
  than lines they are clamped in range (non-decreasing) instead of escaping the duration.
- Defaults keep current behavior: with AI lyrics disabled/unconfigured no new menu entry, button or
  network request appears; ordinary sync editor users see only an extra optional Downloaded save
  option and no AI UI.
- No real provider was called and no API key was requested/used; verification limited to ktlint
  format and the three serial debug Kotlin compile gates.

## docs/FEATURES.md — add under `## 3. Lyrics`

- **Sync with AI for plain lyrics (all flavors, opt-in)** - When AI lyrics is configured and the
  current song has plain (unsynced) lyrics, a "Sync with AI" entry appears in the lyrics
  three-dots menu and a "Sync with AI" button in the lyrics sync editor (only while all lines are
  unstamped). It uploads the audio to the configured transcription provider requesting word
  timestamps, then locally (off the main thread, bounded token counts) aligns the user's own
  line text and order to the recognized words using case/accent/punctuation-normalized tokens and
  a global dynamic-programming alignment; only line start times are added. Lines without a
  reliable match (at least 60% matched tokens) are linearly interpolated between reliable
  neighbours and marked "Needs review" (badge, banner and first flagged line selected); times are
  strictly monotonic centiseconds within the song duration. If fewer than half of the lines match,
  the editor explains that the lyrics do not match the audio and nothing is saved; text-only
  provider answers explain that a timestamp-capable model is needed. Alignment reuses the
  transcription job manager's single-job/metered-confirmation/cancel pipeline and shows running
  stages with Cancel plus a Retry button on errors. The result opens in the existing sync editor
  so times can be adjusted (stamping/shifting clears the review flag) before saving to the source
  the plain lyrics came from (embedded, in-app/Downloaded lyrics now also offered by the sync save
  dialog, or .lrc file).

## docs/MISSING_FEATURES.md — no change

No Musicolet gap is closed by this feature (sync alignment for plain lyrics is an ssilencce-only
AI lyrics extension; existing local manual sync remains available).

## docs/CODE_MAP.md — add entries

- `data/local/lyrics/ai/AiLyricsAligner.kt` — pure bounded local alignment of plain lyric lines to
  transcription word/segment timestamps: normalized tokens (NFD accent stripping, case folding,
  punctuation removal, per-character CJK/kana/Thai/Lao/Khmer/Myanmar/Tibetan splitting), token caps
  (2000 lyric tokens/64 per line, 3000 word tokens), global DP with packed 2-bit traceback,
  reliable-line threshold (>=60%, single-token >=2 chars), linear interpolation of unreliable runs
  with `needsReview`, `NoMatch` under half matched, `NoTimestamps` for text-only results, strict
  increasing 10 ms centisecond starts below the song duration.
  - **Inputs:** plain lyrics text, `TranscriptionResult`, song duration ms.
  - **Outputs:** `AiAlignmentOutcome.Aligned(lines, matchedLines, totalLines)` / `NoTimestamps` /
    `NoMatch`. **Consumed by:** `AiLyricsTranscriptionManager.runAlignment`.
- `data/local/lyrics/ai/AiLyricsAlignmentState.kt` — alignment request/state models:
  `AiRequestKind`, `AiAlignmentOrigin`, `AiAlignmentFailure` (NotConfigured, NoTimestamps, NoMatch,
  Provider), `AiSongAlignmentState` (Running, Review, Error) carrying lyrics text, source, origin
  and revision.
  - **Consumed by:** `AiLyricsTranscriptionManager`, `LyricsViewModel`, `LyricsEditorScreen`,
    `LyricsSyncEditor`.
- `ui/screen/lyrics/ai/AiMeteredConfirmationModal.kt` — shared metered-network confirmation
  `AuroraModal` for AI requests with approximate upload size/unknown-size message.
  - **Consumed by:** `AiLyricsReviewHost` (transcription kind), `LyricsEditorScreen` (alignment
    kind).
- Update `data/local/lyrics/ai/AiLyricsTranscriptionManager.kt` — add `Aligning` stage,
  `alignmentStates`, `requestAlignment`, `consumeAlignmentReview`, `dismissAlignmentError`,
  single-job kind tracking (`activeKind`), alignment pending metered request,
  `AiMeteredUploadConfirmation.kind`, `Busy.alignment` and `runAlignment` (shared
  TranscriptionClient call, alignment on `Dispatchers.Default`, errors mapped to
  `AiAlignmentFailure`).
- Update `ui/screen/lyrics/LyricsUiState.kt` — `Plain(id, lyrics, source)` records the plain
  lyrics source.
- Update `ui/screen/lyrics/LyricsViewModel.kt` — plain source tracking in
  `getBestLyricsFromSources`, alignment flows/methods, alignment busy message.
- Update `ui/screen/lyrics/LyricsTopControls.kt` — "Sync with AI" three-dots item for configured AI
  and plain lyrics (starts alignment from `LyricsMenu` and opens the sync editor).
- Update `ui/screen/lyrics/LyricsSyncEditor.kt` — `SyncLineState.needsReview`, saver flag,
  `applyAligned`, AI sync button/running/error UI, review notice and row badge, stamp/shift flag
  clearing, source-aware save dialog with Downloaded option.
- Update `ui/screen/lyrics/LyricsEditorScreen.kt` — hosts alignment metered modal, syncs source/text
  from alignment state, applies alignment review into the sync editor and consumes it, saves
  synced lyrics to a chosen source (`saveSyncedLyricsInSource`), collects AI messages.
- Update `ui/screen/lyrics/ai/AiLyricsReviewHost.kt` — uses shared metered confirmation and only
  shows transcription-kind confirmations.
- Update `ui/screen/lyrics/ai/AiLyricsText.kt` — shared `AiTranscriptionStage.labelRes()` and
  `AiAlignmentFailure.toUiText()`.
- Update `ui/screen/lyrics/ai/AiLyricsEmptyContent.kt` — uses shared stage label mapping.
- Update `res/values/strings.xml` — English `ai_align_*` and `lyrics_sync_save_downloaded` strings.

## AGENTS.md — update condensed Repository Code Map

Under `data/local/lyrics/ai/` add:

`AiLyricsAligner (bounded normalized-token DP alignment of plain lyric lines to word/segment timestamps, reliable-line threshold, neighbor interpolation with review flags, NoMatch/NoTimestamps, strictly monotonic centisecond starts within duration), AiLyricsAlignmentState (AiSongAlignmentState Running/Review/Error, AiAlignmentFailure, AiAlignmentOrigin, AiRequestKind). AiLyricsTranscriptionManager also owns alignment requests: alignmentStates, requestAlignment/consumeAlignmentReview/dismissAlignmentError, shared single-job/metered confirmation/cancel, Aligning stage, runAlignment on Dispatchers.Default.`

Under `ui/ screen/lyrics/` add/modify:

`ui/screen/lyrics/ai/AiMeteredConfirmationModal.kt (shared metered-network modal for transcription and alignment). LyricsTopControls adds "Sync with AI" in the three-dots menu only when AI lyrics is configured and LyricsUiState.Plain is shown (tracks the plain lyrics source). LyricsSyncEditor adds needsReview flags/applyAligned, "Sync with AI" button only while configured and all lines are unstamped, running stage + Cancel, typed error + Retry, review banner/row badges, and a source-ordered save dialog with in-app/Downloaded lyrics. LyricsEditorScreen applies the alignment Review into the sync editor (source and plain text synced from manager state) and shows the alignment metered confirmation.`

## docs/agents/domain.md — exact edits

If ADR-090/091/092 from ai-core-r11, ai-settings-r11 and ai-align-r11 are applied, the count becomes
`93 ADRs, ADR-001 through ADR-093` (adjust for any docs-sync renumbering). Append to the ADR summary
paragraph:

`ADR-093 adds "Sync with AI" for plain lyrics: an explicit menu/sync-editor button (only when AI lyrics is configured and lyrics are plain) requests word timestamps on the shared AI job manager and aligns the user's unchanged text/order locally with a bounded normalized-token dynamic-programming algorithm, interpolating unreliable lines between reliable neighbours with review flags; fewer than half matched or text-only provider results are rejected with no save; the review opens in the existing sync editor and saves back to the source the lyrics came from; Room stays v12.`

## ADR text (next free number, ADR-093 assuming ADR-090/091/092 from earlier briefs)

```markdown
# ADR-093: AI Lyric Sync (Alignment in the Existing Sync Editor)

## Status

Accepted (run 11, explicit user request, 2026-12-27). Related: ADR-006 (Koin), ADR-020 (Ktor),
ADR-083 (Aurora modal/sheet pair), ADR-090/091/092 (cloud AI lyrics foundation/settings/
transcription). Room stays v12.

## Context

Users who already have plain lyrics want timestamps without retyping or manually stamping every
line. Cloud transcription models can return word timestamps, but their recognized words may differ
from the user's text; the user's words and line order must never be rewritten, only times added.
Review must happen in an editor where times can be corrected before saving to the original lyrics
source.

## Decision

- **Explicit entry only for plain lyrics.** "Sync with AI" appears in the lyrics three-dots menu
  only when AI lyrics is configured and `LyricsUiState.Plain` is shown (which now tracks its
  source), and in the existing sync editor only while all lines are unstamped. Tapping it starts an
  alignment job on the shared `AiLyricsTranscriptionManager` (single job, metered confirmation,
  cancel, stages, `configured` state) and opens the existing sync editor.
- **Bounded local alignment, original text preserved.** `AiLyricsAligner` runs off the main thread
  (`Dispatchers.Default`), normalizes tokens (NFD accent stripping, case folding, punctuation
  removal, per-character CJK/kana/Thai/Lao/Khmer/Myanmar/Tibetan splitting), caps tokens, runs a
  global dynamic-programming alignment against recognized words (or proportional segment tokens
  when only segments exist), marks lines with >=60% matched tokens reliable and anchors them on the
  first matched word start. Unreliable runs are linearly interpolated between reliable neighbours
  (song boundaries at ends) and flagged `needsReview`; all starts are strictly increasing
  centiseconds below the song duration. `NoTimestamps` rejects text-only answers with a
  timestamp-capable-model explanation; fewer than half reliable lines returns `NoMatch` (lyrics do
  not match the audio) and loads/saves nothing.
- **Review and save in the sync editor.** The `Review` result populates `LyricsSyncState` lines
  with times and review flags (badge/banner, first flagged line selected; stamp/shift clears the
  flag); the source selector switches to the plain lyrics source and the sync save dialog lists
  that source first (including in-app/Downloaded lyrics, newly available in the sync save dialog).
  No automatic save occurs. Alignment states live in memory keyed by song id until the editor
  consumes the review; no Room change, no new preference keys, no new dependencies.
- **Shared confirmation.** Metered upload confirmation carries the request kind so the lyrics
  host shows transcription confirmations and the sync editor shows alignment confirmations without
  duplicate modals.

## Consequences

- Users with plain lyrics get fully editable synced timestamps from one explicit paid request;
  text-only models fail with a clear explanation instead of inventing timestamps.
- Alignment is deterministic, bounded in time/memory, and independent from provider-specific
  formatting; failures leave lyrics unchanged.
```
