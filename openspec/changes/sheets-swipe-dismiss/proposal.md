# sheets-swipe-dismiss

## Why

Every bottom sheet ("cajón") must be dismissable by dragging it down, like the More shuffle modes
sheet in Now Playing. The library play-all card opens the same shuffle-mode sheet through a plain
`Dialog` that only draws a fake sheet surface, so it cannot be dragged down. The platform
`BottomSheetDialogFragment` host also only drags when the touch starts on a non-interactive area
(the sheet handle) or when a list inside the sheet overscrolls with a Compose/View nested-scroll
bridge; most sheet contents do not install that bridge, so their rows and lists cannot drag the
sheet.

## What Changes

- Add a shared `SheetSwipeToDismiss` wrapper for the platform `BottomSheetDialogFragment` host:
  vertical drags move the sheet (Compose fallback for clickable rows) and are dismissed past the
  threshold or with a downward flick, while the View/Compose nested-scroll bridge lets inner
  scrollable lists consume the gesture first and drag the sheet only at their edge.
- Install that wrapper once in `AuroraSheetDialogFragment`, so every platform sheet (queue,
  settings editors, sleep timer, sound, search, backup, scrobbling, playlists, info…) gets it.
- Remove the per-content nested-scroll bridge duplicates now that the host owns it (avoids double
  forwarding).
- Replace the fake Dialog sheet in the library play-all special-mode chooser with the shared
  `AuroraSheet` (Material 3 modal bottom sheet), the same container used by Now Playing; it already
  provides drag-to-dismiss, scrim tap and nested scrolling.
- Keep the centered modals (confirmations, short choice lists) unchanged.
