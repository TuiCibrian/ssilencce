# Tasks

- [x] Audit the existing `CoverProvider`, its manifest registration and every artwork-URI caller.
- [x] Enforce read-only access in `CoverProvider` (`openFile`/`openAssetFile`/`openTypedAssetFile` `"r"` only, image MIME only).
- [x] Return no data for `query`, `insert`, `update` and `delete`.
- [x] Honor Disable album art at the provider boundary (placeholder before cache/DB/Coil).
- [x] Honor Ghost mode at the provider boundary (song-level path check + ghost-filtered aggregate visibility before cache reads).
- [x] Add bounded cached thumbnails with a quantized `?size=` parameter and atomic cache writes.
- [x] Bound the private cache with 7-day expiry and a throttled 128 MB total-size prune.
- [x] Remove the raw album-artist URI route and expose album artists/composers only through one-way tokens.
- [x] Add a bounded, process-local token registry; use opaque numeric ids or tokens on every Auto/AAOS MediaItem.
- [x] Resolve composer artwork through `composerByName` instead of an unrelated MediaStore artist id.
- [x] Add manifest documentation for the exported, read-only endpoint.
- [x] Write the security review and doc deltas.
- [x] Compile gate green.
