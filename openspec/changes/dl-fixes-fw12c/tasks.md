# dl-fixes-fw12c — tasks

- [x] Shared all-shape `YouTubeUrlParser` (youtu.be, watch?v/&list/&start_radio,
      m., music., shorts, embed, live, v, youtube-nocookie, `?si=`, fragments,
      scheme-less, shared text, bare ids with leading `_`/`-`)
- [x] Matcher: non-blocking bounded calls on IO, extraction retry with cache
      clear, fresh `audioStream`, root-exception logging, `clearExtractionCache()`
- [x] Pipeline: video-id-keyed YouTube job ids, revive terminal jobs on
      re-enqueue, extraction cache clear on failure/retry, clean OkHttp client
      for NewPipe, R8 keep rule, manifest VIEW YouTube hosts
- [x] Review/form state: immediate ordered snapshot persistence, clear on
      cancel/back/confirm/enqueue, YouTube form back/clear, default home landing
- [x] Failed/cancelled UI: Failed treated as finished, Retry/download actions
      instead of spinner, active presence only for active jobs
- [x] Reconcile stale active stages on screen open (`reconcileActiveStages()`)
- [x] Actionable failures: category short reasons + Copy details action;
      tagged root-exception logging in matcher/pipeline/transcoder/tagger/worker
- [x] Tags: multi-value TPE1/TPE2/TCOM/TCON with configured separator,
      `composer` metadata + Review/YouTube form field, Deezer
      `Accept-Language: en` + uncached album detail, TCON real genre only,
      TXXX:LYRICS_STATUS, ID3v2.3, read-back verify
- [x] Format touched Kotlin files; compile gate green for github/fdroid/playstore
- [x] Self-review diff; write `DOCS_DELTA.md` and `STATUS`

Note: item 1 verification was metadata-only (parser + NewPipeExtractor JVM
probe); no download of `___5em4BNjg` or `H5eOMgssfbU` was completed and no
emulator was used (no device lease).
