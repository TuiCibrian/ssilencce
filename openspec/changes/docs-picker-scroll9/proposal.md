# Proposal - docs-picker-scroll9

## Why

triage-category-scroll9 confirmed that R9-F1-T1 is a real regression in the platform-sheet
preference pickers: the embedded draggable RecyclerViews had nested scrolling disabled, so the
shared `SheetSwipeToDismiss` list-first bridge could not engage and the sheet drag-down won before
the list scrolled. The CODE_FIX is DONE and covers both `CategoriesPreferenceDialog` and
`ExtraInfoPreferenceDialog`, which share the same host and the same legacy flag.

`docs/CODE_MAP.md` still describes those picker entries without the nested-scroll requirement, so
it would mislead a future reader after the fix. This is a documentation-only synchronization.

## What changes

- Add one concise Notes sentence to each of the two
  `ui/component/preferences/dialog/` entries in `docs/CODE_MAP.md`: the embedded RecyclerView
  keeps nested scrolling enabled so the shared `SheetSwipeToDismiss` platform-sheet bridge scrolls
  the list before the sheet drag-to-dismiss gesture.
- Record the applied delta in this change folder and finish with `STATUS` DONE.

No app source, device/emulator, test, export, version, Room, preference, dependency, README,
metadata or contributor change; no new ADR, FEATURES or MISSING_FEATURES entry, because the fix
restores existing behavior. Queue source docs, paired-ID translation docs and all runtime
evidence (including the FIX2 one-call 40-identity proof and final verdict) remain untouched.
