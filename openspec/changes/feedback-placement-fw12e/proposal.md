# feedback-placement-fw12e — proposal

## Why
App feedback (AuroraFeedback snackbars and remaining legacy snackbar/Toast calls) was placed
with a fixed bottom offset or with the empty dialog inset, so it could cover the mini player,
bottom search pill, Locate pill, expanded-player controls, keyboard or a sheet's bottom actions,
drift mid-screen, and did not animate with chrome changes.

## What Changes
- Share one bottom-chrome anchor registry (window-scoped, snapshot-state backed) plus a shell
  chrome calculation for the main activity overlay. The global feedback host floats 8 dp above
  the topmost visible bottom chrome (navigation/More row, mini player, bottom search pill,
  Locate pill, IME, player controls) and follows chrome animations/IME frames.
- Add feedback hosts inside Compose modals and sheets (and DialogFragment sheet host) so
  feedback raised while a dialog/sheet is open renders in that window, above its bottom actions
  (anchored by the shared action row or explicit anchors), instead of behind the dialog.
- Anchor bottom chrome on screens outside the shell (crop editors, image editor, tag editors,
  lock-screen player, queue search/Locate pill, player transport/action rows, fullscreen lyrics
  transport) and convert local queue snackbar placement to the same anchor calculation.
- Replace visible-UI raw Toasts and legacy Material Snackbar usages with AuroraFeedback; keep
  platform Toast only for the invisible video picker/background-service fallback.
- No Room schema, version, dependency, or preference default changes.
