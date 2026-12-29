# dl-stuck-fw12 — Downloads stuck in Matching/Queued forever

Why: On the POCO C75 release APK, enqueued downloads stay forever in an
analyzing-like stage (most likely `Matching audio…`, possibly Queued/Downloading
at progress 0) and never progress or fail. No terminal state, no user-readable
error, no recovery.

What changes:
- Reproduce on the ssilencce-mcp emulator (debug github APK, then debug-signed
  release) with logcat (WorkManager/DownloadWorker/NewPipe/OkHttp) and
  jobscheduler state; find the root cause.
- Defensive bounds in the pipeline: every match/network/encode stage gets a
  timeout; any exception (incl. timeout) moves the job to the retryable Failed
  state with a user-readable error instead of leaving it in an active stage.
- Recovery: a job whose worker died / was never hosted is recovered on next
  app start/resume instead of staying in an active stage forever.
- Verify end-to-end on the emulator that a song reaches Done (MP3 in the
  library folder, tags present) in both debug and debug-signed release.
  Evidence saved under this change folder. No UI redesign.
