# ADR-084: One Feedback Host, One State Language, 48 dp Icon Controls

## Status

Accepted (run 9, explicit user decision, 2026-12). Related decisions: ADR-026
(hybrid View/Compose), ADR-073 (Aurora shell motion and bottom search) and ADR-083 (shared
modal/sheet and spacing helpers). This ADR owns the repeated feedback, loading/empty and
icon-only-control primitives that are not modal containers. Amended in run 12 fw12e (feedback
placement contract below; no new architectural decision, no Room/preference change).

## Context

User-action results were split between about 252 Toast call sites and 41 Snackbar uses with no
shared position, surface or Undo outside the queue swipe. Loading used 23 different Compose
circular indicators (16–48 dp, 2–2.5 dp strokes) plus the View wavy indicator. Several
list/detail screens had text-only empty labels. Several icon-only controls had 28–44 dp hit
targets. ADR-083 owns the modal/sheet pair; this ADR owns the remaining repeated UX primitives.
Run 9 forbids polling, background work and a Room schema bump.

## Decision

- **One feedback entry point.** `Context.showToast` and `Fragment.showToast` remain the only
  call-site API. They route to `AuroraFeedback` (`ui/component/feedback/`), which posts one
  on-demand Compose overlay (`AuroraSnackbarHost`) into the resumed activity's content root, a
  dialog window for legacy DialogFragments, or an in-window host registered by Compose
  modals/sheets (`AuroraFeedbackWindowHost` in `AuroraModalContent`, `AuroraSheet`,
  `AuroraSheetDialogFragment` and custom Compose dialogs). The snackbar always floats 8 dp
  above the topmost visible bottom chrome at that moment (navigation/More row, mini player,
  bottom search pill, queue Locate pill, IME, player controls, fullscreen lyrics transport,
  editor/crop/tag-editor/lock-screen bars, sheet/modal bottom actions). Placement is
  window-scoped through snapshot-backed `FeedbackChromeAnchors`
  (`Modifier.feedbackBottomChromeAnchor()` for Compose, `attachViewFeedbackAnchor()` for XML
  bars/FABs) combined with the shell chrome stack (animated navigation/More row height,
  animated mini-player margin, search accessory, frame-synchronised IME height, system-bar/IME
  baseline) read in the placement phase so chrome animations and keyboard frames are followed
  without per-frame recomposition. Compose modal/sheet bottom actions are anchored by
  `AuroraModalButtonRow` and explicit sheet action-row anchors; a dialog/sheet host registers
  as the topmost feedback sink while composed. It deduplicates repeated text and caps the
  pending queue. Long results and Undo use `SnackbarDuration.Long`.
- **Toast remains only where no host can exist.** A platform Toast is used when no resumed
  activity exists (service/background work, app finishing) or for the invisible
  `SongVideoPickerActivity` picker host. Visible legacy `DialogFragment` windows get a
  dialog-decor overlay; Compose `Dialog`/`ModalBottomSheet` windows own an in-window host so
  messages never render behind a modal. Visible-UI raw Toasts (image crop save error) and
  legacy Material Snackbars (permission-denied action, one-time off-center balance hint,
  equalizer export action, audio-cutter messages) route through `AuroraFeedback` actions; queue
  swipe Undo keeps its local `AuroraSnackbarHost` positioned above the same anchored chrome
  stack.
- **Reversible actions offer Undo.** Playlist-song removal re-inserts the exact `SongEntity`
  rows, saved-queue deletion restores the captured snapshot as a saved (not re-activated) queue,
  and pinned-lyric removal re-adds the line. Row-removal flows that need the choice result keep
  their local snackbar host (queue swipe) but render it with the shared `AuroraSnackbarHost`
  surface.
- **One loading glyph and one empty state.** `AuroraLoadingIndicator` uses 18/24/28/32/48 dp
  call sizes and the shared primary colour. Compose `AuroraEmptyState` and View
  `AuroraEmptyStateView` provide the tonal icon circle, title, optional summary and primary
  action. Determinate linear progress stays a progress indicator, not a loading state. The View
  lists keep the existing wavy indicator.
- **One icon-only control primitive.** `AuroraIconButton` requires a content description, keeps
  a 36/40 dp visual circle and expands the hit target to at least 48 dp, with an optional tonal
  container. Shared modal rows reserve at least 48 dp through `heightIn`; drag handles are
  48 dp.

## Consequences

- New UI must use these primitives instead of raw Toast, local Material snackbar hosts with
  different surfaces, one-off circular indicators or sub-48 dp icon boxes. The `ui-dialogs-*`
  briefs keep their own busy spinners inside modal content but do not introduce another global
  message surface.
- The feedback overlay is created only on the first message and released with the activity or
  dialog window; there is no polling, retained Compose tree or background work.
- Feedback state and Undo snapshots live in existing preferences/tables; no Room version change
  is needed.
- Only English `values/strings.xml` gained the new feedback labels; other locales fall back
  until translated, per the run rules.

## Related

- `openspec/changes/ux-feedback/`, `openspec/changes/merger-feedback9/`,
  `openspec/changes/ui-kit/`, `openspec/changes/ui-dialogs-library/`,
  `openspec/changes/ui-dialogs-settings/`, `openspec/changes/feedback-placement-fw12e/`.
- `docs/FEATURES.md` section 9, `docs/CODE_MAP.md` feedback/state/icon entries, ADR-083.
