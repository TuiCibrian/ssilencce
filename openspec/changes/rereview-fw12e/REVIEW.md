# REVIEW — rereview-fw12e (RUN 12 fw12e focused post-fix pass)

- **Reviewer:** `rereview-fw12e` (read-only; no source edits, no device, no build/lint,
  no subagents).
- **Prior review:** `review-fw12e/REVIEW.md` (verdict FAIL: H1, M1, L1, L2).
- **Delta inspected:** `git diff 15d41fab2eea5c4fab6ceb93a07f487c0855d771 880ff21868026b3d8852a795234c0409936b508f`
  = `fixer-review-fw12e`: **17 app source files** + 4 fixer openspec records
  (`proposal.md`, `tasks.md`, `DOCS_DELTA.md`, `STATUS`). The other files in the seeded
  tree delta (`AGENTS.md`, `docs/*`, ADR-089, `docs-playback-fw12e/*`) are inherited
  from `docs-playback-fw12e`, not edits by the fixer (the fixer records its docs input
  only in `fixer-review-fw12e/DOCS_DELTA.md`).
- **Fixer records read:** `fixer-review-fw12e/{proposal,tasks,DOCS_DELTA,STATUS}`; STATUS
  says DONE. Build evidence reused from the fixer gate log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\fixer-review-fw12e.log`
  (`BUILD SUCCESSFUL in 5m 7s`, `:app:lintGithubDebug` executed; `.stop` shows the daemon
  stopped). Integration gate log `_integration12.log` also exit 0.
- **Device:** none operated; no measurements re-run or invented.

## VERDICT: FAIL

M1, L1 and L2 are fixed, and the Aurora side of H1 is fixed for every Aurora layout
(Peek, Plain/portrait with extra info/quick access, landscape, all styles). One concrete
**H1 blocker remains in the legacy player**: with the legacy appearance (still the
default for existing installs and selectable for every install), **FullCover style in
landscape** places its title/artist/favorite/menu row at the top of a tall bottom control
block that sits above/at the start of the fixed bottom scrim ramp, so the controls still
fall below WCAG AA on a white video frame.

---

## Closure table

| # | Finding | Verdict | Evidence in fixer delta |
|---|---|---|---|
| H1 | Video gradient/local contrast covers actual controls in every style/Peek/orientation; WCAG AA on white frames; no global uniform scrim | **FAIL (Aurora fixed; legacy FullCover landscape remaining)** | Aurora: `AuroraSongVideoScrim.kt` measures root + active column and draws strong bands anchored to it (`drawPeekBackdrop`, `drawPortraitBackdrop`, `drawLandscapeBackdrop`, `drawTopStrip`), `AuroraPlayerScreen.kt:197,200,548,571,599` attaches root/anchors for Peek/landscape/portrait. Legacy: `SongVideoBackgroundHost.kt` strengthens top/bottom ramps, adds full compact Peek gradient and a landscape side band; `CoverPagerFragment.kt:661-662` passes `compactScrim`/`sideControls`. **Remaining:** legacy FullCover landscape (`sideControls=false`, `compactScrim=false`) uses only the fixed bottom ramp starting at 0.36 h and reaching 0.88 at ≈0.45 h while its control block starts at ≈0.36–0.40 h. See below. |
| M1 | Synchronous diagnostics log/marker reads on main in `App.onCreate`/`PlaybackService.onCreate` | **CLOSED** | `PlaybackDiagnostics.kt:111-164` runs the session/death marker scan on the single-thread executor and publishes the one-shot death flag asynchronously; `record` (`:183-197`) no longer calls `loadLocked` and is memory-only; `loadLocked` (`:360-378`) runs only from `flushNow` (executor) and `readEntries` (IO caller) and prepends persisted lines to current entries (last 200); `clear` (`:258-264`) is memory-only; `readEntries`/`clear` are called only under `Dispatchers.IO` in `PlaybackDiagnosticsDialog.kt:86,137`; `MainActivity.kt:162-168` registers/clears a main-thread listener and `maybeShowPlaybackDeathBatteryPrompt` still consumes the flag (`MainActivity.kt:482-491`). All listener/publish interleavings keep the one-shot prompt. |
| L1 | Raw platform Toast in `PlaybackDiagnosticsDialog` | **CLOSED** | `PlaybackDiagnosticsDialog.kt:107-140` Copy, Share-unavailable and Clear now call `AuroraFeedback.show(...)`; `Toast` import/calls removed; `AuroraModalContent` hosts `AuroraFeedbackWindowHost` (`AuroraModal.kt:243`) so the message renders inside the modal window. |
| L2 | Crop load-failure feedback dropped when the finishing crop activity releases its overlay | **CLOSED** | `ImageCropScreen.kt:104,111,130-134` reports load failure through `onLoadFailed` (no `onError` + `onCancel` pair); `ImageCropActivity.kt:86-90,104` closes with `RESULT_CANCELED` + `EXTRA_LOAD_FAILED`; `ImageCropModels.kt:131-158` defines `ImageCropResult` (`Success`/`Cancelled`/`LoadFailed`) and parses the extra; all 6 direct contract callers and the Compose `rememberImageCropPickerLauncher` handle `LoadFailed` and show `image_crop_load_failed` in their own feedback host (list below); save failure keeps the editor open and still uses in-activity feedback. |

---

## Remaining blocker

### H1 (remaining) — Legacy FullCover landscape controls sit above/at the start of the bottom ramp on white video frames

- **Files/lines:**
  - `app/src/main/java/com/ssilencce/ui/screen/player/cover/CoverPagerFragment.kt:655-663`
    (`sideControls = nps != NowPlayingScreen.FullCover`, `compactScrim = nps == Peek`;
    legacy scrim is painted whenever `!Preferences.isAuroraAppearance`)
  - `app/src/main/java/com/ssilencce/ui/screen/player/video/SongVideoBackgroundHost.kt:285-305,348-350`
    (`buildBottomShader`: `start = h * BOTTOM_START_FRACTION` with
    `BOTTOM_START_FRACTION = 0.36f`; stops `0, .04, .10, .14, .25, .50, 1` → alphas
    `0, .35, .78, .88, .92, .94, .95`, so 0.88 is only reached at
    `0.36 + 0.14 × 0.64 = 0.4496 h`; `onDraw` draws it over `h * 0.36 .. h` at `:236-240`)
  - `app/src/main/res/layout-land/fragment_full_cover_player.xml:106-117`
    (`playbackControlsContainer` is bottom-anchored, full-width, `layout_height="wrap_content"`)
  - `app/src/main/res/layout-land/fragment_full_cover_player_playback_controls.xml:1-210`
    (root `ConstraintLayout` `wrap_content`; `titleContainer` with title/artist/favorite/menu
    at the top, then progress slider with 16 dp vertical margins, 56 dp FAB + 16 dp bottom
    margin, and `songInfo` with 8 dp top + 16 dp bottom margins)
  - `app/src/main/java/com/ssilencce/ui/screen/player/styles/fullcoverstyle/FullCoverPlayerFragment.kt:93-104`
    (legacy FullCover hides its own `mask`/`top_mask` while video is active, so the host
    scrim is the only bottom backdrop)
  - `app/src/main/java/com/ssilencce/util/Preferences.kt:159-160` and `App.kt:123-127`
    (legacy appearance is the default for existing installs; Aurora is only default for
    new installs, and both remain selectable)
- **Trigger / exact reproduction:**
  Use the legacy appearance (`aurora_appearance=false`), Now Playing style **FullCover**,
  enable a song video in **Fullscreen background** mode, rotate to **landscape**, and show
  a white/bright video frame. `SongVideoBackgroundHost` is created with
  `paintScrim=true`, `compactScrim=false`, `sideControls=false`; the control block is
  bottom-aligned and ~246–258 dp tall (title ~50–62 dp + slider 48 dp + 32 dp margins +
  FAB 56 dp + 16 dp margin + song info 20 dp + 24 dp margins). On common 1080×2400 phones
  at 420–440 dpi the landscape height is 393–411 dp, so the top of the block (title,
  artist, favorite/menu icon buttons) is at ≈135–165 dp = **≈0.34–0.40 h**. The bottom
  ramp starts at 0.36 h with alpha 0 and reaches 0.35 at ≈0.386 h, 0.78 at ≈0.424 h and
  0.88 only at ≈0.45 h; the top control row therefore gets black alpha **≈0–0.5** (on a
  393 dp height the top row is essentially outside the ramp).
- **Impact:** The brief requires the video chrome to keep controls at WCAG AA on a
  worst-case white frame in every style/orientation. White/near-white title/artist/song
  text needs black alpha ≥ ≈0.54 for 4.5:1 and muted text (#A5A5A5, relative luminance
  ≈0.376) needs ≥ ≈0.77; white icon buttons need ≥ ≈0.47 for 3:1. At alpha 0–0.5 the
  FullCover landscape title row and favorite/menu buttons are unreadable/invisible on a
  white frame (text shadow does not satisfy the contrast contract). The fixer's new
  legacy side band is deliberately skipped for FullCover, and the fixed bottom ramp still
  assumes controls start below 45 % height, which is false for this layout in landscape.
- **Smallest fix:** Anchor the legacy bottom band to the actual control block like
  Aurora does: in `SongVideoScrimView` (or `SongVideoBackgroundHost`) locate the
  `playbackControlsContainer`/controls fragment view (or measure the control block top
  in root coordinates via an `OnLayoutChangeListener`/`getLocationInWindow`) and draw
  the strong 0.88–0.94 band from its measured top edge (with a ~40 dp fade above), at
  minimum for the landscape FullCover case. Keep the top strip and keep the centre
  transparent (decision 3A).

---

## Verified details (no further blockers)

### H1 — Aurora (all styles/Peek/portrait/landscape) — PASS

- `AuroraSongVideoScrim.kt` records `boundsInRoot()` for the player root and the active
  content column and converts the anchor to root-local coordinates (`:44-70,89-90`).
  - **Peek:** `drawPeekBackdrop` fills from the measured wrapped column top to the root
    bottom at 0.86→0.89→0.92 black alpha (`:140-157`); all Peek rows (80 dp row, extras,
    action row, progress, transport) are inside the anchored column, including the
    bottom inset/navigation padding that previously diluted the fractions. The compact
    card is the whole content, so this is a compact gradient, not a fullscreen uniform
    scrim.
  - **Portrait / Plain with extra info or quick access:** `drawPortraitBackdrop` puts
    0.88→0.94 from the measured bottom column top down, with only a 40 dp fade above it
    (`:163-191`); extra info (48 dp), quick-access row and scheduled-repeat chip grow the
    column upward and the band moves with it. Above the fade the cover area stays clear.
  - **Landscape:** `drawLandscapeBackdrop` puts 0.88→0.94 from the measured right column
    left edge to the right edge, with a 40 dp fade before the column (`:197-225`); the
    left cover/centre stays transparent.
  - **Top strip:** `drawTopStrip` draws 0.88→0.80→0 over the top `min(height, 128 dp)`
    (`:122-137`).
  - Anchor/root state writes only on changed bounds (`:50-70`) and is read in
    `drawBehind`, so there is no recomposition loop; `AuroraPlayerScreen.kt` attaches the
    anchors in every branch (`:548` Peek, `:571` landscape, `:599` portrait) and the root
    modifier at `:197,200`.
  - Contrast check: over white, black alpha 0.88 leaves gray ≈0.12 (luminance ≈0.013),
    giving muted #A5A5A5 (luminance ≈0.376) ≈6.9:1 and secondary #C4C4C4 ≈9.6:1, above
    AA; icons ≥3:1. Peek starts at 0.86 (≈6.3:1 for muted), still above the 0.77
    threshold. Centre transparency per decision 3A is preserved.

### H1 — Legacy (all other styles) — PASS except FullCover landscape

- Legacy Peek gets the full compact gradient 0.88→0.91→0.94 over the wrapped Peek root
  (`SongVideoBackgroundHost.kt:221-228,250-265`), matching the legacy Peek layout
  (`fragment_peek_player.xml` wraps content in the fragment root).
- Non-Peek top strip: 0.92→0.86→0 over `min(24 % h, 140 dp)` (`:267-283`); covers the
  top toolbar/controls (legacy toolbar icons are 3:1-safe well inside the strip).
- Non-Peek portrait bottom ramp: starts at 0.36 h, reaches 0.88 at ≈0.45 h, 0.94–0.95
  toward the bottom (`:285-305`). Portrait controls in Default/Plain/Gradient/M3/
  Expressive/FullCover start at ≈0.52–0.70 h on typical phones (FullCover's portrait
  container is 4:3 of width, bottom-aligned), so all are on ≥0.88. Legacy plain title at
  the top is on the top strip.
- Landscape side band: `sideControls = nps != FullCover` draws 0.90→0.95 from
  `coverEdge = height - 32 dp` to the right edge with a 40 dp fade before it
  (`:241-246,307-341`). Legacy landscape layouts place the cover as a square with 16 dp
  top/bottom margins for Default/Gradient/Plain/Expressive (cover right edge =
  `height - 32 dp`, controls start exactly at the solid edge) and 12 dp margins for M3
  (cover right edge = `height - 24 dp`, 8 dp inside the solid band). The title/controls
  in those styles all start at/after the cover right edge. Legacy FullCover is the only
  landscape style excluded from the side band and is the blocker above.

### M1 — PASS

- No remaining main-thread diagnostics file IO:
  - `onProcessStarted` (`PlaybackDiagnostics.kt:111-154`) only calls `initialize`
    (assigns context) on the caller; marker reads/deletes and the restart record run on
    the single-thread executor.
  - `record` (`:174-197`) captures the snapshot and mutates the in-memory ring only;
    persistence is queued via `scheduleFlush` on the executor.
  - `flushNow` (`:335-358`) loads the persisted ring (`loadLocked`, `:360-378`) and
    writes the log/session marker on the executor. `loadLocked` now prepends persisted
    lines to already-recorded in-memory lines and keeps the last 200, so early records
    (e.g. `SERVICE_CREATED`) are not lost when the first flush loads an older ring.
  - `readEntries`/`clear` are only called from `PlaybackDiagnosticsDialog` under
    `Dispatchers.IO` (`PlaybackDiagnosticsDialog.kt:86,137`); no other callers found.
  - `recordTeardown` marker write is still dispatched to the executor (`:236-242`).
- Async death flag: `publishBackgroundDeath` (`:156-164`) sets the one-shot flag and
  posts to the main handler only when a listener is registered; `MainActivity.onResume`
  registers `::maybeShowPlaybackDeathBatteryPrompt` and calls it immediately
  (`MainActivity.kt:160-164`), `onPause` clears the listener (`:166-169`). All
  interleavings (scan finishes before resume, after resume, during pause, posted runnable
  after consume) either invoke the listener while the flag is pending or leave the flag
  for the next resume; no double prompt and no lost prompt.

### L1 — PASS

- `PlaybackDiagnosticsDialog.kt` has no `Toast` import or call; Copy (`:107-111`),
  Share-unavailable (`:124-128`) and Clear (`:135-140`) call `AuroraFeedback.show(...)`
  with strings resolved in composition (`stringResource`), and `AuroraModalContent`
  registers `AuroraFeedbackWindowHost` in the modal window (`AuroraModal.kt:243`).

### L2 — PASS

- `ImageCropResult` + `ImageCropContract` (`ImageCropModels.kt:131-158`):
  `RESULT_OK` with URI → `Success(uri)`; otherwise `EXTRA_LOAD_FAILED=true` →
  `LoadFailed`; else `Cancelled`.
- `ImageCropActivity.cancelLoadFailed()` (`ImageCropActivity.kt:86-90`) sets
  `RESULT_CANCELED` with `EXTRA_LOAD_FAILED=true` and finishes; `ImageCropScreen` calls
  `onLoadFailed` once on decode failure (`ImageCropScreen.kt:130-134`). Save failure
  still calls `onError(image_crop_save_failed)` while the editor stays open
  (`ImageCropScreen.kt:280`).
- All 11 routed entry points handle `LoadFailed` in their own host:
  - Direct contract: `CreatePlaylistDialog.kt:60-66`, `EditPlaylistDialog.kt:61-66`,
    `AbsTagEditorActivity.kt:74-79`, `BatchTagEditorActivity.kt:47-52`,
    `LockScreenPreferencesFragment.kt:51-56` (`showToast` → `AuroraFeedback`),
    `AbsMainActivityFragment.kt:92-107` (clears pending artist target via
    `handleCroppedArtistImage(null)` and shows `image_crop_load_failed`).
  - Compose launcher `rememberImageCropPickerLauncher` (`ImageCropLaunchers.kt:36-49`,
    `stringResource` resolved during composition): `ProfileEditSheet.kt:74`,
    `SetupWizardScreen.kt:118`, `DownloadsReviewEdit.kt:228`,
    `DownloadsYouTubeForm.kt:64`, `ImageEditorScreen.kt:141` all show
    `image_crop_load_failed` via `AuroraFeedback` on `LoadFailed` and ignore `Cancelled`.
- No caller of `ImageCropContract`/`ImageCropRequest` was missed; no direct
  `startActivityForResult` use of `ImageCropActivity` exists.

### Fixer delta scope / regression check — PASS

| File (fixer delta) | Needed for | Notes |
|---|---|---|
| `playback/PlaybackDiagnostics.kt` | M1 | executor marker scan/ring load, memory-only record/clear, merge, async death flag |
| `ui/screen/MainActivity.kt` | M1 | main-thread listener register/clear for the async death prompt |
| `ui/screen/settings/PlaybackDiagnosticsDialog.kt` | L1 | Toast → AuroraFeedback |
| `ui/screen/imagecrop/ImageCropModels.kt` | L2 | `ImageCropResult` + contract parse |
| `ui/screen/imagecrop/ImageCropActivity.kt` | L2 | `cancelLoadFailed` result extra |
| `ui/screen/imagecrop/ImageCropScreen.kt` | L2 | `onLoadFailed` callback |
| `ui/screen/imagecrop/ImageCropLaunchers.kt` | L2 | Compose launcher handles `ImageCropResult` |
| `ui/component/base/AbsMainActivityFragment.kt` | L2 | artist-image contract result handling |
| `ui/component/base/AbsTagEditorActivity.kt` | L2 | tag editor contract result handling |
| `ui/dialogs/playlists/CreatePlaylistDialog.kt` | L2 | playlist cover contract result handling |
| `ui/dialogs/playlists/EditPlaylistDialog.kt` | L2 | playlist cover contract result handling |
| `ui/screen/settings/LockScreenPreferencesFragment.kt` | L2 | wallpaper contract result handling |
| `ui/screen/tageditor/BatchTagEditorActivity.kt` | L2 | batch cover contract result handling |
| `ui/screen/player/aurora/AuroraSongVideoScrim.kt` | H1 | measured root/column bands |
| `ui/screen/player/aurora/AuroraPlayerScreen.kt` | H1 | root + Peek/landscape/portrait anchors |
| `ui/screen/player/cover/CoverPagerFragment.kt` | H1 | passes legacy `compactScrim`/`sideControls` |
| `ui/screen/player/video/SongVideoBackgroundHost.kt` | H1 | stronger legacy ramps/compact Peek/side band |
| `openspec/changes/fixer-review-fw12e/*` (4) | record | proposal/tasks/DOCS_DELTA/STATUS |

- No unrelated files, no scope creep, no version/build/schema/string/translation edits,
  no maintained-doc edits by the fixer. The extra legacy scrim work is within H1's
  "every style" requirement, not scope creep.
- No regression found in the changed paths: `record` memory-only still preserves
  persisted history via `loadLocked` merge; `MainActivity` listener is cleared on pause;
  `AbsMainActivityFragment` cancel now clears the pending artist target (consistent with
  other callers); legacy scrim shader rebuilds on size/color changes and keeps
  `paintScrim=false` for Aurora; no raw Toast remains in the diagnostics dialog; all
  contract callers compile against the sealed result (fixer gate BUILD SUCCESSFUL).

## Evidence limits

- Source/static review only; no emulator/device, build or lint run by this reviewer. H1
  legacy FullCover landscape is reproducible by layout/geometry inspection and the
  stated trigger; device pixel verification remains for QA. If H1 were read as scoped
  only to Aurora, the Aurora findings are closed and M1/L1/L2 are closed; under the
  brief's explicit "every style/Peek/orientation" acceptance the legacy FullCover
  landscape gap is a blocker.
