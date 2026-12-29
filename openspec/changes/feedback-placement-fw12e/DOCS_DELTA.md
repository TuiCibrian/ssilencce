# feedback-placement-fw12e — DOCS_DELTA

## docs/FEATURES.md

Replace the section 9 bullet **Action feedback** (currently starts "**Action feedback** - Every result of a user action raised while an app screen is visible uses one Aurora snackbar surface above the mini player and bottom navigation (and above the pinned search accessory), with navigation-bar/IME insets, duplicate suppression and a bounded queue. Its offset reuses the same synchronous mini-player + bottom-search + navigation measurement as the shared content padding, plus the 16 dp tap margin. DialogFragment windows host the same surface in their own decor window. Toasts remain only for service/background callers and the invisible video-picker host. Reversible actions offer Undo: queue swipe removal (existing), playlist-song removal, saved-queue deletion and pinned favorite-lyric removal.") with:

- **Action feedback** - Every result of a user action raised while an app screen is visible uses one Aurora snackbar surface placed 8 dp above the topmost visible bottom chrome at that moment: navigation/More row, mini player, bottom search pill, queue Locate pill, keyboard, player controls (Aurora action/control block, legacy bottom toolbar/action row or full-cover controls block), fullscreen-lyrics transport, crop-editor controls, image-editor toolbar/tool panel, batch-tag save bar, tag-editor FAB, lock-screen controls or sheet/modal bottom actions. Placement is window-scoped through the snapshot-backed `FeedbackChromeAnchors` registry (Compose `Modifier.feedbackBottomChromeAnchor()` and View `attachViewFeedbackAnchor()` for XML bars/FABs) combined with the shell chrome stack (navigation/More row animated over the shared 260 ms motion, animated mini-player margin, bottom-search accessory, frame-synchronised IME height and system-bar/IME baseline). The snackbar follows chrome changes and keyboard frames without recomputing screens, never sits mid-screen and never covers the chrome it clears. Compose modals (`AuroraModalContent`) and sheets (`AuroraSheet`, `AuroraSheetDialogFragment`, custom Compose dialogs) own a feedback host inside their own window above their anchored action row (shared `AuroraModalButtonRow` plus explicit action-row anchors); legacy DialogFragments use the dialog-window overlay. Duplicate suppression and the bounded pending queue are unchanged. Toasts remain only for background/service callers (no resumed activity) and the invisible video-picker host; visible legacy Material Snackbars (permission-denied actions, one-time off-center balance hint) route through `AuroraFeedback` actions, and the equalizer export action and audio-cutter messages use the same host. Queue swipe-removal Undo keeps its local `AuroraSnackbarHost` and now positions it above the anchored search/Locate pill stack. Reversible actions offer Undo: queue swipe removal (existing), playlist-song removal, saved-queue deletion and pinned favorite-lyric removal.

Optional small replacement in the section 2 **Balance warning** bullet: replace "a one-time Snackbar points to the sound settings" with "one-time Aurora feedback snackbar above the player controls offers a Sound settings action".

## docs/CODE_MAP.md

Add this entry before `ui/component/feedback/AuroraFeedback.kt` (or next to the feedback entries):

- `ui/component/feedback/FeedbackPlacement.kt` - Window-scoped bottom-chrome anchors for feedback placement.
  - **Purpose:** Let the feedback host float 8 dp (`FEEDBACK_GAP_DP`) above whichever bottom chrome element is topmost in the current window.
  - **Responsibilities:** `FeedbackChromeAnchors` (weak-keyed per window, snapshot-backed map of anchor top edges, `topEdgePx` minimum), Compose `Modifier.feedbackBottomChromeAnchor(enabled)` (reports `boundsInWindow().top`, clears on dispose/disable) and View `attachViewFeedbackAnchor(view)` (layout/attach listener plus detach lambda for XML bars/FABs).
  - **Inputs:** Compose layout coordinates or View window location, root view.
  - **Outputs:** anchor top state read in the host's placement scope; no recomposition of anchor callers.
  - **Dependencies:** Compose runtime/snapshot state, `LocalView`, Android `View`.
  - **Consumed by:** `AuroraSnackbar.kt` host, `AuroraModalButtonRow`, `AuroraPlayerScreen`, `InlineLyricsFullscreen`, `QueueScreen` (search/Locate pill + local undo host), `QuickSearchBar`/`QuickSearchSupport`/`AbsRecyclerViewFragment`, `ImageCropScreen`, `SongVideoCropScreen`, `ImageEditorScreen`, `AbsPlayerFragment`, `AbsTagEditorActivity`, `BatchTagEditorScreen`, `LockScreenPlayerScreen`, `FullScreenArtDialogFragment`, sheet action rows.
  - **Related files:** `AuroraSnackbar.kt`, `FeedbackHostRegistry.kt`, `AuroraFeedback.kt`.
  - **Notes:** window key is `LocalView.current.rootView` so activity and dialog/sheet windows resolve their own anchors; no polling, no retained window references (`WeakHashMap`).

Replace the existing `AuroraFeedback.kt` entry responsibilities/dependencies/related/notes lines with:

  - **Responsibilities:** `show(text)`, `show(@StringRes, args)`, `showAction(...)` with Undo label and a preformatted `showAction(text, actionLabelRes, action)` overload; thread-safe dispatch through the host registry; resource resolution at display time.
  - **Dependencies:** `FeedbackHostRegistry`, `AuroraSnackbarHost`, Android Toast.
  - **Related files:** `FeedbackHostRegistry.kt`, `AuroraSnackbar.kt`, `FeedbackPlacement.kt`, `AbsSlidingMusicPanelActivity.kt`.
  - **Notes:** Toast is reserved for no resumed activity or the invisible picker activity; visible DialogFragments get a dialog-window overlay and Compose modals/sheets get an in-window host. No Room/background work.

Replace the existing `FeedbackHostRegistry.kt` entry with:

- `ui/component/feedback/FeedbackHostRegistry.kt` - Activity/dialog/window host owner.
  - **Purpose:** Track the resumed activity, the topmost Compose dialog/sheet host and one transparent feedback overlay per activity/dialog window.
  - **Responsibilities:** application lifecycle callbacks, `registerWindowHost`/`unregisterWindowHost` stack for Compose modal/sheet hosts (topmost wins before activity/dialog overlays), topmost visible-dialog lookup, on-demand activity/dialog `FeedbackOverlayView` creation/removal, ViewTree owner setup.
  - **Inputs:** `Application`, `FeedbackMessage`, `FeedbackSink`, activity lifecycle events.
  - **Outputs:** host enqueue or Toast fallback.
  - **Dependencies:** `ComponentActivity`, `DialogFragment`, `ViewTreeLifecycleOwner`, `AuroraSnackbarOverlay`, `AbsSlidingMusicPanelActivity`.
  - **Consumed by:** `AuroraFeedback`, `AuroraFeedbackWindowHost`, `App.kt`.
  - **Related files:** `AuroraSnackbar.kt`, `AuroraFeedback.kt`, `FeedbackPlacement.kt`.
  - **Notes:** overlays are added only on first message and released with the activity/dialog window; Compose dialog/sheet hosts unregister and release their sink on disposal; no polling or retained Compose tree.

Replace the existing `AuroraSnackbar.kt` entry with:

- `ui/component/feedback/AuroraSnackbar.kt` - Shared snackbar surface, feedback sink and placement hosts.
  - **Purpose:** Render the Aurora snackbar and host it 8 dp above the topmost visible bottom chrome in activity, dialog and sheet windows.
  - **Responsibilities:** `FeedbackSink` (channel drain, dedupe/cap), `AuroraSnackbarOverlay`, `AuroraFeedbackWindowHost` (registers a Compose dialog/sheet sink), `AuroraFeedbackHost` (aligned bottom placement using `FeedbackChromeAnchors`, the shell chrome calculation for navigation/More, mini player, bottom search, IME and expanded player, and the window navigation-bar/IME baseline; reads IME/anchor/margin state in layout so no per-frame recomposition is needed), `AuroraSnackbarHost(hostState)`, glass/tonal surface with 16 dp corners, action button and polite live region.
  - **Inputs:** `SnackbarHostState`, `FeedbackMessage`, shell activity state (`navigationHeightWithInsets`, `navigationHeight`, `imeChromeBottomInset`, `floatingChromeMargin`, `bottomSearchAccessoryHeight`, `panelState`, `isBottomNavVisible`), window anchors.
  - **Outputs:** visible snackbar; queue-local undo host uses the same surface.
  - **Dependencies:** Material3 SnackbarHost/SnackbarData, Compose animation/layout/livedata, `LibraryMargin`, `BottomSheetBehavior`, `AbsSlidingMusicPanelActivity`, `SsilencceTheme`, `AuroraDesign`, `Preferences.isAuroraAppearance`.
  - **Consumed by:** `AuroraFeedback`, `AuroraModalContent`, `AuroraSheet`, `AuroraSheetDialogFragment`, custom Compose dialogs, `QueueScreen`.
  - **Related files:** `FeedbackPlacement.kt`, `AuroraFeedback.kt`, `FeedbackHostRegistry.kt`.
  - **Notes:** the overlay is full-window but not clickable outside the snackbar; hidden until its window bottom is measured to avoid a first-frame jump; local queue host uses the same anchor resolver.

Also update the `AbsSlidingMusicPanelActivity.kt` entry (wherever it is listed) only if it mentions `FeedbackBottomInsetProvider`/`feedbackBottomInsetPx`: remove that responsibility; it now exposes existing shell metrics consumed by `AuroraFeedbackHost`.

## AGENTS.md

In the `ui/component/compose/` bullet, replace `` `feedback/` (app-wide `AuroraFeedback`, `FeedbackHostRegistry`, `AuroraSnackbarHost` above the mini player/chrome) `` with:

`` `feedback/` (app-wide `AuroraFeedback`, `FeedbackHostRegistry` activity/dialog overlays + topmost Compose dialog/sheet window hosts, `AuroraSnackbarHost` placed 8 dp above the topmost bottom chrome via `FeedbackPlacement` window anchors and the shell chrome/IME/player stack; Compose `Modifier.feedbackBottomChromeAnchor()` and View `attachViewFeedbackAnchor()` shared by screens, sheets and editors) ``

## docs/MISSING_FEATURES.md

No change (no missing-feature bullet matched snackbar/Toast placement).

## docs/architecture/ADR-084-one-feedback-host.md (amendment, no new ADR number)

Update the **Decision** bullets "One feedback entry point." and "Toast remains only where no host can exist." to describe the placement contract (the rest of ADR-084 stays unchanged):

- **One feedback entry point.** `Context.showToast` and `Fragment.showToast` remain the only call-site API. They route to `AuroraFeedback` (`ui/component/feedback/`), which posts one on-demand Compose overlay (`AuroraSnackbarHost`) into the resumed activity's content root, a dialog window for legacy DialogFragments, or an in-window host registered by Compose modals/sheets (`AuroraFeedbackWindowHost` in `AuroraModalContent`, `AuroraSheet`, `AuroraSheetDialogFragment` and custom Compose dialogs). The snackbar always floats 8 dp above the topmost visible bottom chrome at that moment (navigation/More row, mini player, bottom search pill, queue Locate pill, IME, player controls, fullscreen lyrics transport, editor/crop/tag-editor/lock-screen bars, sheet/modal bottom actions). Placement is window-scoped through snapshot-backed `FeedbackChromeAnchors` (`Modifier.feedbackBottomChromeAnchor()` for Compose, `attachViewFeedbackAnchor()` for XML bars/FABs) combined with the shell chrome stack (animated navigation/More row height, animated mini-player margin, search accessory, frame-synchronised IME height, system-bar/IME baseline) read in the placement phase so chrome animations and keyboard frames are followed without per-frame recomposition. Compose modal/sheet bottom actions are anchored by `AuroraModalButtonRow` and explicit sheet action-row anchors; a dialog/sheet host registers as the topmost feedback sink while composed. It deduplicates repeated text and caps the pending queue. Long results and Undo use `SnackbarDuration.Long`.
- **Toast remains only where no host can exist.** A platform Toast is used when no resumed activity exists (service/background work, app finishing) or for the invisible `SongVideoPickerActivity` picker host. Visible legacy `DialogFragment` windows get a dialog-decor overlay; Compose `Dialog`/`ModalBottomSheet` windows own an in-window host so messages never render behind a modal. Visible-UI raw Toasts (image crop save error) and legacy Material Snackbars (permission-denied action, one-time off-center balance hint, equalizer export action, audio-cutter messages) route through `AuroraFeedback` actions; queue swipe Undo keeps its local `AuroraSnackbarHost` positioned above the same anchored chrome stack.

No new ADR is required; `docs/agents/domain.md` ADR count stays 87 (ADR-001 through ADR-087) unless docs-sync chooses to split this into a new ADR, in which case add the next free number and bump the count.

## Decisions

- Gap is a uniform 8 dp above the topmost chrome (horizontal snackbar margin stays the existing 16 dp); shell accessory clearance uses the existing 64 dp bottom-search accessory (8 dp + 48 dp pill + 8 dp).
- Shell placement keeps the existing navigation/More animation (`auroraNavigationTween`), animated mini-player margin `LiveData`, and frame-synchronised IME snapshot; window anchors move independently per layout frame.
- Legacy full-cover/peek players anchor their `playbackControlsContainer` block (the whole bottom controls block) because those styles have no separate bottom action bar; default/plain anchor the bottom toolbar, M3 `actionContainer`, Gradient `bottomActionContainer`, Expressive `actionGroup`. Lock-screen portrait anchors the controls column; landscape keeps the safe baseline.
- Legacy indeterminate permission-denied Snackbar becomes the shared long action snackbar (same action labels/actions); behavior preserved, duration follows SnackbarDuration.Long instead of indefinite.
- Inherited `image-crop-fw12e` source was preserved; only the image crop bottom controls anchor and the raw Toast-to-AuroraFeedback migration were added in `ImageCropScreen.kt`/`ImageCropActivity.kt`.
