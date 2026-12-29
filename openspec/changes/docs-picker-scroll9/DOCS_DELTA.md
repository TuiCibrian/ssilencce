# DOCS_DELTA - docs-picker-scroll9 (applied)

## Source

- triage-category-scroll9 `DOCS_DELTA.md` and final `STATUS`: CODE_FIX DONE, 2 files, both
  `CategoriesPreferenceDialog.kt` and `ExtraInfoPreferenceDialog.kt` set
  `isNestedScrollingEnabled = true`.
- `ExtraInfoPreferenceDialog` is included in that CODE_FIX, not pending.

## Applied central doc change

`docs/CODE_MAP.md`, under `ui/component/preferences/dialog/`, two entries updated:

- `ui/component/preferences/dialog/ExtraInfoPreferenceDialog.kt` - added to **Notes**: "The
  embedded RecyclerView keeps nested scrolling enabled so the shared `SheetSwipeToDismiss`
  platform-sheet bridge scrolls the extra-info list before the sheet drag-to-dismiss gesture."
- `ui/component/preferences/dialog/CategoriesPreferenceDialog.kt` - added to **Notes**: "The
  embedded RecyclerView keeps nested scrolling enabled so the shared `SheetSwipeToDismiss`
  platform-sheet bridge scrolls the category list before the sheet drag-to-dismiss gesture."

No other `docs/CODE_MAP.md` entry changed.

## Decisions

- Both picker entries are documented together because the triage worker's final CODE_FIX record
  covers both and both share the `AuroraSheetDialogFragment` -> `SheetSwipeToDismiss` host,
  `PreferenceSheetScaffold(scrollable = false)` and the same legacy nested-scroll flag.
- No `docs/FEATURES.md`, `docs/MISSING_FEATURES.md` or ADR change: the fix restores the pickers'
  existing scroll behavior and adds no feature or architectural decision.

## Preserved unchanged

- Older queue source docs and paired-ID translation docs.
- All runtime evidence, including the FIX2 one-call 40-identity raw proof and final verdict; no
  runtime file was read, copied or edited in this worker.
- No app source, device/adb, version, Room, test, dependency, README, metadata or contributor
  change; no export/integration and no orchestra STATUS change.

## Verification

- Focused diff against `.orchestra/PATCH_BASE`: only the two `docs/CODE_MAP.md` Notes clauses and
  this `docs-picker-scroll9` change folder.
- Documentation-only delta; no compile run, per the worker brief. The coordinator integrates and
  runs the final gate.
