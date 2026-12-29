# DOCS_DELTA — fixer-artist-stable-id-fw12d

## Root cause

- `RealArtistRepository.splitIntoAlbumArtists` (split branch) returned the album's
  `Artist.artistId` for untouched single-value album-artist groups. `Album.artistId` is
  `Album.safeGetFirstSong().artistId` (the track artist's MediaStore id), not the album artist's
  id. Different album-artist groups whose albums credit the same track artist therefore shared
  one id (QA: `Alpha Album Artist` and `Alpha Artist` both `239755847265943014`). The non-split
  branch had the same `currentAlbums[0].artistId` reuse.
- `ArtistAdapter` calls `setHasStableIds(true)` and returns `artist.id`, so long-press selection
  in the default Artists grid (`onlyAlbumArtists` default true) and Album artists grid hit
  RecyclerView's duplicate-stable-id check and crashed.
- Same class of collision in `splitArtistId`: with "Use album artist when artist is missing"
  enabled, multiple album-artist fallback groups whose raw artist tag was the same missing value
  (e.g. `<unknown>`) shared that MediaStore artist id and `isUntouchedValue` returned it for each
  of them.

## Fix / decisions

- Album-artist groups in both `splitIntoAlbumArtists` branches now always get the deterministic
  name-based synthetic id `Artist.albumArtistFallbackId(name)` (`10×10⁹` range, normalized-name
  hash, the scheme already used for split/fallback album-artist groups), except `Various Artists`
  which keeps `Artist.VARIOUS_ARTISTS_ID` (`-2`). Ids are unique per normalized album-artist group
  and stable across reloads/process restarts.
- `albumArtist(name)` (split path `splitAlbumArtist` and non-split path) returns the same synthetic
  id and remembers it in `splitAlbumArtistNames`; cold lookups still resolve through
  `resolveAlbumArtistName` (scans album-artist values by `albumArtistFallbackId`). The non-split
  detail query now matches all songs by normalized album-artist key (same key as the list groups).
- The non-split album-artist grouping key uses `TagSplitPolicy.key(...)` so list/detail/id
  normalization agree (trim, collapse whitespace, case-insensitive).
- `splitArtistId` now also requires `TagSplitPolicy.key(song.artistName) == groupKey` before
  returning the shared MediaStore artist id; names resolved from the album-artist fallback (or
  split multi-value tags) get `TagSplitPolicy.artistIdForName(group.name)` instead.
- Compatibility: album-artist detail navigation already passes `artistName` for `isAlbumArtist`;
  shortcut `artistById(id)` and album-artist queue sources resolve the new synthetic id via
  `splitAlbumArtistNames`/`resolveAlbumArtistName` -> `albumArtist(name)`. Existing custom artist
  image files/flags keep working through `CustomArtistImageManager`'s normalized sanitized name
  index fallback (signatures are name-keyed); new images use the synthetic id in the filename.
  Backup archive layout/restore is unchanged. Existing legacy MediaStore-id album-artist shortcut
  ids still follow the previous normal artist-id lookup.
- Adapter audit: `ArtistAdapter` (Artists/Album artists grids, Home top/recent artist rail,
  Genre detail Artists/Album artists/Composers, Tree/DetailList recent artists, similar artists)
  is fixed at the repository root; Top artists stats use per-stat allocated ids; `HomeAdapter`
  keys on suggestion objects; `SearchAdapter` does not enable stable ids. No adapter-level key
  override was needed.
- No strings, preferences, Room schema, versions, tests or maintained docs were edited.

## docs/CODE_MAP.md

- Update `data/local/repository/ArtistRepository.kt` **Notes** (append):

  > Album-artist list items always use the deterministic synthetic id `Artist.albumArtistFallbackId(name)` (`10×10⁹` range) except Various Artists (`-2`), in both split and non-split grouping and in `albumArtist`/`splitAlbumArtist` (never `Album.artistId`, which is the track artist's MediaStore id and collides between album-artist groups); `splitArtistId` keeps MediaStore ids only for untouched raw artist tags (fallback groups get split synthetic ids). Synthetic album-artist ids resolve through `splitAlbumArtistNames` or cold `resolveAlbumArtistName` -> `albumArtist(name)` for shortcuts/queue sources.

- Update `data/model/Artist.kt` **Notes** (append):

  > `albumArtistFallbackId(name)` (`10×10⁹` range) is the stable synthetic id for album-artist groups and missing-artist fallback groups; `isAlbumArtistFallbackId(id)` detects that range.

## docs/FEATURES.md

Append to the **Multi-value tags** bullet (Library section), after the sentence ending
"so no MediaStore/Room row is added.":

> Album-artist groups (split or not) always use a deterministic synthetic id derived from the
> normalized album-artist name (never the track artist's MediaStore id), including album-artist
> fallback groups, so artist lists with stable RecyclerView ids never collide across reloads.

## Verification

- Format: `scripts/ktlint.ps1 format app/src/main/java/com/ssilencce/data/local/repository/ArtistRepository.kt` (pass).
- Shared two-slot gate: `:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin :app:compilePlaystoreDebugKotlin` — each flavor compiled successfully; the first combined invocation hit Kotlin daemon OOM under parallel load, so each task was run through the shared gate individually (all exit 0), then the combined three-task gate passed `BUILD SUCCESSFUL` (all up-to-date).
- `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1 -Tasks :app:lintGithubDebug` — `BUILD SUCCESSFUL`, exit 0.
- Source-only; no device/emulator used.
