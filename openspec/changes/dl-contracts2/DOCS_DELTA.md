# DOCS_DELTA — dl-contracts2 (run 12, CONTRACT REVISION 2)

Contract-only revision of the integrated dl-contracts wave-0 contract. No logic,
strings, preferences, Koin bindings or Room changes. This delta supersedes the
`SpotifyCatalog` parts of `openspec/changes/dl-contracts/DOCS_DELTA.md`; docs-sync
applies the replacements below instead of those bullets.

## Contract changes (downstream workers code against these)

- `com.ssilencce.data.download.SpotifyCatalog` is renamed `MusicCatalog`
  (file `data/download/SpotifyCatalog.kt` → `data/download/MusicCatalog.kt`).
  Final interface, no credential members:
  `searchTracks(query, offset): SpotifySearchPage<DownloadTrackMetadata>`,
  `searchAlbums(query, offset): SpotifySearchPage<SpotifyAlbumSummary>`,
  `searchPlaylists(query, offset): SpotifySearchPage<SpotifyPlaylistSummary>`,
  `resolve(url): DownloadCollection`, `album(id): DownloadCollection`,
  `playlist(id): DownloadCollection` — all `suspend`, as before.
- Removed from the old interface: `hasCredentials`, `setCredentials(clientId,
  clientSecret)`, `clearCredentials()`, `testCredentials()`. No credential
  type or member remains anywhere in `data/download`.
- `DownloadTrackMetadata` final field order:
  `(spotifyId: String? = null, deezerId: String? = null, title,
  artists = emptyList(), albumArtist = null, album = null, trackNumber = null,
  trackTotal = null, discNumber = null, discTotal = null, year = null,
  coverUrl = null, label = null, spotifyUrl: String? = null,
  deezerUrl: String? = null, youtubeMusicUrl: String? = null, isrc = null,
  durationMs: Long = 0)`. All three new fields are nullable with default null;
  `spotifyId`/`spotifyUrl` were already nullable in the integrated contract
  and stay so. KDoc now describes the Deezer + song.link sourcing.

## Decisions

- `deezerId` is `String?` (same convention as `DownloadCollection.id` and the
  search summaries); `deezerUrl`/`youtubeMusicUrl` sit next to `spotifyUrl`
  and `deezerId` right after `spotifyId`, grouping ids and URLs. No call site
  constructs `DownloadTrackMetadata` positionally yet, and every new field has
  a default, so named constructions are unaffected.
- Only the interface was renamed, per the brief's enumeration and the shared
  header text below CONTRACT REVISION 2: `SpotifySearchPage`,
  `SpotifyAlbumSummary`, `SpotifyPlaylistSummary`, `DownloadSource.Spotify`
  and the `spotifyUrl` fields keep their names (Spotify links remain a valid
  cross-link source via song.link). No interface name contains "Spotify" or
  any credential member remains.
- Koin placeholders: neither flavor module referenced `SpotifyCatalog` (the
  wave-0 downloads/nodownloads modules bind matcher/transcoder/manager only,
  and the catalog interface was deliberately unbound), so there was nothing
  to rename there and both modules are unchanged. `MusicCatalog` stays
  unbound in this wave; the catalog implementation worker adds its binding.

## Verification

Green via `.orchestra/build-gate.ps1`, exit 0 for each task (only the
pre-existing deprecation warnings, none from changed files):
`:app:compileGithubDebugKotlin`, `:app:compilePlaystoreDebugKotlin`,
`:app:compileFdroidDebugKotlin`.

## Docs bullets for docs-sync

### `docs/CODE_MAP.md` — replace these dl-contracts entries

- Replace the `data/download/SpotifyCatalog.kt` entry with:
  `data/download/MusicCatalog.kt` — Deezer + song.link catalog interface for
  run-12 downloads (offset-paged track/album/playlist search, Spotify/Deezer
  link resolve, album/playlist fetch; no key required anywhere).
- Update the `core/model/download/DownloadTrackMetadata.kt` entry: metadata
  shared by the run-12 downloads contract (Deezer-sourced directly or via a
  Spotify link mapped through song.link, or YouTube-suggested); nullable
  `spotifyId`/`deezerId`/`spotifyUrl`/`deezerUrl`/`youtubeMusicUrl` optional
  fields; `@Serializable` for persisted jobs.
- Update the `core/model/download/DownloadCollection.kt` entry only if it
  says "Spotify search": search is Deezer-catalog search; collections may
  still originate from a resolved Spotify link.

### `AGENTS.md` — Repository Code Map

- In the `data/download/` interface list, replace `SpotifyCatalog` with
  `MusicCatalog` (Deezer public API + song.link cross-links, no Spotify Web
  API). No other AGENTS.md change.

### `docs/FEATURES.md` / `docs/MISSING_FEATURES.md`

- No change (contract revision only, no user-facing behavior yet).

### ADR (docs-sync assigns the number; amends the dl-contracts suggestion)

- In the run-12 downloads ADR suggested by dl-contracts, replace "Spotify
  metadata" with "Deezer catalog metadata (public API, no key) plus song.link
  cross-links for Spotify/YouTube Music URLs", and state that
  `DownloadTrackMetadata` carries nullable `deezerId`/`deezerUrl`/
  `youtubeMusicUrl` alongside nullable `spotifyId`/`spotifyUrl`, and that no
  Spotify Web API or user credential exists anywhere in the feature.
