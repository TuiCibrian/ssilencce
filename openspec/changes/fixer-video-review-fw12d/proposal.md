# fixer-video-review-fw12d — Song video review closure (B2, B3, F3, F4, F6)

## Why

REVIEW-fw12d left two song-video blockers (B2 full-source GIF decode with no bound,
B3 pointer-only crop editor) and three actionable video findings (F3 Done save cancelled
with the editor, F4 unbounded config write over the 512 KiB read/restore cap, F6
`config()` blocking main behind the IO warm-up monitor or mutations overwriting an
unloaded map). This change closes exactly those five findings in the song-video
store/view/crop editor and their callers.

## What Changes

- **B2** — New `GifPreflight` metadata parser on IO with bounded cache and fixed
  allocation/frame budgets; import/restore reject unsafe GIFs with clear feedback
  (`UnsafeGif` / `song_video_unsafe_gif`); `SongVideoView` preflights before API 28+
  `ImageDecoder` (plus header listener guard) and API 26-27 `Movie`, including legacy
  restored clips. No downsampling; 1920x1080 full-source fixture and 50 MiB cap stay.
- **B3** — `SongVideoCropScreen` exposes 48 dp zoom/pan buttons, preview `stateDescription`,
  live region and custom actions bound to the same per-mode draft state as pinch/pan;
  preview aspect and matrix-only transforms stay unchanged; Done/Cancel/Reset semantics kept.
- **F3** — Crop editor Done writes in an application-lifetime IO scope, returns Boolean,
  resumes an in-flight save after configuration change via `onSaveInstanceState`, keeps the
  editor open with `song_video_save_failed` on refusal, and never reports success on failure.
- **F4** — `writeConfig` enforces the 512 KiB UTF-8 budget exactly like read/restore/backup,
  refuses before touching temp/file/cache, and all mutation APIs return success to callers
  (with error feedback where user-visible).
- **F6** — `SongVideoStore` publishes an immutable config snapshot from IO via `@Volatile`
  + `revision`; `config()` is lock-free/non-blocking; loaded helpers and mutations run on
  IO and load the persisted map before mutating; cold-start UI retains saved visibility
  and transforms once the snapshot publishes.
