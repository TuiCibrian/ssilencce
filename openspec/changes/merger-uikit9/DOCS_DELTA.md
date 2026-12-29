# Docs delta — merger-uikit9 (run 9)

## Scope

Use `openspec/changes/ui-kit/DOCS_DELTA.md` as the authoritative delta for this work: ADR-083
(modal and sheet standard), the component table, the full container inventory, and the
`docs/FEATURES.md` / `docs/CODE_MAP.md` bullets. The inherited wave-1 and run-7b/8 deltas are
already covered by their own records and are not repeated here.

## Decisions

- **`ShuffleModeChooser.kt` conflict:** the shared `AuroraModalContent` container replaces the
  seed's private centred `Surface`, and rows use `AuroraChoiceRow`/`AuroraActionRow`. The
  icon-semantics glyphs are kept: `ic_play_in_order_24dp` for the Off/In-order row (not the old
  crossed `ic_shuffle_24dp`) and `ic_more_modes_24dp` for the More shuffle modes action (not
  `ic_shuffle_on_24dp`).
- **`QueueFragment.kt` conflict:** the host is now `AuroraSheetDialogFragment` with
  `AuroraSheetSurface`, but the ux-ime9a `SOFT_INPUT_ADJUST_RESIZE` window setting is kept in the
  `onCreateDialog` override so the queue search stays keyboard-safe. `contentVisible = true` is
  correct for the sheet (it is only shown while visible); the non-dialog `AuroraQueueFragment`
  keeps the inherited `isAuroraContentVisible` gate.
- **`LyricsEditorScreen.kt` conflict:** the lyrics search dialog now uses the shared `AuroraModal`
  (which owns safe insets and `imePadding`) with its cancel/continue buttons; the seed's manual
  `imePadding` + `decorFitsSystemWindows` workaround is redundant and was dropped. The selector
  uses `ChoiceModal`, and the manual-search/no-connection notices use `ConfirmModal`.
- **Preserved seed fixes:** the queue search Back contract (IME → query → dismiss), queue-browse
  navigation/manager entry, icon-semantics glyphs elsewhere, and all wave-1 files are untouched by
  this merge (the diff against `.orchestra/PATCH_BASE` contains only the ui-kit files).
- No new preference, Room state, string, version, test, README, metadata or config change.
