# dl-stuck-fw12 tasks

- [x] Reproduce on emulator (debug APK): logcat + jobscheduler + DB stage —
      debug pipeline itself completes match/download/encode quickly on the
      emulator; no stage is internally bounded, so a hung extractor/network
      call (POCO) pins the job forever (see DOCS_DELTA root cause).
- [x] Root cause identified: unbounded blocking extractor calls (no OkHttp
      callTimeout, no stage deadlines, Rhino CPU work uninterruptible by
      coroutine cancellation) + host-loss paths that can leave persisted
      active stages unclaimed; plus publish picking the direct path on a
      lying `canWrite()` probe.
- [x] Timeouts on match / audio stream fetch / encode / tagging / verify /
      lyrics / enrich stages; OkHttp callTimeout; download stall bound.
- [x] Exceptions/timeouts always land in retryable Failed with the existing
      localized error mapping (attempt counter + backoff unchanged).
- [x] Stale active-stage recovery on manager start (init) and resumeAll:
      WorkManager host probe clears a wedged host gate and re-hosts.
- [x] Emulator E2E: song reaches Done (MP3 + synced LRC + ID3v2.3 frames
      verified on host) — debug build. Evidence in this folder.
- [x] Emulator E2E: song reaches Done (MP3 + tags, ID3 verified on host) —
      debug-signed release build ("Shape of You"); evidence in this folder.
- [x] 3-flavor compile gate green (github/fdroid/playstore debug + github
      release compile; release assemble incl. lintVital green), self-review,
      DOCS_DELTA, STATUS
