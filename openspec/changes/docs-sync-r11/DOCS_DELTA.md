# docs-sync-r11 DOCS_DELTA

## Applied to maintained docs

- `docs/FEATURES.md` — added under `## 3. Lyrics`: **Cloud AI lyrics foundation**, **AI lyrics
  settings**, **AI transcription, review and save**, **Sync with AI for plain lyrics** (updated
  to the merged source: `CorrectionClient` sends neither `temperature` nor `response_format`,
  Claude correction preset, `AiConnectionTester` free `GET {base}/models` test, per-host
  role-tagged consent, single-job manager with alignment, source-aware sync save dialog).
- `docs/CODE_MAP.md` — added `### 2026-12 run11 additions and updates` covering 22 new files
  (`data/local/lyrics/ai/*`, `data/remote/ai/*`, `ui/screen/lyrics/ai/*`), updated existing
  entries (`MainModule`, `Preferences`, `BackupHelper`/`BackupArchivePolicy`, `LyricsRepository`,
  `LyricsUiState`, `LyricsViewModel`, `LyricsTopControls`, `LyricsSyncEditor`,
  `LyricsEditorScreen`, `InlineLyrics`/`InlineLyricsContent`, `PreferencesScreenFragment`,
  `graph_settings.xml`, `preferences_screen_lyrics.xml`, strings, `backup_descriptor.xml`,
  `data_extraction_rules.xml`), merge/decisions and verification notes.
- `AGENTS.md` — added condensed code-map bullets for `data/remote/ai/` and
  `data/local/lyrics/ai/`, AI lyrics preferences/consent keys in `util/Preferences.kt`, AI
  credentials exclusion in BackupHelper, `aiLyricsKoinModule`/`LyricsViewModel` wiring in
  `MainModule.kt`, `ui/screen/lyrics/ai/` (settings, empty content, review host, metered modal,
  text mapping, sync editor/top-controls/editor updates), strings/navigation/preferences XML,
  and updated ADR range to ADR-090.
- `docs/agents/domain.md` — `89 ADRs, ADR-001 through ADR-089` → `90 ADRs, ADR-001 through
  ADR-090`; appended consolidated ADR-090 summary paragraph.
- `docs/MISSING_FEATURES.md` — no change (all four run-11 deltas say no listed gap closes).
- New ADR: `docs/architecture/ADR-090-cloud-ai-lyrics.md` (single consolidated ADR).

## Decisions

- **One new ADR instead of four.** `ai-core-r11` proposed ADR-090, `ai-settings-r11` proposed
  ADR-091, `ai-transcribe-r11` proposed ADR-091/092 and `ai-align-r11` proposed ADR-093. The
  docs-sync brief requires exactly one new ADR (next free number), and the transcription delta
  explicitly allowed folding into one ADR; all decisions are consolidated into
  `ADR-090-cloud-ai-lyrics.md`. ADR count: 90.
- **Merge-resolved wording.** `merger-settings-r11` reconciliation applied: `CorrectionClient`
  sends only `model` + `messages` (no `temperature`/`response_format`); `AiLyricsModule`
  registers all eight bindings including `AiConnectionTester` and
  `AiLyricsTranscriptionManager`; duplicate `ai_lyrics_error_*` English keys share one definition
  and the no-seconds rate-limit case uses `ai_lyrics_error_rate_limited_no_wait`.
- **Claims checked against source** in the integrated tree (see tasks.md file list). No POCO,
  emulator or real-provider validation is claimed; worker-reported compile receipts are recorded
  as inherited, not re-run by this docs-only pass. Docs pass ran no Gradle, device or provider
  calls.
- **`progress-refresh-r11` coverage (verified, no maintained docs change):** read its
  `DOCS_DELTA.md` and checked the integrated source read-only at
  `C:/Users/geode/Documents/Repos/ssilencce-wt/_integration11/app/src/main/java/com/ssilencce/ui/screen/player/PlayerViewModel.kt`.
  `setMediaController` now always assigns `_progressFlow.value = mediaController.contentPosition`
  and `_durationFlow.value = mediaController.contentDuration` on controller connection (lines
  425-430); `MediaController.contentDuration` keeps `C.TIME_UNSET` for empty timeline/unknown
  duration and `contentPosition` returns the controller snapshot, so existing semantics hold.
  `ProgressObserver` still starts/stops only with `onSetIsPlaying` (no timers/polling added),
  `setMediaController(null)` disconnect still publishes nothing, and
  `LockScreenPlayerActivity` uses the same `PlayerViewModel.setMediaController`. This is a
  small paused-controller stale-progress bug fix with no new feature, file, preference or
  architecture decision, so `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, `docs/CODE_MAP.md`,
  `AGENTS.md`, `docs/agents/domain.md` and ADRs need no change. The source patch was not applied
  to this docs worktree.
