# DOCS_DELTA — merger-insights8

This integration merge resolves the single `profile-insights` conflict in
`util/BackupHelper.kt` against the integrated `media-backup` (plus
`fixer-photo-restore8`) backup/restore code.

## Docs consequence

The `media-backup` and `profile-insights` deltas both remain valid and compose:

- `docs/FEATURES.md` backup/restore: the manual-backup picker, the 20 MiB media
  guard, the UI customization entry, and the independent **Profile** /
  **Profile photo** restore types are unchanged.
- `docs/FEATURES.md` profile insights: backups carry the full favorite-lyric list;
  older archives fall back to the single pinned columns.
- `docs/CODE_MAP.md` `util/BackupHelper.kt`: `getProfileZipItems(includeAvatar)` keeps
  the `BackupExtra.ProfilePhoto` gate and `media = true`, and now writes the profile
  entry with `favoriteLyrics = userProfileStore.favoriteLyrics()`.
- No ADR and no other production doc change: both feature deltas are applied by the
  docs agent as written.

## Decisions

- **Avatar stays optional and media-bounded; identity is always written.** The merged
  function preserves media-backup's `includeAvatar` switch and media flag for the
  20 MiB guard while adding the insights full favorite-lyric list to the always-written
  `profile/user_profile.json`.
- **Restore independence is unchanged.** `RestoreEntryKind.Profile` restores the
  identity row and lyric list through `UserProfileStore.restoreProfile`;
  `RestoreEntryKind.ProfilePhoto` separately restores `profile/avatar.jpg`;
  selecting one does not restore the other.
- **Backward compatibility:** `UserProfileBackupEntry.favoriteLyrics` defaults to an
  empty list; `restoredFavoriteLyrics` prefers that list and falls back to the single
  `favoriteLyric`/`favoriteLyricTitle`/`favoriteLyricArtist` columns, so old archives
  restore exactly as before.
