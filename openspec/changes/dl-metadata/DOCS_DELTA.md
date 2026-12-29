# DOCS_DELTA — dl-metadata (run 12)

`DeezerMusicCatalog : MusicCatalog` (revision-2 contract, Deezer + song.link,
no credentials) in `app/src/main/java/com/ssilencce/data/download/`:
`DeezerMusicCatalog.kt`, `DeezerDtos.kt`, `SongLinkClient.kt`,
`SpotifyEmbedParser.kt`; Koin binding in `MainModule.networkModule`.
No Room, preference, string or UI changes.

## External-provider evidence (probed live, 2026-12-11; do not over-claim)

- **song.link keyless access is currently dead.**
  `GET https://api.song.link/v1-alpha.1/links?url=<Deezer or Spotify track URL>`
  returns `HTTP 401 {"statusCode":401,"code":"PUBLIC_API_ACCESS_DEPRECATED"}`
  (curl, 2026-12-11). Web search confirms Odesli deprecated the
  `v1-alpha.1` namespace for keyless public access (retirement announced
  2026-07-31; keys now allowlist-only via `developers@song.link`).
  Consequence, exactly as implemented: `SongLinkClient` still performs the
  brief's throttled (`≥6 s` spacing, serialised) + persistently cached
  lookups, but today every lookup fails soft and cross-link fields
  (`youtubeMusicUrl`, Deezer-sourced `spotifyUrl`/`spotifyId`) stay null.
  **No API key was added** (brief: no credentials anywhere). If the user
  obtains an allowlisted key later, wiring it is a `SongLinkClient`-only
  change; no interface change needed.
- **Spotify-sourced resolution does not depend on song.link at runtime.**
  `resolve()` first tries song.link (brief order), then falls back to the
  public embed pages + Deezer search. Probed:
  `open.spotify.com/embed/playlist/37i9dQZF1DXcBWIGoYBM5M` → HTTP 200,
  `__NEXT_DATA__` at `props.pageProps.state.data.entity` with
  `name`, `coverArt.sources[]`, `trackList[50]`; each item
  `{uri: spotify:track:…, title, subtitle (=artist string), duration(ms)}`
  and **no ISRC anywhere in the payload**. `embed/track/<valid id>` → HTTP 200
  with `artists[]`, `title`, `duration`, `releaseDate`, `visualIdentity.image[]`,
  also no ISRC. Embed works with the default OkHttp UA (no UA spoofing).
  Embed playlist/album `trackList` is server-rendered for **the first 50
  tracks only** (probed playlist total rendered = 50); longer Spotify
  playlists resolve their first 50 tracks.
  `embed/album/<id>` was probed only with an invalid id (404 page:
  `pageProps.status == 404`, handled as not-found). The parser therefore
  treats album entities like playlist entities (`entity.trackList`), which
  is the shared embed component shape for track/playlist; if Spotify
  renders albums differently the parser throws the brief's clear
  format-changed `MusicCatalogException` — flagged as residual risk, not
  verified success.
- **Deezer field availability differs per endpoint** (probed):
  search/track → `isrc`, nested `album.cover_xl`, `artist`; no contributors,
  positions, label or release_date. `/track/{id}` → `contributors[{name,role}]`,
  `track_position`, `disk_number`, `release_date`, `isrc`.
  `/album/{id}` → `label`, `release_date`, `upc`, `nb_tracks`, `cover_xl`,
  `artist.name`; its embedded tracks lack `isrc`/positions, but
  `/album/{id}/tracks?limit=&index=` returns `isrc`, `track_position`,
  `disk_number` and `total` for paging. `/playlist/{id}/tracks` likewise
  pages (`total` probed = 110) with `isrc` + nested album `cover_xl`, but no
  positions/contributors/label. `q=isrc:<code>` search returns `total: 0`
  (probed twice, quoted and plain) — Deezer exposes no working ISRC search,
  so the brief's ISRC branch runs only if an embed ever provides an ISRC;
  artist+title search + duration match is the operative path.
  Search probes for acceptance query `persona 5 lyn`: track total 107,
  album total 21 (`cover_xl`, `nb_tracks`, artist; no label/release_date),
  playlist total 300 (`picture_xl`, `nb_tracks`, `user.name`).
  Deezer errors arrive in a 200 body as `error.{code,message}`; code 4 is
  handled per brief (retry once after 5 s, then a clear quota exception).

## Acceptance mapping (honest)

- Search `"persona 5 lyn"` → songs/albums/playlists: implemented + probed shapes.
- Spotify track/album/playlist resolve: song.link-first per brief; with
  song.link at 401 the embed fallback fills `spotifyId`/`spotifyUrl` from
  canonical/embed URIs (album/playlist tracks included) and
  `youtubeMusicUrl` stays null until song.link works again. Album embed
  shape unverified (see above).
- Deezer album with >50 tracks: `/album/{id}/tracks` paging loop until
  `total` covered; label from album detail, ISRC per track. Implemented;
  not run end-to-end on a device in this wave (build-gate only, per protocol).
- "spotifyUrl filled for a known track": true for Spotify-source resolves
  (canonical/embed) today; for Deezer-source resolves it depends on
  song.link and is currently null (401 evidence above). Not claimed otherwise.

## Decisions

- `search*()` is browse-level (no per-item detail fetches; `label`, `year`,
  positions, `albumArtist` may be null there) and fills cross-links from the
  persistent song.link cache only. `album()`/`playlist()` and all `resolve()`
  flows enrich best-effort but fully: track detail → contributors
  (Main-first)/positions/release year, album detail → label, album artist,
  track total; disc total = max `disk_number` (exact in album flow; playlist
  flow leaves `discTotal` null because neither the playlist list endpoint
  nor the album detail exposes it without fetching every album's tracklist).
  Enrichment failures degrade single fields, never the whole call;
  `CancellationException` always propagates. Sequential enrichment is the
  deliberate latency/battery trade-off of user-initiated resolve (no
  polling, no wakelocks); the pipeline/UI worker can resolve individual
  tracks via `resolve(deezerUrl)` if it needs progress granularity.
- Collection identity: Deezer-backed collections use the Deezer id
  (`album()`/`playlist()` and Deezer/Spotify resolves that land on Deezer);
  Spotify playlists resolved via embed keep the Spotify playlist id in
  `DownloadCollection.id` with `spotifyUrl` canonical (no single Deezer
  playlist exists). Unmatched embed tracks are kept with embed-only
  metadata (Spotify identity + title/artists/duration, Deezer fields null)
  instead of being silently dropped.
- song.link cache: `filesDir/downloads/songlink_cache.json`, keys
  `track:<deezerId>` / `album:<deezerId>` / `playlist:<deezerId>` storing
  `{spotifyId, spotifyUrl, youtubeMusicUrl}`; only successful resolutions
  are persisted (transient failures stay retryable). Throttle is a
  serialised mutex with ≥6 s between network calls (≤10/min sustained);
  cache hits never touch the network.
- Link parsing accepts `open.spotify.com` (incl. locale/user prefixes and
  query params), `spotify:` URIs, `deezer.com` and short `deezer.page.link` /
  `link.deezer.com` (manual redirect follow, ≤5). Unsupported input throws
  `IllegalArgumentException` with a paste-a-link message; network/API/embed
  failures throw `MusicCatalogException` (English diagnostic, UI to localize).
- Koin: `MusicCatalog` is bound once in `MainModule.networkModule` (src/main,
  all flavors compile; the catalog itself is credential-free public metadata
  access). Download entry points remain gated by `DownloadsFeature` in the
  flavor modules, so playstore behaviour is unchanged. No new preference
  keys: the brief fixes throttle/cache behaviour and exposes no toggle.
- No interface changes. `MusicCatalogException` is a new public type in
  `data/download` for callers to catch alongside `IllegalArgumentException`.

## Verification

Green via `.orchestra/build-gate.ps1` (exit 0, no warnings from
`data/download` files): `:app:compileGithubDebugKotlin`,
`:app:compilePlaystoreDebugKotlin`, `:app:compileFdroidDebugKotlin`
(github re-run after the final safe-call cleanup; playstore/fdroid green on
the same src/main code modulo that operator-level cleanup). One focused
self-review done (safe-call warnings removed, `bodyAsText` for song.link,
legacy `spotify:user:…:playlist:…` URIs accepted, parser guards).

## Docs bullets for docs-sync

### `docs/CODE_MAP.md` — add entries (existing per-file format)

- `data/download/DeezerMusicCatalog.kt` — Deezer + song.link `MusicCatalog`:
  offset-paged search (tracks/albums/playlists), paged album/playlist track
  fetch, `resolve()` for Spotify (song.link → Deezer, embed fallback) and
  Deezer links; mapping per pipeline guide §1 (contributors Main-first,
  label/year/disc-total from album data, cover_xl); Deezer quota code 4
  retry; `MusicCatalogException` for recoverable failures. Depends on the
  shared Ktor `HttpClient` and `Context` (song.link cache file). Consumed by
  MainModule Koin binding; used by the run-12 downloads UI/pipeline.
- `data/download/DeezerDtos.kt` — private kotlinx.serialization wire models
  for api.deezer.com (one track model covering search/list/detail shapes).
- `data/download/SongLinkClient.kt` — throttled (≤10 req/min, serialised ≥6 s
  spacing) api.song.link client with persistent JSON cache keyed by Deezer
  id (`filesDir/downloads/songlink_cache.json`); failures return null.
  Note: keyless song.link currently answers 401
  PUBLIC_API_ACCESS_DEPRECATED (probed 2026-12-11), so cross-links degrade
  to null until Odesli re-enables keyless access or issues a key.
- `data/download/SpotifyEmbedParser.kt` — isolated parser for public
  `open.spotify.com/embed/...` pages (`__NEXT_DATA__` entity/trackList;
  first-50 SSR cap; no ISRC in current payloads); clear format-changed
  errors via `MusicCatalogException`.

### `AGENTS.md` — Repository Code Map, `data/download/` entry

- Add the four files above to the `data/download/` interface/implementation
  list (`DeezerMusicCatalog` implementation of `MusicCatalog`, src/main;
  bound in `MainModule.networkModule`). No other AGENTS.md change.

### `docs/FEATURES.md` / `docs/MISSING_FEATURES.md`

- No change in this wave (catalog only; no user-facing surface yet). Do not
  list Spotify playlist import as working beyond the first 50 embed-rendered
  tracks, and do not claim song.link cross-links work while the public API
  returns 401 (see evidence above).

### ADR (docs-sync assigns the number; run-12 downloads ADR)

- Add: "Catalog metadata comes from the public Deezer API (no key) via
  `DeezerMusicCatalog`; Spotify/YouTube Music cross-links come from
  song.link through a throttled, persistently cached client that degrades
  to null on failure (keyless song.link access was deprecated upstream —
  401 PUBLIC_API_ACCESS_DEPRECATED probed 2026-12-10/11 — so Spotify links
  additionally resolve through the public Spotify embed pages). No Spotify
  Web API, Spotify account or any credential exists in the feature."
