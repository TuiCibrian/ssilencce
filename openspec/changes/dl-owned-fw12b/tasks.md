# dl-owned-fw12b tasks

- [x] Folder model: `createArtistFolder` (nullable legacy mirror) + `ownedLibraryPath` on `DownloadTrackMetadata`; `DownloadOutputPaths` two-folder rule, album-artist priority (3A)
- [x] Preferences: `downloadsCreateArtistFolder` + legacy migration from `downloads_create_album_folder`; Settings > Downloads two switches
- [x] UI: two checkboxes in destination section (Review & edit + YouTube form), live preview agrees
- [x] Owned matcher: normalized title/primary-artist + ±3 s duration vs MediaStore + extra-format index (TTL cache, IO)
- [x] Review rows: owned badge + "Download anyway" checkbox (default skip); single-track badge in search/detail/review
- [x] Pipeline: owned jobs persist Skipped with existing path; playlist rebuild uses existing songs in order
- [x] Cover compare: bounded decode + average hash; side-by-side chooser in Review & edit; library file never modified
- [x] Strings (values only) + accessibility labels
- [x] Compile gate (3 flavors, run per-flavor after one shared OOM), formatter, self-review, DOCS_DELTA, STATUS
