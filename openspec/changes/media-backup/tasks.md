# media-backup tasks

- [x] Add the `BackupExtra` extensible list (profile photo, UI customization),
      both included by default.
- [x] Split optional profile avatar from always-included profile data and write
      the UI theme preset JSON through a shared codec.
- [x] Add a Compose backup-content dialog with checkboxes and pass the selection
      to `BackupHelper.createBackupFile`.
- [x] Add the matching restore content type, archive policy entry and selective
      apply through `UiThemePreset.validate()` + `saveUiThemePreset`.
- [x] Skip and report any single file-backed media entry larger than 20 MiB.
- [x] Keep old archives and scheduled backups working unchanged.
- [x] Add English strings only in `values/strings.xml`; write DOCS_DELTA; run the
      compile gate.
