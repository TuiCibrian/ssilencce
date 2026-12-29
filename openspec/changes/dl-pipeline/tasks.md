# dl-pipeline tasks

- [x] Room v12: `DownloadJobEntity`/`DownloadLyricsStatusEntity` + DAOs,
      `MIGRATION_11_12`, database version 12, MainModule wiring
- [x] JSON codec for persisted metadata/candidates
- [x] Preferences: `downloadsWifiOnly` (default on, key `downloads_wifi_only`),
      `downloadsPaused` (key `downloads_paused`)
- [x] `WorkDownloadManager`: enqueue/choose/chooseUrl/skip/cancel/retry/
      retryFailed/clearDone/pauseAll/resumeAll/presence, jobs+recent flows
- [x] Pipeline steps: duplicate check -> match (NeedsChoice) -> resumable
      download -> transcode -> tags -> lyrics (+status row) -> verify ->
      library copy (direct/SAF) -> rescan -> playlist create/update
- [x] Concurrency 2, persist after every step, resume after restart,
      3-try backoff then Failed, temp cleanup on cancel/skip
- [x] WorkManager unique work + dataSync foreground notification with
      Pause/Cancel actions and receiver; Wi-Fi-only constraint
- [x] Koin binding in `src/downloads` module; downloads manifest
- [x] Compile gate (github + fdroid + playstore), one self-review,
      DOCS_DELTA, STATUS DONE
- [x] Narrow-scope continuation: §6 output contract enforced before Done
      (cover fetch, `.lrc` sidecar, USLT/SYLT embed readback; retry then
      Failed; Plain/None/Instrumental keep canonical text/status)
- [x] Narrow-scope continuation: active jobs pause resumably on metered
      network under Wi-Fi-only; cancelled foreground host pauses claims and
      explicitly appends a successor host (no unhosted background work)
- [x] Narrow-scope continuation: canonical root containment, sanitized
      segments/cache dirs, serialized no-clobber MP3+LRC publication with
      owned-only cleanup, library-wide WOAS/ISRC/Deezer duplicate detection
      (bounded TTL-cached index, also in `presence()`)
- [x] Narrow-scope continuation: recompile all flavors green, focused
      self-review, DOCS_DELTA/tasks updated
