# docs-sync-r13 — applied documentation summary

Docs-only role; no source, resource, Gradle, device or version change.

Applied current run-13 reports:
- `es-1-r13`, `es-2-r13`, `es-3-r13`, `es-4-r13`, `es-merge-r13`, `merger-es-r13`
  (neutral Spanish `values-es/strings.xml`, 2150 resources; 147 justified skips; regional
  `values-es-rES`/`values-es-rUS` byte-identical; 11 new base accessibility/edge-case keys and
  `values/arrays.xml` third Spanish picker entry; `generateLocaleConfig` lists `es`).
- `backup-big-videos-r13` (50 MiB song-video clips in backup/restore, separate 32 GiB/1000-entry
  bounds, STORED streaming clips, atomic restore, `StorageSpaceGuard` free-space checks,
  256 MiB share cap explanation, sized extras summary; ADR-080/ADR-087 amended).
- `queue-block-drag-r13` (stable list-owned block drag pointer input/handle-bounds hit test,
  invisible in-list placeholders and floating `QueueBlockDragOverlay`, release-pointer drop).
- `np-nav-contrast-r13` (non-current synced Navigation lines 86 %/70 % fill with dedicated
  `.95/.82` local shadow; current line keeps `.80/.65` base shadow).
- `np-video-seek-r13` (shared seekable `VideoThinSeekBar`, hidden/Navigation bottom bar layout,
  `SeekCancelableSliderRow` `pillCenterShift`, legacy chrome window-pointer hold, sheet seek
  drag lock).

Files updated: `AGENTS.md` (rule 3 sentence + code map), `docs/FEATURES.md`,
`docs/MISSING_FEATURES.md`, `docs/CODE_MAP.md`, `docs/agents/domain.md`,
`docs/architecture/ADR-080-song-videos-and-edits-export.md`,
`docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md`.

## Decisions
- No new ADR: ADR count remains 90. ADR-080 and ADR-087 were amended wherever they stated the
  old universal 20 MiB clip backup cap, plus the optional run-13 Navigation contrast and seek-bar
  notes.
- Added a compact run-13 section at the end of `docs/CODE_MAP.md` (following prior run sections)
  in addition to updating the main/previously appended entries in place, so all new files and
  changed responsibilities are discoverable from both places.
- No stale `values-es/strings_part*.xml` mention was present in the maintained docs; only the
  merged `values-es/strings.xml` entry was added.
