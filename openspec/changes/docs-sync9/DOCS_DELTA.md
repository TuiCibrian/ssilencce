# DOCS_DELTA — docs-sync9 (applied)

Status: applied and compile-gate green. This record is the run-9 docs-sync result, not a request
for a later docs pass.

## Applied sources

All thirteen briefs (`home-profile-bar`, `queue-browse`, `lyrics-select`, `translate-whole`,
`edit-quality`, `folders-playall`, `accent-aurora`, `ux-ime-nav`, `icon-semantics`, `ui-kit`,
`ui-dialogs-library`, `ui-dialogs-settings`, `ux-feedback`) plus `ux-ime9a`, `ux-ime9b`,
`merger-lyrics9`, `merger-uikit9`, `merger-ux9`, `merger-library9`, `merger-settings9` and
`merger-feedback9`.

## Files changed

- `docs/FEATURES.md` — queue order/browser and badge; lyrics selection sheet/A-B/Sync/translation
  batching; export cover-art quality; folder header and play-all chooser; accent/Aurora lyrics;
  icon semantics; search/Back/IME and shared floating chrome; shared modal/sheet and settings
  dialogs; feedback/empty/loading/touch targets; profile floating header.
- `docs/CODE_MAP.md` — new `2026-12 run9 additions and integration updates` section with new file
  entries (queue order/browser, whole-song translator, `ShareCardCovers`, folder/shuffle chooser,
  accent/profile header, `FloatingChromePadding`, `FloatingChrome`, `DialogIme`,
  `SearchBackCallback`, shared containers, feedback/state/icon primitives, settings/library
  helpers) and updated existing queue, lyrics, profile, image-edit, theme and migration entries.
- `docs/MISSING_FEATURES.md` — queue section records the manual saved-queue order and the
  read-only browser.
- `docs/agents/domain.md` — 84 ADRs (ADR-001…ADR-084) and the ADR-082/083/084 summary.
- `AGENTS.md` — condensed code map, translation batching, queue order/browser, play-all header,
  lyrics selection, modal/sheet/IME helpers, feedback/state primitives, icon family, profile
  header, backup order index, ADR range.
- `docs/architecture/ADR-082-queue-manual-order-and-browse.md` — new.
- `docs/architecture/ADR-083-modal-sheet-and-ime-standard.md` — new.
- `docs/architecture/ADR-084-aurora-feedback-and-state-primitives.md` — new.
- `docs/architecture/ADR-080-song-videos-and-edits-export.md` — stale "no ADR-082" note corrected.
- `openspec/changes/docs-sync9/` — proposal, tasks, this record, `QA_PLAN.md`,
  `USER_CHECKS_ON_POCO.md` and `qa/chunk-01.md` … `chunk-26.md`.

## Reconciliation decisions (merged behavior wins)

- **ADR numbering:** 082 is queue order/browse, 083 is modal/sheet + spacing/IME, 084 is
  feedback/state primitives (the ux-feedback proposal). The run-8 note that "no ADR-082 exists"
  is corrected; ADR-080 still owns the export pipeline.
- **Lyrics selection:** long-press always enters/extends selection and opens the sheet; the old
  line A-B sheet and selection top bar are gone. A-B lives on the sheet's Repeat… page. The
  selection highlight uses the accent-derived primary under Aurora and the configured accent
  (white) otherwise (`merger-lyrics9`), not the raw accent in all cases.
- **Whole-song translation:** the `src/mlkit` batch helper is authoritative; blank lines stay
  blank, chunks split only on line boundaries, a count mismatch falls back per line with
  neighbour context and always returns one result per input line; `fdroid` remains the no-op
  provider.
- **Export quality:** the docs use the implemented 2048 px bound (`ShareCardCovers`, no
  upscaling); the 512 px copy remains preview/thumbnail. QA still exercises a ~4000 px source to
  prove the decode is bounded and the 1080 px output stays sharp.
- **Queue browse:** opening a non-active saved queue is read-only and never binds/switches; only
  a song tap performs the atomic switch at the saved index. Tapping the active queue opens the
  live queue screen. Order is a JSON preference (no Room change), new queues append, deleted/
  evicted ids prune, and the chain uses the same list.
- **Modal/sheet + IME:** the shared pair owns the IME inset once; shell content uses
  `FloatingChromePadding`/`floatingChromeBottomPadding`, modal content uses
  `modalBottomPadding`/the platform inset window, search Back is IME → clear query → origin, and
  transient pickers close after the IME. `QueueFragment` uses the Aurora sheet host while
  keeping `SOFT_INPUT_ADJUST_RESIZE` for queue search (`merger-uikit9`/`merger-ux9`).
- **Feedback:** the snackbar offset uses the shared synchronous chrome measurement
  (`feedbackBottomInsetPx()`), not a second peek/navigation calculation; four dialog loading
  call sites use `AuroraLoadingIndicator` and are listed in the `AuroraStateViews` consumers
  (`merger-feedback9`). Compose `Dialog` windows remain a documented host limitation.

## Docs not changed

- `README.md`, `metadata/`, contributors, version classes and non-English resources were not
  touched.
- `docs/MUSICOLET_FEATURES.md` was not edited (pinned reference).
- No source, config, test or Gradle file was changed by this worker. The integrated tree's
  compile state is unchanged; the compile-only gate was run and passed.

## QA

`QA_PLAN.md` maps every top-level/detail screen, all nine search entries and every dialog/sheet
type to a 26-chunk plan (≤5 cases/screens each, fresh session per chunk). It includes the
required risk cases, the ~10-minute smoke, the five long-screen last-row sweep and the mandatory
NO SOUND/default-GPU `ssilencce-mcp` rules. QA is **not started**; future evidence belongs only
under `_integration9/runtime/verify/results/run9/`. Purely visual checks are in
`USER_CHECKS_ON_POCO.md`.

## Verification

- `.orchestra/build-gate.ps1` → `BUILD SUCCESSFUL`, exit 0 (`:app:compileGithubDebugKotlin`,
  compile only; no lint/assemble/emulator/device run).
- Focused self-review against `.orchestra/PATCH_BASE`: changes are limited to docs, AGENTS.md
  and `openspec/changes/docs-sync9/`. No main-repo or other-worktree change.
