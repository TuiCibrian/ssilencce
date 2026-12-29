# ux-feedback — one message host, one empty/loading language, 48 dp targets

## Why

The run-9 audit found four repeated UX gaps that are independent of the dialog/sheet
migration:

- Results of UI actions are split between ~250 Toasts and a few local Snackbars, with
  different positions and no Undo where the action is reversible.
- Loading and empty states are re-implemented per screen (23 Compose circular
  indicators, several text-only empty labels) so the same state looks different.
- Several icon buttons keep a visual size below 48 dp and therefore a hit target below
  the Material minimum; the profile favorite-lyric card is the clearest example.
- The same job still looks different in a few places (list empty labels, icon-only
  control chrome, drag handles, sheet-local snackbar chrome).

## What Changes

- Add `AuroraFeedback`, an app-wide message host placed above the mini player / bottom
  chrome. `Context.showToast` and `Fragment.showToast` now route user-action results to
  this host whenever an app activity is visible; a platform Toast remains only for
  service/background callers. The host uses the Aurora glass surface and supports an
  action (Undo) through a suspend API used by row removal flows.
- Add Undo to reversible actions that had none: playlist-song removal, saved-queue
  deletion and pinned favorite-lyric removal. Queue swipe removal keeps its existing
  Undo but now uses the shared host.
- Add one `AuroraLoadingIndicator` and one `AuroraEmptyState` (plus the View
  `AuroraEmptyStateView` for list layouts). All library lists/detail screens, search,
  playlists, queue manager and the main Compose loading surfaces use them.
- Add `AuroraIconButton`, which keeps the visual circle/icon size but guarantees a
  48 dp touch target and a required content description. Apply it to the audited
  sub-48 dp icon controls and raise drag handles to 48 dp.
- Sweep repeated chrome (section titles, empty labels, cancel-seek controls, drag
  handles) and record every finding in `DOCS_DELTA.md`.

No Room schema change, no new background work, no polling. New UI is Compose; strings
live only in `values/strings.xml`.
