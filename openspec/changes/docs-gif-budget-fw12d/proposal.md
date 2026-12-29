# docs-gif-budget-fw12d — Maintained docs sync for GIF budgets + loaded-config decisions

## Why

The integrated fixer `fixer-gif-budget-fw12d` replaced `GifPreflight`'s parse-number
caps (32 MiB/frame, 512 MiB cumulative ARGB_8888) with real decoder-retention budgets
(16 MiB/frame = 4,194,304 px so API 28+ three-frame retention stays <= 48 MiB; 32M
pixels = 33,554,432 cumulative so legacy API 26-27 keeps 32 MiB of 1-byte rasters + at
most 32 MiB of two logical-screen N32 bitmaps), added extension budgets (1024 extension
records, 1024 sub-blocks, 1 MiB payload) and made global display-mode actions and
Show cover/Show video (and per-song display) menu labels wait for/require the loaded
`SongVideoStore` snapshot. Maintained docs still state the old budgets and the old
direct-config behavior.

## What Changes

- Update `docs/CODE_MAP.md` (GifPreflight, SongVideoActions, SongVideoView Notes,
  fixer-video-review-fw12d closure bullet + new fixer-gif-budget-fw12d bullet, Song
  video v2 per-file bullets).
- Update `docs/FEATURES.md` section 7 song-video bullet (GIF preflight budgets and
  loaded-snapshot rule for actions/menu titles).
- Update `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md`
  (full-resolution rendering preflight paragraph, editor/display-action snapshot
  wording, Status factual sync note, rereview-fw12d closure sentence).
- Update `docs/architecture/ADR-080-song-videos-and-edits-export.md` (GIF preflight
  budget parenthetical).
- Update `AGENTS.md` condensed code map (GifPreflight budgets, AbsPlayerFragment and
  Settings display-mode action snapshot wording, adapters/Tags menu title wording).

No source, README, metadata, contributor, version, locale or test edits.
