# REREVIEW — rereview-fw12d (RUN12 fw12d focused post-fix pass)

- **Reviewer:** `rereview-fw12d` (read-only; no source edits, no device, no build/lint, no subagents)
- **Prior review:** `openspec/changes/review-fw12d/REVIEW.md` (complete-wave review vs baseline
  `a8acb126d86efb0cf90bb9bb35bb9aadead87ca6`, verdict FAIL: B1–B3, F1–F6).
- **Delta inspected:** `git diff 3601a622b13a825471c62f6e3fc961313ee37ba1` — 12 Kotlin files,
  `values/strings.xml`, maintained docs (`AGENTS.md`, `CODE_MAP`, `FEATURES`, ADR-080/082/087) and
  the `fixer-queue-review-fw12d`, `fixer-art-cover-fw12d`, `fixer-video-review-fw12d`,
  `docs-review-fw12d` openspec records. No other source delta between the original review tree
  and the final tree.
- **Fixer records read:** all three fixer `DOCS_DELTA.md` + `docs-review-fw12d/DOCS_DELTA.md`;
  all four `STATUS` files say DONE.
- **Skills applied directly (no subagents, per protocol):** `code-security`,
  `compose-performance-audit`, `android-accessibility`, `code-review` (Standards + Spec axes).
- **Platform evidence used for B2 (read-only AOSP source):** AOSP 8.1.0_r1
  `core/jni/android/graphics/GIFMovie.cpp` + `external/giflib/{dgif_lib.c,gifalloc.c,gif_lib.h}`;
  AOSP 9.0.0_r1 `external/skia/include/android/SkAnimatedImage.h`. These describe the platform
  `android.graphics.Movie` (API 26–27 path) and `ImageDecoder`/`AnimatedImageDrawable` (API 28+
  path) allocations; OEM variations aside, this is the AOSP baseline the app targets.

## VERDICT: FAIL

Eight of the nine findings are closed (B1, B3, F1, F2, F3, F4, F5 and F6's primary fix, with a
non-blocking F6 residual), but **B2 is only partially closed**: the preflight is correctly placed
and enforced before every decode/import/restore, yet its budgets still permit concrete unsafe
peak allocations and an extension-block amplification on the legacy `Movie` decoder. The
non-blocking residual is a cold-start consumer gap around the Default-until-loaded config
snapshot.

---

## Closure table — all 9 original findings

| # | Finding | Verdict | Evidence in final delta |
|---|---|---|---|
| B1 | Active-queue preference-only changes left `pendingQueueBinding` / `queueTimelineQueueId` stale | **CLOSED** | `PlayerViewModel.kt:650-667` `settleQueueBindingToLiveTimeline` publishes the id, clears pending and regenerates from the live timeline; called after `saveCurrentQueueAs` binds new/replaced queue (`1743-1746`) and after rename replaces/removes the active queue (`2021-2030`, binds `null`). `openShuffle` (`2240-2288`) now creates the queue via `createSessionQueueForShuffle` (`2198-2238`) without binding, waits for `SET_UNSHUFFLED_ORDER` success before writing `ACTIVE_NAMED_QUEUE_ID`/`_activeNamedQueueId`, and on failure restores `shuffleModeEnabled`, deletes the new queue on IO and emits `false`. Preference listener still sets pending for true async switches; `onGenerateQueue` still discards stale passes (`625-633`); `QueueScreen` unchanged and gated on the same flows. |
| B2 | Full-source GIF decode had no bounded-memory rejection | **FAIL (remaining)** | Preflight exists and runs before allocation on both decoders and on import/restore/legacy clips (`GifPreflight.kt`, `SongVideoStore.kt:249-250,315-318`, `SongVideoView.kt:371-379,411-429`); however the budgets still allow unsafe decoder peaks and unbounded giflib extension amplification on API 26–27. See B2 below. |
| B3 | Crop editor had pointer gestures only (no accessible zoom/pan) | **CLOSED** | `SongVideoCropScreen.kt:254-293` preview semantics (`contentDescription`, `stateDescription`, `LiveRegionMode.Polite`, 7 custom actions) and `367-413,443-467` six 48 dp `IconButton`s (zoom out/in, pan left/up/down/right) with localized descriptions and bound-aware enabling, all bound to the same `rememberSaveable` `scale/offsetX/offsetY` draft as pinch/pan; `stringResource` only; icons exist. |
| F1 | Explicit Coil memory keys omitted Ghost-mode generation | **CLOSED** | `CoverArtworkRequests.kt:40-44,51-65` shared `ghostArtworkCacheGeneration()` (enabled bit + sorted folders, `g` + 12-hex SHA-256) appended as `:ghost=` to `songArtworkCacheIdentity`; `CoverProvider.kt:104-105` reuses the same helper (private duplicate removed); all explicit cover keys (ImageFragment, lock screen wallpaper/cover, Compose mini, legacy mini) route through the identity. `CoverProvider` resolution/fallback-before-cache privacy order unchanged. |
| F2 | Cancelled backup restore skipped artist signature bump/change event | **CLOSED** | `BackupHelper.kt:670-688` cancellation catch runs `onArtistImagesRestored()` under `NonCancellable` when `artistImagesRestored` is true before rethrowing; non-cancellation error path also runs under `NonCancellable`; normal path unchanged. Cancellation only occurs at checkpoints before commit/flag or at loop top after commit (`restoreFileAtomically` has no suspension after `Files.move`; prefs commit returns before suspension), so no live-restored state bypasses the flag. |
| F3 | Done save cancelled when editor destroyed/recreated | **CLOSED** | `SongVideoCropActivity.kt:104-130,153` persists in application-lifetime `CoroutineScope(SupervisorJob() + Dispatchers.IO)`, awaits Boolean `setTransform`, finishes only on success, keeps editor open with `song_video_save_failed` on refusal, single-flight `saving`, Cancel ignored while saving; `132-141` saves pending flag/transform in `onSaveInstanceState` and `59-71` resumes idempotent save on recreation; cold start awaits `transformForLoaded` (`72-80`). |
| F4 | Config read cap had no write-side cap | **CLOSED** | `SongVideoStore.kt:32,391-426` enforces 512 KiB UTF-8 cap after sanitizing/filtering defaults and **before** temp creation, preserving prior file + `configCache` and returning false; `readConfigBounded` used by read/restore (`352-364,488-527`), `configBackupJson` caps its payload (`183-199`). Mutation APIs return Boolean with failure toasts (`SongVideoActions.kt:67,84-90,157-160`, `SongVideoCropActivity.kt:114-126`); import aborts before replacing old clip/config on refusal (`SongVideoStore.kt:253-267`); delete refuses on reset failure before removing the clip (`277-288`). |
| F5 | Trailing-whitespace artist names mismatched index vs filename keys | **CLOSED** | `CustomArtistImageManager.kt:306-316` normalizes the base separately on both sides: `displaySuffixKey` = sanitize + collapse/trim/lowercase + `.jpeg`; `fileNameSuffixKey` strips a trailing `.jpeg` case-insensitively after `#id#`, applies the same normalization and re-appends `.jpeg`. Existing filenames/backup layout unchanged; exact `(id,name)` flag fast path, duplicate cleanup, signatures, revision/change events and `onArtistImagesRestored` key collection preserved. |
| F6 | `config()` could block main behind warm-up lock | **CLOSED (primary) / minor residual** | `SongVideoStore.kt:41-103` `@Volatile` immutable `configCache`; `config()` is a single volatile read returning `SongVideoConfig.Default` until loaded (no lock/disk); `warmUp` loads once under the monitor on App IO scope and publishes `revision` only after the cache is set; `configLoaded`/`transformForLoaded` load on IO; all mutations/restore/import/delete/configBackupJson `ensureConfigLoaded` before mutating and publish `revision` outside the lock; write-then-cache order verified. All persistent video surfaces (`AuroraPlayerScreen:140-153`, `AbsPlayerFragment:309-313`, `ImageFragment:129-139`, `CoverPagerFragment:240-246,562-629`, `InlineLyrics:446-460`, `InlineLyricsFullscreen:119-131`) observe `revision` and rebind with loaded visibility/display/transform. Residual non-blocking cold-start consumer gap documented under Findings. |

---

## Remaining blocker

### B2 (remaining) — GIF preflight budgets still allow unsafe peak memory (and unchecked extension amplification) on the platform decoders

- **Files/lines:**
  - `app/src/main/java/com/ssilencce/data/local/video/GifPreflight.kt:18-28` (budgets:
    `MAX_SIDE_PX = 4096`, `MAX_FRAME_PIXELS = 8_388_608` = 32 MiB N32, `MAX_FRAMES = 600`,
    `MAX_TOTAL_FRAME_PIXELS = 134_217_728` = 128M pixels)
  - `GifPreflight.kt:112-115,189-196` (extension and data sub-block chains are skipped with no
    block-count or extension-byte budget)
  - `GifPreflight.kt:137-140,150-153` (frame rect must fit logical screen, so `framePixels <=
    logicalPixels` and `maxOf(logicalPixels, framePixels)` is always `logicalPixels`; cumulative
    is therefore `frames * logicalPixels`)
  - `app/src/main/java/com/ssilencce/ui/component/views/SongVideoView.kt:371-379` (legacy Movie
    path), `411-429` (ImageDecoder path)
- **Trigger (concrete, small file):**
  1. Craft a solid-color GIF with logical screen 3840×2160 (or 4096×2048) and 16 full frames.
     `16 × 8,294,400 = 132,710,400 <= 134,217,728` (or `16 × 8,388,608 = 134,217,728`, equal to
     the cap so accepted), side/frame/frame-count limits all pass, and the compressed file is
     well under 1 MiB (so the 50 MiB clip cap does not stop it). Import succeeds and opening the
     clip on an API 26–27 device runs `Movie.decodeFile` → `GIFMovie`; on API 28+ runs
     `ImageDecoder.decodeDrawable`.
  2. Craft a small GIF whose extension stream contains many 1-byte sub-blocks (2 file bytes per
     sub-block); preflight skips them all; import succeeds; opening it on API 26–27 runs
     `Movie.decodeFile` → `GIFMovie` → `DGifSlurp`.
- **Impact (actual AOSP allocation behavior, not the parser number):**
  - **API 26–27 `Movie` (`GIFMovie` + giflib):** the constructor calls `DGifSlurp`, which
    decompresses every frame into an uncompressed 1-byte-per-pixel `RasterBits` array
    (`Width*Height` bytes per frame, AOSP 8.1 `external/giflib/dgif_lib.c`), so the accepted
    cumulative cap is up to **128 MiB** of retained raster data (it is not ARGB_8888, but it is
    all allocated upfront). On first draw `GIFMovie::onGetBitmap` allocates **two** full
    logical-screen N32 bitmaps (`bm` + `fBackup` via `tryAllocN32Pixels(width, height)`, 4
    bytes/pixel) = up to **64 MiB** at the 32 MiB frame cap. That is **~192 MiB of native
    allocations** for the tiny trigger clip, before the app's normal baseline/Java heap on
    Android 8.0/8.1 devices (including 1–2 GB RAM devices). Native allocation failure is not a
    graceful rejection: `tryAllocN32Pixels` returns false from `onGetBitmap` rather than
    throwing into the `runCatching`; the process can be LMK-killed or left with a zero/empty
    movie before any bounded error path.
  - **Extension amplification (API 26–27):** `GifAddExtensionBlock` in AOSP 8.1 giflib allocates
    a separate `malloc(ByteCount)` per extension sub-block and `reallocarray`s the
    `ExtensionBlock` array by one element for every sub-block (quadratic copying as interleaved
    mallocs prevent in-place growth). Because `GifPreflight` imposes no count/byte budget on
    skipped extension chains, a sub-50 MiB (or even sub-1 MiB) file of 1-byte sub-blocks can
    force tens of MiB to hundreds of MiB of native allocations plus pathological realloc
    copying during `Movie.decodeFile`, freezing/OOM-killing the process regardless of the frame
    budgets.
  - **API 28+ `ImageDecoder`:** `AnimatedImageDrawable` is backed by `SkAnimatedImage`
    (AOSP 9 `SkAnimatedImage.h`), which retains `fDisplayFrame`, `fDecodingFrame` and
    `fRestoreFrame` — up to **3 N32 frame bitmaps** = up to **96 MiB** at the 32 MiB/frame cap
    (static single-frame GIF: one 32 MiB bitmap). The 512 MiB cumulative budget does not bound
    this peak and is unrelated to it.
  - Therefore the claim in the fixer/doc record that the budgets give bounded safe memory
    ("512 MiB cumulative ARGB_8888 frame allocation") is not supported by decoder retention
    behavior: the parse count is finite, but accepted clips can still request ~190–240+ MiB
    native memory (legacy) or ~96 MiB (modern), and extension blocks are unbounded apart from
    the 50 MiB file cap.
- **Smallest fix:**
  1. In `GifPreflight`, add an extension budget while walking sub-blocks: cap total extension
     sub-block count and total extension payload bytes (e.g. reject beyond a small bound such as
     ≤ 1024 sub-blocks / ≤ 1 MiB total extension bytes; valid GCE/comment/application data is
     tiny) and fail as `Check.Unsafe`.
  2. Lower the cumulative budget to a decoder-safe total: because preflight already forces
     `framePixels <= logicalPixels`, cumulative is `frames × logicalPixels`; cap it so legacy
     `DGifSlurp` RasterBits + two N32 bitmaps stay well within low-RAM API 26–27 process
     headroom (e.g. cumulative ≤ ~24–32M pixels → ≤ 24–32 MiB RasterBits, and/or ≤ 16M pixels
     for the legacy path) and lower/limit the per-frame N32 cap so API 28+ 3-frame retention
     stays bounded (e.g. ≤ ~4–6M pixels/frame, or apply a stricter legacy-only check to the
     `GifPreflight.Check` result before `Movie.decodeFile`). Keep a valid 1920×1080 fixture
     accepted (1080p = 2.07M px/frame, ~8.3 MiB N32).
  3. Update the docs/features/ADR wording (currently "512 MiB ARGB_8888 cumulative") to state
     the real decoder retention/peak; keep rejection (no downsampling) semantics.

---

## Actionable findings (non-blocking)

### F6 residual — Two global-mode actions and list/tag menu preparation still read `config()` before the snapshot loads

- **Files/lines:**
  - `app/src/main/java/com/ssilencce/ui/component/base/AbsPlayerFragment.kt:657-672`
    (`action_song_video_display` calls `SongVideoStore.isFullscreenVideoActive(...)` directly)
  - `app/src/main/java/com/ssilencce/ui/screen/settings/PreferencesScreenFragment.kt:231-247`
    (global display-mode preference change reads `SongVideoStore.config(host, song.id)`)
  - `app/src/main/java/com/ssilencce/ui/adapters/song/SongAdapter.kt:209-223` and
    `app/src/main/java/com/ssilencce/ui/screen/tags/TagsFragment.kt:158-172` (menu
    Show cover/Show video title read from `config()`)
- **Trigger:** invoke one of those paths before the App IO warm-up has published the snapshot
  (cold process start; narrow window, since warm-up is tiny and starts immediately).
- **Impact:** with the default snapshot (`showVideo = true`, `displayMode = null`), the two
  global-mode actions can open the crop editor for a song whose persisted config hides the video
  or overrides the effective mode to In cover, and the two menu builders can show the inverted
  Show cover / Show video label (the toggle action itself then flips the real persisted value).
  No persisted data is corrupted: every mutation path (`toggleVisibility`, `cycleSongDisplayMode`,
  `adjust`, `SongVideoCropActivity`, `import`, `delete`, `restore`) awaits `configLoaded` /
  `transformForLoaded` / `ensureConfigLoaded` before writing, and all surfaces that display
  persisted visibility/transform observe `revision` and rebind when the snapshot publishes.
- **Smallest fix:** mirror `SongVideoActions.adjust` in the two global-mode actions (branch on
  `isConfigLoaded()` / await `configLoaded` in a lifecycle coroutine before deciding to open the
  editor), and in menu preparation avoid labeling from an unloaded snapshot (e.g., only set the
  visibility title when `isConfigLoaded()` or read after warm-up).

---

## Regression / changed-callsite checks

| Area | Verdict | Notes |
|---|---|---|
| Accepted queue ordering / shape / repeats (B1 callsites) | **PASS** | `settleQueueBindingToLiveTimeline` only updates the binding for preference-only rebinds (`saveCurrentQueueAs` new/replace, rename replace-active → null) and regenerates from the same live `Player` timeline; true async switches still set pending through the preference listener and wait for `EVENT_TIMELINE_CHANGED`; stale-pass discard (`orderInputsChanged`), unshuffled bridge, loading state, selection/drag/swipe/Locate gating and `QueueScreen` are unchanged. `saveCurrentQueueAs` still copies source/play-again and retains snapshot media ids; `renameNamedQueueInternal` still clears replaced queue source/play-again and active binding; `openShuffle` preserves outgoing snapshot, queues shuffle snapshot, restores shuffle mode and deletes its new queue on command failure; no order rewrite or repeat-policy change in the delta. Fixer-documented limitation: eviction already committed inside repository create is not rolled back on shuffle-command failure (same repository contract, defensive path). |
| Full-source covers / privacy (F1 callsites) | **PASS** | Every explicit cover memory key routes through `songArtworkCacheIdentity` with `:ghost=<generation>`; `CoverProvider` uses the same generation for disk cache names, still resolves/filters ghost-hidden content before serving cache/DB/Coil and keeps disable-art fallback; `crispCoverArtwork`, large-source fetcher rules, `.q2` schema and bounded sizes untouched. Generation hash format `g`+12 hex keeps filename shape; folder changes/enable toggle invalidate explicit memory keys without cache clears. |
| Per-song per-mode video / Show cover / lyrics / lifecycle / backup | **PASS except B2** | `SongVideoConfig`/transform math untouched; `config()`/`transformFor`/`isInCoverVideoActive`/`isFullscreenVideoActive` return the same values once loaded and surfaces rebind on `revision`; `setShowVideo`/`setDisplayMode`/`setTransform` preserve semantics and add Boolean results + failure toasts; `resetConfig`/`import`/`delete`/`restore` preserve prior clip/config on refusal, keep byte-preserving clip storage, 50 MiB cap, signature checks, import/delete config reset and restore validation; crop editor Done persistence and accessibility changes keep preview aspect, matrix-only transforms, Reset/Cancel/Done and double-tap; `CoverPagerFragment`/`ImageFragment`/lyrics/background-host files were untouched from the accepted base; backup config payload is now size-symmetric. GIF peak-memory/extension issue is the B2 blocker above. |
| Artist stable identity / immediate refresh (F2/F5 callsites) | **PASS** | Exact `(id,name)` flag fast path, normalized name-index fallback across real/album/split IDs, duplicate cleanup on set, canonical `signatureKey` + legacy raw-name signature fallback, `changes`/`revision` emission, conditional Reset and backup restore XML commit/rollback are unchanged; `fileNameSuffixKey` normalization aligns legacy whitespace/case filenames without renames; cancelled/failed partial restores still bump signatures and emit change/revision under `NonCancellable`. |
| Security | **PASS** | GIF parser uses bounded reads, Long arithmetic, rect-fit checks and catches malformed input without unbounded storage/cache (32-entry LRU); config read/write/restore/backup caps use bounded buffers and UTF-8 byte lengths; no path traversal, secrets, exported surface or permission change in the delta; Ghost generation only hashes internal paths into private cache keys. |
| Performance / battery | **PASS** | `config()` is lock-free volatile read; disk IO stays on IO dispatchers (`warmUp` App scope, `configLoaded`/`transformForLoaded`/mutations/gif preflight/Bitmap decode/import/restore); no polling, wakelock, main-thread disk read or Compose lint violation (`stringResource` used; `LocalContext.getString` absent); `GifPreflight` cache bounded; legacy GIF issue is covered under B2 (CPU/memory amplification). |
| Accessibility | **PASS** | B3 controls are visible 48 dp `IconButton`s with localized descriptions, boundary disabled states, logical focus order, preview `stateDescription`/live region/custom actions on the same draft state; TalkBack/Switch Access/keyboard alternatives exist without removing touch gestures. |
| Guardrails / hygiene | **PASS** | Delta is limited to the 12 Kotlin files + English `values/strings.xml` + maintained docs + fixer/docs openspec records; no version/test/Room/build/README/metadata/contributor/translated-string changes; no debug/logcat instrumentation or conflict markers; Room stays v12; new strings placed next to related song-video strings; `git diff --check` clean. |

## Standards axis (code-review skill)

- No documented repo-standard violation: Koin/Compose/English-base-strings rules untouched, no
  `LocalContext.getString`, no version/test/doc-ownership breaches in source delta, comments
  limited to non-obvious reasoning. Judgement calls only: `SongVideoStore` continues mixing clip
  file storage and config persistence (pre-existing ADR-087 extension), and `GifPreflight`
  `catch (Throwable)` is broad but only around non-suspend stream parsing (bounded, logs reason).

## Spec axis (code-review skill)

- Closed: B1 active-binding atomicity, B3 accessible crop editor, F1 ghost generation in explicit
  cover identities, F2 cancellation signature/change preservation, F3 Done across destruction,
  F4 symmetric config cap with failure feedback/preservation, F5 whitespace/case artist suffix
  normalization, F6 non-blocking snapshot/readiness.
- Remaining: B2 bounded safe GIF memory/reject (preflight placement closed; decoder peak and
  extension amplification still unsafe; doc wording to correct), plus the non-blocking F6
  cold-start consumer gap above. No scope creep beyond the fixer briefs; docs-review touched only
  maintained docs it was assigned.

## Evidence limits

- Static source review only; no build, lint, assemble, emulator or device was run by this
  reviewer (per brief), and no source files were edited. Fixer compile-gate/full-gate claims
  were read from their records, not re-run; those fixers performed no device measurements, and
  no post-fix runtime memory measurement exists for the GIF budgets (B2 analysis is from the
  actual visible source plus AOSP 8.1/9 decoder source behavior, not a device trace).
- Original full-wave review (`review-fw12d/REVIEW.md`, FAIL) remains the historical record; this
  file is the focused delta re-review of the integrated fixer/doc work.
