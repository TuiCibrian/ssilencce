# DOCS_DELTA — docs-artist-callback-fw12d

Tiny docs-only follow-up to `fixer-artist-callback-fw12d`, reconciling the maintained docs with
the now-working similar-artist row popup (`ArtistDetailFragment`) and detail-list artist grid
popup (`DetailListFragment`) artist-image callbacks. No source, resource, version, README,
metadata, locale, test or git history file was touched; no ADR, `docs/MISSING_FEATURES.md` or
`docs/agents/domain.md` change; no device/emulator or internal agents used.

## Sources reconciled

- `openspec/changes/fixer-artist-callback-fw12d/DOCS_DELTA.md` (root cause, decisions and exact
  replacement wording).
- `openspec/changes/docs-sync-fw12d/DOCS_DELTA.md` (earlier source-review observation
  "Artist-image popup callback limit", now superseded).
- Source check in this tree: `ArtistDetailFragment.artistMenuItemClick` and
  `DetailListFragment.artistMenuItemClick` both delegate the clicked `Artist` to
  `artist.onArtistMenu(this, menuItem)` guarded by
  `isAdded && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)` and return `false`
  otherwise; `ArtistListFragment`, `HomeFragment`, `GenreDetailFragment`, `SearchFragment` and
  `Artist.onArtistMenu` route as documented.

## Applied

- `docs/FEATURES.md` — **Custom artist images** bullet: expanded the reachable Set/Reset surfaces
  to include the similar-artist row popup on artist detail, the artist grid popup on detail lists
  (Top artists and Recent artists), and the single-artist long-press selection menu on Home
  suggestions, genre detail artist lists, detail-list artist grids and similar-artist rows; removed
  the obsolete parenthetical dead-callback limitation.
- `docs/CODE_MAP.md`
  - `ui/screen/library/artists/ArtistDetailFragment.kt` artist-image entry: replaced the dead
    callback note with the attached/STARTED-guarded `artist.onArtistMenu(this, menuItem)` route for
    the clicked similar-artist row.
  - Combined artist-surface bullet (`ArtistListFragment`, `HomeFragment`, `SearchFragment`,
    `GenreDetailFragment`, `DetailListFragment`): `ArtistDetailFragment` (similar artists) and
    `DetailListFragment` now route the actual clicked artist through
    `artist.onArtistMenu(this, menuItem)` with the attached/STARTED guard; removed the
    `DetailListFragment` returns-false limitation and noted composers hide both actions.
  - `Verification (fw12d)` artist-image evidence bullet: removed the former dead-callback
    observation and listed all `IArtistCallback` implementations plus `SearchFragment`'s
    `ISearchCallback`, with the fixed guard and the full reachable launch paths. Remaining genuine
    limits kept: artist-image evidence is source/compile verification only (ktlint + three-flavor
    compile gate green); no device/emulator run and no runtime PASS claimed for Photo Picker flows,
    surface refresh or backup restore; no artist-image surface exists in the Aurora drawer.
- `AGENTS.md` — `ui/screen/` library fragment bullet: noted that similar-artist rows and
  detail-list artist grids route row/CAB actions (including Set/Reset artist image) through
  `Artist.onArtistMenu` with the clicked artist and attached/STARTED fragment host, while keeping
  the no-drawer-surface statement.

## Closure and historical records

- The obsolete "artist-image popup callback limit" / `artistMenuItemClick` returns-false
  observation is closed by `fixer-artist-callback-fw12d` and removed from the maintained docs
  above. Historical openspec records (`docs-sync-fw12d/DOCS_DELTA.md`,
  `fixer-artist-callback-fw12d/DOCS_DELTA.md`, QA_REPORTs and STATUS files) are left unchanged as
  dated history; this file records the closure.
- No other maintained doc carried the obsolete limitation (grep over `docs/` and `AGENTS.md`;
  remaining "returns false" matches are unrelated profile-avatar bounds notes in `CODE_MAP.md` and
  ADR-077).

## Decisions

- Kept remaining genuine evidence limits: the callback fix and the artist-image feature remain
  source/compile verified only, with no device/emulator runtime PASS claimed for Photo Picker,
  refresh or backup; the Aurora drawer still has no artist-image surface; the artist-image
  evidence bullet in `CODE_MAP.md` still references the earlier `docs-sync-fw12d` compile-gate
  record, while this pass's own compile result is recorded below.
- No `docs/MISSING_FEATURES.md` gap removed, no `docs/agents/domain.md` update and no new ADR (no
  architectural change).

## Verification

- Three-flavor compile gate
  (`& .\.orchestra\build-gate.ps1 -Tasks ':app:compileGithubDebugKotlin',':app:compileFdroidDebugKotlin',':app:compilePlaystoreDebugKotlin'`):
  **BUILD SUCCESSFUL, exit 0** in 12s with all three compile tasks present (from cache, docs-only
  change; log `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\docs-artist-callback-fw12d.log`).
  No lint, assemble, formatter, emulator or device run.
- Focused self-review of the working-tree diff vs the seeded snapshot (`git diff` on the three
  docs): only the 5 intended lines in `AGENTS.md`, `docs/CODE_MAP.md` and `docs/FEATURES.md`
  changed, plus the new `openspec/changes/docs-artist-callback-fw12d/` files; `git diff --check`
  clean.
