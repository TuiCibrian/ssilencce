# DOCS_DELTA — docs-gif-budget-fw12d

Docs-only follow-up for the integrated fixer `fixer-gif-budget-fw12d`. Maintained docs were
updated directly in this worktree (no source, resource, README, metadata, contributor, version,
locale or test files touched; Room stays v12; no device/emulator or internal agents used).

## Applied to maintained docs

- `docs/CODE_MAP.md`
  - `data/local/video/GifPreflight.kt`: decoder-retention budgets (4096 px side, 4,194,304
    frame pixels = 16 MiB ARGB_8888 with API 28+ three-frame retention <= 48 MiB, 600 frames,
    33,554,432 cumulative frame pixels = 32M pixels = 32 MiB legacy 1-byte rasters + at most
    32 MiB two logical-screen N32 bitmaps) and extension budgets (`MAX_EXTENSION_BLOCKS = 1024`,
    `MAX_EXTENSION_SUB_BLOCKS = 1024`, `MAX_EXTENSION_BYTES = 1_048_576`), `Check.Unsafe` on
    overflow.
  - `ui/screen/player/video/SongVideoActions.kt`: `prepareSongMenu` sets Show cover/Show video
    title only when `SongVideoStore.isConfigLoaded()`; new `openAdjustIfFullscreenActive`
    awaits `configLoaded` on IO before deciding/opening the crop editor for global
    display-mode actions.
  - `ui/component/views/SongVideoView.kt` Notes and `fixer-video-review-fw12d` closure bullet:
    updated budgets with the new fixer bullet; rejected GIFs never decoded/downsampled.
  - Song video v2 per-file bullets (`SongVideoActions`, `AbsPlayerFragment`,
    `PreferencesScreenFragment`, `SongAdapter`/`TagsFragment` popup): loaded-snapshot rule for
    global display-mode actions and Show cover/Show video/per-song display titles.
- `docs/FEATURES.md` section 7 **Song videos and GIFs**: decoder-retention and extension
  budgets, reject-never-downsample wording (1920×1080 up to 16 frames still full-size), and
  loaded-snapshot rule for global display-mode actions and menu titles.
- `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md`: Status factual sync
  note; per-song config snapshot wording (global display-mode actions await
  `openAdjustIfFullscreenActive`; menu titles only from loaded snapshot); editor entry points
  await loaded config; display-override menu titles only from loaded snapshot; Full-resolution
  source rendering preflight paragraph with new budgets/extension bounds; rereview-fw12d
  closure sentence.
- `docs/architecture/ADR-080-song-videos-and-edits-export.md`: GIF preflight parenthetical
  budgets; lifecycle bullet notes global display-mode actions and Show cover/Show video menu
  labels await or require the loaded config snapshot.
- `AGENTS.md` condensed code map: `video/GifPreflight` budgets/extension bounds;
  `AbsPlayerFragment`, Settings display preference, `SongAdapter`/`FileAdapter` and Tags popup
  snapshot wording.

No new architectural decision: ADR-087 already records these decisions; maintained docs were
only made factual. `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, `docs/CODE_MAP.md`,
`docs/agents/domain.md`, `AGENTS.md` and ADRs were updated directly per this docs-only brief.

## Decisions

- Kept the fixer's exact numeric semantics (per-frame 4,194,304 px; cumulative 33,554,432 px;
  extension 1024 blocks/sub-blocks and 1 MiB) and reject-never-downsample behavior in every
  doc; no ADR-080 or AGENTS surplus claims beyond the verified source.
- No new ADR/version/test/source/resource changes.

## Verification

- `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1 -Tasks
  ':app:assembleGithubDebug'` — BUILD SUCCESSFUL, exit 0.
- `git diff --check` clean; diff is limited to the five maintained docs and this change folder.
