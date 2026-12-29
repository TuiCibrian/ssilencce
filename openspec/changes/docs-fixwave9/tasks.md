# Tasks — docs-fixwave9

- [x] Read `AGENTS.md`, `.orchestra/BRIEF.md`, `.orchestra/AGENT_PROTOCOL.md` and the eight fix
      `DOCS_DELTA.md` files.
- [x] Verify the documented behavior against the integrated source (queue selector/repository
      item operations, marker translator, lyrics corner host, folder pinning, IME helpers, action
      row, sheet wrapper).
- [x] `docs/FEATURES.md`: translation markers, shown-queue selector/Resume/edits/padding,
      screen-corner lyrics controls, fixed folder header, IME mini-player/pill and scroll memory,
      responsive player row, sheet gesture contract.
- [x] `docs/MISSING_FEATURES.md`: replace the read-only browser with the in-screen selector and
      shown-queue edits/Resume.
- [x] `docs/CODE_MAP.md`: remove `QueueBrowse*`, update queue/folder/lyrics/player/translation/IME
      entries, add `LyricsTopControls`, `ImeInsets`, `QuickSearchScrollMemory` and
      `SheetSwipeToDismiss`.
- [x] `docs/agents/domain.md`: ADR-082 summary updated; no ADR count change.
- [x] `AGENTS.md`: condensed code map for translation, queue selector, folder pin, lyrics corner,
      IME helpers, sheet wrapper, action row and navigation.
- [x] `docs/architecture/ADR-082-queue-manual-order-and-browse.md`: shown-queue decision.
- [x] `docs/architecture/ADR-083-modal-sheet-and-ime-standard.md`: fix-wave addendum.
- [x] Write `QA_FIX_1.md`, `QA_FIX_2.md`, `QA_FIX_3.md` and `QA_COMMON.md` under
      `runtime/verify/results/run9/fix-plan/` (plans only; no emulator run).
- [x] Add the FIX-3 USER CHECKS screenshot handoff.
- [x] Write `scripts/export-run9-fixwave.ps1` and its usage/semantics note; validate the baseline
      reconstruction only, do not create the final patches.
- [x] Run the compile-only `.orchestra/build-gate.ps1` once.
- [x] Focused self-review against `.orchestra/PATCH_BASE` (docs, QA plans, export helper and this
      change record only).
- [x] Write `DOCS_DELTA.md`, `proposal.md`, `tasks.md` and `STATUS`.
