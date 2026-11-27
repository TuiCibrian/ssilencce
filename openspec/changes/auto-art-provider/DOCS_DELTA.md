# Docs delta — auto-art-provider

## Summary of the change

The external/Auto artwork surface is now fully opaque. Songs, albums, artists, playlists and
genres use their numeric MediaStore/Room ids; album artists and composers use a one-way,
process-salted SHA-256 token (`art/<token>`) resolved through a bounded, process-local map. The
previous raw `album_artist/<name>` route was removed, so no album-artist/composer tag value,
title, file path or other metadata appears in any URI handed to external clients, in cache file
names, or in a provider response.

Internal numeric `CoverProvider` URIs used by widgets, notifications, cast and the in-app
artwork pipeline are unchanged (default 1024 px); Android Auto/AAOS items opt into 512 px.

Code files:

- `app/src/main/java/com/ssilencce/coil/CoverProvider.kt` — opaque routing, read-only surface,
  privacy policy, bounded thumbnail cache, atomic cache writes.
- `app/src/main/java/com/ssilencce/coil/CoverArtTokens.kt` — bounded, process-local
  token→target registry for tag-backed artwork.
- `app/src/main/java/com/ssilencce/playback/library/LibraryProvider.kt` — Auto/AAOS artwork URIs
  use `getAutoArtUri()` (512 px); album artists and composers use
  `getAutoAlbumArtistArtUri()`/`getAutoComposerArtUri()` opaque token routes.
- `app/src/main/AndroidManifest.xml` — documents the exported, read-only provider and
  explicitly sets `android:grantUriPermissions="false"`.

Build gate: `:app:compileGithubDebugKotlin` passes.

## docs/FEATURES.md

Replace the **Cover cache boundary** bullet (section 8, currently around line 130) with:

- **Cover cache boundary** — External artwork URIs carry opaque identifiers only: numeric MediaStore/Room ids for songs, albums, artists, playlists and genres, and one-way, process-salted SHA-256 `art/<token>` identifiers for album artists and composers; the raw album-artist route was removed. The exported cover-art provider accepts only `openFile`/`openAssetFile`/`openTypedAssetFile` in `"r"` mode, rejects non-image MIME filters, returns no data from `query` and keeps insert/update/delete inert. Disable album art and Ghost mode are checked before any cache lookup; while Ghost mode is active, cache generations are keyed by the folder-set hash so pre-ghost aggregate art is never reused. Numeric cache names keep their flat id form; tag-backed artwork uses hashed cache names. A write-triggered hourly pruner expires entries after 7 days and keeps the cache under 128 MB. This is source-level boundary hardening, not a security PASS.

Replace the **Disable album art** bullet (section 9, currently around line 137) with:

- **Disable album art** (`Settings > Library > Advanced`) — Shows placeholders instead of decoding cover/artist/playlist/genre/year artwork anywhere, including the media notification and the exported cover-art provider used by Android Auto/AAOS.

Replace the **Android Auto** bullet (section 9, currently around line 152) with:

- **Android Auto** - Hierarchical media browsing via media IDs and the Automotive app descriptor, with roots for songs, albums, artists, album artists, composers (API 30+), genres, playlists, folders (flat or hierarchical) and the current playback queue. Auto media button preferences expose fast forward/rewind, favorite, shuffle and repeat; seek buttons follow the configured interval and short-track threshold. Artwork is served by the exported read-only `CoverProvider` through opaque ids: numeric MediaStore/Room ids for songs, albums, artists, playlists and genres, and one-way, process-salted SHA-256 tokens (`art/<token>`) for album artists and composers, never raw tag names. Auto/AAOS MediaItems request bounded 512 px cached thumbnails; the provider rejects write modes and non-image MIME filters, exposes no query data, and enforces Disable album art and Ghost mode before reading cached covers.

## docs/MISSING_FEATURES.md

In section 14 (Android Auto), replace:

```
- ssilencce: hierarchical browsing via media IDs and automotive descriptor, including
  folders (flat or hierarchical), album artists, composers (API 30+), playlists and the
  current playback queue; Auto buttons cover FF/Rewind, favorite, shuffle and repeat.
- Remaining gap: no exported album-art ContentProvider for external clients.
```

with:

```
- ssilencce: hierarchical browsing via media IDs and automotive descriptor, including
  folders (flat or hierarchical), album artists, composers (API 30+), playlists and the
  current playback queue; Auto buttons cover FF/Rewind, favorite, shuffle and repeat.
  Artwork is served by the exported, read-only `CoverProvider` with opaque numeric ids or
  one-way tokens, bounded cached thumbnails, and Disable album art / Ghost mode enforcement.
```

## docs/CODE_MAP.md

Replace the `coil/CoverProvider.kt` entry with:

```
- `coil/CoverProvider.kt` — Exported, read-only cover-art endpoint used by Android Auto/AAOS and in-app artwork consumers.
  - **Purpose:** Serve cached cover images to external clients without exposing files or metadata.
  - **Responsibilities:** UriMatcher routing; numeric-id validation; `art/<token>` lookup through CoverArtTokens; `"r"`-only `openFile`/`openAssetFile`/`openTypedAssetFile`; image-only MIME filtering; inert query/insert/update/delete; Disable album art and Ghost mode enforcement before cache reads; Repository entity lookup; Coil rendering; bounded 128/256/512/1024 px thumbnails; 512 px Auto URIs; atomic JPEG cache writes; fallback art.
  - **Inputs:** `content://<applicationId>.cover/<song|album|artist|playlist|genre>/<numeric id>[?size=128|256|512|1024]` or `content://<applicationId>.cover/art/<64-hex token>[?size=128|256|512|1024]`.
  - **Outputs:** ParcelFileDescriptor/AssetFileDescriptor for a cached JPEG thumbnail or the fallback JPEG; `image/*` MIME type.
  - **Dependencies:** Repository, SingletonImageLoader, Koin/GlobalContext, UriMatcher, BitmapFactory, CoverArtTokens.
  - **Consumed by:** LibraryProvider, Song.kt, CastMediaItemConverter, NotificationArtworkPolicy, MiniPlayerViewModel, ArtworkStore, PreferencesScreenFragment.
  - **Related files:** LibraryProvider.kt, CoverArtTokens.kt, Song.kt, model/AutoGeneratedImage.kt.
  - **Notes:** 7-day cache expiry; default 1024 px, `?size=` quantized to 128/256/512/1024; Auto MediaItems use 512. Numeric routes keep `1_123.jpg`/`2_456.jpg`; album-artist/composer routes use `4_<SHA-256(token)>.jpg`/`7_<SHA-256(token)>.jpg` plus `_<size>` and `_g<ghost-set-hash>` suffixes when applicable. The raw `album_artist/<name>` route is not registered. `containedCacheFile` canonicalizes `covers` and requires parent equality. While Ghost mode is active, entity visibility is resolved before cache reads and the cache generation is keyed by the ghost folder set. Disable album art returns the bundled fallback before cache/DB/Coil. A write-triggered, hourly-throttled pruner removes entries older than 7 days and keeps the cache under a 128 MB cap. Koin-not-ready calls return null instead of crashing during app startup. The exported provider has no read permission by design (Auto/AAOS clients must read it) and `grantUriPermissions="false"`; it exposes image bytes only. Source-level hardening only; no runtime security PASS.
```

Add after the CoverProvider entry:

```
- `coil/CoverArtTokens.kt` — Bounded, process-local token registry hiding album-artist/composer tag values in external artwork URIs.
  - **Purpose:** Give Android Auto/AAOS a stable opaque id for tag-backed artwork groups.
  - **Responsibilities:** One-way, process-salted SHA-256 token generation over `kind + tag`, bounded access-order LRU (16,384 entries), token→target lookup, shared SHA-256 hex helper.
  - **Inputs:** Kind (album artist/composer) and tag value from `CoverProvider.getAutoAlbumArtistArtUri()`/`getAutoComposerArtUri()`; opaque token from the `/art/*` route.
  - **Outputs:** 64-hex token string or Target(kind, tag); null after process restart/LRU eviction.
  - **Dependencies:** java.security.MessageDigest.
  - **Consumed by:** CoverProvider.
  - **Related files:** CoverProvider.kt, LibraryProvider.kt.
  - **Notes:** Memory-only and never persisted; no tag value appears in a URI, cache file name or provider response. Android Auto/AAOS re-browses after a restart, so unknown tokens simply return no artwork.
```

Update the `playback/library/LibraryProvider.kt` **Notes** line with:

```
  - **Notes:** AAOS paths handle Android Auto controllers; internal SEARCH prefix. Folder ids embed URL-safe Base64 paths; composers require API 30+. Auto/AAOS album/artist/playlist/genre and playable song MediaItems use CoverProvider `getAutoArtUri()` (512 px cached thumbnails); album artists and composers use `getAutoAlbumArtistArtUri()`/`getAutoComposerArtUri()` and the opaque `art/<token>` route.
```

## AGENTS.md

In the Repository Code Map, replace:

```
- `app/src/main/AndroidManifest.xml` — Permissions (`SET_WALLPAPER`, `WRITE_SETTINGS`), activities (`AudioCutterActivity`, `MiniPlayerActivity` with audio VIEW filters, `SetupWizardActivity`, `LockScreenPlayerActivity`), `PlaybackService` (MediaLibraryService), `PlaybackTileService` (Quick Settings), widget receivers, FileProvider/CoverProvider, Android Auto.
```

with:

```
- `app/src/main/AndroidManifest.xml` — Permissions (`SET_WALLPAPER`, `WRITE_SETTINGS`), activities (`AudioCutterActivity`, `MiniPlayerActivity` with audio VIEW filters, `SetupWizardActivity`, `LockScreenPlayerActivity`), `PlaybackService` (MediaLibraryService), `PlaybackTileService` (Quick Settings), widget receivers, FileProvider and the exported read-only CoverProvider, Android Auto.
```

Replace:

```
- CoverProvider (content:// URIs), CustomArtistImageManager, CustomPlaylistImageManager, KeyerStore/MapperStore, bitmap loader for notifications.
```

with:

```
- CoverProvider (exported read-only content:// album-art endpoint: numeric ids or opaque `art/<token>` routes, `"r"` only, image-only MIME, ghost/disable-art policy, bounded cached thumbnails, 512 px Auto URIs), CoverArtTokens (bounded token registry for album-artist/composer artwork), CustomArtistImageManager, CustomPlaylistImageManager, KeyerStore/MapperStore, bitmap loader for notifications.
```

## docs/agents/domain.md

- Layout: change "65 ADRs, ADR-001 through ADR-065" to "66 ADRs, ADR-001 through ADR-066".
- Append to the ADR summary paragraph: "ADR-066 makes the exported cover-art provider a read-only, image-only endpoint that exposes only numeric ids or one-way tokens (no raw album-artist/composer tags), enforces Disable album art and Ghost mode before cache reads, and serves bounded thumbnails to Android Auto/AAOS."

## New ADR

Create `docs/architecture/ADR-066-external-artwork-provider-policy.md`:

```
# ADR-066: External artwork provider policy

## Status

Accepted

## Context

Android Auto, AAOS and other external clients need to fetch cover art through `content://`
URIs carried by MediaItems. The fork already exposed `CoverProvider` for in-app consumers,
but it was designed as a Coil disk cache: it served cached real covers even after the user
enabled Disable album art or hid a folder through Ghost mode, it had no bounded thumbnail
contract for car clients, and its album-artist route carried the raw tag value in the URI.

## Decision

`CoverProvider` is the single exported album-art endpoint. It is intentionally unauthenticated
(external clients must read it) and exposes only image bytes selected by opaque identifiers:
numeric MediaStore/Room ids for songs, albums, artists, playlists and genres, and one-way
`art/<token>` routes for album artists and composers. Tokens are process-salted SHA-256 digests
of the kind and tag value, resolved through a bounded (16,384-entry), process-local map; tag
values are never persisted and never appear in a URI, cache file name or provider response. The
raw `album_artist/<name>` route was removed. `openFile`, `openAssetFile` and `openTypedAssetFile`
accept only `"r"`; non-image MIME filters, `query`, `insert`, `update` and `delete` return no
data. Disable album art returns the bundled placeholder before any cache lookup. Ghost mode
resolves entity visibility before cache reads and uses a ghost-folder-set cache generation so
pre-ghost aggregate art is never reused. Cached thumbnails are bounded to 128/256/512/1024 px
via `?size=`; Auto/AAOS MediaItems use 512 px. Cache files are private, flat, canonicalized and
written through a temporary file + rename so readers never observe partial JPEGs. A throttled
pruner removes entries older than 7 days and keeps the cache under 128 MB. The provider returns
null while Koin has not started.

## Consequences

- External clients cannot obtain raw album-artist/composer tag values from artwork URIs, cache
  names or responses, and cannot bypass Disable album art or Ghost mode through cached files.
- The provider remains an unauthenticated read surface for non-hidden artwork; any installed
  app can probe numeric ids and get image bytes, and a valid id confirms entity existence.
- Album-artist/composer tokens are process-local: after a process restart or LRU eviction an
  unknown token returns no artwork until the client re-browses the library.
- Composer artwork is now resolved through `composerByName` instead of the unrelated artist id.
- Serving artwork can still trigger the same on-demand folder/MediaStore/optional online
  resolution as the in-app UI; results are cached for 7 days.
```

## Decisions recorded

- Use numeric MediaStore/Room ids for entities that already have stable opaque ids, and a
  token mapping only for tag-backed groups (album artists, composers). This avoids a stateful
  mapping where it is not needed and keeps the exhibition surface opaque everywhere.
- Remove the raw `album_artist/<name>` route instead of restricting it by UID: there are no
  internal callers left, and removing it eliminates the metadata leak entirely.
- Give composers their own token route and resolve them with `composerByName`; the previous
  `artist/<composer id>` call was resolving an unrelated MediaStore artist id.
- Keep the token map process-local and bounded (16,384 LRU entries) rather than persisting tag
  values; a miss returns no artwork and the client re-browses.
- Return the bundled placeholder rather than null for disabled album art and ghost-hidden
  content, so clients degrade gracefully and cannot distinguish "hidden" from "no artwork".
- Keep the default cache size at 1024 px so in-app widget/notification/cast behavior does not
  change; Auto/AAOS opt into 512 px explicitly.
- Return null from `query` rather than throwing, and keep insert/update/delete inert, so
  third-party clients cannot crash the app or mutate anything.
- No new preference or string: the endpoint follows the existing Disable album art and Ghost
  mode settings and is on by default.
- `getAutoArtUri()` covers the numeric LibraryProvider MediaItems; dedicated
  `getAutoAlbumArtistArtUri()`/`getAutoComposerArtUri()` functions are the only way to build
  token-backed artwork for album artists and composers, including playable song rows.

## Security review

**Attack surface.** One exported provider with a fixed grammar:
`<authority>/<song|album|artist|playlist|genre>/<numeric id>[?size=n]` or
`<authority>/art/<64-hex token>[?size=n]`. Multi-segment paths, unknown types, non-numeric ids
and malformed/unknown tokens are rejected. The raw album-artist route is not registered. No
other provider method returns data.

**Path traversal / arbitrary file access.** The client never supplies a file path. Numeric
routes are capped and validated with `toLongOrNull()`; the opaque route requires a 64-character
lowercase-hex token present in the token map. Cache names are either the validated numeric id
or a SHA-256 hash of the token, and `containedCacheFile` canonicalizes both the cache root and
the candidate and requires the parent to be the cache root. Temporary files are created inside
that private directory with a random suffix. External apps cannot read or write the directory
directly. Entity ids are resolved through MediaStore/Room repository queries, so the client
never selects the media file that the artwork fetcher reads.

**Write access.** `openFile`/`openAssetFile` reject every mode except exactly `"r"`;
`openTypedAssetFile` rejects filters other than `*/*` and `image/…`; `insert` returns null,
`update`/`delete` return 0 and `query` returns null. The manifest grants no URI permissions
and declares no write permission. There is no `call()` implementation.

**Privacy.** Disable album art returns the bundled placeholder before cache lookup, so cached
real covers cannot be recovered after the toggle is enabled. Ghost mode resolves visibility
first; ghost songs and aggregates whose ghost-filtered query is empty get the placeholder, and
the cache generation is keyed by a truncated SHA-256 of the ghost folder set so artwork cached
before a folder was hidden cannot be reused. Album-artist and composer tag values exist only
inside the process-local token map; tokens are salted with a process-random UUID, so an external
app cannot compute the token for a guessed tag value. The provider emits no titles, tag values,
paths, album names or other metadata, only image bytes.

**Resource use / DoS.** Responses are bounded to 1024×1024 (512 for Auto); `?size=` is
quantized to 128/256/512/1024 so a client cannot create unlimited variants. The token map is
an access-order LRU capped at 16,384 entries and is never persisted. Empty/invalid entities and
unknown tokens return the shared fallback or no artwork without a cache entry or network call;
arbitrary tag values cannot be submitted at all. Requests run on the Binder thread (not the UI
thread); a throttled pruner removes entries older than 7 days and evicts oldest files above a
128 MB cache cap (fallback excluded). There is no polling, background work or wakelock.

**Residual risks.** The provider is intentionally unauthenticated, so any installed app can
read artwork of non-hidden library content by guessing numeric ids, and a valid id confirms
that the entity exists. It can also cause bounded on-demand artwork generation and latency.
Synchronous generation occupies a Binder thread per inflight request and there is no rate
limiter, so a hostile client can contend for Binder threads; the work itself remains bounded and
cached. Token-backed artwork becomes unavailable after a process restart or LRU eviction until
the client re-browses; this is a graceful degradation, not a leak. The provider does not itself
prove the APK's runtime behavior; this is a source-level review only.
