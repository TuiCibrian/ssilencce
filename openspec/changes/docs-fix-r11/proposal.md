# docs-fix-r11 - Docs follow-up for fixer-review-r11

## Why

`fixer-review-r11` resolved review findings H1 (debug QA mock-server cleartext), M1
(key-status lookup/decryption on Main) and M2 (test connection response reads/parsing on Main)
and proposed exact docs wording in its `DOCS_DELTA.md`. The maintained docs still describe the
pre-fix behavior for those three areas.

## What Changes

- Verify the `fixer-review-r11` claims against the current source (debug manifest/resource,
  `AiConnectionTester`, `AiLyricsSettingsController`, `AiUrlPolicy`, `AiHttpClient`).
- Apply only the justified deltas to `docs/architecture/ADR-090-cloud-ai-lyrics.md`,
  `docs/CODE_MAP.md`, `docs/FEATURES.md`, `AGENTS.md` and `docs/agents/domain.md`.
- No new ADR, no `docs/MISSING_FEATURES.md` change, no app source/resources/build/config edits,
  no version/tests/README/metadata, no Gradle, no devices or provider calls.
- All existing progress-refresh and run-11 AI docs stay intact.
