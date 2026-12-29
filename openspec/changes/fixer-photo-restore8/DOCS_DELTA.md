# DOCS_DELTA — fixer-photo-restore8

This conformance fix only splits the media-backup restore type for the profile avatar.
The exact docs changes are recorded in the updated
`openspec/changes/media-backup/DOCS_DELTA.md`:

- `docs/FEATURES.md` backup/restore bullet: fourteen content types, with **Profile**
  (identity) and **Profile photo** (`profile/avatar.jpg`) listed separately and
  independently selectable.
- `docs/CODE_MAP.md`: `RestoreSummary` recognizes `ProfilePhoto`;
  `BackupArchivePolicy` classifies `profile/avatar.jpg` as `ProfilePhoto` while the
  profile row stays `Profile`; `BackupHelper` dispatches the two restores separately.
- `docs/MISSING_FEATURES.md`: no change; this was not listed as a gap.
- No ADR: this is restore entry classification and picker wiring only.

## Decisions

- **Profile identity and Profile photo are independent restore types**, matching the
  manual-backup checkboxes. Selecting one no longer restores the other.
- **Exact archive paths are unchanged.** Old run-7b archives restore both entries when
  both picker rows are selected; selecting either row restores only that entry.
- **UI customization validation is unchanged** (same codec/rules as Import preset), and
  profile identity restoration remains through `restoreProfile`.
