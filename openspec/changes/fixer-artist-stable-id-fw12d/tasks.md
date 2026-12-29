# Tasks — fixer-artist-stable-id-fw12d

- [x] Audit `ArtistRepository` album-artist id generation and every stable-id artist adapter
      (`ArtistAdapter` list/grid/Home/genre/detail; `SearchAdapter` has no stable ids).
- [x] Use deterministic synthetic album-artist ids in `splitIntoAlbumArtists` (split and non-split)
      and matching ids in `albumArtist`/`splitAlbumArtist`, keeping detail navigation by name,
      artist-image name-index fallback, shortcuts and queue sources resolving through `artist(id)`.
- [x] Prevent `splitArtistId` reusing a shared MediaStore artist id for album-artist fallback groups.
- [x] Keep existing split artist/genre/composer paths, Room v12, strings, preferences unchanged.
- [x] Format `ArtistRepository.kt` with `scripts/ktlint.ps1`.
- [x] Shared gate compile PASS for github/fdroid/playstore debug Kotlin, plus `lintGithubDebug` PASS.
- [x] Focused self-review; write `proposal.md`, `tasks.md`, `DOCS_DELTA.md`, `STATUS`.
