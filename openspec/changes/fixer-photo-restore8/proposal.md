# Proposal: Independent Profile photo restore type

## Why

The media-backup restore picker grouped `profile/avatar.jpg` into the existing Profile
content type. BACKLOG media-backup item 2 requires restore types matching the backup
checkboxes, so restoring the profile identity and restoring its avatar must be
independently selectable.

## What Changes

- Classify `profile/avatar.jpg` as `RestoreEntryKind.ProfilePhoto`; keep
  `profile/user_profile.json` as `RestoreEntryKind.Profile`.
- Add `BackupContent.ProfilePhoto` so the restore picker lists **Profile** and
  **Profile photo** separately, reusing the existing English "Profile photo" label.
- Dispatch the avatar entry through `UserProfileStore.restoreAvatar` with its existing
  2 MiB/512 px validation, and keep identity restore through `restoreProfile`.
- Keep the exact run-7b ZIP paths, UI customization validation and old-archive
  compatibility unchanged; selecting both profile rows restores both entries.
