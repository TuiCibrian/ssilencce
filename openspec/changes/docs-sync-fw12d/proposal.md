# docs-sync-fw12d — Run 12 fw12d final documentation pass

## Why

Run 12 fix wave 4 integrated five source briefs after the prior docs pass:
queue selection shape and atomic queue timeline presentation (`queue-select-shape-fw12d`,
`queue-order-switch-fw12d` via `merger-queue-fw12d`), bounded full-source cover quality/cache
isolation (`np-cover-quality-fw12d`), per-song song-video config/crop editor/fullscreen video
lyrics lifecycle/full-resolution rendering (`song-video-v2-fw12d` via `merger-video-fw12d`), and
reachable custom artist images with normalized-name identity, refresh propagation and backup
restore (`artist-image-fw12d`). The maintained docs (`docs/CODE_MAP.md`, `docs/FEATURES.md`,
`AGENTS.md`, `docs/agents/domain.md`, ADRs) still described the earlier snapshot, and the
song-video-v2 persistence/editor/lifecycle change warrants an ADR amendment/record.

## What Changes

- Apply the reconciled behaviour and architecture deltas to `docs/CODE_MAP.md` (new per-file
  entries, updated existing entries and numeric/evidence limits), `docs/FEATURES.md`
  (Playback/Queue, Library custom artist images, Now Playing sharp covers/song videos,
  Backup/restore), `AGENTS.md` (condensed Repository Code Map) and `docs/agents/domain.md`
  (ADR count/range and summaries).
- Add `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` (ADR-080 amendment)
  for the file-backed per-song `song_video_config.json`, crop editor, Show cover/video,
  fullscreen lyrics lifecycle and full-resolution rendering; amend ADR-080 and clarify ADR-082
  for queue selection mode/atomic timeline presentation.
- Record source/QA fixture evidence and honest limitations (emulator measurements with removed
  probe instrumentation, source-only multi-candidate video track selection, placeholder lyric
  fixture in feature measurements, source/compile-only artist-image checks, artist-image popup
  callback and missing-drawer-surface observations).
- No source, README, metadata, contributor, version, locale or test edits; Room stays v12 and
  all fw12c fixes are preserved. Record applied changes in
  `openspec/changes/docs-sync-fw12d/DOCS_DELTA.md`.
