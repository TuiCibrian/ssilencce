# DOCS_DELTA — emulator-qa-downloads-fw12c

QA-only chunk: no source changes, no doc updates required. Full report:
`openspec/changes/emulator-qa-downloads-fw12c/QA_REPORT.md`. Raw evidence (not exported):
`runtime/verify/results/run12-fw12c/downloads/`.

## Decisions / notes

- **"Review & edit" wording for YouTube links.** For YouTube URLs the app's pre-enqueue editable review
  screen is the `Download from YouTube` metadata form (`DownloadsViewModel.resolveYouTubeLink` →
  `DownloadsPage.YouTubeForm`); the sheet titled `Review & edit` is only for catalog (Spotify/Deezer)
  tracks/collections. Cases 1–2 were verified on the YouTube metadata form and nothing was enqueued. If a
  literal `Review & edit` sheet was expected for YouTube links, that would be a brief wording mismatch, not
  an app failure (guide section 2 exception defines the editable metadata form for YouTube links).
- **Case 3 "relaunch stays there".** A cold relaunch returns to the app's default Home (Genres) destination;
  reopening Downloads from the drawer lands on Downloads home with an empty link field and no restored
  form/Review & edit draft. Snapshot file is absent immediately after Back and after relaunch.
- **Case 4 observation (separate from assigned pass criteria).** While offline, after attempt 1 failed with
  `no_audio_stream` the job stayed in `Downloading` (UI still showed "Downloading." with Cancel, no reason/
  Retry) for >2 min in the same process until the process was restarted and Downloads was reopened;
  `reconcileActiveStages` then resumed it, attempts 2 and 3 ran (backoff 10 s then 20 s) and the job reached
  `Failed`, after which the assigned Failed UI (short reason "Couldn't extract audio from YouTube.", "Copy
  details", Retry) verified. Worth a fixer look at backoff wake-ups while WorkManager's network constraint is
  unmet, but not counted as a FAIL of the assigned failed/cancelled-row presentation criterion.
- No network block occurred for the scoped cases (YouTube metadata resolved; no ML Kit model download or
  auto-translation was attempted; manual translation/favorites only). Protected ids were never enqueued;
  safe video id `dQw4w9WgXcQ` was used only for the failed/cancelled-job case with network disabled and no
  file was written.
