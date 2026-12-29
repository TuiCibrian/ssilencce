# docs-sync-r11 tasks

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`, all five run-11
      `DOCS_DELTA.md` records (`ai-core-r11`, `ai-transcribe-r11`, `ai-settings-r11`,
      `ai-align-r11`, `merger-settings-r11`), the maintained docs and the current integrated
      source.
- [x] Verify DOCS_DELTA claims against source: `AiUrlPolicy`, `AiLyricsSettings`,
      `AiCredentialStore`, `AudioUploadPreparer`, `AiLyricsFormatter`, `AiLyricsFileEmbedder`,
      `AiLyricsAligner`, `AiLyricsAlignmentState`, `AiLyricsTranscriptionManager`,
      `AiLyricsError`, `AiHttpClient`, `TranscriptionClient`, `CorrectionClient`,
      `AiConnectionTester`, `AiLyricsModule`, `MainModule`, `Preferences`,
      `BackupHelper`/`BackupArchivePolicy`, `LyricsRepository`, `LyricsViewModel`,
      `LyricsUiState`, `LyricsTopControls`, `LyricsSyncEditor`, `LyricsEditorScreen`,
      `InlineLyrics*`, `PreferencesScreenFragment`, `ui/screen/lyrics/ai/*`, navigation/
      preferences/backup XML and English strings.
- [x] Update `docs/FEATURES.md` section 3 (Lyrics) with four run-11 bullets.
- [x] Update `docs/CODE_MAP.md` with the `2026-12 run11 additions and updates` section (new
      files, updated entries, decisions/merge resolutions and verification).
- [x] Update `AGENTS.md` condensed Repository Code Map and ADR range.
- [x] Update `docs/agents/domain.md` (90 ADRs through ADR-090 and consolidated ADR summary).
- [x] Add one consolidated ADR: `docs/architecture/ADR-090-cloud-ai-lyrics.md`; fold the worker
      deltas' proposed ADR-091/092/093 into it per the brief's one-new-ADR requirement.
- [x] Confirm `docs/MISSING_FEATURES.md` needs no change (all four deltas say no change).
- [x] Cover `progress-refresh-r11` (paused controller progress refresh fix): read its
      `DOCS_DELTA.md` and verified the integrated source at
      `_integration11/.../ui/screen/player/PlayerViewModel.kt` (read-only):
      `setMediaController` publishes `contentPosition`/`contentDuration` on connect
      (lines 425-430; `C.TIME_UNSET` preserved for empty timeline/unknown duration), the
      progress observer still runs only while playing (`onSetIsPlaying`), and
      `LockScreenPlayerActivity` shares the fix. Confirmed the report's judgment: no
      maintained docs change needed (small bug fix, no new feature/file/preference/ADR).
      Recorded in `DOCS_DELTA.md`; no source patch applied to this docs worktree.
- [x] One focused docs diff self-review (only maintained docs + new ADR; no source, resource,
      config, version, test, README, metadata, contributor or locale edits; no Gradle/device).
