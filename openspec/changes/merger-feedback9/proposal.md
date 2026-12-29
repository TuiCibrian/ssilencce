# merger-feedback9 - integrate ux-feedback onto the run-9 merger seed

## Why

The ux-feedback worker produced its patch against the wave-3 seed (tree `2bd139d1`), while this
merger worktree contains the reconciled integrations of the other twelve run-9 briefs. The patch
must be applied with 3-way merge, its ten textual conflicts resolved in favour of the newer
reconciled code, and its remaining sweep completed without regressing the queue, search/IME,
modal/sheet or icon work already integrated.

## What Changes

- Apply `patches/ux-feedback.patch` with 3-way merge and resolve every conflict:
  - keep the integrated `AuroraModal` / `AuroraSheet` / `AuroraModalContent` migrations in
    `FolderInfoDialog`, `FolderTransferDialog`, `RemoveMissingSongsDialog`,
    `ComposeChoiceDialog` and `SetupFolderPicker`, while adopting the feedback patch's
    `AuroraLoadingIndicator`, `AuroraEmptyState` and `showToast` changes;
  - keep the reconciled dialog containers and their IME-safe windows, adding only the
    feedback-specific content changes.
- Keep the feedback host wiring (`AuroraFeedback`, `FeedbackHostRegistry`, `AuroraSnackbarHost`),
  background Toast fallback, DialogFragment window overlay and Undo actions.
- Reconcile the snackbar offset with the existing synchronous chrome foundation:
  `AbsSlidingMusicPanelActivity.feedbackBottomInsetPx()` delegates to
  `FloatingChromePadding.contentBottomPadding()` using `navigationHeightWithInsets` and the live
  `floatingChromeMargin` (animated mini player + bottom search), minus the navigation-bar inset
  that the Compose host adds itself. No second inset/padding rule is introduced.
- Complete the imported loading sweep in four library/settings dialogs that still used raw
  `CircularProgressIndicator` after the dialog migrations.
- Preserve the reconciled search IME/Back/origin code, icon-semantics mappings,
  `FloatingChromePadding` helpers, queue manual ordering, active-named queue invariants and all
  run-8/wave-1 features. No Room schema, version, tests, history, README or metadata changes.

Compile is checked only through `.orchestra/build-gate.ps1`.
