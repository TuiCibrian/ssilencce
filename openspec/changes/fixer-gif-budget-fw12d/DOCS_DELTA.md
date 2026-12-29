# DOCS_DELTA — fixer-gif-budget-fw12d

## Scope (rereview-fw12d B2 + F6 residual)

Source files touched (no device/adb/internal agents; maintained docs not edited here):

- `app/src/main/java/com/ssilencce/data/local/video/GifPreflight.kt`
- `app/src/main/java/com/ssilencce/ui/screen/player/video/SongVideoActions.kt`
- `app/src/main/java/com/ssilencce/ui/component/base/AbsPlayerFragment.kt`
- `app/src/main/java/com/ssilencce/ui/screen/settings/PreferencesScreenFragment.kt`
- `app/src/main/java/com/ssilencce/ui/adapters/song/SongAdapter.kt`
- `app/src/main/java/com/ssilencce/ui/screen/tags/TagsFragment.kt`
- `openspec/changes/fixer-gif-budget-fw12d/` (proposal/tasks/DOCS_DELTA/STATUS)

## Root causes

- **B2 (remaining):** `GifPreflight` bounded frame count/parse totals but had no budget on
  extension sub-block chains (giflib `GifAddExtensionBlock` allocates/reallocates one record
  per extension sub-block on API 26–27) and its caps were parse numbers, not platform
  decoder peaks: 32 MiB/frame allowed API 28+ `SkAnimatedImage` to retain 3 N32 frames
  (~96 MiB), and 512 MiB cumulative allowed legacy `Movie`/`DGifSlurp` to retain up to
  128 MiB of 1-byte rasters plus 64 MiB of two logical-screen N32 bitmaps (~192 MiB).
- **F6 residual:** `SongVideoStore.config()` is lock-free and returns
  `SongVideoConfig.Default` until the App IO warm-up publishes the snapshot.
  `AbsPlayerFragment` `action_song_video_display` and the global display-mode preference
  listener in `AppearancePreferencesFragment` called `isFullscreenVideoActive`/`config`
  directly, and song/Tags/focused menu builders set Show cover/Show video from `config()`,
  so a cold-start click/menu could decide from the unloaded default snapshot.

## Fix summary

### B2 — decoder-retention GIF budgets + extension budget

- `GifPreflight` extension budget while walking `0x21` extension chains:
  `MAX_EXTENSION_BLOCKS = 1024` extension records (0x21 blocks),
  `MAX_EXTENSION_SUB_BLOCKS = 1024` data sub-blocks and
  `MAX_EXTENSION_BYTES = 1_048_576` (1 MiB) total extension payload bytes; exceeding any
  bound returns `Check.Unsafe` (truncated extension data still rejected as malformed).
  Valid GCE/comment/application data (4-byte GCE sub-block per frame, max 600 frames) stays
  far inside the limits.
- Per-frame cap: `MAX_FRAME_PIXELS = 4_194_304` pixels = 16 MiB ARGB_8888 (1920×1080 =
  2.07M px and 2560×1440 = 3.69M px fit; 4K does not). API 28+ three-frame retention
  (`fDisplayFrame`/`fDecodingFrame`/`fRestoreFrame`) is bounded to 3 × 16 = 48 MiB.
- Cumulative cap: `MAX_TOTAL_FRAME_PIXELS = 33_554_432` pixels (32M; frames × logical screen
  since frame rects must fit the logical screen, still counted as
  `max(logicalScreenPixels, framePixels)`). Legacy API 26–27 worst case is 32 MiB of
  1-byte-per-pixel `DGifSlurp` rasters plus at most 32 MiB for the two logical-screen N32
  bitmaps (64 MiB total at the frame cap, less for smaller logical screens).
- A valid 1920×1080 GIF remains accepted at full source size for up to 16 frames
  (16 × 2,073,600 = 33,177,600 ≤ 33,554,432); rejection semantics unchanged (never
  downsampled), and `GifPreflight.isSafe`/`check` still run before every decode
  (`SongVideoView` API 28+ `ImageDecoder` with header guard and API 26–27 `Movie`) and on
  import/restore (`SongVideoStore`).

### F6 residual — loaded-config decisions

- New `SongVideoActions.openAdjustIfFullscreenActive(fragment, song, globalMode)`: checks
  clip existence, then if `SongVideoStore.isConfigLoaded()` decides immediately from
  `config()`, else awaits `SongVideoStore.configLoaded(...)` on IO in the fragment's
  `lifecycleScope` before opening the crop editor (guards `fragment.isAdded` and
  `!activity.isFinishing`). `AbsPlayerFragment` `action_song_video_display` and
  `AppearancePreferencesFragment`'s `song_video_display_mode` change now use it.
- `SongVideoActions.prepareSongMenu`, `SongAdapter.onPrepareSongMenu` and the
  `TagsFragment` song popup only set the Show cover/Show video title when
  `SongVideoStore.isConfigLoaded()`; `AbsPlayerFragment.updateCurrentSongMenuItems` also
  only sets the Show cover/Show video and per-song display titles when loaded (it observes
  `revision` and rebinds when the snapshot publishes). All other behavior, strings,
  Room v12 and preferences are unchanged.

## Decisions

- Chose the upper end of the review's 16–32M cumulative range (32M pixels) with the lower
  end of the 4–6M per-frame range (4M pixels): 1080p accepts up to 16 frames at full size
  while legacy worst-case bitmaps stay at 32 MiB and modern 3-frame retention at 48 MiB;
  no separate legacy-only check was added so accepted/rejected clips are identical across
  API levels and import matches playback.
- Also guarded `SongVideoActions.prepareSongMenu` (used by FileAdapter/SearchAdapter) and
  `AbsPlayerFragment`'s menu titles against the unloaded snapshot as the same F6 residual
  pattern; behavior once loaded is identical.

## Verification

- `scripts/ktlint.ps1 format` run on all six touched Kotlin files (no output errors).
- Shared gate `.orchestra/build-gate.ps1`:
  - `:app:compileGithubDebugKotlin` / `:app:compileFdroidDebugKotlin` passed; the combined
    invocation's `:app:compilePlaystoreDebugKotlin` hit a transient Kotlin daemon
    `OutOfMemoryError` while compiling all three flavors in parallel with 4G daemon heap,
    then passed standalone (`:app:compilePlaystoreDebugKotlin` BUILD SUCCESSFUL).
  - `:app:assembleGithubDebug :app:assembleFdroidDebug :app:assemblePlaystoreDebug
    :app:lintGithubDebug` passed (BUILD SUCCESSFUL).
- No device/emulator used (not allowed for this brief).

## Maintained docs to update (exact edits for docs-sync)

### `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md`

Replace lines 121–130 (the `Before any GIF decode, import or restore...` paragraph):

Old:
```
  geometry logging. Before any GIF decode, import or restore, `GifPreflight` walks the GIF
  structure streamingly on IO (16 KiB buffer, 32-entry path/length/mtime cache) and rejects
  clips exceeding 4096 px logical-screen/frame side, 8,388,608 frame pixels (32 MiB
  ARGB_8888; 3840x2160 fits), 600 frames or 134,217,728 cumulative frame pixels counted as
  `max(logical screen, frame)` per frame (512 MiB ARGB_8888), as well as malformed/truncated
  frames, frame rectangles outside the logical screen and invalid LZW code size; import
  returns `SongVideoImportResult.UnsafeGif` (`song_video_unsafe_gif`), restore fails the
  entry, legacy clips are rechecked at bind, and the API 28+ `OnHeaderDecodedListener` also
  guards the actual header side/pixels. Rejected GIFs are hidden, never decoded or
  downsampled; valid GIFs still decode at full source size.
```

New:
```
  geometry logging. Before any GIF decode, import or restore, `GifPreflight` walks the GIF
  structure streamingly on IO (16 KiB buffer, 32-entry path/length/mtime cache) and rejects
  clips exceeding 4096 px logical-screen/frame side, 4,194,304 frame pixels (16 MiB
  ARGB_8888; 1920x1080 and 2560x1440 fit), 600 frames, 33,554,432 cumulative frame pixels
  counted as `max(logical screen, frame)` per frame (32M pixels = 32 MiB of legacy
  `DGifSlurp` 1-byte-per-pixel rasters plus at most 32 MiB for the two logical-screen N32
  bitmaps on API 26-27, and at most 48 MiB for API 28+ `AnimatedImageDrawable`'s three
  retained N32 frame bitmaps at the 16 MiB frame cap), or extension streams over 1024
  extension records, 1024 extension sub-blocks or 1 MiB of extension payload (preventing
  giflib per-sub-block allocation/quadratic realloc amplification), as well as
  malformed/truncated frames, frame rectangles outside the logical screen and invalid LZW
  code size; import returns `SongVideoImportResult.UnsafeGif` (`song_video_unsafe_gif`),
  restore fails the entry, legacy clips are rechecked at bind, and the API 28+
  `OnHeaderDecodedListener` also guards the actual header side/pixels. Rejected GIFs are
  hidden, never decoded or downsampled; valid GIFs (including 1920x1080 with a realistic
  frame count up to 16 frames) still decode at full source size.
```

Also append to the review-fw12d closure consequence paragraph (lines 164–170) or add a
sentence after `Review-fw12d closure ...`: `Rereview-fw12d closure (fixer-gif-budget-fw12d):
GifPreflight budgets are decoder-retention/extension bounded as above (1920x1080 full-size
GIF accepted), and global display-mode actions/menu visibility titles await or require the
loaded config snapshot; source/compile only with no device measurements.`

### `docs/architecture/ADR-080-song-videos-and-edits-export.md`

Replace line 34–35 phrase:

Old:
```
  metadata preflight for GIFs (ADR-087: 4096 px side, 8,388,608 frame pixels, 600 frames,
  134,217,728 cumulative frame pixels; unsafe GIFs rejected, never downsampled), write
```
New:
```
  metadata preflight for GIFs (ADR-087: 4096 px side, 4,194,304 frame pixels = 16 MiB
  ARGB_8888, 600 frames, 33,554,432 cumulative frame pixels = 32M pixels, 1024 extension
  records/sub-blocks and 1 MiB extension payload; unsafe GIFs rejected, never downsampled),
  write
```

### `docs/CODE_MAP.md`

1. In `data/local/video/GifPreflight.kt` **Responsibilities** replace:

Old:
```
Streaming GIF87a/89a parser (header, logical screen descriptor, global/local color tables, extension/data sub-block chains, image descriptors/frame rectangles, LZW minimum code size 1..11, trailer) on IO with a 16 KiB buffer and 32-entry LRU cache keyed by absolute path + length + modified time; budgets `MAX_SIDE_PX = 4096` (logical screen and each frame), `MAX_FRAME_PIXELS = 8_388_608` (32 MiB ARGB_8888; 3840x2160 fits), `MAX_FRAMES = 600`, `MAX_TOTAL_FRAME_PIXELS = 134_217_728` (512 MiB ARGB_8888, counting `max(logicalScreenPixels, framePixels)` per frame); frame rectangle must fit the logical screen; rejects zero/empty frames, missing trailer/no frames, truncated blocks and invalid LZW code size as malformed; `Check.Safe(width, height, frames, totalFramePixels)`/`Check.Unsafe(reason)`; logs a warning with the reason on unsafe.
```
New:
```
Streaming GIF87a/89a parser (header, logical screen descriptor, global/local color tables, extension/data sub-block chains, image descriptors/frame rectangles, LZW minimum code size 1..11, trailer) on IO with a 16 KiB buffer and 32-entry LRU cache keyed by absolute path + length + modified time; decoder-retention budgets `MAX_SIDE_PX = 4096` (logical screen and each frame), `MAX_FRAME_PIXELS = 4_194_304` (16 MiB ARGB_8888 per frame; 1920x1080 and 2560x1440 fit; API 28+ `AnimatedImageDrawable` 3-frame retention <= 48 MiB), `MAX_FRAMES = 600`, `MAX_TOTAL_FRAME_PIXELS = 33_554_432` (32M pixels = 32 MiB of legacy `DGifSlurp` 1-byte-per-pixel rasters for frames x logical screen plus at most 32 MiB for the two logical-screen N32 bitmaps on API 26-27; counting `max(logicalScreenPixels, framePixels)` per frame), and extension budgets `MAX_EXTENSION_BLOCKS = 1024`, `MAX_EXTENSION_SUB_BLOCKS = 1024`, `MAX_EXTENSION_BYTES = 1_048_576` (1 MiB) rejecting giflib extension-record amplification as `Check.Unsafe`; frame rectangle must fit the logical screen; rejects zero/empty frames, missing trailer/no frames, truncated blocks and invalid LZW code size as malformed; `Check.Safe(width, height, frames, totalFramePixels)`/`Check.Unsafe(reason)`; logs a warning with the reason on unsafe.
```

2. In `ui/screen/player/video/SongVideoActions.kt` **Responsibilities** replace
   `prepareSongMenu(menu, context, songId)` shows remove/visibility/adjust only with a stored
   clip and updates the Show cover/Show video title; with `prepareSongMenu(menu, context,
   songId)` shows remove/visibility/adjust only with a stored clip and updates the Show
   cover/Show video title only when `SongVideoStore.isConfigLoaded()`; and after
   `openAdjustForActivity` add `plus openAdjustIfFullscreenActive` ... description:
   Replace the sentence fragment:
   `openAdjustForActivity` for Settings/global toggle with player-container/display fallback aspect.
   with:
   `openAdjustIfFullscreenActive` awaits `configLoaded` on IO when the snapshot is not loaded
   before opening the crop editor for an active Fullscreen background clip (used by the
   Now Playing global display toggle and Settings display-mode change); `openAdjustForActivity`
   for Settings/global toggle with player-container/display fallback aspect.

3. In `ui/component/views/SongVideoView.kt` **Notes** (line 9241) replace:
   `Review-fw12d closure preflights legacy and new GIF clips (4096 px side, 8,388,608 frame pixels, 600 frames, 134,217,728 cumulative frame pixels) before both platform decode paths and hides rejected clips without downsampling; full-source decode remains.`
   with:
   `Review-fw12d closure preflights legacy and new GIF clips before both platform decode paths and hides rejected clips without downsampling; fixer-gif-budget-fw12d sets decoder-retention budgets (4096 px side, 4,194,304 frame pixels = 16 MiB ARGB_8888, 600 frames, 33,554,432 cumulative frame pixels = 32M pixels, 1024 extension records/sub-blocks and 1 MiB extension payload); full-source decode remains.`

4. In the `fixer-video-review-fw12d` review-closure bullet (lines 10445–10461) replace:
   `(streaming GIF metadata parser, 16 KiB buffer, 32-entry cache; limits 4096 px side,`
   `8,388,608 frame pixels = 32 MiB ARGB_8888, 600 frames, 134,217,728 cumulative frame pixels =`
   `512 MiB ARGB_8888 counted as max(logical, frame) per frame; rejects malformed/truncated`
   with:
   `(streaming GIF metadata parser, 16 KiB buffer, 32-entry cache; limits 4096 px side,`
   `4,194,304 frame pixels = 16 MiB ARGB_8888, 600 frames, 33,554,432 cumulative frame pixels =`
   `32M pixels counted as max(logical, frame) per frame, 1024 extension records/sub-blocks and`
   `1 MiB extension payload; rejects malformed/truncated`
   and append after the bullet:
   ` - \`fixer-gif-budget-fw12d\` (rereview-fw12d B2/F6 residual): \`GifPreflight\` adds an extension budget (1024 records, 1024 sub-blocks, 1 MiB payload) and revises caps to decoder-retention peaks (per-frame 4,194,304 px = 16 MiB ARGB_8888 so API 28+ 3-frame retention <= 48 MiB; cumulative 33,554,432 px = 32M pixels so legacy 32 MiB rasters + two N32 bitmaps <= 32 MiB; 1920x1080 accepted at full size up to 16 frames, never downsampled); F6 residual global display-mode actions await loaded config through \`SongVideoActions.openAdjustIfFullscreenActive\`, and \`SongVideoActions.prepareSongMenu\`, \`SongAdapter\`, \`TagsFragment\` and the Now Playing menu only label Show cover/Show video (and per-song display) from a loaded snapshot.`

5. In the `Song video v2` per-file bullets (lines 10388, 10399, 10400, 10402) update:
   - `ui/screen/player/video/SongVideoActions.kt`: append `; fixer-gif-budget-fw12d adds \`openAdjustIfFullscreenActive\` (awaits \`configLoaded\` when unloaded) and only sets the \`prepareSongMenu\` visibility title when \`isConfigLoaded()\`.`
   - `ui/component/base/AbsPlayerFragment.kt`: replace `global display toggle to Fullscreen and Settings display change launch the crop editor for the current song when it is fullscreen-active with a visible clip;` with `global display toggle to Fullscreen and Settings display change launch the crop editor for the current song via \`SongVideoActions.openAdjustIfFullscreenActive\` (awaiting \`configLoaded\` when unloaded) when it is fullscreen-active with a visible clip, and menu visibility/per-song display titles only read a loaded snapshot;`
   - `ui/screen/settings/PreferencesScreenFragment.kt`: replace `opens \`SongVideoActions.openAdjustForActivity\` for the current song when it has a stored clip, \`showVideo\` is true and its effective mode becomes Fullscreen background.` with `opens the crop editor through \`SongVideoActions.openAdjustIfFullscreenActive\` for the current song when its loaded config has a stored clip, \`showVideo\` is true and its effective mode becomes Fullscreen background.`
   - `SongAdapter ...` bullet (line 10402): append ` Visibility menu titles are set only when \`SongVideoStore.isConfigLoaded()\` (same in \`TagsFragment\` and \`prepareSongMenu\`).`

### `docs/FEATURES.md` (section 7 song-video bullet, line 156)

Replace:
```
GIFs additionally pass a metadata preflight before import/restore and before decoding (including clips restored by older builds): dimension/frame budgets cap the logical screen and each frame at 4096 px, each decoded frame at 32 MiB (8,388,608 ARGB_8888 pixels; 3840×2160 fits), 600 frames and 512 MiB (134,217,728 pixels) cumulative frame allocation counted as max(logical screen, frame) per frame; malformed, oversized or excessive-frame GIFs are rejected with a clear error ("This GIF is too large or has too many frames to play safely.") and never decoded or downsampled. A valid 1920×1080 GIF still decodes at full source size.
```
with:
```
GIFs additionally pass a metadata preflight before import/restore and before decoding (including clips restored by older builds): decoder-retention budgets cap the logical screen and each frame at 4096 px, each decoded frame at 16 MiB (4,194,304 ARGB_8888 pixels; 1920×1080 and 2560×1440 fit; API 28+ three-frame retention stays within 48 MiB), 600 frames and 32M pixels (33,554,432) cumulative frame allocation counted as max(logical screen, frame) per frame (legacy API 26–27 keeps at most 32 MiB of 1-byte rasters plus at most 32 MiB for two logical-screen N32 bitmaps), and extension streams at 1024 extension blocks, 1024 sub-blocks and 1 MiB payload; malformed, oversized, excessive-frame or extension-amplifying GIFs are rejected with a clear error ("This GIF is too large or has too many frames to play safely.") and never decoded or downsampled. A valid 1920×1080 GIF (up to 16 frames) still decodes at full source size.
```
Also in the same bullet replace `mutations and the editor/actions await the loaded snapshot on IO before applying changes` with `mutations and the editor/actions (including the global display-mode actions) await the loaded snapshot on IO before applying changes, and menu Show cover/Show video/per-song display titles only read a loaded snapshot`.

### `AGENTS.md` (condensed code map, `data/local/video/GifPreflight` entry, line 71)

Replace:
```
4096 px side, 8,388,608 frame pixels = 32 MiB ARGB_8888, 600 frames, 134,217,728 cumulative frame pixels = 512 MiB ARGB_8888 counted as max(logical, frame) per frame
```
with:
```
4096 px side, 4,194,304 frame pixels = 16 MiB ARGB_8888 (API 28+ 3-frame retention <= 48 MiB), 600 frames, 33,554,432 cumulative frame pixels = 32M pixels counted as max(logical, frame) per frame (legacy 32 MiB rasters + <= 32 MiB two N32 bitmaps), 1024 extension blocks/sub-blocks and 1 MiB extension payload
```
