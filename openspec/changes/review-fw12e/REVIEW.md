# REVIEW — review-fw12e (RUN 12 fw12e final wave)

- **Reviewer:** `review-fw12e` (read-only; no source, resource, build or maintained-doc edits; no
  device/emulator use; no subagents).
- **Baseline tree:** `5e589e39bcf419a38132f15f02a5143969e9599b` (per brief). The seeded
  `.orchestra/PATCH_BASE` in this worktree equals the current tree (`15d41fab...`), not the
  pre-wave baseline, so the review delta was computed against `5e589e39`.
- **Reviewed delta:** 181 files (source, resources, strings, docs, fw12e worker/fixer/merger
  openspec artifacts).
- **Skills applied directly (no subagents, per protocol):** `code-review` (Standards + Spec),
  `code-security`, `compose-performance-audit`, `android-accessibility`.
- **Build evidence:** reused the completed integrated five-task gate
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\fw12e-5task-20261220-173515.log`
  (`:app:assembleGithubDebug :app:lintGithubDebug :app:assembleFdroidDebug
  :app:assemblePlaystoreDebug :app:assembleGithubRelease`, BUILD SUCCESSFUL in 8m 22s, exit 0;
  no `e:`/lint errors). The source/resource trees of this worktree match the built
  `_integration12` tree (the only differences are later docs-playback files outside this
  worktree); no source rebuild was run by this reviewer.
- **Device:** none operated. Device QA evidence from the worker QA reports was read as evidence;
  no measurements were re-run or invented.

## VERDICT: FAIL

One high-impact readability/theming contract failure (worst-case video contrast on supported
layouts/styles), one performance/battery startup regression (main-thread diagnostics file IO),
and two low-severity feedback/error-reporting gaps are concrete and actionable. Queue
persistence, single-song activation, queue drag, profile artist attribution/images, static-image
crop routing (including the explicit EVERYWHERE check and the animated GIF/video exception),
flavor isolation, Koin graph and the five-task gate otherwise pass source review.

---

## High

### H1 — [Aurora video backdrop] Gradient ramps do not cover the actual controls in Peek, portrait
with extra info/quick access, or landscape; controls fall below WCAG AA on a white frame

- **Files/lines:**
  - `app/src/main/java/com/ssilencce/ui/screen/player/aurora/AuroraSongVideoScrim.kt:57-70`
    (`portraitBrush`: transparent through 0.44 h, 0.42 at 0.54 h, 0.70 at 0.58 h, 0.82 at 0.61 h,
    0.88 at 0.68 h)
  - `AuroraSongVideoScrim.kt:72-83` (`compactBrush` used for Peek: 0.48 at 0.30 h, **0.10 at
    0.44 h, 0.24 at 0.54 h**, 0.72 at 0.68 h)
  - `AuroraSongVideoScrim.kt:85-95` (`landscapeBrush`: transparent through 0.34 w, 0.52 at 0.48 w,
    0.78 at 0.54 w, 0.87 at 0.60 w)
  - `app/src/main/java/com/ssilencce/ui/screen/player/aurora/AuroraPlayerScreen.kt:194-206`
    (backdrop draws on the full outer Box, including `windowInsetsPadding` + bottom navigation
    padding, while the gradient stops are fractions of that outer Box)
  - `AuroraPlayerScreen.kt:252-276` (extras/quick-access rows inserted above the action row and
    add height to the bottom column), `:543-554` (Peek layout order: 80 dp row, extras, actionRow,
    progress, transport), `:561-571` (landscape right column), `:584-598` (portrait bottom
    column), `:277-283` (action row anchor/content).
- **Trigger / exact reproduction:**
  1. **Peek (default style supported by Aurora) with Fullscreen background video:** enable a
     song video (Fullscreen background), choose Now Playing screen style **Peek**, and show a
     bright/white video frame. The Peek content is ~270–300 dp tall (`heightIn(max=screenHeight)`
     + wrap content) while the Box also includes ~88 dp of bottom insets/navigation padding;
     the action row sits at roughly 27–42% of the Box height where `compactBrush` alpha is
     ~0.48 down to ~0.10 (the mid-band is nearly transparent), and the progress row overlaps the
     0.10–0.24 gap. `AuroraDesign.secondary` (#C4C4C4) needs alpha >= ~0.68 and muted
     (#A5A5A5) >= ~0.76 over white; icons/tints need >= 3:1. Controls/labels are unreadable on a
     white/light clip even though only the default video feature is used.
  2. **Portrait with supported extras:** enable **Show extra info** (48 dp row) or add quick
     access actions (or a scheduled-repeat chip). These rows render **above** the action row and
     move metadata upward inside the bottom column. On a typical 800 dp outer Box, metadata
     starts near 0.56 h with extra info (ramp alpha ~0.55–0.59), and near 0.48 h with quick
     access added (ramp ~0.06) instead of the ~0.62 h assumed by QA. Secondary/muted artist or
     album text then has ~1.7–2.8:1 contrast over a white frame.
  3. **Landscape:** the right control column starts around x = 0.50 w + 6 dp where the horizontal
     ramp is only ~0.61 alpha (below 0.68/0.76 for secondary/muted icons and labels and below
     the 0.82 plateau), so white-frame contrast fails on the left side of the control column.
- **Impact:** The brief requires the lighter video UI "keep controls at WCAG AA on a worst-case
  white frame (and remain readable on busy frames)". The new gradients are anchored to fractions
  of the wrong bounds (outer Box with insets/padding) and assume a single fixed bottom-block
  height; supported layouts move controls into transparent/low-alpha bands. Default Peek style
  fails without changing any advanced option.
- **Smallest fix:** Anchor the dark bands to the actual content block instead of fixed outer-Box
  fractions: use a bottom gradient that reaches >= 0.82 at the top of the bottom content column
  (measure the column/layout bounds, or make the bottom band solid >= 0.82 from the first
  control row down), make the Peek ramp cover the full wrapped content height with >= 0.82 behind
  its row/actions/progress/transport, and for landscape put the strong band behind the whole
  right column (or draw per-column scrims under the controls). Keep the centre transparent as
  intended; verify the Peek, extra-info, quick-access and landscape cases analytically/on device.

---

## Medium

### M1 — [Playback diagnostics / startup performance] Synchronous log/marker file reads on the
main thread in `Application.onCreate` and `PlaybackService.onCreate`

- **Files/lines:**
  - `app/src/main/java/com/ssilencce/App.kt:94` (`PlaybackDiagnostics.onProcessStarted(this)` in
    `Application.onCreate`)
  - `app/src/main/java/com/ssilencce/playback/PlaybackDiagnostics.kt:99-105`
    (`onProcessStarted` reads `playback_diagnostics.session` and `.death` with
    `readTextOrNull`)
  - `PlaybackDiagnostics.kt:155-172` (`record` calls `loadLocked(ctx)` on the caller thread when
    `!loaded`; `loadLocked` at `:336-340` calls `readTextOrNull(file)`, which does
    `file.readText` at `:344`)
  - `app/src/main/java/com/ssilencce/playback/PlaybackService.kt:1091-1092`
    (`initialize` + first `record("SERVICE_CREATED")` in `onCreate` also hits `loadLocked` on the
    main thread when the log was not loaded in App)
- **Trigger / exact reproduction:** Normal cold start after any session that left a session or
  death marker, or any cold start (first diagnostics record loads the log file), plus service
  creation in a process without App's first record. Run with StrictMode disk-read detection or a
  startup trace; `Application.onCreate` performs two synchronous `File.readText` calls and the
  first `record` performs a third reading up to the 200x400-char log.
- **Impact:** Main-thread disk IO at app and service startup contradicts the documented "main
  thread never touches the log file" claim and the protocol's off-main IO/performance rule;
  small files still add startup jank and can trip StrictMode/ANR detectors.
- **Smallest fix:** Load the session/death markers and the existing log ring on the diagnostics
  single-thread executor and publish the one-shot `pendingBackgroundDeath` flag/atomic result
  asynchronously (or via a main-handler callback); make `record()`/`clear()` memory-only until
  the executor has loaded, or trigger an asynchronous load-and-flush instead of calling
  `loadLocked` on the caller thread. Keep `flushNow`/`readEntries` off-main as they already are.

---

## Low

### L1 — [Feedback placement] `PlaybackDiagnosticsDialog` uses raw platform `Toast` for visible
UI feedback

- **Files/lines:** `app/src/main/java/com/ssilencce/ui/screen/settings/PlaybackDiagnosticsDialog.kt:107-111`
  (Copy), `:116-129` (Share action / unavailable), `:134-140` (Clear) call `Toast.makeText`.
- **Trigger:** Open Settings > Advanced > Playback diagnostics and tap Copy, Share with no
  available target, or Clear.
- **Impact:** The dialog is a visible Aurora modal with a registered in-window feedback host;
  the raw Toast is not anchored by the feedback contract and renders at the screen bottom outside
  the dialog's anchored action row instead of inside the modal feedback host, contradicting the
  feedback-placement brief ("Toasts remain only for service/background callers and the invisible
  video-picker host").
- **Smallest fix:** Replace the three `Toast.makeText` calls with `AuroraFeedback.show(...)`
  (the modal's `AuroraFeedbackWindowHost` already owns placement inside that window), or render
  inline confirmation text in the dialog.

### L2 — [Image crop] Load-error feedback is queued and then dropped when the finishing crop
activity releases its overlay

- **Files/lines:** `app/src/main/java/com/ssilencce/ui/screen/imagecrop/ImageCropScreen.kt:115-133`
  (`loadFailed` effect calls `currentOnError(R.string.image_crop_load_failed)` and immediately
  `currentOnCancel()`); `ImageCropActivity.kt:65-68,79-88` (`showError` routes through
  `showToast`, which goes to `AuroraFeedback`; `cancel()` calls `finish()`);
  `extensions/ContextExt.kt:131-151` (`showToast` routes to `AuroraFeedback`).
- **Trigger:** Pick an unreadable/corrupt image (for example a text file renamed `.jpg`, or a
  URI whose stream fails) in any routed static-image entry point.
- **Impact:** `AuroraFeedback.show` attaches the snackbar overlay to the resumed
  `ImageCropActivity` one frame before `finish()` destroys that window and releases the
  overlay; the user sees the editor close silently with no load-failure message. The previous
  image is preserved, but the required error feedback is lost.
- **Smallest fix:** Report the load failure to the caller after cancellation (for example a
  result/failure flag or edge-case message handled by the caller's host), or keep the crop
  activity open with an inline error/retry state instead of finishing in the same callback;
  do not rely on a snackbar hosted by the activity that is immediately finishing.

---

## Area checks (Standards + Spec)

| Area | Verdict | Notes |
|---|---|---|
| Queue persistence / order / restore barrier / process death | **PASS** | `PlaybackStateWriter` serializes on one application IO scope; one Room transaction writes active named-queue rows + legacy mirror; synchronous `SharedPreferences.commit` follows; snapshots coalesce per main-loop turn (no 500 ms timer/per-frame writes); restore drains pending writes, clears stale active bindings, prioritizes active named queue snapshot, applies queue-scoped shuffle state/order only when `queue_id` matches, legacy mirror/global prefs fallback only; direct active-queue replaces/updates and outgoing shuffle save use `runOrdered`; `MOVE_QUEUE_BLOCK` and switched queue wait for durable writer completion. Existing queue-persist QA evidence covers force-stop/relaunch dragged order, Play next, shuffle on/off; not every close path was device-measured (per QA limitations). |
| Single-song list activation / source identity / no merge / no flash | **PASS** | `SongAdapter` row taps and flat/Tags/Search/Folders callers use `openSongs`; `openQueue(startAtRequested=true)` forces `shuffleMode=Off`, skips same-source Merge, skips preserve-current, starts tapped song at 0 playing; sources are distinct per playlist/album/artist/album-artist/composer/genre/year/folder/tag/search/smart list; `playNamedQueueSong` passes `shuffleEnabledOverride=false`; QueueScreen bridges shown stored rows key-for-key, highlights tapped stored index immediately, clears on settle/queue change; bulk Play-all/Play/Shuffle menu paths keep existing Merge/preserve-current/typed shuffle behavior; Tags row taps now follow `songClickAction`. Note: single-row overflow `action_play` shares `openSongs` and therefore now also gets tap semantics; consistent with single-song activation, not treated as a regression. |
| Drag anchoring / commit-once | **PASS** | Single-row compact compensation is outside `clipToBounds()`/`animateContentSize`; viewport conversion adds shared 8 dp top padding; press + touch slop pre-drag anchor; anchor scroll uses 180 ms compaction shift; block drag tracks live pointer, refreshes target from layout passes, resolves fresh target at release; zero-movement guard; drops resolve in post-compaction viewport coordinates; commit once. Device QA retested only `nonactive-top` pickup (0 px error, visible through hold per fixer QA_REPORT); remaining modes stay pending final QA as documented. |
| Video lyrics timer / lifecycle / accessibility / reduce-motion | **PASS (except H1)** | `VideoOverlayLyrics`: 4 s auto-collapse restarted by interaction (450 ms throttle)/selection, Back collapses expanded first, selection keeps expanded, collapsed current line + translation live region, expand/collapse actions/state, TalkBack pill/backdrop semantics; reduce-motion disables Crossfade and smooth-progress frame loop; blank lines skipped; unsynced short scrollable block; legacy/Aurora/Fullscreen overlay gradient-only chrome; AbsPlayerFragment hides/restores siblings for transparent fullscreen lyrics and restores on close/host loss; CoverPager releases host on pause/screen-off/hidden panel and notifies backdrop; legacy masks hide/restore; Normal no-video/In-cover path unchanged. |
| Profile current-song artist aggregation / same artwork pipeline | **PASS** | `ProfileArtistResolver` resolves played song artists by current library song id via `TagSplitResolver` with configured settings; legacy `/` `\` split only for missing songs; DAO per-song count/first-play queries; favorites/top lists/recap/discoveries/achievements/share card all use resolved data; `ProfileArtistImage`, `loadRecapArtistBitmaps`, `loadArtistImageBitmap` use the shared `Artist`/`ArtistImage` Coil mapper/keyer/fetcher pipeline (custom, Deezer, cover fallback) with constraints-size resolver/revision; `ProfileFragment.onArtistImageChanged` reloads and revision reaches rows; `ProfileViewModel` gets existing Koin `CustomArtistImageManager` (no cycle). |
| Image crop / URI grants / bounded memory / EXIF / off-main IO / output / cancel / saved state / accessibility / ALL entry points | **PASS (except L2)** | Shared Compose editor: 1x–8x pinch/pan, rotate 90° (0–3), Free/1:1/4:5/16:9, reset, 48 dp zoom/pan/rotate/reset controls + preview custom actions/state/live region, circular avatar preview, saveable transforms/aspect/saving (export resumes after process recreation), Back blocked while saving; decode/export off main via `Dispatchers.IO`; bounded exact sample size (cap 1600/2048 working), EXIF orientation applied for all 8 orientations; single crop/encode with avatar <300 KiB fallback; cache output validated (canonical cacheDir containment, JPEG SOI/EOI, dimensions <=1600), atomic copy/replace keeps previous on failure; all static pickers routed: ProfileEditSheet, SetupWizard, Create/EditPlaylist, AbsMainActivityFragment artist image (both PickVisualMedia and legacy GetContent), AbsTagEditorActivity/ArtistTagEditorActivity, BatchTagEditorActivity, DownloadsReviewEdit, DownloadsYouTubeForm, LockScreenPreferencesFragment (copied to files/lock_screen/wallpaper.jpg), ImageEditorScreen both background launch sites (EditBackground preset + `ImageEditStore` validated crop handoff). |
| Crop entry explicit EVERYWHERE check — `SongVideoPickerActivity` | **PASS (justified animated semantic)** | Picker feeds `SongVideoStore.import`, which accepts only `video/mp4`, `video/x-m4v`, `application/mp4`, `video/webm`, `image/gif` after magic-byte verification; static JPEG/PNG are rejected before any store mutation. Accepted clips keep original bytes (no transcode) and are played as animated overlays behind the song video; the existing `SongVideoCropScreen` is the correct transform editor (scale 1–4x + normalized pan, reset/Done/Cancel, saveable state, 48 dp controls, live-region contentDescription/state + custom actions, preview aspect from media). The static image editor's raster crop-to-JPEG/rotate/aspect semantics do not apply without re-encoding animation; no static-image entry point remains on a raw picked URI. |
| Feedback bottom-chrome / IME / dialog placement | **PASS (except L1/L2)** | `FeedbackChromeAnchors` per-window weak registry snapshot-state backed; Compose/view anchors for mini-player chrome, navigation/More, search/Locate pills, player controls, tag/image/crop/lock/queue/fullscreen-lyrics editors; `AuroraFeedbackHost` reads anchors/IME/navigation/shell animation in layout phase and sits 8 dp above topmost anchor with IME/window gap compensation; `FeedbackHostRegistry` prefers topmost Compose modal/sheet host, then legacy DialogFragment overlay, then activity overlay, then Toast fallback only when no visible host; AuroraModal/AuroraSheet/AuroraSheetDialogFragment register hosts; permission/balance/equalizer/audio-cutter/off-center Snackbar/Toast call sites migrated to `AuroraFeedback`; local QueueScreen Undo host anchored to its search/Locate stack. `PlaybackDiagnosticsDialog` raw Toast (L1) and ImageCrop finishing-activity error (L2) are the remaining gaps. |
| Flavor isolation / Koin / schema / build hygiene | **PASS** | New source is in `src/main` only; no flavor-specific imports/dependencies; no build/catalog/version/settings changes in the delta; strings only in English `values/strings.xml`; no translated strings, metadata, README or contributor edits; no Room schema/version change (only read-only DAO queries); Koin addition is existing `CustomArtistImageManager` into `ProfileViewModel`, acyclic and defined in the graph; no test configurations added; five-task gate green log reused (BUILD SUCCESSFUL, lintGithubDebug success). |

## Standards axis (code-review)

- No documented repo-standard violation found: Koin not Hilt, Ktor idioms untouched, Compose-first
  new UI, English-only main strings, no version/test/metadata/contributor edits, no maintained-doc
  edits in feature diffs.
- Minor observations (judgement calls, not blockers): `PlaybackDiagnostics.record` mixes
  snapshot capture, ring mutation and lazy file loading in one object; `ImageCropScreen`
  accessibility custom actions always return `true` even when disabled/saving (TalkBack hears an
  unavailable action as successful while the action no-ops).

## Spec axis (code-review)

- Requirements missing/incorrect: WCAG-AA worst-case video chrome contrast across supported
  layouts/styles (H1); off-main diagnostics IO/main-thread-touch claim (M1); visible feedback
  Toast contract (L1); crop load-failure feedback (L2).
- No scope creep beyond the fw12e briefs, fixers, merger and docs-sync artifacts found.

## Evidence limits

- Source/static review only; no emulator, device, build or lint run by this reviewer. Findings
  H1/M1/L1/L2 are reproducible by inspection and the stated triggers; device pixel verification
  of H1 and final integrated-APK QA remain for the assigned QA flow.
