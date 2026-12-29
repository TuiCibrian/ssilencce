# Proposal: Reconcile artist-image callback docs after fixer-artist-callback-fw12d (RUN 12 fw12d)

## Why

The fixer `fixer-artist-callback-fw12d` made the similar-artist row popup on
`ArtistDetailFragment` and the artist grid popup on `DetailListFragment` launch the shared artist
menu actions (including Set/Reset artist image) instead of returning `false`. The maintained docs
`docs/FEATURES.md`, `docs/CODE_MAP.md` and `AGENTS.md` still describe the old dead-callback
limitation recorded during `docs-sync-fw12d`, so they no longer match the source.

## What Changes

- Apply the exact reconciled wording from
  `openspec/changes/fixer-artist-callback-fw12d/DOCS_DELTA.md` to the three affected maintained
  docs only: expand reachable Set/Reset surfaces and remove the dead-callback parenthetical in
  `docs/FEATURES.md`; update the `ArtistDetailFragment`/combined artist-surface entries and the
  artist-image verification bullet in `docs/CODE_MAP.md`; update the `ui/screen/` artist-image
  sentence in `AGENTS.md`.
- Keep remaining genuine evidence limits (source/compile only for artist images, no device/emulator
  runtime PASS).
- Leave historical `openspec` records (`docs-sync-fw12d`, `fixer-artist-callback-fw12d`, QA
  reports) untouched as dated history.
- No ADR, `docs/MISSING_FEATURES.md`, `docs/agents/domain.md`, source, resource, version, README,
  metadata, locale, test or git history changes; no device or internal agents.
