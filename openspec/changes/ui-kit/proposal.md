# ui-kit — shared modal/sheet containers and first migration area

## Why

Dialogs and sheets grew ad hoc: AlertDialog, MaterialAlertDialogBuilder, BottomSheetDialogFragment,
custom `Dialog` + `Surface` cards and raw `ModalBottomSheet` all coexist, with different radii,
scrims, title styles and button rows. The user decision for run 9 is one centered-modal default
and one shared component pair (modal + sheet), with the first migration in the player, lyrics,
queue, profile, edits, lock screen, mini player, notes, sleep timer, audio cutter and shuffle-sheet
areas.

## What Changes

- New `ui/component/compose/container/` package: `AuroraModal` / `AuroraModalContent` (centered,
  18 dp, glass surface, own scrim, insets + IME), `AuroraSheet` / `AuroraSheetSurface` (24 dp
  top, drag handle, optional title/back), `ConfirmModal`, `ChoiceModal`, `InputModal`, shared
  choice/switch/action rows and a View bridge (`AuroraModalDialogFragment`,
  `AuroraSheetDialogFragment`, `AuroraChoiceDialogFragment`).
- Legacy shared helpers (`ConfirmDialog`, `InputDialog`, `BottomSheetDialogSurface`) delegate to
  the new containers so untouched screens already share the look.
- The ui-kit area is migrated: repeat options, shuffle chooser, seek-to, screencast, background
  color, lyrics source/editor/sync/translation sheets, lyric card, lyrics selection, queue screen
  and queues manager, profile edit/share/favorites, image editor export, song notes, sleep timer,
  shuffle-mode sheet and the Aurora drawer add-section modal.
- A full inventory of dialog/sheet containers and their owners is in `DOCS_DELTA.md`.
- Behaviour is unchanged; switches and selection semantics are identical. No Room schema change,
  no new preferences, no background work.
