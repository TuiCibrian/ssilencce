# Tasks — fixer-review-r13

- [x] M1: replace the three literal line breaks in `values-es/strings.xml`
  `battery_background_steps` with `\n` escapes, single-line value, keep `\"` quotes.
- [x] M1: confirm no other `values-es` string, plural or array item has a literal line break
  and none loses an `\n` present in English (all resources and per-item check).
- [x] L1: remove the trailing period from Spanish `file_picker_not_found` and
  `crash_report_description`.
- [x] L3: validate the song id parses as a positive `Long` in `SongVideoStore.restore`
  before writing/replacing any clip; invalid id returns `false` with no file written.
- [x] L4: confirm in the Compose version used by the project (decompiled `ui-android`
  classes) that `ACTION_CANCEL` is dispatched as released changes with
  `downChange/positionChange = true` (`isConsumed == true`).
- [x] L4: treat a released change that is already consumed as cancel in `VideoThinSeekBar`
  (end preview, no `onSeek`); keep normal release and release-to-cancel pill behavior.
- [x] Format/check touched Kotlin files with `scripts/ktlint.ps1`.
- [x] Run `openspec/changes/es-merge-r13/validate.py` (RESULT OK) and verify regional
  Spanish hashes byte-identical.
- [x] Build verification delegated to the coordinator full five-task gate on the integrated
  tree (scope change: this worker skipped its own gate and ran no Gradle).
- [x] Write proposal/tasks/DOCS_DELTA/PROGRESS; focused self-review.
