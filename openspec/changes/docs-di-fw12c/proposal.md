# docs-di-fw12c — Run 12 fw12c docs sync for the Koin-cycle fix

## Why

The QA-discovered eager Koin singleton cycle (`ExtraTagsIndex -> Repository ->
RealSongRepository -> ExtraTagsIndex`) was fixed in `fixer-di-fw12c` by making
`ExtraTagsIndex`'s `Repository` dependency lazy. Maintained docs still show the
old eager `ExtraTagsIndex(context, repository)` wiring.

## What Changes

- Apply the precise dependency/lazy-provider/refresh-chain updates from
  `openspec/changes/fixer-di-fw12c/DOCS_DELTA.md` to `docs/CODE_MAP.md`
  (`ExtraTagsIndex.kt`, `MainModule.kt`, and the run-12 fw2/fw3
  `MainActivity.kt`/`MainModule.kt`/`App.kt` entry), `AGENTS.md` (condensed
  `data/local/` and `MainModule.kt` bullets), and one clarifying sentence in
  `docs/architecture/ADR-086-extra-tags-index.md`.
- No feature source, version, schema, README, metadata, contributor, locale,
  test, or unrelated documentation changes; docs-only compile gate.
