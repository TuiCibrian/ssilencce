# DOCS_DELTA — docs-di-fw12c

Docs-only worker. Applied the `fixer-di-fw12c` dependency/lazy-provider/
refresh-chain delta directly to the maintained docs named in the brief.
No feature source, version, schema, README, metadata, contributor, locale,
test, or unrelated doc changes; no device/emulator used.

## Applied

- `docs/CODE_MAP.md`
  - `data/local/tags/ExtraTagsIndex.kt` entry: constructor documented as
    `ExtraTagsIndex(context, repository: Lazy<Repository>)`; repository is
    resolved lazily only inside `refreshWithSongs()` (loads the persisted cache
    first, then calls `repository.value.allSongs()` on IO under
    `refreshMutex`), so construction never resolves `Repository` and the Koin
    singleton graph stays acyclic with `RealSongRepository`; `MainModule` wires
    `ExtraTagsIndex(context = androidContext(), repository = lazy { get<Repository>() })`.
  - `MainModule.kt` entry: notes `ExtraTagsIndex` receives a lazy `Repository`
    provider (`lazy { get<Repository>() }`), never an eager `get()` at
    construction, avoiding the `RealSongRepository -> ExtraTagsIndex ->
    Repository -> RealSongRepository` singleton cycle.
  - Run-12 fw2/fw3 `MainActivity.kt` / `MainModule.kt` / `App.kt` bullet:
    replaced `ExtraTagsIndex(context, repository)` with the lazy wiring and
    documented the refresh chain (`refreshWithSongs()` resolves the lazy
    repository on IO after the cache load).
- `AGENTS.md`
  - `data/local/` bullet: notes `ExtraTagsIndex`'s `Repository` dependency is
    a lazy `Lazy<Repository>` resolved only inside `refreshWithSongs()` on IO
    to keep the Koin graph acyclic with `RealSongRepository`.
  - `MainModule.kt` bullet: replaced `ExtraTagsIndex(context, repository)` with
    `ExtraTagsIndex(context = androidContext(), repository = lazy { get<Repository>() })`
    and noted the lazy provider / refresh-chain reason.
- `docs/architecture/ADR-086-extra-tags-index.md`
  - Added one clarifying sentence to the "One shared index" decision bullet:
    the `Repository` dependency is a `Lazy<Repository>` resolved only inside
    the off-main `refreshWithSongs()` refresh (after cache load, under the
    refresh mutex), and `MainModule` wires `repository = lazy { get<Repository>() }`
    so construction never resolves `Repository` (acyclic Koin graph with
    `RealSongRepository`). ADR intent and count unchanged.

## Sources

- `openspec/changes/fixer-di-fw12c/DOCS_DELTA.md`.
- Verified against current source: `ExtraTagsIndex.kt` (lines 62–67, 124–132),
  `MainModule.kt` (lines 397–402, 424–426), `TagsViewModel.kt` (lines 91–118),
  `App.kt` (lines 99–107), `MainActivity.kt` (lines 104–110).

## Not changed (per fixer delta and brief)

- `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, `docs/agents/domain.md`:
  no changes required; no user-facing feature change. ADR count stays 86.

## Verification

- Focused reference check: docs match the current source (`ExtraTagsIndex.kt`
  constructor takes `Lazy<Repository>` and calls `repository.value.allSongs()`
  only inside `refreshWithSongs()` on IO under `refreshMutex` after the cache
  load; `MainModule.kt` wires `lazy { get<Repository>() }`).
- Shared two-slot compile gate `.orchestra/build-gate.ps1`: `BUILD SUCCESSFUL`
  (docs-only; no Kotlin/KTS files touched).

## Decisions

- Kept ADR-086's decision intact and added only the lazy-provider/refresh-chain
  clarification, matching the brief's "if needed" scope and the fixer delta's
  note that the ADR intent is unchanged.
