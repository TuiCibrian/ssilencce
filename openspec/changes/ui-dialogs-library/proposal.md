# ui-dialogs-library (run 9)

## Why

The library area still mixed platform `MaterialAlertDialogBuilder`/`AlertDialog` windows,
custom `Dialog` + `Surface` cards and three different bottom-sheet hosts with the shared
Aurora components introduced by `ui-kit`. The same kind of choice looked different depending
on the screen, and several input dialogs were not IME-safe.

## What Changes

- Migrate every dialog/sheet owned by this brief (inventory rows 3.6 and 3.7 of the ui-kit
  change) to `AuroraModal` / `AuroraSheet` / `ConfirmModal` / `ChoiceModal` / `InputModal`,
  including playlist create/edit/delete/import/cover, folder info/name/transfer/hide/exclude,
  SAF, web search, song-list info, multi-check, tag editor dialogs and the history confirm.
- Keep the platform sheet host only where a View host is required, always drawing the shared
  `AuroraSheetSurface` (drag handle, 24 dp top, glass) and the shared button row.
- Sweep the same area for keyboard-hidden fields, wrong Back handling, last rows stuck under
  floating chrome, duplicated looks and ambiguous icons.
- Behaviour is unchanged; strings stay in `values/strings.xml`.
