# DOCS_DELTA — docs-translate-grid9 (applied)

Status: applied and compile-gate green. Maintained-doc and QA-plan wording only. No app/source,
device/emulator, integration, evidence/history or final-export change; no runtime PASS is claimed.

## Applied fixer deltas

- **fixer-translate9c** — `docs/FEATURES.md` automatic-translation bullet is condensed to three
  sentences and now describes the opaque numeric id plus a terminator when the line does not already
  end a sentence, strict id mapping (missing/duplicate/out-of-range/empty = ambiguity, never order or
  a neighbour copy), the two lines on each side of an ambiguous id re-requested with a fresh frame,
  the generic sentence-break/duplicate-translation checks and the plain per-line fallback only for
  the still-ambiguous remainder. The 4000-character
  line-boundary budget, JSON cache/offline reuse, metered-model message and fdroid/manual split are
  unchanged. `docs/CODE_MAP.md` has one concise `WholeSongLyricsTranslator` Responsibilities entry
  and a matching engine-entry sentence. `AGENTS.md` Tech-Stack and `data/local/` snippets are
  concise and contain no order/neighbour repair wording.
- **fixer-grid-scroll9** — `docs/CODE_MAP.md` `QuickSearchScrollMemory.kt` records the anchor as
  the first visible position plus the item's decorated top minus its layout top margin, measured
  from the padded content start (`scrollToPositionWithOffset` space), so the Aurora header padding
  and any item root margin are each applied once. `QuickSearchSupport.kt` says the same in one
  sentence. The contract stays generic: no fixture-specific dimension or pixel value was added.

## QA plan correction

- `runtime/verify/results/run9/fix-plan/QA_FIX_2.md` case 5 no longer says there is no mini player
  inside the queue. It now asserts the queue search field and the mini player stack above the docked
  IME, with the existing `fix-2/lists-c` R9-F2-5 evidence cited; all other cases, requirements and
  old reports/findings/history are unchanged.

## Unchanged on purpose

- `docs/MISSING_FEATURES.md` and `docs/agents/domain.md`: no gap change and no ADR added/superseded.
- `openspec/changes/docs-sync9/USER_CHECKS_ON_POCO.md`: the three FIX-3 screenshot entries stay
  unchecked/pending until produced.
- `scripts/export-run9-fixwave.ps1` and `openspec/changes/docs-fixwave9/EXPORT_USAGE.md`: unchanged;
  `git ls-files` and the staged index both report **0** `.apk`/`.aab`/`.apks`/`.xapk` paths. No final
  patch was created; integration/main/evidence and git history were not written.

## Verification

- `.orchestra/build-gate.ps1` → `BUILD SUCCESSFUL in 40s`, `[build-gate] exit=0` (compile only).
- Focused unstaged diff: only `AGENTS.md`, `docs/CODE_MAP.md`, `docs/FEATURES.md` and the
  `QA_FIX_2.md` case-5 wording; `git diff --check` clean.
- No app/source, version, test, README, metadata, contributor, integration or evidence edit.
