# DOCS_DELTA - fixer-picker-scroll9b

Apply these exact central-doc edits in the docs-sync pass. The source change is limited to
`CategoriesPreferenceDialog.kt` and `ExtraInfoPreferenceDialog.kt` (see `STATUS`).

## `docs/CODE_MAP.md`

### `ui/component/preferences/dialog/CategoriesPreferenceDialog.kt` (currently line 4057)

Replace the entry with:

```markdown
- `ui/component/preferences/dialog/CategoriesPreferenceDialog.kt` — Compose sheet checklist (shared PreferenceReorderRow) to enable/reorder library categories.
  - **Purpose:** Configure visible and ordered library navigation categories.
  - **Responsibilities:** Build the shared Compose reorder rows in a mutable state list, reset-to-default, enforce max-5 and at-least-one (toasts), persist on Done.
  - **Inputs:** Preferences.libraryCategories; saved instance state.
  - **Outputs:** Updated LIBRARY_CATEGORIES preference.
  - **Dependencies:** AuroraSheetDialogFragment, PreferenceSheetScaffold/PreferenceReorderRow, CategoryInfo, Preferences.
  - **Consumed by:** PreferencesScreenFragment (LIBRARY_CATEGORIES).
  - **Related files:** `core/model/CategoryInfo.kt`, `ui/component/preferences/dialog/PreferenceDialogComponents.kt`, `util/Preferences.kt`.
  - **Notes:** updateCategories refuses lists with no visible category. The whole checklist scrolls inside `PreferenceSheetScaffold` (the same path as the other settings editors); the earlier embedded RecyclerView was removed because the Compose sheet gesture won the vertical drag in the Compose/View pointer interop. Reordering uses the shared up/down rows.
```

### `ui/component/preferences/dialog/ExtraInfoPreferenceDialog.kt` (currently line 4035)

Replace the entry with:

```markdown
- `ui/component/preferences/dialog/ExtraInfoPreferenceDialog.kt` — Compose sheet checklist (shared PreferenceReorderRow) for player/widget extra info.
  - **Purpose:** Reorder/enable extra-info metadata fields for player or widgets.
  - **Responsibilities:** Build the shared Compose reorder rows in a mutable state list, reset-to-default button, persist to preference key on Done.
  - **Inputs:** Title, preference key, default MetadataField list (nowPlaying or appWidgets factories).
  - **Outputs:** Saved extra-info content preference.
  - **Dependencies:** AuroraSheetDialogFragment, PreferenceSheetScaffold/PreferenceReorderRow, MetadataField, Preferences, BundleCompat parcelables.
  - **Consumed by:** PreferencesScreenFragment, AbsPlayerControlsFragment, ExpressivePlayerFragment.
  - **Related files:** `core/model/player/MetadataField.kt`, `ui/component/preferences/dialog/PreferenceDialogComponents.kt`, `util/Preferences.kt`.
  - **Notes:** Saves state across rotation via SAVED_KEY. The whole checklist scrolls inside `PreferenceSheetScaffold`; the earlier embedded RecyclerView was removed because the Compose sheet gesture won the vertical drag in the Compose/View pointer interop. Reordering uses the shared up/down rows.
```

This replaces the `isNestedScrollingEnabled` Notes added by `docs-picker-scroll9` (both
sentences are now obsolete).

### `ui/adapters/preference/CategoryInfoAdapter.kt` (currently line 3529)

In **Consumed by**, replace `CategoriesPreferenceDialog.` with:

```markdown
none (retained legacy draggable adapter; `CategoriesPreferenceDialog` now uses the shared Compose rows).
```

In **Related files**, drop `ui/component/preferences/dialog/CategoriesPreferenceDialog.kt`
and keep `core/model/CategoryInfo.kt` and `ui/adapters/DraggableItemAdapter.kt`.

### `ui/adapters/preference/ExtraInfoAdapter.kt` (currently line 3518)

In **Consumed by**, replace `ExtraInfoPreferenceDialog.` with:

```markdown
none (retained legacy draggable adapter; `ExtraInfoPreferenceDialog` now uses the shared Compose rows).
```

In **Related files**, drop `ui/component/preferences/dialog/ExtraInfoPreferenceDialog.kt`
and keep `ui/adapters/DraggableItemAdapter.kt`.

### `ui/adapters/DraggableItemAdapter.kt` (currently line 3463)

Change **Purpose** to:

```markdown
Base for the retained legacy draggable preference adapters (categories, extra info); the current pickers use `PreferenceReorderRow`.
```

Change **Consumed by** to:

```markdown
ExtraInfoAdapter, CategoryInfoAdapter (both retained but no longer referenced by a UI).
```

## `docs/FEATURES.md`

Line 206, change:

```markdown
- **Library UI** - Configurable visible categories (max 5, draggable), tab titles mode, ...
```

to:

```markdown
- **Library UI** - Configurable visible categories (max 5, reorderable with the shared up/down rows), tab titles mode, ...
```

No other feature text changes: the settings-dialog standard, the categories preference and
the extra-info preference behavior are unchanged.

## Decisions

- The picker reorder control changes from the native drag handle (`ItemTouchHelper`) to the
  shared up/down `PreferenceReorderRow` already used by `QuickAccessPreferenceDialog`,
  `MenuCustomizationDialog`, `NaturalSortFieldsDialog` and `HeadsetDeviceFilterDialog`. A
  Compose scrollable is required to win the sheet gesture; no shared host change was made.
- The now-unused adapters and `preference_dialog_draggable_item.xml` are intentionally left in
  the tree to keep this fix bounded. A later cleanup may delete them together with their
  `docs/CODE_MAP.md` entries.
- No ADR change: this restores an existing settings editor behavior and does not change an
  architectural decision. `docs/MISSING_FEATURES.md` needs no edit.
