# tasks — progress-refresh-r11

- [x] Inspect `PlayerViewModel.setMediaController` and all callers (`AbsSlidingMusicPanelActivity`,
      `LockScreenPlayerActivity`).
- [x] Publish controller `contentPosition`/`contentDuration` on every new controller connection,
      keeping `C.TIME_UNSET` semantics for empty timeline/unknown duration.
- [x] Confirm lock-screen player shares the same `PlayerViewModel.setMediaController` path (fixed
      by the same change).
- [x] Compile gate `:app:compileGithubDebugKotlin`.
- [x] Self-review diff and write `DOCS_DELTA.md` / `STATUS`.
