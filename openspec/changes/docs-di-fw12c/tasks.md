# Tasks — docs-di-fw12c

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`,
      `AGENTS.md`, and `openspec/changes/fixer-di-fw12c/DOCS_DELTA.md`.
- [x] Verify the integrated source matches the fixer delta:
      `ExtraTagsIndex(context, repository: Lazy<Repository>)` resolves
      `repository.value.allSongs()` only inside `refreshWithSongs()` under
      `refreshMutex` on `Dispatchers.IO` after the persisted cache load;
      `MainModule.kt` wires `ExtraTagsIndex(context = androidContext(),
      repository = lazy { get<Repository>() })`; `RealSongRepository` takes
      `extraTagsIndex: ExtraTagsIndex`; `TagsViewModel` takes only
      `ExtraTagsIndex` and calls `refreshWithSongs()`.
- [x] Update `docs/CODE_MAP.md` per-file `ExtraTagsIndex.kt` entry, the
      `MainModule.kt` entry, and the run-12 fw2/fw3
      `MainActivity.kt`/`MainModule.kt`/`App.kt` bullet.
- [x] Update `AGENTS.md` `data/local/` and `MainModule.kt` bullets with the
      lazy `Lazy<Repository>` provider and acyclic DI graph wording.
- [x] Clarify the lazy `Repository` / `refreshWithSongs()` wiring in
      `docs/architecture/ADR-086-extra-tags-index.md` so it matches the
      acyclic runtime DI graph.
- [x] Focused reference check of the edited docs against the current source
      and one focused diff review (no unrelated edits).
- [x] Shared two-slot compile gate `.orchestra/build-gate.ps1` passed
      (`BUILD SUCCESSFUL`, docs-only worker; no Kotlin/KTS files touched).
- [x] Write `DOCS_DELTA.md` and `STATUS` (`DONE`).
