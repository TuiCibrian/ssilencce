# docs-final-r13

## Why

Run-13 follow-up fixes landed after the initial `docs-sync-r13` pass and the archived
`DOCS_DELTA.md` reports from `fixer-restore-feedback-r13`, `es-qa-fix-r13` and
`fixer-review-r13` are not yet reflected in the maintained documentation.

## What Changes

- Update `docs/CODE_MAP.md` for `BackupHelper.restoreBackup` returning
  `RestoreBackupResult(messageRes, requiresRecreate)` and `PreferencesScreenFragment` showing
  the restore feedback exactly once after any Settings activity recreation (no replay on later
  rotations), the rewritten restore outcome strings, and the actual `values-es` resource count
  and wording fixes.
- Update `docs/CODE_MAP.md` source/resource entries for the `es-qa-fix-r13` layout and
  accessibility-label changes (`AuroraHeaderScroll`, `AuroraRows`, `AuroraHomeActions`,
  `SleepTimerScreen`, `AboutScreen`, `ProfileSettingsCard`, `ProfileScreen`,
  `ImageEditorScreen`, `res/layout`, `res/values-es`).
- Update the `Backup/restore` bullet in `docs/FEATURES.md` with the deferred, one-shot restore
  feedback behavior and honest failure/partial/no-space wording.
- Leave `docs/MISSING_FEATURES.md`, `AGENTS.md`, `docs/agents/domain.md` and the ADRs unchanged
  (the follow-up deltas require no changes; no new ADR is needed).
- Record the docs-only outcome in `openspec/changes/docs-final-r13/DOCS_DELTA.md`.

No source, resource, build, version, dependency, schema, test or device changes.
