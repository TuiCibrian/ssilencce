# DOCS_DELTA - merger-settings9

## Scope

This merge applies `openspec/changes/ui-dialogs-settings/DOCS_DELTA.md` as written. That file
owns the settings/modal inventory, the `PreferenceDialogComponents` note, the sweep findings and
the exact `docs/FEATURES.md` / `docs/CODE_MAP.md` bullets. Docs-sync should apply it unchanged.

## Merge reconciliation notes

- `SoundSettingsScreen.kt`: the shared `AuroraSheetSurface`/`AuroraSheetHeader` migration keeps the
  inherited list `imePadding()` and `modalBottomPadding()` (not the patch's fixed 16 dp).
- `GhostSettingsScreen.kt`: PIN modals use `AuroraModal`/`ConfirmModal`, while the full-screen list
  keeps the inherited `floatingChromeBottomPadding()` bottom space (no fixed
  `navigationBarsPadding` replacement).
- `SetupFolderPicker.kt`: migrated to `AuroraSheet`; the inherited 8 dp list bottom content
  padding is retained for the last row.
- `ScrobblingServiceLoginFragment.kt`: migrated to `AuroraSheetDialogFragment` and keeps the
  inherited `imePadding()`.
- `IgnoreKeywordsPreferenceDialog.kt`, `TagSplitCustomSeparatorsDialog.kt` and the scrobbling
  sheet no longer call `applyImeSafeWindow()` themselves because the shared modal/sheet bridges
  set `SOFT_INPUT_ADJUST_RESIZE`; their IME behaviour is unchanged.
- `UpdateDialog.kt`: dismissing the new available-update modal without downloading still calls
  `setIgnored()`, preserving the previous platform-dialog cancel behaviour.
- No new preference key, default, Room schema or ADR. The imported
  `openspec/changes/ui-dialogs-settings/` records are kept as the original brief evidence.

## Decisions

- Library-owned containers (for example `MultiCheckDialog`) were not changed; the restore picker
  remains that brief's ownership.
- No `docs/` file is edited here; docs-sync applies the imported delta plus these notes.
