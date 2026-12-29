# merger-ux9 tasks

- [x] Read `AGENTS.md`, `AGENT_PROTOCOL.md`, the ux-ime-nav parent brief and both imported
      child DOCS_DELTAs.
- [x] Snapshot the seeded worktree before applying the patch.
- [x] Apply `patches/ux-ime9b.patch` with 3-way application.
- [x] Resolve `AbsRecyclerViewFragment`: helper formula + ux-ime9a IME/search target.
- [x] Resolve `AbsSlidingMusicPanelActivity`: keep search inset state and add
      `floatingChromeMargin`.
- [x] Resolve `QuickSearchSupport`: helper list padding + ux-ime9a bar target/Back.
- [x] Resolve `SearchFragment`: helper + IME-aware list, preserve three-step Back.
- [x] Resolve `Dialog.kt`, `NamedQueueMergeDialog`, `SeekToDialogFragment`,
      `QueuesFragment`, `QueueScreen`, `LyricsEditorScreen`, `SongNotesScreen` by keeping the
      ui-kit containers and adding the helper imports/calls.
- [x] Extend `FloatingChromePadding` with `imeBottomInset`/`imeClearance`.
- [x] Reconcile the new containers: `AuroraSheet` container IME padding, inner sheet duplicates
      removed, legacy sheet bridge `adjustResize`.
- [x] Inventory the parent audit once; fix remaining in-scope gaps only.
- [x] Write the parent `ux-ime-nav` proposal/tasks/DOCS_DELTA and `STATUS` DONE.
- [x] Compile gate green (`:app:compileGithubDebugKotlin`).
- [x] One focused self-review against `.orchestra/PATCH_BASE`.
