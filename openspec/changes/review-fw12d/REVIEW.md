# REVIEW — review-fw12d (RUN12 fw12d final wave)

- **Reviewer:** `review-fw12d` (read-only; no source edits, no device use, no subagents)
- **Fixed point:** `a8acb126d86efb0cf90bb9bb35bb9aadead87ca6`
- **Reviewed delta:** `git diff a8acb126` in this worktree — 106 files total; 56 files under
  `app/src` (source, menus, strings, drawable) plus the five briefs, `merger-queue-fw12d`,
  `merger-video-fw12d`, `fixer-artist-callback-fw12d`, `docs-artist-callback-fw12d` and
  `docs-sync-fw12d` artifacts.
- **Skills applied directly (no subagents, per protocol):** `code-security`,
  `compose-performance-audit`, `android-accessibility`, `code-review` (Standards + Spec axes).
- **Device:** none operated. Feature QA_REPORTs were read as evidence; measurements were not
  re-run or invented.

## VERDICT: FAIL

Two functional/safety blockers and one accessibility blocker must be fixed before final
acceptance; five additional actionable findings are listed for the fixer.

---

## Blockers

### B1 — [Queue order switch] Active-queue preference change without a player timeline event leaves `pendingQueueBinding` / `queueTimelineQueueId` permanently stale

- **Files/lines:**
  - `app/src/main/java/com/ssilencce/ui/screen/player/PlayerViewModel.kt:318-322` (preference
    listener sets `pendingQueueBinding = nextQueueId != _queueTimelineQueueId.value`)
  - `PlayerViewModel.kt:477-479` (`onGenerateQueue` returns early while `pendingQueueBinding`)
  - `PlayerViewModel.kt:726-730` (`pendingQueueBinding` is cleared only on
    `EVENT_TIMELINE_CHANGED`)
  - `PlayerViewModel.kt:1725-1726` (`saveCurrentQueueAs` writes `ACTIVE_NAMED_QUEUE_ID` to a
    newly created/replaced queue id without touching the player timeline)
  - `PlayerViewModel.kt:2005-2008` (`renameNamedQueueInternal` removes
    `ACTIVE_NAMED_QUEUE_ID` when a rename replaces the active queue, also without a timeline
    event)
  - `PlayerViewModel.kt:2215-2217` + `2236-2248` (`openShuffle` binds a new active id in
    `bindSessionQueue`, then skips `setMediaItems` when `SET_UNSHUFFLED_ORDER` fails)
  - `app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt:339`, `413-431`, `474-476`
- **Trigger:** From the Queues manager or Queue screen, use **Save current queue** (new name, or
  replace an existing saved queue), or rename a queue into an existing queue name choosing
  **Replace existing** while the replaced queue is active. The player timeline is unchanged
  (the new active queue is bound to the same rows), so no `EVENT_TIMELINE_CHANGED` is emitted.
- **Impact:** The preference listener marks `pendingQueueBinding = true`; it is never cleared and
  `_queueTimelineQueueId` stays on the old id. Every later `onGenerateQueue` returns early, so the
  queue flow stops updating. `QueueScreen` computes `activeTimelinePending = true` forever:
  it shows **“Loading queue…”** with an empty row list, and row actions, drag, swipe, selection and
  locate stay disabled until some unrelated timeline mutation happens. When the rename path removes
  the active id (active becomes `null` while the old timeline is still loaded), the same
  `queueTimelineQueueId != activeNamedQueueId` mismatch also keeps the screen loading even if the
  pending flag were cleared, because the timeline id is only refreshed after a generation pass.
- **Smallest fix:** Update the bound timeline id when an active queue is re-bound to the current
  timeline without a player mutation: in `saveCurrentQueueAs`, after `_activeNamedQueueId.value =
  entity.id`, set `_queueTimelineQueueId.value = entity.id` and `pendingQueueBinding = false` (the
  snapshot is taken from the live controller, so rows already match); in the rename-removes-active
  branch, either clear the active binding together with `_queueTimelineQueueId.value = null` /
  `pendingQueueBinding = false` or trigger a queue regeneration after the preference removal. Also
  in `openShuffle`, only bind the preference after `SET_UNSHUFFLED_ORDER` succeeds (or roll it back
  and clear pending on failure).

### B2 — [Song video v2] Full-source GIF decode removed the previous size cap but added no bounded-memory rejection

- **Files/lines:**
  - `app/src/main/java/com/ssilencce/ui/component/views/SongVideoView.kt:402-407`:
    `ImageDecoder.decodeDrawable(ImageDecoder.createSource(file))` with no `OnHeaderDecodedListener`
    / dimension or allocation check (baseline had `MAX_GIF_DECODE_SIDE_PX` + `setTargetSize`).
  - `SongVideoView.kt:371`: API < 28 `Movie.decodeFile(file.absolutePath)` also has no dimension
    check.
  - `app/src/main/java/com/ssilencce/data/local/video/SongVideoStore.kt:195-218`: import accepts
    any GIF `<= 50 MiB` with no dimension/frame sanity check.
- **Trigger:** Import a GIF whose compressed file is below 50 MiB but whose logical screen /
  frame dimensions are very large (e.g. a mostly-solid `20000 x 20000` GIF, or many large frames).
  Open the song in Now Playing (In cover, fullscreen, crop editor, or background host).
- **Impact:** `ImageDecoder.decodeDrawable` tries to decode at the full source size (the code no
  longer degrades via `setTargetSize`), allocating a huge bitmap / animation frame set. The
  surrounding `runCatching` only catches an `OutOfMemoryError`/`DecodeException` after the
  allocation attempt; the app can be killed by OOM or stall before a null is returned, and the
  clip then silently never appears. This violates the requirement to decode GIFs at full size with
  bounded safe memory or reject rather than degrade.
- **Smallest fix:** In the `OnHeaderDecodedListener`, inspect `ImageDecoder.ImageInfo.size` (and an
  animation frame budget if available) and if `width * height` exceeds a fixed decoded-pixel cap
  (for example 16–24 MP), reject the clip (throw/signal so the decode returns null and the clip is
  hidden/reported unavailable) instead of setting a target size. Parse the GIF logical screen
  descriptor before `Movie.decodeFile` for API 26–27, and optionally reject oversized GIF
  dimensions at import.

### B3 — [Song video v2] Crop editor has pointer gestures only; no accessible alternative for zoom/pan

- **Files/lines:** `app/src/main/java/com/ssilencce/ui/screen/player/video/SongVideoCropScreen.kt:168-274`
  (preview overlay Box exposes only `pointerInput` pinch/pan/double-tap; no semantics, content
  description, custom actions, focusable controls or state description), `297-306` (only Reset is
  an accessible control). The `SongVideoView` preview is deliberately
  `IMPORTANT_FOR_ACCESSIBILITY_NO`.
- **Trigger:** A TalkBack / Switch Access / keyboard-only user opens **Adjust video** and tries to
  zoom or pan the clip.
- **Impact:** The core editing operations cannot be performed; only Reset, Cancel and Done are
  reachable. The hint text is readable but the gestures have no accessible equivalent.
- **Smallest fix:** Add semantics custom actions or accessible controls bound to the same
  `scale`/`offsetX`/`offsetY` state (zoom-in/zoom-out steps, pan directions, reset) and expose
  the current zoom via `stateDescription`/live region, keeping `pointerInput` for touch. (Material3
  `TextButton` already provides the 48 dp minimum touch target; no touch-target defect found.)

---

## Actionable findings (non-blocking fixes)

### F1 — [Cover quality / privacy] Explicit Coil memory keys omit the Ghost-mode cache generation

- **Files/lines:** `app/src/main/java/com/ssilencce/coil/CoverArtworkRequests.kt:38-51`
  (`songArtworkCacheIdentity` includes folder/ignore/art flags but not Ghost mode folders);
  `app/src/main/java/com/ssilencce/ui/screen/miniplayer/MiniPlayerScreen.kt:274-289` (explicit key
  for a `CoverProvider` URI); `LockScreenPlayerScreen.kt:348`, `496`, `514`;
  `MiniPlayerFragment.kt:131-139`; `ImageFragment.kt:462`. Compare
  `CoverProvider.kt:88-105` which deliberately re-resolves and adds a ghost-folder generation hash.
- **Trigger:** Load a song cover, then enable Ghost mode for that song's folder
  (`GhostSettingsFragment.updateEnabled`/`addFolder`; no Coil memory-cache clear exists). Reopen
  the Compose mini-player popup (or another explicit-key surface).
- **Impact:** The request memory cache is hit under the previous key before `CoverProvider` can
  return its fallback for hidden content, so a previously cached cover of a ghosted song stays
  visible; the provider's ghost privacy guarantee is bypassed.
- **Smallest fix:** Include the deterministic ghost-folder generation (same input/hash as
  `CoverProvider.ghostCacheKey()`) in `songArtworkCacheIdentity` / explicit keys, or clear the Coil
  memory cache on `GHOST_MODE_ENABLED`/`GHOST_FOLDERS` preference changes.

### F2 — [Artist images] Backup restore cancellation skips signature bump / change notification

- **Files/lines:** `app/src/main/java/com/ssilencce/util/BackupHelper.kt:633-687`
  (`catch (cancellation: CancellationException) { throw cancellation }` at `669-670` bypasses the
  `onArtistImagesRestored()` calls at `673-674` and `681-682`).
- **Trigger:** User backs out / view-model lifecycle cancels a restore after at least one artist
  image/prefs entry has been restored (or the process is killed after commit but before the loop
  finishes).
- **Impact:** Restored files/prefs are live, but signatures are not bumped and active surfaces
  are not notified; if a previous signature exists in `artist_signatures`, the old disk/memory
  Coil entry remains keyed identically, so the restored image can be stale or hidden until the
  next set/reset.
- **Smallest fix:** Invoke `customArtistImageManager.onArtistImagesRestored()` before rethrowing
  `CancellationException` when `artistImagesRestored` is true (or move the post-restore call into
  a `finally` guarded by the flag).

### F3 — [Song video v2] Done save is cancelled if the editor activity is destroyed mid-write

- **Files/lines:** `app/src/main/java/com/ssilencce/ui/screen/player/video/SongVideoCropActivity.kt:58-79`
  (`lifecycleScope.launch { SongVideoStore.setTransform(...); finish() }`).
- **Trigger:** Tap Done, then immediately rotate / change configuration / back out while the IO
  write is still running.
- **Impact:** `lifecycleScope` is cancelled, so the transform is silently discarded even though
  Done was pressed.
- **Smallest fix:** Persist in an application-scoped or `NonCancellable` IO context, or use
  `onSaveInstanceState`/pending-save state so the write completes and the result is not lost.

### F4 — [Song video v2] Config read/restore size cap (512 KiB) has no matching write-side cap

- **Files/lines:** `app/src/main/java/com/ssilencce/data/local/video/SongVideoStore.kt:294`
  (reads reject files `> MAX_CONFIG_BYTES`), `306-350` (`writeConfig` writes the full map with no
  size check), `408` (restore rejects `> MAX_CONFIG_BYTES`), `534` (`MAX_CONFIG_BYTES = 512 KiB`).
- **Trigger:** A user accumulates per-song transforms/visibility overrides until the JSON exceeds
  512 KiB (roughly a few thousand configured songs).
- **Impact:** The app keeps writing a valid file that the next process start treats as unreadable
  and ignores (all per-song video settings silently revert); the backup entry is also rejected on
  restore.
- **Smallest fix:** Enforce the cap on write (refuse/evict oldest or raise both caps consistently)
  and document/align the backup limit.

### F5 — [Artist images] Trailing-whitespace artist names produce different index vs filename keys

- **Files/lines:** `app/src/main/java/com/ssilencce/coil/CustomArtistImageManager.kt:306-317`
  (`displaySuffixKey` trims/collapses the name *before* appending `.jpeg`; `fileNameSuffixKey`
  collapses the whole filename suffix *including* `.jpeg`, so a raw stored name `"Artist "` yields
  `"artist .jpeg"` vs lookup `"artist.jpeg"`).
- **Trigger:** Library artist tag has trailing whitespace (or leading/internal variants where the
  filename was generated from the raw name); the image is saved under one artist id and looked up
  from another surface/ID (album artist/split synthetic ID).
- **Impact:** Cross-ID name-index lookup misses the saved image (`hasCustomImage` false, Reset
  hidden, fetcher falls back to remote/MediaStore art) for that artist.
- **Smallest fix:** Normalize the base name separately on both sides: in `fileNameSuffixKey`,
  strip a trailing `.jpeg`, trim/collapse/lowercase the base name, then re-append `.jpeg` (keeps
  existing filenames/backup layout unchanged).

### F6 — [Song video v2 / performance] First `config()` read on main can block behind the IO warm-up lock

- **Files/lines:** `app/src/main/java/com/ssilencce/data/local/video/SongVideoStore.kt:54-68`,
  `285-291`; `App.kt:100-102` (warm-up on `Dispatchers.IO`); UI callers such as
  `AuroraPlayerScreen.kt:145-148`, `InlineLyrics.kt:459-465`, `InlineLyricsFullscreen.kt:126-132`,
  `SongVideoCropActivity.kt` `onCreate` (`transformFor`), `SongAdapter.kt:213-216`.
- **Trigger:** Cold start; a UI composition/menu reads `SongVideoStore.config(...)` before the
  App IO warm-up finishes reading the config file.
- **Impact:** Because `config()` enters the same `synchronized(this)` monitor that warm-up holds
  for a disk read of up to 512 KiB, the main thread can block on disk I/O (small, bounded, but a
  main-thread stall).
- **Smallest fix:** Have `config()` return `SongVideoConfig.Default` until warm-up has published
  the loaded map (or load off-main with a `StateFlow`/atomic reference updated once from IO),
  instead of falling into the blocking loader.

---

## Area checks (Standards + Spec)

| Area | Verdict | Notes |
|---|---|---|
| Queue order switch / accepted-timeline identity | **FAIL (B1)** | `queueTimelineQueueIdFlow`, stale-pass discard (`orderInputsChanged` checks timeline identity/count/shuffle state/mode/active id), unshuffled bridge, loading state, browsed-id clearing and combined `MOVE_QUEUE_BLOCK` + `EXTRA_SHUFFLE_STATE=Off` are implemented and preserve playback/Replace/Merge/special-shuffle semantics. The preference-only binding paths B1 break the invariant. Duplicate row keys `(song.id, occurrence)` are unchanged and bridge key-for-key. Drag/repeat/Locate/swipe/undo paths remain intact and are gated while pending. |
| Queue selection shape / themes | **PASS** | Rows use `AuroraDesign.cornerRadius` in all states/themes, shared `horizontal 6 dp / top 6 dp / bottom 4 dp` outer padding, selected current row keeps 2 dp primary stroke, selection allowed on shown non-active saved queue with block drag active-only, switching shown queue clears selection, selection bar uses corner radius and hides move hint on saved queues; `rect_selector_strong.xml` matches `rect_selector.xml` corners. Only a trivial note: `animateDpAsState(AuroraDesign.cornerRadius)` animates a value that only changes with the theme customizer. |
| Cover quality | **PASS with F1** | `AudioCoverFetcher` requested-side rule (ORIGINAL/undefined = large, `>= 256 px` embedded/folder first, MediaStore only as non-ignored fallback, Deezer `LARGE`), `crispCoverArtwork()` software ARGB_8888/no RGB_565/no crossfade/allowHardware false, Now Playing FILL/EXACT capped at screen/2048 with identity+size key, lock-screen cover panel px + bounded 256 wallpaper dedicated keys, Compose mini 96 dp explicit key, legacy mini layout-size key, `ViewSizeResolver` default for legacy ImageViews, `CoverProvider` `.q2.` schema/pruning, `CoilBitmapLoader` explicit 1024 ARGB_8888 EXACT/FIT/memory-cache disabled, legacy blur ARGB_8888 all verified in source; no `Size.ORIGINAL` cover path remains in these surfaces. Disable-art is included in identity keys and fetchers/providers; Ghost-mode memory-cache generation is missing (F1). |
| Song video v2 — editor/model/persistence/backup | **FAIL (B2, B3) with F3/F4/F6** | Transforms are finite/clamped 1..4x and normalized offsets -1..1, isolated per mode in `SongVideoConfig`; preview/host share `maxPanPx` math; Done/Cancel/Reset/double-tap/pinch/pan work per source and QA; persistence is temp+rename, restore is bounded 512 KiB with key/id/schema/enum sanitization and default filtering; legacy clip restore name/magic validation preserved; config included in Song videos backup; Show cover keeps file; per-song visibility/display override/global precedence verified; InCover release rule and fullscreen-behind-lyrics scrim (0.84–0.94) with white/62% lyrics verified; onPause/onStop/screen receiver/panel visibility release paths verified; import is byte-preserving with 50 MiB rejection and signature validation; TextureView Surface buffer set to decoded size and transforms are matrix-only; max-resolution comparator picks area→fps→bitrate with cleared constraints/tunneling off. GIF memory bound missing (B2), accessible alternative missing (B3). |
| Song video v2 — lifecycle cleanup | **PASS** | `CoverPagerFragment` releases fullscreen host on pause, screen-off receiver, panel visibility false and image editor; lyrics now suppress only when fullscreen video is not active; `ImageFragment` releases on pause/interrupted lyrics; no poll/wakelock introduced. |
| Artist images (incl. callback fixer) | **PASS with F2/F5** | Picker uses `PickVisualMedia(ImageOnly)` on API 30+ and `GetContent("image/*")` on API <30 (no new permission); pending target saved/restored; cancelled result silent; set/reset feedback strings; `CustomArtistImageManager` matches exact id/name then normalized name index across real/album/split IDs, cleans duplicate flags/files, bumps canonical signature, emits revision/changes; keyer/fetcher use compatibility APIs; active surfaces refresh via `changes` and `onStart` revision; Reset conditional; composers hidden/rejected; `ArtistDetailFragment` and `DetailListFragment` dead callbacks now route the clicked artist through guarded `onArtistMenu`; all IArtistCallback/ISearchCallback implementations verified; backup restore parses/validates XML through `parsePreferencesXml` bound, commits via live SharedPreferences with rollback, calls `onArtistImagesRestored` and returns true for UI recreation; archive layout/filenames unchanged. |
| Guardrails / hygiene | **PASS** | No debug probe/logcat instrumentation remains (only error/warn logs); no `BuildConfig.DEBUG` gating; no test source sets added; Room stays v12 and DB file unchanged; `app/build.gradle.kts`/catalog/version unchanged; strings only added in English `values/strings.xml` next to related keys; new menu items/strings route through existing handlers; no conflict markers/TODO additions; new code is in `src/main` (flavor-neutral; no GMS/download dependency). |

## Standards axis (code-review skill)

- No documented-repo-standard violation found: Koin (not Hilt), existing Ktor/catalog stack
  untouched, Compose-first new UI (`SongVideoCropScreen` avoids `LocalContext.getString` and uses
  `stringResource`), English-only base strings, comments limited to non-obvious reasoning, no
  version/test/metadata/contributor changes, no maintained-docs edits in feature diffs.
- Baseline smell observations (judgement calls, not hard violations): some duplicated song-video
  menu preparation logic (`SongAdapter` / `TagsFragment` / `SongVideoActions.prepareSongMenu`),
  and `SongVideoStore` mixes file-clip storage with new JSON config persistence (acceptable as the
  documented ADR-080/087 extension; named as observation only).

## Spec axis (code-review skill)

- Requirements missing/incorrect: queue active-binding atomicity for preference-only bindings (B1);
  bounded safe-memory GIF decode/reject (B2); accessible alternative for crop editor gestures (B3);
  ghost-mode cache generation in explicit cover keys (F1); backup-cancel signature bump (F2);
  Done-save cancellation (F3); write-side config bound symmetry (F4); trailing-whitespace identity
  key normalization (F5); main-thread warm-up lock stall (F6).
- No scope creep found beyond the five briefs, their mergers/fixers/docs; no unrelated source
  changes.

## Evidence limits

- Source/static review only; no emulator, build or lint run by this reviewer (no source edits).
  Worker compile-gate and QA measurement claims were checked against source and their
  QA_REPORT/DOCS_DELTA; final fixed-APK verification remains for the QA plan.
