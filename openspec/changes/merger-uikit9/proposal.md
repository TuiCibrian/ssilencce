# Merge ui-kit into the run-9 seed

## Why

The run-9 `ui-kit` worker patch (shared Aurora modal/sheet containers and the first migration
area) was produced independently of this worktree, which already contains the seven wave-1
briefs, the icon-semantics icon split and the ux-ime9a search/IME/Back fixes. Both sides touch the
shuffle chooser, the lyrics editor search dialog and the queue sheet host, so the patch cannot be
applied verbatim.

## What Changes

1. Apply `patches/ui-kit.patch` with 3-way application and resolve the three conflicts here.
2. `ShuffleModeChooser.kt` adopts `AuroraModalContent`/`AuroraChoiceRow`/`AuroraActionRow` while
   keeping the icon-semantics glyphs (`ic_play_in_order_24dp` for in-order,
   `ic_more_modes_24dp` for More shuffle modes).
3. `QueueFragment.kt` adopts `AuroraSheetDialogFragment` + `AuroraSheetSurface` while keeping the
   ux-ime9a `SOFT_INPUT_ADJUST_RESIZE` sheet window and the queue-browse/close wiring.
4. `LyricsEditorScreen.kt` uses the shared `AuroraModal` for the lyrics search dialog (the shared
   container owns the insets/IME padding that the seed added) and the shared `ConfirmModal` /
   `ChoiceModal` helpers.
5. Preserve every inherited wave-1, icon-semantics, ux-ime9a, run-7b/8 feature and all
   `openspec/changes/ui-kit/` records. No Room schema, preference, version, test, metadata,
   README or config change.
