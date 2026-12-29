# Proposal — ui-dialogs-settings (run 9)

## Why

The settings area still mixes platform `MaterialAlertDialogBuilder` dialogs, ad-hoc
`DialogFragment` + `Surface` cards, raw `ModalBottomSheet`s and custom
`BottomSheetDialogFragment` content. The same kind of choice (radio list, multi-select,
short input, long editor) looks different depending on the screen, and several surfaces
are not IME-safe or do not follow the shared Aurora modal/sheet standard (ADR-083).

## What Changes

- Migrate every settings-owned dialog/sheet to the shared ui-kit component pair
  (`AuroraModal`/`AuroraModalContent` and `AuroraSheet`/`AuroraSheetSurface`, plus the
  `AuroraModalDialogFragment`/`AuroraSheetDialogFragment` View bridges):
  - preference dialogs: cover/song-click/clear-queue/list-preference choices, library
    categories, extra info, headset mapping/device filter, ignore keywords, menu and
    navigation customization, notification background/button layout, now-playing screen
    preview, quick access, tag separators;
  - settings screens: accent color, settings search, rescan confirm, remove-missing-songs,
    ghost PIN, Customize UI color stop, backup options/share/scheduled backup, statistics
    CSV, equalizer profile/engine pickers, sound sheet, scrobbling login, about sheets,
    song detail sheet, update dialog, setup folder picker.
- Use one shared sheet scaffold (drag handle, shared header, 24 dp aurora surface, shared
  rows and button row) and one centered-modal pattern for short lists/inputs in the
  settings area.
- Keep all persistence semantics, defaults and flows unchanged.
- Sweep the settings area for keyboard coverage, Back behaviour and duplicated/ambiguous
  icons found while migrating; fix them in the same files.

Room stays v11. No new preference keys are required; no schema change.
