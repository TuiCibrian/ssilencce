# fixer-restore-feedback-r13

## Why

QA finding C3.8 (emulator-qa-backup-r13): when a restore fails after Settings were
already applied, `BackupHelper.restoreBackup` reports `settingsRestored = true`, the
Settings fragment recreates the activity, and the failure message shown on the old
activity is discarded. The user sees no error and believes the restore succeeded.
The same recreate path also drops the success and no-space/partial messages, and the
generic failure text had broken English ("Couldn't not restore data").

## What Changes

- `BackupHelper.restoreBackup` returns a `RestoreBackupResult` (message resource +
  whether the UI must be recreated) instead of showing feedback itself and returning
  a bare recreate flag. Restore behavior, bounds, atomicity and rollback are unchanged.
- `PreferencesScreenFragment` keeps the activity recreate when settings, UI
  customization or artist images were applied, stores the result message as pending
  feedback, and shows it once on the recreated screen's next resume. Without a
  recreate it shows the message immediately. Later rotations do not repeat it.
- Failure and partial restore texts state that part of the data may already be
  restored and the file may be damaged or incomplete; full success still shows only
  the success message.
- English strings are fixed/updated in `values/strings.xml`; neutral Spanish is
  updated/added in `values-es/strings.xml`. Regional Spanish files stay byte-identical.
