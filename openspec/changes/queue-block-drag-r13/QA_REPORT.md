# QA_REPORT — queue-block-drag-r13

Worker: `queue-block-drag-r13` (RUN13 feature worker, sole silent lease on `ssilencce-mcp`,
`adb -s emulator-5554` only). Evidence root (excluded from patches):
`runtime/verify/results/run13/queue-block-drag-r13/` (`tools/`, `baseline/`, `evidence/`,
`final-verification/`, `apk/`).

**PASS_COUNT = 14, FAIL_COUNT = 0, BLOCKED_COUNT = 0.**

## Environment, build and artifacts

- Build/format (before lease): touched Kotlin formatted with `scripts/ktlint.ps1`; shared one-slot
  gates serial: `:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
  `:app:compilePlaystoreDebugKotlin`, `:app:assembleGithubDebug` all `BUILD SUCCESSFUL` exit 0.
- Own measurement APK: `apk/measurement-x86_64.apk`
  (`ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`), SHA256
  `c27fadd05c20393db4d4c8ab5d7a290e6f2a3c38f53743b283aa8a15fbb00a0d`; installed with `install -r`
  and verified on device (`base.apk` hash matched after install/launch).
- Verified prior RUN11 APK for pre-fix repro: manifest `run11/apks.json` DebugSha256
  `B2EDDE9482D0F7B3A716331809CF71547B7D6A39557E3161945B2EF41C5F5404` matched the file and the
  installed device `base.apk` before installing the measurement APK.
- Silent lease: AVD `ssilencce-mcp`, `ro.serialno=EMULATOR37X1X11X0`, Android 16/API 36; started with
  own helper copy `tools/start-silent.ps1` (`-avd ssilencce-mcp -port 5554 -no-snapshot -no-boot-anim
  -no-audio`, default GPU); stream 3 volume 0 + muted before launch, after every app start, before
  playback and before stop (`evidence/start-silent-log.txt`, `evidence/final-stop-log.txt`,
  `final-verification/restore-extra.txt`). Every adb call used `-s emulator-5554`.
- Disposable fixture: named queue `R13 Block 120` (`r13-block-drag-fixture-0001`, 120 ordered items
  built from the 53 existing Music queue media ids, `evidence/fixture-queue-create.txt`); created
  only in app DB after the complete baseline capture and fully removed by exact baseline restore.
  No library/Music files or MediaStore rows were added or changed (58 audio rows before and after).

## Baseline captured before any mutation

`baseline/` complete populated baseline (captured 2026-12-28 09:20:04-0800, app force-stopped):
`app-data.tar` 1,178,112 B SHA256
`8ad7a6b3fad8d6857d1a76b6d58fcad445188f328aaebe18eeeb9f61321704f4`; `ordered-rows.txt` SHA256
`41e37802ca5962abd0a89dd17f23d9fb8f1c3be081697d27ff320e0dd99a02c0`; `logical-dump.sql` 62,708 B
SHA256 `16aafc6f037baea059597e188268d6bb53748b20f528e3b6ff65e1eb48829366`; counts
History=56, InclExcl=3, Lyrics=0, NamedQueue=11, NamedQueueItem=129, PlayCount=52, PlayEvent=220,
Playlist=2, Queue=3, Song=4, song_playback_params=0, user_profile=0, download_job=0,
lyrics_status=0; setup complete, active queue `Sub Two`; sqlite integrity `ok`; MediaStore audio 58
rows; original installed APK pulled `baseline/baseline-installed-base.apk` 71,908,241 B SHA256
`fdc198844ad5e5e996b221f625388c00be4054765232814775c8b4f75a64b130` (versionName 1.4.0-beta.3.debug).

## Assertions and evidence

| # | Case / assertion | Result | Evidence |
|---|---|---|---|
| 1 | **Pre-fix repro (RUN11 APK, 120-row queue, bottom edge).** Select 2 rows, drag to bottom edge y=850, hold 1.8–2.0 s. Drag cancels while auto-scrolling; with UP after hold order is unchanged and selection is retained (`selection_after_top=2`). Clean logged run also: `order_changed=false`, `selection_after_top=2`, video 4,153,444 B. | PASS | `evidence/cal850up-{summary.txt,hold1.png,hold2.png,after.png}`; `evidence/pre-fix-{summary.json,selection-after-up.txt,block-drag.mp4}`; `evidence/pre_fix` screenshots |
| 2 | **Post-fix 120-row block drag, bottom edge (measurement APK).** Selected `Sub Two C`+`Sub Two B` at indices 0–1; long hold at y=850; single block move solution `(from=0, insert=64)` on 120 rows; multiset equal; count 120; selection cleared (`selection_count_after=0`, after scroll top `0`); drop committed once; video 4,615,232 B. | PASS | `evidence/post-bottom-120-summary.json`, `post-bottom-120-order-{before,after}.txt`, `post-bottom-120-{03-hold1,04-hold2,06-after-state,07-top-after}.png`, `post-bottom-120-drag.mp4` |
| 3 | **Post-fix 120-row block drag, top edge (measurement APK).** Scrolled to rows `Q5 Track 07`+`Q5 Track 06` (old indices 19–20), dragged up to top edge y=140, held 2.0 s (auto-scroll reached list top), released on rendered compact row y=420. Single block move solution `(from=19, insert=1)`; multiset equal; count 120; selection cleared; video 5,202,259 B. | PASS | `evidence/post-top-120-summary.json`, `post-top-120-order-{before,after}.txt`, `post-top-120-{03-hold1,04-hold2,04b-release-row,06-after-state}.png`, `post-top-120-drag.mp4` |
| 4 | **Dragged block stays visible/pinned under finger through long auto-scroll (both directions).** Hold screenshots show compact selected rows overlaid at the pointer while stationary rows scroll underneath in hold1 and hold2; in-list placeholders remain compact with no cancel/revert. | PASS | `post-bottom-120-03-hold1.png`, `post-bottom-120-04-hold2.png`, `post-top-120-03-hold1.png`, `post-top-120-04-hold2.png`, `post-top-120-04b-release-row.png` |
| 5 | **Drop at finger / single commit / selection clear.** Both post-fix drags commit exactly one block move at release target; selection count 0 after drop; no extra order mutations. | PASS | `post-bottom-120-summary.json`, `post-top-120-summary.json` (block move solutions, order files) |
| 6 | **Current-song remap preserved.** Bottom: current media id 405 at old index 12 -> new index 10, `last_index` 12->10, `position_in_track` 10440 unchanged. Top: current media id 395 at old index 15 -> new index 17, `last_index` 15->17, position 6530->6532 ms (~2 ms paused jitter), same current title `Q5 Track 11`. | PASS | `evidence/post-bottom-120-snapshot-{before,after}.txt`, `post-top-120-snapshot-{before,after}.txt` |
| 7 | **Stop-after remap preserved (behavioral).** Set Pause after this song on `Q5 Track 10` (old index 18, media 393); block move of indices 19–20 to index 1 remapped current 17->19 and stop target 18->20; muted playback paused at end of `Q5 Track 10` (`state=PAUSED(2)`, position 18051 ms, active item id=20, `last_index=20`), not on the wrong item. | PASS | `evidence/stop-after-{00..09}-*`, `evidence/stop-after-08-media-end.txt`, `evidence/stop-after-10-verified.json` |
| 8 | **Single-row drag + compaction/anchor regression.** Dragged `Sub Two C` handle down: single-item move solution `(0->3)`, multiset equal, selection 0, compact row pinned during drag, video 1,883,516 B. | PASS | `evidence/smoke-single-*`, `evidence/smoke-single-drag2.mp4`, `evidence/smoke-results.json` |
| 9 | **Swipe removal + Undo.** Horizontal swipe removed `Sub Two A` from 120->119 rows and showed snackbar + Undo; tapping Undo restored exact previous 120-row order. | PASS | `evidence/smoke-swipe-*.txt/.png`, `evidence/smoke-results.json` |
| 10 | **Queue search.** Tapping Search in queue, typing `Sub Two`, filtered visible rows to matching Sub Two entries; Back hid keyboard, second Back cleared query and restored `R13 Block 120` queue view; DB order unchanged. | PASS | `evidence/smoke-search-*.txt/.png`, `evidence/smoke-results.json` |
| 11 | **Saved-queue views.** Selecting non-active `Music` showed header `Music`, `Not playing`, `53 songs` while active queue stayed the fixture; returning selected `R13 Block 120` active view; active queue id unchanged. | PASS | `evidence/smoke-saved-*.txt/.png`, `evidence/smoke-results.json` |
| 12 | **No polling loops while idle.** Source review: block-drag detector is a suspending `awaitPointerEvent` scope; edge auto-scroll `LaunchedEffect` + layout `snapshotFlow` run only while `blockDragActive`; no idle timer/loop added. Device idle samples 5 s apart: app CPU `+0%` both; active Wake Locks section contains only the pre-existing system JobScheduler/WorkManager job hold (uid 1000 pid 705), no app-process drag wake lock. | PASS | `evidence/smoke-idle-cpu.txt`, `smoke-idle-power.txt`, `smoke-results.json` (`idle_no_polling`) |
| 13 | **Build gate.** ktlint format clean; serial one-slot gate compiles green for github/fdroid/playstore debug Kotlin and `assembleGithubDebug`. | PASS | `openspec/changes/queue-block-drag-r13/PROGRESS.md`; gate log `ssilencce-orchestra/logs/queue-block-drag-r13.log` |
| 14 | **Exact baseline restoration, APK, settings, library, sync and emulator exit.** Restored `baseline/app-data.tar` while app force-stopped and reinstalled captured baseline APK (`install -r`); re-restored data after APK install and confirmed app stopped. `final-verification/VERIFY_RESULT.txt`: `raw_tar_equal=True`, `reextract_raw_equal=True`, `tree_equal=True`, `file_hashes_equal=True`, `extracted_file_hashes_equal=True`, `reextract_file_hashes_equal=True`, `ordered_rows_equal=True` (SHA `41e37802…`), `logical_dump_equal=True` (SHA `16aafc6f…`), `sqlite_integrity=integrity_check ok`, `mediastore_ids_equal=True` count 58, `music_files_equal=True`, `app_pid=` empty. `restore-extra.txt`: device APK SHA256 `fdc19884…` equals baseline pulled APK; `settings_global/secure/system_diff=NONE`; audio volume 3 = 0 and `Muted: true`; own `/sdcard/queue-block-drag-r13` and `/data/local/tmp/queue-block-drag-r13*` absent. Guest `sync` printed `synced`; own helper `stop -KillEmulator`; actual emulator/qemu processes exited after 18 s at `2026-12-28 10:15:20.324 -08:00` (process count 0, adb `emulator-5554 not found`). `.orchestra/DEVICE_RELEASED` written with `baseline_restored=true emulator_stopped=true`. | PASS | `final-verification/VERIFY_RESULT.txt`, `final-verification/settings-diff.txt`, `final-verification/restore-extra.txt`, `evidence/final-stop-log.txt`, `.orchestra/DEVICE_RELEASED` |

## Notes / limitations

- The first top-direction attempt held at y=140 until the list reached absolute top and released with
  the finger still over the scrolled-off header/selection-bar area; there is no song row/drop target
  under that point, so the release was a no-op with selection retained (expected `target=null`, not a
  cancellation). The recorded top PASS releases on a rendered compact row (y=420), the same method
  used by the previous queue QA drop check; the block stayed alive and pinned for the full 2.0 s
  top-edge auto-scroll before that release.
- Bottom direction moved the block 64 positions on 120 rows (anchor row layout slot scrolled out of
  composition); top direction moved the block 18 positions from old index 19 to index 1 while
  top-edge auto-scroll reached the list top.
- Device checks were performed only on the single 120-row fixture queue plus the saved `Music`
  queue view; exact baseline restore removed the fixture and restored the original 129 queue items,
  11 queues, 4 songs, stats and all prefs.
