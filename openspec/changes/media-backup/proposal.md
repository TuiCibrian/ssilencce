# media-backup (Run 8, S3)

## Why

Manual backups always include the profile avatar and never include the Run 8 UI
customizer preset, so a reset device restores the profile data without the photo
and loses the customized look. Large media files can also bloat an archive with
no warning to the user.

## What Changes

- Manual backup creation opens a Compose content picker. Two optional extras,
  both selected by default: **Profile photo** (`profile/avatar.jpg`, previously
  always written) and **UI customization + presets** (the validated
  `UiThemePreset` snapshot as `customization/ui_theme.json`).
- The extras are a closed, extensible enum; future per-song videos/GIFs or
  translations get a new entry and a provider, with no placeholder UI today.
- Restore gains a matching **UI customization + presets** content type. It
  parses and validates through the same codec/rules as **Import preset**, then
  applies the preset atomically. The existing **Profile** type keeps restoring
  the profile row and avatar, so old archives are unchanged.
- A single file-backed media entry larger than 20 MiB is skipped during backup
  creation and reported after the archive is written (manual toast/success
  message, scheduled-backup log). Non-media text entries are unaffected.
- No Room schema change; no new background work or polling.
