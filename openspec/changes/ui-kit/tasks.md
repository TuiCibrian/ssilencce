# Tasks — ui-kit

## Components

- [x] Create `ui/component/compose/container/` package and Aurora tokens
- [x] `AuroraModal` / `AuroraModalContent`: centered dialog, 18 dp, glass surface, scrim, insets, IME
- [x] `AuroraSheet` / `AuroraSheetSurface`: 24 dp top, drag handle, title, optional back arrow
- [x] `AuroraModalButtonRow` (dismiss text + primary filled), `ConfirmModal`
- [x] `ChoiceModal` + `AuroraChoiceOption` / `AuroraChoiceRow` (icon, summary, radio/check)
- [x] `InputModal` / `InputModalContent` (validation, autofocus, IME-safe)
- [x] `AuroraSwitchRow`, `AuroraActionRow`, `AuroraSectionHeader`
- [x] View bridge: `AuroraModalDialogFragment`, `AuroraSheetDialogFragment`,
      `AuroraChoiceDialogFragment`
- [x] Legacy `ConfirmDialog`, `InputDialog`, `BottomSheetDialogSurface` delegate to the shared pair

## Migration — player

- [x] Shuffle chooser (`ShuffleModeDialog` + `ShuffleModeDialogContent`)
- [x] Repeat options (`RepeatOptionsDialog` / `RepeatOptionsSheet` → centered modal)
- [x] Seek-to (`SeekToDialogFragment` → `InputModalContent`)
- [x] Screencast picker
- [x] Per-song background color sheet → `AuroraSheet`
- [x] Share Now Playing options → `AuroraChoiceDialogFragment`
- [x] Full-screen art viewer kept full-screen (not a modal)

## Migration — lyrics / queue / profile / edits / notes / sleep timer / other

- [x] Lyrics source, editor confirmations/search, selector, sync save, translation download/paste/language
- [x] Lyric card sheet + lyrics selection sheet → `AuroraSheet`
- [x] Queue sheet host, queue screen pickers/confirmations/rename, queues manager → sheet,
      named-queue merge
- [x] Profile edit/share card → `AuroraSheet`; favorite lyrics → `AuroraModal`
- [x] Image editor confirmations + export sheet
- [x] Song notes delete/bookmark dialogs
- [x] Sleep timer sheet bridge + end-at time picker → `AuroraModal`
- [x] Shuffle-mode sheet bridge/surface + title; Aurora drawer add-section modal

## Documentation

- [x] `DOCS_DELTA.md`: policy/ADR-083 text, component usage, full container inventory, doc bullets
- [x] Compile gate green
- [x] Diff self-review
