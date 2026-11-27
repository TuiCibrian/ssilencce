# Proposal: Configurable album-merge strategy

## Why

`docs/MISSING_FEATURES.md` still lists the Musicolet **album-merge strategy**: the user cannot decide
which tags make two songs part of the same album. Today every album list, album detail, search result,
Android Auto browse tree and album-weighted shuffle groups songs strictly by the MediaStore
`ALBUM_ID`, so same-named releases cannot be merged and same-tag albums in different folders/years
cannot be split.

## What Changes

- Add a Library setting **Merge albums by name** (off by default = current MediaStore grouping).
- When it is on, add a multi-select **Album identity fields** with Album artist, Year and Folder.
  Album name is always part of the identity; with no extra field selected only the album name is used.
- Centralise the grouping in `data/local/repository` via a new `AlbumGroupingPolicy` used by
  `RealAlbumRepository` (lists, search, similar albums, artist/album-artist/genre/smart filters) and
  by `ShuffleManager` album-weighted shuffle.
- Merged/split albums get a deterministic synthetic album id (stable per identity), so album detail,
  cover art, shortcuts, search and Android Auto can resolve the same group. No Room schema change.
- Album cover resolution keeps using the opening song's MediaStore album id, so MediaStore artwork
  still loads for merged groups.
- Changing either preference reloads the library so every surface agrees immediately.

## Impact

- New: `data/local/repository/AlbumGroupingPolicy.kt`, `core/model/AlbumMergeField.kt`.
- Modified: `AlbumRepository.kt`, `Album.kt`, `Preferences.kt`, `ShuffleManager.kt`, `MapperStore.kt`,
  `MetadataWriter.kt`, `PreferencesScreenFragment.kt`, `preferences_screen_library.xml`,
  `values/arrays.xml`, `values/strings.xml`, docs via `DOCS_DELTA.md`.
- Default (switch off) keeps the current grouping and ids exactly.
