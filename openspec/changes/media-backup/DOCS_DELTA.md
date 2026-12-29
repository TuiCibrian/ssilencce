# DOCS_DELTA — media-backup (Run 8, S3)

## docs/FEATURES.md

In `## 9. UI, Themes & System`, inside the existing **Backup/restore** bullet:

- Replace "restore is selective (a picker over all twelve content types — Settings,
  Playlists, Favorites, Play counts, Queues, Per-file settings, Per-song speed and pitch,
  Now Playing background colors, Profile, Synced lyrics, Song notes & bookmarks and
  Artist images — nothing preselected)" with "restore is selective (a picker over all
  fourteen content types — Settings, Playlists, Favorites, Play counts, Queues, Per-file
  settings, Per-song speed and pitch, Now Playing background colors, Profile,
  Profile photo, UI customization + presets, Synced lyrics, Song notes & bookmarks and
  Artist images — nothing preselected)".
- Replace "The local profile is written as `profile/user_profile.json` plus
  `profile/avatar.jpg` (only when a profile row exists); restore accepts either entry
  independently, validates the avatar as a bounded (≤2 MiB) ≤512 px image, and tolerates
  archives without profile entries." with "Manual backup opens a Compose content picker
  with two optional entries, both on by default: **Profile photo**
  (`profile/avatar.jpg`, previously always written) and **UI customization + presets**
  (`customization/ui_theme.json`, the same validated `UiThemePreset` used by Customize UI
  export). The profile row stays `profile/user_profile.json` and is always included; a
  backup with both options off contains neither the avatar nor the customization JSON.
  The optional list is an extensible enum, so future per-song videos/GIFs or translations
  can be added without placeholder UI. Restore exposes **Profile**
  (`profile/user_profile.json`, identity) and **Profile photo** (`profile/avatar.jpg`) as
  separate, independently selectable types, so either can be restored without the other;
  it validates the avatar as a bounded (≤2 MiB) ≤512 px image and tolerates archives
  without profile entries. Restoring **UI customization + presets** parses and validates through
  the same codec/rules as Import preset and applies the preset atomically; old archives
  without the entry restore unchanged. Any single file-backed media entry larger than
  20 MiB is skipped while writing and reported (manual success message/toast; scheduled
  backups log it); text entries are not subject to the media cap."

## docs/CODE_MAP.md

Add entries (paths relative to `app/src/main/java/com/ssilencce/`):

- `core/model/theme/UiThemePresetCodec.kt` — shared JSON codec for the Customize UI
  preset (pretty, defaults-encoded, unknown keys ignored): `encode`, `read` returning
  `Valid`/`Invalid`/`Unreadable`; validates the whole preset before either Import preset
  or backup restore applies it.
- `util/backup/BackupExtras.kt` — closed, extensible enum of optional manual-backup
  extras: `ProfilePhoto` and `UiCustomization`, each with title/summary resources and
  `includedByDefault = true`; the backup dialog and `BackupHelper` iterate its entries.
- `ui/screen/settings/backup/BackupOptionsDialogFragment.kt` — Compose manual-backup
  content picker with a checkbox per `BackupExtra`, Cancel/Create backup actions and a
  FragmentResult of the selected extra names; checked state survives recreation.

Update these existing entries:

- `util/BackupHelper.kt` — `createBackupFile` accepts the selected `BackupExtra` set
  (default all) and splits the optional avatar from the always-written profile row; adds
  `customization/ui_theme.json` through `UiThemePresetCodec`; `ZipItem.media` marks
  file-backed media so any single media file over 20 MiB is skipped and returned in
  `BackupCreationResult.Success.skippedMediaFiles`; restores the new
  `RestoreEntryKind.UiCustomization` through the shared preset validation and
  `Preferences.saveUiThemePreset`, restores the avatar through the independent
  `RestoreEntryKind.ProfilePhoto` classification while the profile row stays
  `RestoreEntryKind.Profile`, returns `true` for recreation after either settings or
  UI customization import; backup/restore paths, limits and archive compatibility are
  otherwise unchanged.
- `util/backup/BackupArchivePolicy.kt` — adds `CUSTOMIZATION_PATH`/`CUSTOMIZATION_PRESET_FILE`
  and classifies the exact `customization/ui_theme.json` entry as
  `RestoreEntryKind.UiCustomization`, `profile/user_profile.json` as
  `RestoreEntryKind.Profile` and `profile/avatar.jpg` as `RestoreEntryKind.ProfilePhoto`
  (exact paths, no prefixes accepted).
- `util/RestoreSummary.kt` — adds the `UiCustomization` and `ProfilePhoto` recognized
  entry kinds.
- `util/backup/ScheduledBackupWorker.kt` — scheduled backups keep all extras (legacy
  avatar behavior plus the UI preset) and log skipped oversized media; success handling
  matches the data-class result.
- `ui/screen/settings/PreferencesScreenFragment.kt` — the Backup app data row opens the
  content picker; the fragment remembers the selected extras across recreation, passes
  them to `createBackupFile`, and shows the skipped-media warning on success.
- `ui/screen/settings/customizer/UiCustomizerFragment.kt` — export/import now delegate to
  `UiThemePresetCodec` (same messages and SAF behavior).

## docs/MISSING_FEATURES.md

In `## 18. Backup & restore`, update the "ssilencce:" bullet to append: " The local
profile row and optional photo, plus the UI customization preset, are included; manual
backup offers per-extra checkboxes and skips/reports single media files over 20 MiB."
No gap is removed: this section did not list the avatar or UI preset as missing.

## docs/architecture/ADR

No ADR: the backup layout is incremental (same ZIP, new `customization/` entry and restore
kind), there is no new storage system, and Room is unchanged.

## Decisions

- **Profile photo is an independent restore type matching the backup checkbox.** The
  restore picker lists **Profile** (`profile/user_profile.json`) and **Profile photo**
  (`profile/avatar.jpg`) separately, so identity and avatar can be restored independently.
  Exact run-7b ZIP paths are unchanged: old archives restore both entries when both rows
  are selected, and selecting one restores only that entry.
- **UI customization remains a separate restore type** because it is a new archive entry
  and can be restored without touching the profile.
- **Settings still contains the UI preference keys.** The optional UI customization entry
  controls the dedicated preset JSON only; the always-included Settings XML is unchanged,
  exactly as before run 8. The customization entry is written after `prefs/` so, when both
  are selected, the validated preset is applied last and wins.
- **20 MiB guard applies only to `ZipItem.media`** (profile avatar, custom artist images),
  not to text/JSON/XML entries. The only report path for scheduled backups is the worker
  log; manual backups show a success-with-skipped message.
- **Defaults keep today's behavior**: profile photo is still written by default and
  scheduled backups include every extra; UI customization defaults on as the brief
  requires.
