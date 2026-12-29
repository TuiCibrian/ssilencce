# fixer-review-fw12e — focused review fixes

## Why

The fw12e final review (`openspec/changes/review-fw12e/REVIEW.md`) found four
actionable issues: video chrome contrast under supported layouts (H1), main-thread
diagnostics file reads at startup (M1), raw Toast feedback in the diagnostics dialog
(L1) and dropped crop load-failure feedback (L2).

## What Changes

1. **H1 — video contrast anchored to the actual controls.** `AuroraSongVideoScrim`
   measures the player root and the active control column (`Peek`, portrait bottom
   column, landscape right column) and draws >= 0.88-alpha black bands behind the
   measured column plus the 128 dp top strip, keeping the video centre transparent
   (decision 3A). The legacy `SongVideoBackgroundHost` scrim uses the same stronger
   ramps, a full compact gradient for legacy Peek, and a landscape side band behind
   the right-side control column for non-FullCover styles.
2. **M1 — diagnostics reads off main.** `PlaybackDiagnostics.onProcessStarted`
   scans session/death markers on the diagnostics executor and publishes the
   background-death flag asynchronously (main-thread listener for `MainActivity`);
   `record()`/`clear()` are memory-only until the executor or off-main
   `readEntries()` loads and merges the persisted ring before current entries.
3. **L1 — diagnostics dialog feedback.** Copy, Share-unavailable and Clear use
   `AuroraFeedback.show(...)` so feedback is hosted inside the modal window instead
   of a raw platform Toast.
4. **L2 — crop load-failure feedback.** `ImageCropScreen` reports load failure via
   a dedicated callback; `ImageCropActivity` closes with `RESULT_CANCELED` plus the
   `image_crop_load_failed` extra; `ImageCropContract` returns `ImageCropResult`
   (`Success`/`Cancelled`/`LoadFailed`) and every caller (including the Compose
   picker launcher) reports the failure in its own feedback host.
