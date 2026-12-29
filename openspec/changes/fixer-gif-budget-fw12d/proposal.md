# fixer-gif-budget-fw12d — GIF preflight budgets + F6 cold-start config consumers

## Why

`openspec/changes/rereview-fw12d/REVIEW.md` leaves **B2** open (GIF preflight budgets still
admit unsafe platform-decoder peaks and unbounded giflib extension-block amplification) and
lists a non-blocking **F6 residual** (two global display-mode actions and the song/Tags menu
Show cover/Show video titles can decide from the Default-until-loaded config snapshot on cold
start).

## What Changes

- **B2 (decoder-safe GIF budgets):**
  - `GifPreflight` adds an extension budget while walking extension sub-block chains: at most
    1024 extension records, 1024 extension sub-blocks and 1 MiB total extension payload bytes;
    exceeding any bound rejects as `Check.Unsafe` (prevents giflib per-sub-block allocations
    and quadratic realloc copying on API 26-27).
  - Per-frame cap lowered to 4,194,304 pixels (16 MiB ARGB_8888) so API 28+
    `AnimatedImageDrawable`/`SkAnimatedImage` three-frame retention stays within 48 MiB;
    1920x1080 and 2560x1440 still fit.
  - Cumulative cap lowered to 33,554,432 pixels (frames x logical screen, 32M pixels) so API
    26-27 legacy `Movie`/`DGifSlurp` keeps at most 32 MiB of 1-byte rasters plus at most 32 MiB
    for the two logical-screen N32 bitmaps. A valid 1920x1080 GIF (2.07M px/frame) remains
    accepted at full size for up to 16 frames; rejected clips are never downsampled.
  - Same checks keep running on import, restore and before both `SongVideoView` decode paths
    (including legacy clips).
- **F6 residual (loaded-config decisions):**
  - `AbsPlayerFragment` `action_song_video_display` and `AppearancePreferencesFragment`'s global
    display-mode change call a shared `SongVideoActions.openAdjustIfFullscreenActive` that awaits
    `configLoaded` on IO in a lifecycle coroutine when the snapshot is not loaded yet.
  - `SongAdapter`, `TagsFragment` and `SongVideoActions.prepareSongMenu` only set the Show
    cover/Show video title when `isConfigLoaded()` (and `AbsPlayerFragment`'s Now Playing menu
    does the same for visibility and per-song display titles; it rebinds on `revision`).
- **Docs:** exact maintained-doc wording replacements (ADR-087, ADR-080, CODE_MAP, FEATURES,
  AGENTS) recorded in `DOCS_DELTA.md` for the later docs-sync pass; no maintained docs edited
  here.
