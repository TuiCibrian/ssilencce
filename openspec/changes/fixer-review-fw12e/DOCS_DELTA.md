# DOCS_DELTA — fixer-review-fw12e

## Root causes (review findings)

- **H1 (video contrast):** the Aurora `songVideoBackdrop` gradients were fixed
  fractions of the outer Box, which includes insets/navigation padding, while the
  bottom column grows upward with extra info/quick access, Peek wraps its whole
  content and landscape puts controls in the right half-column; the legacy scrim used
  fixed top/bottom ramps that missed legacy Peek's wrapped content and landscape
  right-side controls. Fix: measure root and active control-column bounds and draw
  >= 0.88-alpha bands behind the measured column (Peek full wrapped height, portrait
  bottom column with 40 dp fade, landscape right column with 40 dp fade, top 128 dp
  strip) leaving the centre transparent; legacy scrim adds compact full gradient for
  Peek, strengthened ramps (0.88 by ~45 % height) and a right-column side band
  anchored at the cover edge for non-FullCover landscape styles.
- **M1 (main-thread diagnostics IO):** `PlaybackDiagnostics.onProcessStarted` read
  the session/death markers synchronously in `Application.onCreate` and `record()`
  synchronously loaded the log ring on first use (including `PlaybackService.onCreate`).
  Fix: marker scan and ring load run on the diagnostics executor; `record()`/`clear()`
  are memory-only until loaded; `loadLocked` merges persisted lines ahead of current
  in-memory entries (still last 200 lines); the background-death flag is published
  asynchronously and `MainActivity` registers a main-thread listener on resume (and
  clears it on pause) so the one-time prompt still appears.
- **L1 (raw Toast):** `PlaybackDiagnosticsDialog` used `Toast.makeText` for Copy,
  Share-unavailable and Clear; replaced with `AuroraFeedback.show` so the modal's
  feedback host places the message inside its window.
- **L2 (lost crop load error):** `ImageCropScreen` called `onError` and then
  `onCancel` in the same callback, so the finishing `ImageCropActivity` window
  released the queued snackbar. Fix: load failure closes with `RESULT_CANCELED` plus
  `image_crop_load_failed`; `ImageCropContract` returns `ImageCropResult`
  (`Success`/`Cancelled`/`LoadFailed`); all callers report `image_crop_load_failed`
  through their own host. Save failure keeps the editor open and still uses
  `showToast` inside the activity.

## docs/CODE_MAP.md

- `ui/screen/player/aurora/AuroraSongVideoScrim.kt` — **Responsibilities/Notes:**
  add `SongVideoScrimState`, `Modifier.songVideoScrimRoot(state)` and
  `Modifier.songVideoScrimAnchor(state, mode)` measuring `boundsInRoot()`;
  `Modifier.songVideoBackdrop(state)` draws black bands anchored to the measured
  control column (Peek full wrapped column 0.86→0.92, portrait bottom column with
  40 dp fade 0.88→0.94, landscape right column with 40 dp fade 0.88→0.94, top 128 dp
  strip 0.88→0.80→0) with transparent centre; remove the old fixed
  `songVideoBackdrop(landscape, compact)` portrait/compact/landscape fraction ramps.
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` — **Responsibilities:** applies
  `Modifier.songVideoScrimRoot(scrimState)` on the root Box and
  `songVideoBackdrop(scrimState)` when a fullscreen clip is active; applies
  `songVideoScrimAnchor` with `Peek`/`Landscape`/`Portrait` mode to the Peek column,
  landscape right column and portrait bottom column; removes the configuration-based
  `backgroundLandscape` brush selection.
- `ui/screen/player/video/SongVideoBackgroundHost.kt` — **Responsibilities:** legacy
  scrim top gradient now ends at `min(24 % h, 140 dp)` with 0.92/0.86→0; bottom ramp
  starts at 36 % and reaches 0.88 by ~45 % height (0.92–0.95 to the end); compact
  Peek full-height gradient 0.88→0.94; landscape non-FullCover styles add a
  right-column band from a 40 dp fade before the cover edge (0.90–0.95); constructor
  takes `compactScrim`/`sideControls`; text shadows and `visibleHostView()` unchanged.
- `ui/screen/player/cover/CoverPagerFragment.kt` — **Responsibilities:** add that
  `createBackgroundHost()` passes `compactScrim = NowPlayingScreen.Peek` and
  `sideControls = NowPlayingScreen != FullCover` to `SongVideoBackgroundHost`.
- `playback/PlaybackDiagnostics.kt` — **Responsibilities:** `onProcessStarted(context)`
  schedules reading/clearing `playback_diagnostics.session`/`.death` on the
  diagnostics executor and publishes the one-shot background-death flag
  asynchronously (notifies `setBackgroundDeathListener` on main when registered);
  `record()` is memory-only until loaded, `loadLocked` prepends persisted lines and
  keeps the last 200; `readEntries()`/`flushNow()` still load off-main; `clear()`
  clears memory and marks loaded. **Consumed by:** add `MainActivity` listener
  registration.
- `ui/screen/settings/PlaybackDiagnosticsDialog.kt` — **Responsibilities:** Copy,
  Share-unavailable and Clear report through `AuroraFeedback.show(...)` (hosted in
  the modal window), not raw Toast.
- `ui/screen/MainActivity.kt` — **Responsibilities:** registers
  `PlaybackDiagnostics.setBackgroundDeathListener(::maybeShowPlaybackDeathBatteryPrompt)`
  in `onResume` and clears it in `onPause` so the async startup death result still
  triggers the one-time battery prompt.
- `ui/screen/imagecrop/ImageCropActivity.kt` — **Responsibilities:** returns
  `RESULT_CANCELED` with `EXTRA_LOAD_FAILED` via `cancelLoadFailed()` on load
  failure; load failure no longer shows an in-activity snackbar before finishing;
  `showError`/`showToast` remains only for `image_crop_save_failed` while open.
  **Outputs:** `RESULT_OK` URI, plain canceled, or canceled + `image_crop_load_failed`.
- `ui/screen/imagecrop/ImageCropScreen.kt` — **Inputs/Responsibilities:** add
  `onLoadFailed` callback; load failure calls it once instead of
  `onError(image_crop_load_failed)` + `onCancel()`; save failure still reports
  `image_crop_save_failed` and keeps the editor open.
- `ui/screen/imagecrop/ImageCropModels.kt` — **Responsibilities/Outputs:** add sealed
  `ImageCropResult` (`Success(uri)`, `Cancelled`, `LoadFailed`); `ImageCropContract :
  ActivityResultContract<ImageCropRequest, ImageCropResult>` parses `RESULT_OK` URI,
  the load-failed extra, else canceled.
- `ui/screen/imagecrop/ImageCropLaunchers.kt` — **Responsibilities:** handles
  `ImageCropResult` (`Success` invokes `onResult(uri)`, `LoadFailed` shows
  `image_crop_load_failed` via `AuroraFeedback`, `Cancelled` no-op).
- Caller entries (`CreatePlaylistDialog`, `EditPlaylistDialog`,
  `AbsTagEditorActivity`, `BatchTagEditorActivity`, `LockScreenPreferencesFragment`,
  `AbsMainActivityFragment`, `ProfileEditSheet`/`SetupWizardScreen`/`Downloads*`/
  `ImageEditorScreen` via launcher) — note they now consume `ImageCropResult` and
  report `image_crop_load_failed` in their own feedback host on `LoadFailed`
  (AbsMainActivityFragment also clears the pending artist target).

## docs/FEATURES.md

- **Shared image crop/adjust editor** bullet: replace "Cancel or a load/save failure
  keeps the previous image and does not invoke the result" with "Cancel or a load
  failure keeps the previous image (a load failure closes the editor and the caller
  reports `image_crop_load_failed` in its own feedback host); a save failure keeps
  the editor open and reports `image_crop_save_failed`".
- **Action feedback** bullet: the diagnostics dialog's Copy/Share-unavailable/Clear
  feedback now uses `AuroraFeedback` inside the modal window (no visible raw Toast).
- **Playback diagnostics and interruption resilience** bullet: marker scan/ring load
  now run off-main asynchronously and the one-time death prompt still appears via the
  MainActivity resume/listener path.

## docs/MISSING_FEATURES.md / AGENTS.md / docs/agents/domain.md

- No changes required (condensed summaries remain accurate; optional note that
  `PlaybackDiagnostics` loads markers/log off-main and `ImageCropContract` returns
  `ImageCropResult`).

## ADR

- No new ADR required; follows existing decision 3A, ADR-084 (feedback) and ADR-089
  (diagnostics off-main).
