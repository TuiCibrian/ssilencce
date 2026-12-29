# Proposal — docs-fixwave9

## Why

The six run-9 fix briefs and `fixer-translate9` are integrated and compile/lint green, but the
maintained documentation still describes the pre-fix behavior for translation, the saved-queue
browser, the folder header, lyrics controls, IME chrome, the player action row and sheet
dismissal. The QA plan also needs to be rebound to the fix-wave build before the four-task gate is
closed.

## What changes

- Apply the documented outcomes of `fixer-translate9`, `queue-musicolet`,
  `lyrics-controls-corner`, `folders-title-fixed`, `ime-chrome`, `merger-ime9`,
  `player-repeat-width` and `sheets-swipe-dismiss`.
- Remove the obsolete `nav_queue_browse`/`QueueBrowseFragment`/`QueueBrowseScreen` documentation
  and describe the shown saved queue inside the queue screen (Resume, in-place edits and padding).
- Update ADR-082 to the shown-queue decision and add the ADR-083 IME/search/sheet addendum.
- Create exactly three bounded fix-wave QA assignments under
  `runtime/verify/results/run9/fix-plan/` plus `QA_COMMON.md`, and add the FIX-3 screenshot
  handoff to `USER_CHECKS_ON_POCO.md`.
- Add `scripts/export-run9-fixwave.ps1` and a usage note for the subdirector; it is not invoked
  to create final patches by this worker.

No app/source, version, README, metadata, contributor, test, config or git-history change.
