# feedback-placement-fw12e — QA report

**Screenshot capture is PENDING final leased QA.** This feature worker had no device access; no
screenshots were taken and no visual case is claimed PASS here. The matrix records the audited
screens, the host/anchor rule applied and the pending capture status for the later leased QA
worker.

## Host / placement implementation

- **Global activity overlay** (`AuroraSnackbarOverlay` → `AuroraFeedbackHost`, full window):
  distance from host bottom = max(window nav/IME baseline + 8 dp, anchor target, shell target).
  Anchor target = host bottom − smallest anchored top Y + 8 dp (topmost bottom chrome).
- **Shell target** (`AbsSlidingMusicPanelActivity` state): navigation/More row (animated over the
  260 ms shell tween), animated mini-player margin `LiveData` (mini player + search accessory),
  64 dp bottom-search accessory when no mini player, frame-synchronised IME snapshot in the
  layout/placement phase, and expanded-player state. Mini-player clearance keeps the search-pill
  floor while the mini player slides in/out.
- **Window anchors** (`FeedbackChromeAnchors`, `FeedbackPlacement.kt`): weak-keyed per window
  (`LocalView.rootView`), snapshot-backed top edges; Compose `Modifier.feedbackBottomChromeAnchor()`
  and View `attachViewFeedbackAnchor()`. Read in placement scope so anchor movement repositions
  the snackbar without recomposing screens; hidden for one frame until the host bottom is
  measured to avoid a first-frame jump.
- **Compose dialog/sheet hosts** (`AuroraFeedbackWindowHost`): register as the topmost feedback
  sink while composed; activity overlay is not used behind them. Embedded in `AuroraModalContent`
  (inside the modal card above `AuroraModalButtonRow`), `AuroraSheet` (ModalBottomSheet content
  window), `AuroraSheetDialogFragment` wrapper, `LyricsTranslationEditorDialog`,
  `PlayAllDialogWindow`, `ProfileRecapHubScreen`, `ProfileRecapStory`.
- **Legacy DialogFragment overlays** (`FeedbackOverlayView`): dialog-decor overlay for
  `ImageEditorDialogFragment` and `FullScreenArtDialogFragment`; both anchor their bottom chrome.
- **Local queue Undo snackbar**: `AuroraSnackbarHost` in `QueueScreen` offset from the queue Box
  bottom to the topmost anchor (search pill / Locate pill) + 8 dp; fallback keeps previous padding.
- **Toast migration**: visible UI raw Toast only in `ImageCropActivity` → `showToast`
  (AuroraFeedback). Legacy Material Snackbars in `AbsBaseActivity` (permission denied + actions)
  and `AbsPlayerFragment` (one-time balance hint action) → `AuroraFeedback.showAction`; local
  equalizer/audio-cutter snackbar hosts → `AuroraFeedback`. Platform Toast remains only for the
  invisible `SongVideoPickerActivity` and background/service fallback.

## Pending screenshot matrix (28 cases)

| # | Screen / state | Trigger | Expected placement | Status |
|---|---|---|---|---|
| 1 | Library list + mini player + bottom search | queue-add / scan toast | 8 dp above mini player top, above search pill and nav | PENDING QA |
| 2 | Library list, empty queue, bottom search pill | scan/clearing feedback | 8 dp above search pill, above nav | PENDING QA |
| 3 | Library list, no mini player, no search | settings/scan toast | 8 dp above navigation row | PENDING QA |
| 4 | More row expanded | More row action (e.g. scan) | 8 dp above expanded More row; animates with expand/collapse | PENDING QA |
| 5 | Bottom search pill + IME open | search-related toast | 8 dp above search pill/mini player, which are above the keyboard; follows IME frames | PENDING QA |
| 6 | Queue (shell) with Locate pill visible | swipe undo / queue action feedback | 8 dp above Locate pill; local undo snackbar and global toast agree | PENDING QA |
| 7 | Queue dialog-hosted sheet | swipe undo / action feedback | inside sheet window above its search/Locate pill | PENDING QA |
| 8 | Now Playing expanded (Aurora) | A-B repeat / bookmark / share error | 8 dp above Aurora player action/control block; not covering transport | PENDING QA |
| 9 | Now Playing expanded (legacy styles) | same | above bottom toolbar (default/plain), actionContainer (M3), bottomActionContainer (Gradient), actionGroup (Expressive), or bottom controls block (Full-cover/Peek) | PENDING QA |
| 10 | Inline lyrics | A-B repeat clear / toast | same as expanded player | PENDING QA |
| 11 | Fullscreen lyrics | feedback action | 8 dp above fullscreen transport block | PENDING QA |
| 12 | Settings (shell) | setting result toast | 8 dp above mini player (if visible) or nav row | PENDING QA |
| 13 | Compose modal (AuroraModal / InputModal / confirm/choice) | validation/result toast while open | inside modal card above button row | PENDING QA |
| 14 | Compose bottom sheet (AuroraSheet: review/edit, share card, lyric card, choose-version, background color, add-to-playlist selection, queue manager) | error/result toast while open | inside sheet window above anchored bottom action row, else 8 dp above sheet content bottom | PENDING QA |
| 15 | Compose sheet DialogFragments (AuroraSheetDialogFragment: categories, import/playlist, folder chooser, etc.) | sheet action feedback | inside sheet window above shared/row action row, else 8 dp above sheet content bottom | PENDING QA |
| 16 | DialogFragment fullscreen editor / full-screen art | share/export/save error | dialog overlay above anchored editor toolbar/tool panel or art bottom bar | PENDING QA |
| 17 | Song / album / artist tag editor (View FAB) | save error / search toast | 8 dp above bottom save FAB | PENDING QA |
| 18 | Batch tag editor | undo/save feedback | 8 dp above bottom save bar | PENDING QA |
| 19 | Downloads home/search/detail/queue/review | downloads message / error | shell placement; search pill anchored; review sheet host above its action row | PENDING QA |
| 20 | Profile / profile customize / recap hub / recap story | save/share error | shell placement (profile hides mini player); story/hub Compose dialog host | PENDING QA |
| 21 | Image editor (edits) | import/share failure | above editor toolbar (or above open tool panel) | PENDING QA |
| 22 | Song video crop editor | save failed | 8 dp above bottom adjust control block | PENDING QA |
| 23 | Image crop editor | save failed (was raw Toast) | 8 dp above bottom crop/aspect control block | PENDING QA |
| 24 | Mini player activity | error/notice | 8 dp above window bottom/safe baseline; no bottom chrome to cover | PENDING QA |
| 25 | Lock-screen player | feedback (portrait anchored above controls block; landscape safe baseline) | above controls block | PENDING QA |
| 26 | With / without mini player (all shell screens) | any toast | switches live between chrome stacks; mini slide keeps search clearance | PENDING QA |
| 27 | IME open on search destination | any toast | above keyboard-anchored search pill/mini player; never under IME | PENDING QA |
| 28 | Permissions / audio cutter / other standalone activities | toast | 8 dp above system nav/IME baseline (or bottom controls anchor) | PENDING QA |

## Known limitations / notes for QA

- Legacy `NowPlayingScreen` styles are anchored at their bottom toolbar/action block as listed in
  row 9; QA should capture at least one Aurora and one legacy style.
- Lock-screen landscape has no bottom chrome anchor (controls column fills the side column); it
  falls back to the safe-drawing baseline.
- Legacy non-Compose `DialogFragment` windows without an anchor host the snackbar 8 dp above the
  dialog window bottom with window nav/IME baseline; all migrated feedback dialogs use the Compose
  modal/sheet hosts with action-row anchors.
- Balance hint / permission-denied action snackbars now use the shared `SnackbarDuration.Long`
  instead of legacy Material indefinite/short durations.
- No screenshots, device runs, fixtures or measurements were produced by this worker.
