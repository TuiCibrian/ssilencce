# DOCS_DELTA — fixer-restore-feedback-r13

## docs/CODE_MAP.md

- In the `util/BackupHelper.kt` entry (Responsibilities), replace:
  `A successful settings import returns \`true\` to trigger Settings UI recreation.`
  with:
  `A successful settings import marks the restore result for Settings UI recreation.`

- In the same `util/BackupHelper.kt` entry (Outputs), replace:
  `\`BackupCreationResult\` with skipped-media list; legacy toast messages; restore summary.`
  with:
  `\`BackupCreationResult\` with skipped-media list; \`RestoreBackupResult\` (feedback message resource plus requires-recreate flag) and restore summary.`

- In the `util/BackupHelper.kt` run-7/8 section (near the `restoreBackup` notes), replace:
  `after any successful ArtistImages entry \`customArtistImageManager.onArtistImagesRestored()\` bumps signatures and emits change, and \`restoreBackup\` returns true when artist images were restored so the Settings flow recreates the UI.`
  with:
  `after any successful ArtistImages entry \`customArtistImageManager.onArtistImagesRestored()\` bumps signatures and emits change, and \`restoreBackup\` returns a \`RestoreBackupResult\` whose \`messageRes\` carries the result feedback and whose \`requiresRecreate\` is true when settings, UI customization or artist images were restored so the Settings flow recreates the UI and shows the message after the recreate.`

- Append to the `util/BackupHelper.kt` run-7/8 section:
  `Run 13 (fixer-restore-feedback-r13): \`restoreBackup\` no longer shows feedback itself; it returns \`RestoreBackupResult(messageRes, requiresRecreate)\` for every outcome (success/partial/nothing/failure/no-space) so the Settings flow can defer the message across its activity recreate.`

- In the `ui/screen/settings/PreferencesScreenFragment.kt` Notes, after the sentence ending `cannot call \`requireActivity()\` after teardown (ADR-047).`, add:
  `Run 13: a restore result that requires recreation stores its \`messageRes\` in a process-level pending feedback holder, recreates the activity, and the recreated screen consumes the pending message once on \`onResume\` (posted to the main looper so \`AuroraFeedback\` attaches to the resumed activity); a result that needs no recreate shows its message immediately. Failure, partial, nothing-restored and no-space feedback therefore stays visible after the recreate and does not repeat on later rotations; the success message survives the recreate too.`

- In the `res/values` strings entry Notes (next to the Run 13 strings note), append:
  `fixer-restore-feedback-r13 rewrites \`could_not_restore_data\` (fixing "Couldn't not restore data"), \`restore_failed_no_space\`, \`restore_nothing_restored\` and \`restore_partial_success\` to state that part of the data may already be restored and the file may be damaged or incomplete; \`values-es/strings.xml\` has matching neutral Spanish (including \`could_not_restore_data\`, added there) while \`values-es-rES\` and \`values-es-rUS\` stay byte-identical.`

## docs/FEATURES.md

- Append to the **Backup/restore** bullet:
  `A restore that fails, is partial or runs out of space after some data was already applied (including settings, UI customization or artist images that require recreating Settings) still shows its result message once on the recreated Settings screen; the failure/partial message warns that part of the data may already be restored and the file may be damaged or incomplete, a full success shows only the success message, and later rotations do not repeat the message.`

## docs/MISSING_FEATURES.md

No changes.

## AGENTS.md / docs/agents/domain.md

No changes. No ADR needed (no architectural decision; existing Settings recreate and AuroraFeedback host are reused).

## Decisions

- Kept the existing activity recreate for restored settings, UI customization and artist images, and carried the result message across it with a process-level one-shot pending holder consumed on the recreated fragment's `onResume`. The holder is outside saved instance state so rotations after consumption never repeat the message.
- Updated the existing restore outcome/failure strings instead of adding parallel keys; regional Spanish files stay untouched per the brief, so their older `could_not_restore_data` translation still wins on `es-ES`/`es-US` devices, neutral Spanish uses the new `values-es` text, and other locales keep their existing translations or fall back to the new English text.
- No restore logic, bounds, atomicity, rollback, progress/cancel UI, Room schema, dependencies or version were changed.
