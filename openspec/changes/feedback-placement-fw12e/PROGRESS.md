# feedback-placement-fw12e — progress

- Worker: feedback-placement-fw12e (worktree `feedback-placement-fw12e`, baseline `5e589e39`)
- Active worker model: DeepSeek V4.1 Flash effort MAX (`opencode-go/deepseek-v4.1-flash`, effort MAX) — confirmed.
- Scope: feedback host geometry + visible-UI Toast migration only; inherited image-crop-fw12e source preserved.

## Implemented
- New `FeedbackPlacement.kt`: window-scoped snapshot anchor registry (`FeedbackChromeAnchors`), Compose `Modifier.feedbackBottomChromeAnchor()`, View `attachViewFeedbackAnchor()`.
- Reworked `AuroraFeedback` / `AuroraSnackbar` / `FeedbackHostRegistry`: shared `FeedbackSink`, `AuroraFeedbackHost` placed 8 dp above topmost bottom chrome (anchors + shell stack + window nav/IME baseline), `AuroraFeedbackWindowHost` for Compose dialogs/sheets, activity/dialog overlay routing, shell chrome formula (nav/More row animated, mini player margin animated, 64 dp search accessory, frame-synced IME snapshot, expanded player; mini slide keeps search clearance).
- Compose hosts inside AuroraModalContent, AuroraSheet, AuroraSheetDialogFragment; custom Compose dialogs (lyrics translation editor, play-all mode dialog, recap hub/story).
- Anchors: modal/sheet action rows, profile edit/share card, lyric card, choose-version sheet, background color sheet, add-to-playlist selected bar, queue manager actions, queue search/Locate pill (local undo host offset), downloads search pill, view quick-search bars, Aurora player action row + fullscreen lyrics transport + legacy player bottom chrome, crop editors, image editor toolbar/tool panel, batch tag save bar, tag editor FAB, lock-screen controls (portrait), full-screen art bottom bar.
- Visible-UI Toast migration: ImageCropActivity raw Toast -> AuroraFeedback; legacy Material Snackbars in AbsBaseActivity and AbsPlayerFragment balance hint -> AuroraFeedback action; Equalizer/AudioCutter local snackbar hosts -> AuroraFeedback. Only invisible SongVideoPickerActivity raw Toast and background-service fallback Toast remain.
- Format: ktlint 1.8.0 `--format` exit 0 on all touched Kotlin files.

## Verification
- Shared 1-slot gate with all three tasks (`:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin :app:compilePlaystoreDebugKotlin`): **BUILD SUCCESSFUL**, exit=0; gate performed gradlew --stop under its slot (no manual stop run).
- Docs: `DOCS_DELTA.md` (CODE_MAP/FEATURES/AGENTS/ADR-084 amendment), `QA_REPORT.md` (28-row pending screenshot matrix), `proposal.md`, `tasks.md`.
- Screenshots remain PENDING final leased QA; no PASS claimed, no device access, no invented evidence.
- No docs/AGENTS/version/non-English-string/test changes in this worktree; inherited crop source preserved.
