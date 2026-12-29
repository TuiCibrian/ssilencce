# docs-sync-r11 - Run 11 AI lyrics documentation sync

## Why

Run 11 added opt-in cloud AI lyrics across all flavors (`ai-core-r11`, `ai-transcribe-r11`,
`ai-settings-r11`, `ai-align-r11`, merged by `merger-settings-r11`). The maintained docs still
describe the pre-run-11 lyrics/ads-only state and the ADR count remains 89. The scope addition
`progress-refresh-r11` (paused controller progress refresh fix) was reviewed against the
integrated source and its `DOCS_DELTA.md`; it needs no maintained docs change.

## What Changes

- Update `docs/FEATURES.md` section 3 (Lyrics) with the cloud AI lyrics foundation, AI lyrics
  settings/consent/key handling, explicit transcription/review/save flow and Sync with AI
  alignment for plain lyrics.
- Update `docs/CODE_MAP.md` with a `2026-12 run11 additions and updates` section: new
  `data/local/lyrics/ai/`, `data/remote/ai/` and `ui/screen/lyrics/ai/` files, updated
  `MainModule`, `Preferences`, `BackupHelper`/`BackupArchivePolicy`, `LyricsRepository`,
  `LyricsViewModel`/`LyricsUiState`/`LyricsTopControls`/`LyricsSyncEditor`/`LyricsEditorScreen`/
  `InlineLyrics*`, `PreferencesScreenFragment`, navigation/preferences/backup XML and strings.
- Update `AGENTS.md` condensed Repository Code Map (data/local/lyrics/ai, data/remote/ai, AI
  lyrics preferences/consent keys, backup credential exclusion, MainModule wiring, lyrics/ai UI,
  strings/navigation/preferences XML) and the ADR range reference (`ADR-001 through ADR-090`).
- Update `docs/agents/domain.md`: ADR count 90 (`ADR-001 through ADR-090`) and append the
  consolidated ADR-090 summary paragraph.
- Add one new ADR, `docs/architecture/ADR-090-cloud-ai-lyrics.md`, consolidating the four run-11
  deltas' proposed ADR-090/091/092/093 per the docs-sync brief's "one new ADR (next free number)".
- Cover `progress-refresh-r11` in the openspec delta: verified against the integrated source
  (paused controller connection now publishes contentPosition/contentDuration; progress observer
  still runs only while playing) and confirmed no maintained docs change is needed.
- Record `docs/MISSING_FEATURES.md`: no change (AI lyrics is an ssilencce-only feature, not a
  Musicolet gap; as stated by all four briefs).
- No source, resource, configuration, version, test, README, metadata, contributor or
  translated-string edits; no Gradle, device or real-provider calls by this docs-only role.
