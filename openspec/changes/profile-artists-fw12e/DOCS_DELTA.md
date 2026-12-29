# DOCS_DELTA — profile-artists-fw12e

## Root cause

- Profile song rows, top albums/artists, favorites and the share card read stored metadata from
  `PlayCountEntity` (snapshot written on the first play) and artist strings recorded in
  `PlayEventEntity`/`PlayCountEntity`, which still held pre-retag `/` or `\` joins. The profile
  statistics only expanded those strings over the currently configured separators (default `;`),
  so `A/B` never became `A` and `B`, and the song rows kept the stale snapshot artist even while
  the current MediaStore song had `; ` tags.
- Profile artist tiles/rows/recap rows/share card showed the artist's album cover or a generic
  icon instead of the Artists-list artist image pipeline (`ArtistImageKeyer` +
  `ArtistImageFetcher`, custom images via `CustomArtistImageManager`, Deezer fallback).

## Decisions

- Every profile/insights/recap/favorite/top-list/share-card surface resolves a played song's
  artists from the **current library song by song id** through `TagSplitResolver` with the
  configured `TagSplitSettings` (and album-artist fallback preference). `/` and `\` are **never**
  added as global split separators; configured splits (e.g. `; `) still work unchanged.
- Stored stored artist strings are used only as the fallback for songs no longer in the library.
  The documented legacy fallback list is `/` and `\` (the old Room join forms); configured
  separators (default `;`, plus any user-configured `,`, `&`, etc.) are also applied to those
  fallback strings only. User tags are never modified.
- Profile artist identity for images is built like the Artists list: untouched single MediaStore
  artist ids are kept; split/album-artist-fallback/legacy-only artists use the deterministic
  synthetic `TagSplitPolicy.artistIdForName` id with `nameOverride` so `CustomArtistImageManager`
  name matching and `ArtistImageKeyer` signatures match the Artists screen.
- Artist images are rendered through Coil using the `Artist` model in Compose rows/cards
  (`ProfileArtistImage`, which rebuilds its request with `CustomArtistImageManager.revision` and
  refreshes on `onArtistImageChanged()`), and via bounded Coil bitmaps for Canvas surfaces (recap
  story, share card preview/export, Recap template in the image editor). The Recap template's
  serializable `RecapStoryRow.artistImage` (`RecapArtistImageRef`) preserves the ref across
  drafts/export.
- No Room schema change (DAOs add read-only queries only), no new preferences or strings, no
  version change, no device/emulator used (no lease for this worker; source gate only).

## docs/FEATURES.md

Update the **Local profile** / **Profile insights** / **Recap hub (S1)** bullets (or add one
bullet right after **Profile insights**) with:

"- **Profile artist attribution and images** — Profile favorites, top songs/artists/albums,
discoveries, achievement artist counts, recap pages and the share card resolve each played
song's artists from the current library song by id through `TagSplitResolver` with the configured
separators (a song by `A; B` counts once for A and once for B; `/` or `\` are never global
separators). Stored artist strings are used only for songs no longer in the library and split
with the configured separators plus the legacy joiners `/` and `\`; user tags are untouched.
Profile artist cards, top-artist rows, discovery rows, recap top-artist/discovery rows, the
share-card top artist and top-three rail, and the Recap image-editor template use the same
artist image pipeline as the Artists list (custom images by `CustomArtistImageManager` including
split artist names, Deezer fallback, cover fallback and the `ArtistImageKeyer` signature); the
profile refreshes live after a custom artist image changes."

## docs/CODE_MAP.md

- Add `data/local/profile/ProfileArtistResolver.kt`:
  - **Purpose:** Resolve profile artist credits and first-play dates from current library songs
    instead of stored Room snapshots.
  - **Responsibilities:** `currentArtistNames` via `TagSplitResolver`; `legacyArtistNames`
    fallback split (configured separators + documented legacy `/` and `\` list, local split
    without touching the global split cache); `displayCurrentArtist`/`displayLegacyArtist`
    (`, ` display join); `artistForName` builds the Artists-list equivalent `Artist` identity
    (real untouched MediaStore id or synthetic `TagSplitPolicy.artistIdForName`, nameOverride,
    albums from credited songs); `aggregateArtistPlays` (per-song rows merged per split artist,
    ghost-mode filter); `expandFirstPlays` (earliest play per split artist).
  - **Inputs:** current library `Song` list, `TagSplitSettings`, album-artist fallback flag,
    `ProfileArtistPlay` rows, `ArtistFirstPlayBySong` rows.
  - **Outputs:** `ProfileArtistAggregate`, `ArtistFirstPlay`, display strings, `Artist`.
  - **Dependencies:** `TagSplitResolver`, `TagSplitPolicy`, `ArtistNamePolicy`, `Artist`,
    `Album`, `Song`, `GhostMode`, `Preferences.ignoreSingles`.
  - **Consumed by:** `ProfileViewModel`, `ListeningInsightsStore`.
- Update `data/local/room/PlayEventDao.kt`: add `ArtistEventSongPlayCount` and
  `ArtistFirstPlayBySong` rows plus `songArtistPlayCountsSince(cutoff)`,
  `songArtistPlayCountsBetween(start, end)` and `artistFirstPlaysBySong()` per-song queries used
  for current-song attribution.
- Update `data/local/room/PlayCountDao.kt`: add `ArtistPlayCountRow` and `artistPlayCountRows()`
  (per-song all-time count + stored artist snapshot).
- Update `data/local/profile/ListeningInsightsStore.kt`: `yearOverview`, `periodOverview`,
  `recentDiscoveries`, `achievements` and new `artistFirstPlays` take a `ProfileArtistResolver`
  (optional precomputed first plays) and resolve discoveries/artist counts/first-play dates by
  song id; removed raw-name `expandArtistNames`/`expandArtistFirstPlays`/`artistFirstPlayed`.
- Update `ui/screen/profile/ProfileStatistics.kt`: operates on `ProfilePlayedSong` (current or
  fallback song + resolved display artist) and `ProfileArtistAggregate`; ranked artists use the
  resolved aggregate artist identity; ranked albums use the resolved display artist; genres
  split as before.
- Update `ui/screen/profile/ProfileViewModel.kt`: injects `CustomArtistImageManager`; builds a
  per-load library snapshot + `ProfileArtistResolver` from `repository.allSongs()`; rebinds
  `songPlayStats` rows to current songs, aggregates artists from per-song DAO rows, passes
  resolved first plays to insights, sets `artistImageRevision` on reload.
- Update `ui/screen/profile/ProfileModels.kt`: `ProfilePlayedSong`, `ProfileRankedSong.artistName`,
  `ProfileRankedArtist.artist: Artist?`, `ProfileDiscovery.artist: Artist?`,
  `ProfileUiState.artistImageRevision`.
- Update `ui/screen/profile/ProfileCommonUi.kt`: add `ProfileArtistImage` Compose helper using the
  Coil `Artist` model pipeline with constraints-size resolver and revision key.
- Update `ui/screen/profile/ProfileScreen.kt`, `ProfileInsightsSections.kt`,
  `ProfileRecapStory.kt`, `ProfileShareCardSheet.kt`, `ProfileFragment.kt`: artist images for
  favorite artist card, top-artist rows, discovery rows, recap top-artist/discovery rows, share
  card top artist/top-three rail; `onArtistImageChanged()` reloads the profile; resolved display
  artists on song/album rows.
- Update `core/model/profile/RecapPeriod.kt`: add serializable `RecapArtistImageRef` and
  `RecapStoryRow.artistImage` for recap artist rows (backward-compatible defaults).
- Update `ui/component/compose/sharecard/ProfileShareCard.kt`: `ProfileShareCardSpec`
  `topArtistImage`/`topArtistImages` with circular avatars/placeholder initials; `ProfileRecapPageSpec`
  `artistImages`; recap rows draw artist images as circular avatars (`drawRecapListPage`,
  `drawCircleImageOrPlaceholder`).
- Update `ui/component/compose/sharecard/RecapCoverBitmaps.kt`: add `profileArtistImageKey`,
  `loadRecapArtistBitmaps` and `loadArtistImageBitmap` (bounded software bitmaps through the
  Artists-list Coil pipeline).
- Update `ui/component/compose/sharecard/ImageEditCard.kt`, `ui/screen/edits/ImageEditorViewModel.kt`,
  `ImageEditorScreen.kt`: `recapArtistImages` state/spec loaded from `RecapStoryRow.artistImage`
  for the Recap template preview/export/drafts.
- Update `MainModule.kt` note: `ProfileViewModel` also gets `CustomArtistImageManager`.

## docs/MISSING_FEATURES.md / AGENTS.md / docs/agents/domain.md / ADRs

- No MISSING_FEATURES entry removed, no AGENTS.md/domain.md change, no new ADR (no architectural
  decision beyond the existing multi-value tag splitting and artist image pipeline; Room v12
  unchanged, no preferences/strings changed).

## Verification

- `scripts/ktlint.ps1 format` on all touched Kotlin files — pass.
- Shared two-slot gate with `:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin
  :app:compilePlaystoreDebugKotlin` — BUILD SUCCESSFUL (two transient infrastructure
  `OutOfMemoryError` runs under shared memory pressure were retried unchanged; final run green).
- `gradlew.bat --stop` run after the gate.
- Off-device only (no lease granted to this worker); no device/emulator QA performed.
