# dl-edit-fw12 tasks

- [x] Explore integrated downloads UI/ViewModel/pipeline, output paths, SAF flow, tag writer
- [x] Model: `genre`, `outputRootPath`, `createAlbumFolder`, `editedFields` on `DownloadTrackMetadata` + `withCatalogEnrichment` (user edits win); `DownloadOutputPaths.relativePath/absolutePath` with root + album-folder flag
- [x] Preferences: `downloadsOutputRoot` (last chosen folder), `downloadsCreateAlbumFolder` (default ON) + Settings > Downloads switch
- [x] Pipeline (minimal): `computeOutputPath` uses job root/flat layout; stored-path and publish containment accept the chosen root; enrichment merge delegates to `withCatalogEnrichment`; tag writer writes genre to TCON when no lyrics marker applies
- [x] ViewModel: review draft state (track + collection), shared-field prefill (common value or blank), cover pick via bounded internal JPEG copy, destination handlers, confirm builds edited tracks (diff -> `editedFields`) and enqueues behind the notice gate; YouTube form gains album artist/track number/genre/destination/album-folder
- [x] UI: `DownloadsReviewEdit.kt` Aurora sheet (shared fields, per-track fields, cover row, destination section + SAF picker, album-folder checkbox, path preview, create-playlist switch for collections); wire search rows, detail button/rows, share-link track; host sheet in `DownloadsRoute`; enhance YouTube form
- [x] Strings in `values/strings.xml` next to existing downloads strings; accessibility labels on every field
- [x] Compile gate (3 flavors), touched-file formatter, one focused self-review
- [x] DOCS_DELTA + STATUS
