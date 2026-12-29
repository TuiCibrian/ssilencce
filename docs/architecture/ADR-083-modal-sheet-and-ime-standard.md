# ADR-083: Shared Modal/Sheet Standard and IME/Bottom-Padding Helpers

## Status

Accepted (run 9, explicit user decision, 2026-12). Related decisions: ADR-026 (hybrid
View/Compose), ADR-036/ADR-037 (Aurora shell and floating chrome), ADR-073 (Aurora shell motion
and bottom search) and ADR-076 (unified queues). This ADR owns the modal/sheet container policy
and the shared bottom/IME spacing contract.

## Context

Compose screens and legacy View/XML screens used platform `AlertDialog`s,
`MaterialAlertDialogBuilder`, custom full-window `Dialog` + `Surface` cards, Material 3
`ModalBottomSheet`, `BottomSheetDialogFragment` and Material `BottomSheetDialog` side by side.
The same kind of choice looked different depending on the screen, and several dialogs were not
IME-safe. Scrolling content also used per-screen bottom constants while the animated mini player,
the bottom search accessory, the navigation/More row and the navigation-bar inset changed
independently. Run 9 requires one shared standard without a Room schema bump, a preference change
or a new dependency.

## Decision

### Containers

- A **centered modal** is the default for confirmations, single/multi-choice pickers, mode
  pickers, short inputs (rename/new playlist/numbers), info and notices, and small option lists
  of about eight rows or fewer.
- A **bottom sheet** is used only when clearly better: contextual actions on a current selection
  (lyric line selection, multi-select actions); tall or scrolling content and editors (color
  pickers, long lists such as More shuffle modes, queue/source pickers, export destinations,
  long settings forms); drag-to-dismiss media pickers.
- Popup/overflow menus stay menus. Full screens stay screens. Full-screen media viewers and
  editors (full-screen artwork, image/video editor, translation editor, recap story/hub) are not
  modals and keep their own window.
- All modals and sheets share one component pair in
  `ui/component/compose/container/`: a common Aurora surface (glass when Aurora appearance is on,
  `MaterialTheme` surfaces otherwise), modal radius 18 dp, sheet radius 24 dp top with a drag
  handle, one title style, one row style (20 dp sides, icon + 14 sp semibold label + 12 sp
  summary + radio/check), one button row (dismiss text + primary filled), one 0.32 black scrim,
  safe-drawing insets and IME handling.
- View/XML screens use the matching DialogFragment bridges (`AuroraModalDialogFragment`,
  `AuroraSheetDialogFragment`, `AuroraChoiceDialogFragment`) so they show the same composables;
  the platform `BottomSheetDialogFragment` host draws `AuroraSheetSurface` for the same surface
  and radius.
- One icon has one meaning; pickers use the radio glyph for an immediate single choice and the
  checkbox glyph only for multi-select.

### Spacing and keyboard

- Shell content bottom padding = navigation/More row + animated mini player margin (which
  already includes the bottom search field when the mini player is visible) + the bottom search
  field height when not carried by the mini player + navigation-bar inset + 16 dp. One helper,
  no per-screen constants, no double inset.
- View lists call `FloatingChromePadding.applyToContent(...)`, which forces
  `clipToPadding = false`; Compose screens call `floatingChromeBottomPadding()`; dialog/sheet
  RecyclerViews call `FloatingChromePadding.applyToModal(...)`.
- Modal/sheet content uses the container's system-bar + IME insets, never the shell chrome;
  `AuroraModal`/`AuroraSheet` and their DialogFragment bridges own the IME inset and inner content
  must not add a second one. Long modal/sheet content uses `modalBottomPadding()`.
- When a search field is focused, list padding is
  `max(chrome, IME + field clearance + 16 dp)`. The keyboard adds scroll room; it never reflows
  the background or changes the chrome formula. Pinned search fields sit at
  `max(navigationHeightWithInsets, IME) + 8 dp`.
- `DialogFragment` windows that host non-search text fields call `applyImeSafeWindow()` from
  `onStart()` (SOFT_INPUT_ADJUST_RESIZE); Compose editors use `WindowInsets.ime`. The View tag
  editors pad and scroll the focused field above the IME. A full-screen editor with a bottom bar
  pads by `max(floatingChromeBottomPadding(), IME)`.
- Search Back order is IME → clear query → origin. Search is pushed on top of its origin so the
  origin keeps scroll/tab/folder state; transient pickers (settings search, add-to-playlist)
  close after the IME without a forced query-clear step.

### Run 9 fix-wave addendum

- **IME source for the floating shell.** The app bar has `fitsSystemWindows`, so the framework
  can consume the dispatch before the later mini-player sheet/search field children receive it.
  The shell therefore reads `WindowInsetsCompat.Type.ime()` from `ViewCompat.getRootWindowInsets`
  (repo helper `ImeInsets`) instead of the dispatched copy, and its insets listener sits on the
  shell root.
- **Keyboard chrome stacking.** While the IME is visible the Aurora collapsed mini-player peek is
  `IME + mini player + bottom-search accessory` (no navigation-row height, since the keyboard
  covers it); with the keyboard hidden the peek is the previous navigation-row stack. Only Aurora
  raises the mini player this way; the legacy theme keeps its existing peek and only the pinned
  field lifts.
- **Search scroll restore.** Starting a query captures the list origin; clearing it restores the
  origin after the unfiltered rows are published, so filtering cannot permanently move the list.
  The queue uses the same contract, but its Back enablement follows the shown queue
  (`displayQueue`) so the queue-musicolet selector can clear its query without playback first
  becoming non-empty; the saved origin is dropped when the shown queue changes.
- **The platform sheet host owns dismissal.** `AuroraSheetDialogFragment` wraps its content in
  `SheetSwipeToDismiss`, which installs the Compose/View nested-scroll bridge once and adds a
  Compose drag fallback for headers, clickable rows and non-scrollable content. Inner lists
  scroll first and only hand overscroll to the sheet; a downward drag, visible scrim or Back
  dismisses. The library play-all special-mode step uses the shared `AuroraSheet` instead of a
  custom dialog surface.

## Consequences

- New UI must use the shared pair instead of `AlertDialog`/`MaterialAlertDialogBuilder` or a raw
  `ModalBottomSheet`; the remaining ad-hoc containers were inventoried and are owned by the
  library and settings migration briefs.
- `SheetState` is a Material 3 experimental type, so Compose callers that pass a custom sheet
  state add `@OptIn(ExperimentalMaterial3Api::class)`.
- Legacy `ConfirmDialog`/`InputDialog`/`BottomSheetDialogSurface` keep their signatures and now
  delegate to the standard components, so existing call sites gain the look without edits.
- Modal/sheet lists never use `floatingChromeBottomPadding()`, because the shell is behind the
  scrim; the last row is reachable through the platform inset window instead.
- No preference, Room state, dependency or string change is required.

## Related

- `openspec/changes/ui-kit/`, `openspec/changes/ux-ime-nav/`, `openspec/changes/ux-ime9a/`,
  `openspec/changes/ux-ime9b/`, `openspec/changes/merger-ux9/`,
  `openspec/changes/ui-dialogs-library/`, `openspec/changes/ui-dialogs-settings/`,
  `openspec/changes/ime-chrome/`, `openspec/changes/merger-ime9/`,
  `openspec/changes/sheets-swipe-dismiss/`.
- `docs/FEATURES.md` sections 6/7/9, `docs/CODE_MAP.md` container, `FloatingChromePadding`,
  `FloatingChrome`, `DialogIme`, `SearchBackCallback`, `ImeInsets`, `QuickSearchScrollMemory`
  and `SheetSwipeToDismiss` entries.
