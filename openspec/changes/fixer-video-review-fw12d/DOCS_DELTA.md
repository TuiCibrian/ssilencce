# DOCS_DELTA — fixer-video-review-fw12d

## REVIEW closure (exact five findings)

Files touched (source-only; no device/adb/internal agents):

- New: `app/src/main/java/com/ssilencce/data/local/video/GifPreflight.kt`
- `app/src/main/java/com/ssilencce/data/local/video/SongVideoStore.kt`
- `app/src/main/java/com/ssilencce/ui/component/views/SongVideoView.kt`
- `app/src/main/java/com/ssilencce/ui/screen/player/video/SongVideoCropActivity.kt`
- `app/src/main/java/com/ssilencce/ui/screen/player/video/SongVideoCropScreen.kt`
- `app/src/main/java/com/ssilencce/ui/screen/player/video/SongVideoActions.kt`
- `app/src/main/java/com/ssilencce/ui/screen/player/video/SongVideoPickerActivity.kt`
- `app/src/main/res/values/strings.xml` (English base only, next to existing song-video strings)

### B2 — bounded full-source GIF decode/reject (closed)

- **Root cause:** fw12d removed the old `MAX_GIF_DECODE_SIDE_PX` target-size fallback
  (`SongVideoView` now decodes GIFs at full source size), but added no pre-decode metadata,
  decoded-allocation or frame-count guard; `ImageDecoder.decodeDrawable`/`Movie.decodeFile`
  ran first and only `runCatching` caught an OOM/decode failure after the allocation attempt.
  Import also accepted any GIF <= 50 MiB without dimension/frame sanity checks.
- **Fix:** `GifPreflight` walks the GIF structure streamingly on IO (header `GIF87a/89a`,
  logical screen descriptor, global/local color tables, extension/data sub-block chains,
  image descriptors/frame rects, LZW min code size, trailer; 16 KiB buffer; 32-entry LRU
  cache keyed by absolute path + length + modified time). Fixed budgets:
  - side (logical screen and each frame) <= **4096 px**;
  - each decoded frame <= **8,388,608 pixels** = **32 MiB ARGB_8888** (3840x2160 fits);
  - frame count <= **600**;
  - cumulative frame allocation <= **134,217,728 pixels** = **512 MiB ARGB_8888**, counting
    `max(logicalScreenPixels, framePixels)` per frame conservatively;
  - frame rectangle must fit the logical screen; zero/empty frames, missing trailer/no
    frames, truncated blocks and invalid LZW code size are rejected as malformed.
- **Import:** after signature/50 MiB checks and before config reset or replacing the old
  clip, GIFs run `GifPreflight.isSafe(temp)`; rejection returns new
  `SongVideoImportResult.UnsafeGif` and `SongVideoPickerActivity` shows
  `song_video_unsafe_gif` ("This GIF is too large or has too many frames to play safely.").
  The old clip/config remain untouched.
- **Restore:** clip entries also run the GIF preflight before replacing an existing clip;
  unsafe restored GIFs return false (counted as a restore failure by BackupHelper).
- **Decode (legacy restored clips included):** `SongVideoView` runs `GifPreflight.isSafe(file)`
  on IO before API 28+ `ImageDecoder.decodeDrawable` and before API 26-27
  `Movie.decodeFile`; the API 28+ `OnHeaderDecodedListener` additionally rejects an
  over-budget actual header (side `> MAX_SIDE_PX` or pixels `> MAX_FRAME_PIXELS`) before
  pixel decode. Rejected clips decode
  to null/hide without downsampling; no unlock/extension of the old target-size path.
- **Preserved:** valid 1920x1080 full-source GIF fixture (no target size/sample size) and
  the 50 MiB clip cap. A rejected clip is not passed to platform decoders; we do not rely
  on catching OOM after allocation.

### B3 — accessible crop editor zoom/pan/reset (closed)

- **Root cause:** the preview overlay in `SongVideoCropScreen` exposed only `pointerInput`
  pinch/pan/double-tap; `SongVideoView` is deliberately `IMPORTANT_FOR_ACCESSIBILITY_NO`, so
  TalkBack/Switch Access/keyboard users could not zoom or pan and had no current zoom/pan state.
- **Fix:** the same draft state (`scale`, `offsetX`, `offsetY`, `rememberSaveable`) now drives:
  - visible 48 dp `IconButton` controls for zoom out, zoom in, pan left, pan up, pan down and
    pan right with localized content descriptions (`song_video_adjust_zoom_out/_in`,
    `song_video_adjust_pan_left/_right/_up/_down`), disabled at the corresponding bounds;
    icons use existing drawables (forward arrow rotated 180 for left; keyboard up/down arrows);
  - preview semantics: `contentDescription = song_video_adjust_preview`,
    `stateDescription = song_video_adjust_state` ("Zoom %1$.1f×, horizontal %2$d%%,
    vertical %3$d%%" in percent of the normalized pan range), `liveRegion = Polite`, and
    custom accessibility actions for zoom in/out (×1.25 step), pan left/right/up/down
    (0.2 normalized step) and reset;
  - existing Reset `TextButton`, Cancel and Done keep their semantics/targets; accessible
    zoom/pan call the same `applyGesture`/`panBy` helpers as touch (zoom around view centre
    preserves the same normalized offset math as pinch).
- **Preserved:** preview aspect ratio (`BoxWithConstraints` + target mode), `SongVideoView`
  matrix-only transform, no view resize for zoom/pan, double-tap reset, Done persists current
  transform, Cancel discards, Reset returns to 1x/identity. Strings added in
  `app/src/main/res/values/strings.xml` next to `song_video_adjust_zoom`.

### F3 — Done persistence survives editor destruction/config change (closed)

- **Root cause:** `SongVideoCropActivity.onDone` launched `SongVideoStore.setTransform` in
  `lifecycleScope`; activity destruction/configuration change cancelled that scope, so the
  write was silently discarded, and `setTransform` did not report write failure.
- **Fix:** Done now runs the write in a process/application-lifetime
  `CoroutineScope(SupervisorJob() + Dispatchers.IO)` (not tied to the activity/lifecycle),
  awaits the new Boolean `setTransform` result, then returns to the main dispatcher:
  - success: clears pending state and finishes if the activity is still alive;
  - failure: clears pending, keeps the editor open so the user can retry and shows
    `song_video_save_failed` ("Could not save the video adjustments."); no success is
    reported; `finish()` is not called;
  - a duplicate Done tap is single-flight (`saving` guard); Cancel is ignored while saving.
- **Configuration change:** `onSaveInstanceState` stores the pending saving flag and
  transform; a recreated activity resumes the same idempotent write and finishes on success
  (a failed resumed save shows the error and stays open). Store writes remain atomic
  temp+rename with cache updated only after success.
- **Cold-start transform:** if the config snapshot is not loaded yet, the editor awaits
  `SongVideoStore.transformForLoaded(...)` on IO before showing the preview, so it never
  starts from default/identity and overwrites a saved transform.

### F4 — 512 KiB UTF-8 config write budget enforced consistently (closed)

- **Root cause:** `SongVideoStore.readConfigFile`/`restoreConfig` capped config at
  `MAX_CONFIG_BYTES = 512 KiB`, but `writeConfig` serialized and wrote the entire map with
  no size check, so once the JSON exceeded 512 KiB the app wrote a file that the next start
  and restore rejected; `mutateConfig` also ignored `writeConfig` failure.
- **Fix:** `MAX_CONFIG_BYTES = 512L * 1024L` is now a public constant used on every path:
  - `writeConfig` sanitizes/omits default entries, encodes sorted JSON, converts to UTF-8
    bytes and refuses when `bytes.size > MAX_CONFIG_BYTES` **before** creating the temp file;
    prior persisted file and in-memory snapshot stay intact; returns false;
  - `readConfigFile`/`restoreConfig` use the same bounded byte reader (`readConfigBounded`),
    and `configBackupJson` verifies its serialized UTF-8 payload against the same cap before
    writing the backup entry (logs and returns null only if inconsistent state exceeds cap);
  - mutation APIs now return `Boolean` (`setShowVideo`, `setDisplayMode`, `setTransform`,
    `resetConfig`), while `delete`/`import`/`restoreConfig` report failure; `import` aborts
    before replacing the old clip if config reset cannot be persisted;
  - callers handle failure: `SongVideoActions.toggleVisibility`/`cycleSongDisplayMode` show
    `song_video_settings_failed` on false (cycle does not open the editor), `remove` shows
    `song_video_remove_failed` on failure, `SongVideoCropActivity` shows `song_video_save_failed`,
    and `BackupHelper` already records `SongVideoStore.restore(...) == false` as an entry failure.
- **Decisions:** no silent eviction/defaulting and no cap increase; a refused mutation leaves
  the prior file and snapshot untouched. Existing oversized files remain ignored by the read
  cap as before (not newly produced by the app).

### F6 — non-blocking config snapshot and IO-safe mutations (closed)

- **Root cause:** `config()` entered `synchronized(this)` and `ensureConfigLoaded` while the
  App IO warm-up held that monitor for a disk read; UI callers could block main behind IO.
  Also mutations and warm-up shared a nullable cache so an early mutation could overwrite a
  not-yet-loaded map, and no revision was emitted when the snapshot first loaded.
- **Fix:** `SongVideoStore` now has a `@Volatile` immutable `Map<Long, SongVideoConfig>?`
  snapshot (`configCache`):
  - `config()` performs only a volatile snapshot read (returns `SongVideoConfig.Default`
    while unloaded); no lock, no disk, no wait on warm-up; `isConfigLoaded()` is exposed;
  - `warmUp` runs on the App IO scope, loads once under the store monitor, publishes the
    immutable map and bumps `revision` (`notifyChanged`) so every revision-collecting surface
    (player/Aurora/cover/lyrics/menus) rebinds with the saved visibility, display override
    and transforms on cold start;
  - mutations (`set*`/`resetConfig`/import/delete/restoreConfig) run on IO, take the monitor,
    call `ensureConfigLoaded` to read the persisted map first if warm-up has not done so,
    then mutate a copy and write; they never replace an unloaded map or drop other songs;
    `configBackupJson` likewise ensures the snapshot is loaded under the monitor and publishes
    the first-load revision;
  - new suspend `configLoaded(context, songId)` and `transformForLoaded(context, songId, mode)`
    load on `Dispatchers.IO` for cold-start action/editor callers (`SongVideoActions.adjust`,
    `toggleVisibility`, `cycleSongDisplayMode`, `SongVideoCropActivity`).
- `App.kt` is unchanged; its existing IO `SongVideoStore.warmUp(this@App)` now publishes the
  snapshot+revision safely off-main.

## docs/CODE_MAP.md

Add a new file entry (place next to `data/local/video/SongVideoStore.kt`):

- `data/local/video/GifPreflight.kt` - Bounded-memory GIF metadata preflight.
  - **Purpose:** Validate GIF dimensions, decoded frame allocation and frame count before
    full-source decode/import/restore, rejecting unsafe clips instead of downsampling.
  - **Responsibilities:** Streaming GIF87a/89a parser (logical screen, color tables,
    extensions/data sub-blocks, image descriptors, LZW code size, trailer) with 16 KiB buffer,
    32-entry LRU cache keyed by path/length/mtime; limits `MAX_SIDE_PX = 4096`,
    `MAX_FRAME_PIXELS = 8_388_608` (32 MiB ARGB_8888), `MAX_FRAMES = 600`,
    `MAX_TOTAL_FRAME_PIXELS = 134_217_728` (512 MiB ARGB_8888, `max(logical, frame)` per
    frame); frame rect inside logical screen; `Check.Safe/Unsafe`; rejects log a warning.
  - **Inputs:** Clip `File`.
  - **Outputs:** `isSafe(file)` / `check(file)` result with width, height, frames, total pixels
    or rejection reason.
  - **Dependencies:** `java.io`, `android.util.Log`.
  - **Consumed by:** `SongVideoStore.import`/`restore`, `SongVideoView.decodeAnimatedGif`/legacy
    `Movie` path.
  - **Related files:** `SongVideoStore.kt`, `SongVideoView.kt`, `ui/screen/player/video/SongVideoCropScreen.kt`.

Update the existing `SongVideoStore.kt` entry:
- **Responsibilities:** Add `GifPreflight` validation on GIF import/restore returning
  `SongVideoImportResult.UnsafeGif`; `MAX_CONFIG_BYTES = 512 KiB` enforced as UTF-8 bytes on
  write before temp creation (prior file/cache preserved on refusal), plus bounded read/restore
  and backup-payload check; @Volatile immutable config snapshot with lock-free non-blocking
  `config()` (Default until loaded) and first-load `revision` publish via IO `warmUp`; IO
  `configLoaded`/`transformForLoaded`; mutations load-before-mutate on IO and return `Boolean`
  (`setShowVideo`/`setDisplayMode`/`setTransform`/`resetConfig`; `delete`/`import`/`restoreConfig`
  report failure); `UnsafeGif` result; `configBackupJson` sorted JSON capped at 512 KiB.
- **Notes:** Add: "Run-12 fw12d review closure: GIF metadata preflight, 512 KiB UTF-8 write
  cap, Boolean mutation results, volatile snapshot/revision publishing and IO loaded helpers
  close B2/F3/F4/F6; crop editor Done persists in an application-lifetime IO scope and resumes
  after configuration change."

Update the existing `SongVideoView.kt` entry:
- **Responsibilities:** Add `GifPreflight.isSafe(file)` before API 28+ `ImageDecoder.decodeDrawable`
  (plus `OnHeaderDecodedListener` guard rejecting side `> GifPreflight.MAX_SIDE_PX` or
  `width*height > GifPreflight.MAX_FRAME_PIXELS` before pixel decode) and before API 26-27
  `Movie.decodeFile`; legacy restored clips validated at bind. Full-source decode remains (no
  target size/sampling).

Update the existing `SongVideoCropActivity.kt` entry:
- **Responsibilities:** Load saved transform off-main via `SongVideoStore.transformForLoaded`
  when the snapshot is not yet loaded; Done launches `SongVideoStore.setTransform` in
  `CoroutineScope(SupervisorJob() + Dispatchers.IO)` so writes survive activity destruction
  and configuration changes; awaits Boolean result, finishes only on success, shows
  `song_video_save_failed` and stays open on failure; `onSaveInstanceState` saves pending
  saving flag/transform and a recreated activity resumes the idempotent save; Cancel ignored
  while saving; single-flight `saving`.

Update the existing `SongVideoCropScreen.kt` entry:
- **Responsibilities:** Add accessible controls bound to the same `rememberSaveable`
  `scale`/`offsetX`/`offsetY` draft as pinch/pan: six 48 dp `IconButton`s (zoom out/in, pan
  left/up/down/right) with localized content descriptions and boundary enabling, preview
  semantics (`contentDescription = song_video_adjust_preview`, `stateDescription =
  song_video_adjust_state` with zoom/pan percentages, `liveRegion = Polite`) and custom
  actions (zoom in/out, pan four directions, reset); zoom ×1.25 / pan 0.2 normalized steps;
  existing preview aspect, matrix-only transform, Reset/Cancel/Done and double-tap retained.
- **Related files:** add `song_video_adjust_preview`, `song_video_adjust_state`,
  `song_video_adjust_zoom_in/_out`, `song_video_adjust_pan_left/_right/_up/_down`.

Update the existing `SongVideoActions.kt` entry:
- **Responsibilities:** `toggleVisibility`/`cycleSongDisplayMode` await loaded config
  (`configLoaded`) and check Boolean persistence results—success toasts only on true, failure
  toast `song_video_settings_failed` and no editor launch on false; `adjust` awaits
  `configLoaded` when the snapshot is not loaded yet; `remove` reports
  `song_video_remove_failed` on failure vs `song_video_none` when no clip.

Update `SongVideoPickerActivity.kt` entry:
- **Responsibilities:** Add `SongVideoImportResult.UnsafeGif` -> `song_video_unsafe_gif` toast
  alongside success/too-large/unsupported/failed.

Update the final run-12 existing-entries notes in `docs/CODE_MAP.md` (near the Song-video
evidence list) with a short paragraph:
- "Review-fw12d song-video fixer (source-only, no device): `GifPreflight` rejects GIFs over
  4096 px side, 8,388,608 frame pixels (32 MiB ARGB_8888), 600 frames or 134,217,728 total
  frame pixels (512 MiB ARGB_8888) before import/restore/ImageDecoder/Movie decode (legacy
  clips rechecked at bind; `UnsafeGif` -> `song_video_unsafe_gif`); unreadable/unsafe clips
  are hidden without downsampling. Config writes refuse >512 KiB UTF-8 before temp creation
  and preserve prior file/cache; mutation APIs return Boolean and show failure feedback.
  `config()` reads a @Volatile snapshot without locking (Default until IO warm-up publishes
  and bumps `revision`); IO helpers/mutations load before mutating. Crop editor Done uses an
  application-lifetime IO scope, resumes pending saves after configuration change, and the
  editor exposes 48 dp zoom/pan controls, stateDescription and custom actions on the same draft
  state. Three-flavor compile gate green; no device measurements (source-only fixer)."

## docs/FEATURES.md — update the "Song videos and GIFs" bullet and Backup/restore bullet

In **Song videos and GIFs** (section 7), update these portions:

1. After the import/50 MiB sentence, add:
   "GIFs additionally pass a metadata preflight before import/restore and before decoding
   (including clips restored by older builds): dimension/frame budgets cap the logical screen
   and each frame at 4096 px, each decoded frame at 32 MiB (8,388,608 ARGB_8888 pixels,
   3840x2160 fits), 600 frames and 512 MiB (134,217,728 pixels) cumulative frame allocation;
   malformed, oversized or excessive-frame GIFs are rejected with a clear error
   (`song_video_unsafe_gif`) and never decoded or downsampled. A valid 1920x1080 GIF still
   decodes at full source size."
2. Replace the config sentence "Per-song preferences live next to the clips in
   `files/song_media/song_video_config.json` (written on IO, cached in memory after an
   app-start IO warm-up)..." with:
   "Per-song preferences live next to the clips in `files/song_media/song_video_config.json`
   (written atomically on IO; read/restore/write all enforce a 512 KiB UTF-8 budget—an
   over-budget mutation is refused with feedback and leaves the previous file and in-memory
   settings intact without eviction or defaulting; an immutable snapshot is loaded once on
   the App IO warm-up and published with a `revision` so UI reads are lock-free/non-blocking
   and cold-start surfaces rebind with saved visibility/transforms; mutations and the editor
   await the loaded snapshot on IO before applying changes)..."
3. In the Adjust video editor sentence, append:
   "Pinch/pan/double-tap have accessible equivalents on the same draft state: visible 48 dp
   Zoom out/Zoom in/Pan left/Pan up/Pan down/Pan right buttons, preview custom actions and a
   live state description (zoom and horizontal/vertical pan percentages) for TalkBack,
   Switch Access and keyboard users; Reset/Cancel/Done semantics and the target preview aspect
   are unchanged. Done persists in an application-lifetime IO write that finishes even if the
   editor is destroyed or recreated (a pending save resumes after configuration change), and
   a refused/failed save keeps the editor open with an error instead of reporting success."
4. In the full-resolution paragraph, add:
   "GIF decode preflights the same bounds before `ImageDecoder`/`Movie`; rejected clips are
   hidden rather than downsampled."

In **Backup/restore** (section 9), update the Song videos restore sentence:
"restore recognizes `songVideos/*` independently, validates the `<songId>.<mp4|webm|gif>` name
and magic bytes, applies the GIF preflight to restored GIFs, includes the per-song
`songVideos/song_video_config.json` (non-media entry: bounded 512 KiB UTF-8 parse; the same
512 KiB budget is enforced when writing the backup payload and when restoring/merging, so an
over-cap merged config is rejected with the prior settings intact; malformed/oversized entries
rejected, valid entries sanitized and merged over existing settings), and tolerates archives
without them."

## docs/MISSING_FEATURES.md

No change (no listed missing feature was implemented or removed by this fixer).

## docs/agents/domain.md

No change (no new ADR; ADR count stays the same).

## docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md (optional factual sync; no new ADR)

No new architectural decision; if docs-sync updates ADR-087, adjust these statements:
- "the cache is warmed once at app start on the IO application scope (`SongVideoStore.warmUp`)
  so UI config reads stay off disk" -> add "as an immutable snapshot published with a revision;
  `config()` never locks or reads disk (returns defaults until loaded), mutations await the
  loaded snapshot on IO, and config writes enforce the same 512 KiB UTF-8 bound as reads/restore."
- Clip validation paragraph -> add "GIF entries also pass `GifPreflight` (4096 px side,
  8,388,608 frame pixels, 600 frames, 134,217,728 cumulative frame pixels) before restore/import
  and before full-source `ImageDecoder`/`Movie` decode; unsafe GIFs are rejected, never downscaled."
- Crop editor paragraph -> add "Done persists in an application-lifetime IO scope and resumes
  a pending save after configuration change; accessible 48 dp zoom/pan controls, preview state
  description and custom actions share the gesture draft state."

## AGENTS.md

Update the condensed Repository Code Map fragments:
- Under **core/ — Base, models & widgets** or video/UI bullets:
  - `data/local/video/GifPreflight.kt` — new GIF metadata preflight (4096 px side, 32 MiB
    frame, 600 frames, 512 MiB cumulative ARGB_8888 budget; 32-entry cache) used on import,
    restore and before `ImageDecoder`/`Movie` decode (legacy clips included); unsafe GIFs
    rejected with `UnsafeGif`/`song_video_unsafe_gif`, never downsampled.
  - `SongVideoStore` — GIF preflight on import/restore; 512 KiB UTF-8 config budget enforced
    on read/write/restore/backup with prior file/snapshot intact on refusal; Boolean mutation
    results; @Volatile immutable snapshot with lock-free `config()` (Default until IO warm-up
    publishes + bumps `revision`); IO `configLoaded`/`transformForLoaded`; mutations load before
    mutating.
  - `SongVideoView` — preflights GIFs before API 28+ `ImageDecoder` (plus header listener guard)
    and API 26-27 `Movie`; still full-source/matrix-only.
  - `ui/screen/player/video/SongVideoCropScreen.kt` — 48 dp zoom/pan controls, preview
    stateDescription/live region/custom actions bound to the same saveable draft state as
    pinch/pan; `SongVideoCropActivity.kt` — Done in application-lifetime IO scope, saved-state
    save resume, Boolean error handling/no success on failure, loaded-transform wait.
  - `SongVideoActions`/`SongVideoPickerActivity` — failure feedback strings and `UnsafeGif` toast.
  - `values/strings.xml` — new `song_video_adjust_preview/_state/_zoom_in/_zoom_out/_pan_left/
    _pan_right/_pan_up/_pan_down`, `song_video_unsafe_gif`, `song_video_save_failed`,
    `song_video_settings_failed`, `song_video_remove_failed` (English base only).

## QA / evidence delta

- **Source-only fixer; no device/emulator/adb used** (per brief). No new test configurations or
  test sources. Proposed final-QA checks (not measured here):
  1. B2: import a valid 1920x1080 GIF and confirm full-source play/matrix unchanged; import a
     compressed-small huge logical-screen GIF (e.g. 20000x20000), a huge-frame GIF (>8.39 MP),
     and a >600-frame / over-cumulative-budget GIF; each must show `song_video_unsafe_gif` with
     the old clip/config intact; push an unsafe legacy `.gif` into `files/song_media/<id>.gif`
     and open Now Playing/crop editor and confirm no decode/OOM and clip stays hidden; backup
     restore of an unsafe GIF reports an entry failure.
  2. B3: focus/TalkBack/keyboard navigate the six zoom/pan buttons, Reset, Cancel, Done;
     preview state description updates zoom and pan percentages; custom actions zoom/pan/reset;
     verify matching values against pinch/pan and that preview/view sizes stay aspect-correct.
  3. F3: tap Done then rotate immediately; transform persists and editor closes; simulate
     write refusal (e.g. read-only/over-cap config) and confirm editor stays open with
     `song_video_save_failed` and no saved success.
  4. F4: grow `song_video_config.json` near 512 KiB; next mutation is refused with prior file
     bytes/hash and in-memory settings intact; backup payload <= 512 KiB; restore merge over cap
     fails while existing settings remain.
  5. F6: cold start with saved Show cover/display override/transform; confirm Now Playing shows
     saved visibility/transform after load, editor initial zoom/pan matches saved transform,
     and no main-thread disk read/lock wait from `SongVideoStore.config()` (StrictMode/trace).
- No measured numbers to report from this fixer; final QA owns before/after evidence.
