# Exported album-art provider for Android Auto / AAOS

## Why

Android Auto and AAOS render artwork by asking an external client process to open the
`content://` URIs carried by browsable/playable MediaItems. The fork already has an exported
`CoverProvider`, but it is an internal Coil cache first: it serves previously cached real
covers even after **Disable album art** is enabled or a folder is added to **Ghost mode**, it
has no bounded thumbnail contract for car clients, unsupported operations are not uniformly
read-only, and its album-artist route carries a raw tag value in the URI. The docs still list
"no exported album-art ContentProvider" as the Android Auto parity gap.

## What Changes

- Harden the existing exported `com.ssilencce.cover` provider as the album-art endpoint for
  external clients instead of adding a second provider/authority.
- Expose only opaque identifiers on the external/Auto surface: numeric MediaStore/Room ids for
  songs, albums, artists, playlists and genres, and one-way, process-salted SHA-256 tokens
  (`art/<token>`) for album artists and composers. Remove the raw `album_artist/<name>` route.
  Tokens resolve through a bounded, process-local map; tag values never appear in URIs or cache
  names.
- Enforce an image-only, `openFile` `"r"`-only surface: reject write modes and MIME filters
  that are not images, return no data from `query`, and keep insert/update/delete inert.
- Honor **Disable album art** and **Ghost mode** at the provider boundary, before any cached
  file is served, so a client cannot recover art that the in-app UI hides.
- Add a bounded `?size=` thumbnail contract (quantized to 128/256/512/1024 px, default 1024)
  and use the 512 px variant for the artwork URIs put on Android Auto/AAOS MediaItems.
- Write cache files atomically (temp file + rename), expire after 7 days, and cap the cache at
  128 MB so a client can never observe partial data or grow the cache without bound.
- Document the security review (opaque surface, no path traversal, no arbitrary file access,
  no metadata disclosure) and the residual risks in `DOCS_DELTA.md`.
