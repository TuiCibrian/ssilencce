# DOCS_DELTA - docs-picker-compose9

Applied the central-doc corrections specified by
`openspec/changes/fixer-picker-scroll9b/DOCS_DELTA.md` (source STATUS DONE, compile green).
Docs-only pass; no app/source changes.

## `docs/CODE_MAP.md`

- `ui/component/preferences/dialog/CategoriesPreferenceDialog.kt` — replaced the native
  draggable-list entry with the Compose `PreferenceReorderRow` checklist entry (shared
  `PreferenceSheetScaffold` scrolling, max-5/at-least-one validation, Done persistence,
  up/down reorder). Removed the obsolete `isNestedScrollingEnabled` note.
- `ui/component/preferences/dialog/ExtraInfoPreferenceDialog.kt` — same replacement for the
  extra-info picker (SAVED_KEY rotation state preserved, shared up/down reorder) and removed
  its obsolete nested-scrolling note.
- `ui/adapters/preference/CategoryInfoAdapter.kt` — **Consumed by** now records that it is a
  retained legacy draggable adapter with no UI consumer (the dialog uses the shared Compose
  rows); dropped the dialog from **Related files**.
- `ui/adapters/preference/ExtraInfoAdapter.kt` — same retained-unused correction and dropped
  the dialog from **Related files**.
- `ui/adapters/DraggableItemAdapter.kt` — **Purpose** now says it backs the retained legacy
  adapters while current pickers use `PreferenceReorderRow`; **Consumed by** notes both
  adapters are retained but no longer referenced by a UI.

## `docs/FEATURES.md`

- Library UI bullet: categories are now "reorderable with the shared up/down rows" instead of
  "draggable". No other feature text changed.

## Not changed

- No ADR, `docs/MISSING_FEATURES.md`, `AGENTS.md`, `docs/agents/domain.md`, source, runtime
  evidence (including FIX2onecall40identity verdict/proof), version, Room, tests, deps,
  README or metadata changes.
- `preference_dialog_draggable_item.xml` and both unused adapters remain in the tree, as
  decided by the source change; their CODE_MAP entries stay, marked unused.
