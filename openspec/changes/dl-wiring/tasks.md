# dl-wiring tasks

- [x] Audit integrated code + DOCS_DELTA of dl-contracts2/dl-metadata/dl-youtube/dl-lame-encoder/dl-tags-lyrics/dl-pipeline/dl-ui; probe song.link 401 shape, Spotify embed album (valid id) and >100-track playlist live
- [x] Shared model: `DownloadJob.candidates`, `DownloadTrackMetadata.localCoverPath`, `DownloadOutputPaths` (pipeline + preview share sanitization/main-artist rule)
- [x] Entity mapping carries candidates to the domain job
- [x] SongLinkClient: persist permanent-unavailable state, fail fast (no 6 s throttle) once confirmed
- [x] SpotifyEmbedParser: `possiblyTruncated` at probed SSR cap; catalog fails embed-only truncated playlist/album with a clear limitation; Deezer playlist disc totals from authoritative album tracks; drop guessed disc-total fallback
- [x] downloads Koin module: direct tag-writer/lyrics/catalog bindings into WorkDownloadManager
- [x] WorkDownloadManager: sparse-metadata enrichment via MusicCatalog before matching (skips YouTube jobs), local picked-cover fetch (bounded, downloads_covers only), shared output-path sanitizer
- [x] Tag writer verify requires APIC for local covers too
- [x] DownloadsViewModel: notice gate on every new enqueue (search/detail/link/share/YouTube form), persisted candidates in openChoice, gallery cover copy to bounded internal JPEG, path preview via shared rule
- [x] Queue UI: storage-access grant card (persist grant, retry affected jobs, root unchanged) + localized storage error label
- [x] Manifests: SystemForegroundService dataSync in downloads + github manifests
- [x] Compile gate all 3 flavors + merged-manifest processing; inspect merged manifests
- [x] Self-review diff; DOCS_DELTA + STATUS
