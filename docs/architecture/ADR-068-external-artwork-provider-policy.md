# ADR-068: External Artwork Provider Policy

## Status

Accepted. Source-level hardening only; the run-2 QA pass registered the exported provider and
checked negative routes, but did not exercise a positive artwork fetch.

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
- Runtime evidence is partial: the exported authority was registered and bad/unknown routes
  returned no result, but positive artwork serving through the provider was not exercised.
  This remains a source-level boundary review, not a security PASS.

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

## Related

- ADR-025 (cover hierarchy), ADR-053 (flavor-scoped Chromecast), ADR-060 (ghost mode).
- `openspec/changes/auto-art-provider/`.
