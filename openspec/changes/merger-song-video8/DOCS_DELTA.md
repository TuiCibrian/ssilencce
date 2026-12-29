# DOCS_DELTA - merger-song-video8

This integration merge applies `song-video` on top of the compile-green run-8
integration (`media-backup` + `fixer-photo-restore8`, `lyrics-translate`,
`lyrics-sync` and `profile-insights`). It resolves the three
overlapping backup files and composes the docs deltas; no production docs are
edited here.

## Final backup/restore text (docs/FEATURES.md, section 9)

The media-backup, lyrics-translate and song-video deltas must be applied as one
composition, not as separate "count" replacements. Final restore picker:
**sixteen content types** - Settings, Playlists, Favorites, Play counts, Queues,
Per-file settings, Per-song speed and pitch, Now Playing background colors,
Profile, Profile photo, UI customization + presets, Synced lyrics, Lyrics
translations, Song notes & bookmarks, Song videos and Artist images - nothing
preselected.

Manual backup offers **four optional entries**: **Profile photo** (on),
**UI customization + presets** (on), **Lyrics translations** (on) and
**Song videos** (off). The profile row stays always included. The song-video
entry writes `songVideos/<songId>.<mp4|webm|gif>` and the existing 20 MiB
per-media guard skips/reports any oversized single clip; translations write the
default-on `lyrics_translations/*.json` entries. Restore recognizes all four
independently: `profile/user_profile.json` (Profile identity),
`profile/avatar.jpg` (ProfilePhoto), `customization/ui_theme.json` (validated
`UiThemePreset`) and `songVideos/*` (file-name + magic-byte validation through
`SongVideoStore.restore`).

## docs/CODE_MAP.md

Add/update the entries already listed by the three deltas, with this composed
state:

- `util/backup/BackupExtras.kt` - four extras: `ProfilePhoto`, `UiCustomization`
  and `LyricsTranslations` (`includedByDefault = true`) plus `SongVideos`
  (`includedByDefault = false`). The dialog and scheduled defaults keep deriving
  from this enum, so scheduled backups never start including clips.
- `util/BackupHelper.kt` - writes/restores both `lyrics_translations/*` and
  `songVideos/*`; the profile entry keeps `favoriteLyrics` and the independent
  `Profile`/`ProfilePhoto` split; UI customization still uses
  `UiThemePresetCodec.read` + `saveUiThemePreset`; `ZipItem.media` applies the
  20 MiB guard to the avatar, custom artist images, clips and other media.
- `util/backup/BackupArchivePolicy.kt` - paths and classifications for
  `lyrics_translations/` (LyricsTranslations), `songVideos/` (SongVideos),
  `profile/user_profile.json` (Profile), `profile/avatar.jpg` (ProfilePhoto) and
  `customization/ui_theme.json` (UiCustomization).
- `util/RestoreSummary.kt` - includes LyricsTranslations, ProfilePhoto,
  UiCustomization and SongVideos.

## docs/MISSING_FEATURES.md

Apply the existing deltas unchanged: media-backup appends the profile/photo,
UI preset, per-extra picker and 20 MiB sentence; song-video and lyrics-translate
list no gap removed.

## ADRs

No new ADR from this merge. ADR-080 (song videos) and ADR-081 (lyrics
translation flavor split) remain owned by their feature deltas; ADR-080 should
mention that the clip backup entry is off by default while the feature switches
are on.

## Decisions

- **Both optional extras survive with opposite defaults.** `SongVideos` is the
  only off-by-default backup extra (unchanged scheduled archives);
  `LyricsTranslations`, `ProfilePhoto` and `UiCustomization` stay default-on.
- **Profile identity and avatar remain independent restore types**, and the
  always-written profile row keeps the full favorite-lyric list.
- **The 20 MiB media guard is shared**: clips may be imported up to 50 MiB for
  playback but a single clip over 20 MiB is skipped by backup and reported
  through the existing skipped-media path.
- **Feature defaults are unchanged by the merge**: Song videos and Pause video
  with music are on (F7 brief) and a user without clips sees no visual change.
