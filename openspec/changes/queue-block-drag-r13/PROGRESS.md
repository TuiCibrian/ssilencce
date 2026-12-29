# PROGRESS — queue-block-drag-r13

- 2026-12-28: Read `.orchestra/AGENT_PROTOCOL.md`, `BRIEF.md`, `AGENTS.md`; inspected
  `QueueScreen.kt` block-drag path and prior `fixer-block-anchor-fw12e` / `queue-drag-start-fw12e`
  notes. Root cause identified: per-row handle `pointerInput` is cancelled when edge auto-scroll
  disposes the anchor row, and translated in-list rows disappear when their layout slots leave
  composition.
- 2026-12-28: Created `openspec/changes/queue-block-drag-r13/{proposal,tasks,DOCS_DELTA}.md`.
- 2026-12-28: Implemented stable list-level block-drag pointer detector with handle-bounds
  hit-testing, bounded `QueueBlockDragOverlay` preview and invisible in-list selected placeholders;
  added pure preview geometry helpers in `QueueReorderDrag.kt`. Formatted touched files
  (`scripts/ktlint.ps1 format` on the three queue files, exit 0).
- 2026-12-28: Shared one-slot gates green (serial, each exit 0):
  - `:app:compileGithubDebugKotlin` BUILD SUCCESSFUL
  - `:app:compileFdroidDebugKotlin` BUILD SUCCESSFUL
  - `:app:compilePlaystoreDebugKotlin` BUILD SUCCESSFUL
  - `:app:assembleGithubDebug` BUILD SUCCESSFUL
- 2026-12-28: Own measurement APK prepared:
  `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`
  SHA256 `c27fadd05c20393db4d4c8ab5d7a290e6f2a3c38f53743b283aa8a15fbb00a0d` (and universal
  `ea3cdee4e189a9784caa3c3d0abdafa3795c5ecc8be45b724273fde42f090b5b`).
- 2026-12-28: Focused diff self-review done; source delta limited to `QueueScreen.kt`,
  `QueueReorderDrag.kt` and new `QueueBlockDragOverlay.kt` plus openspec change folder. No debug
  code, versions, strings, preferences, Room schema, dependencies or maintained docs edited.

READY_FOR_DEVICE

Device checks still required before `STATUS DONE` (per brief and RUN13):
1. With the granted silent lease (`ssilencce-mcp`, `-s emulator-5554`, NO SOUND rules), capture the
   complete populated baseline and verify it before any mutation.
2. Reproduce the pre-fix block-drag cancellation on the coordinate long edge-hold (bottom edge at
   minimum) with the existing/populated 100+ row queue (or document if the pre-fix repro cannot be
   shown because the device baseline APK is already fixed).
3. Install own measurement APK with `install -r` (no uninstall/clear/wipe) and verify: long-distance
   multi-select block drag at bottom edge and top edge does not cancel, block remains visible under
   the finger (overlay), drop commits once at release finger position, selection clears on drop;
   compact anchor, single-row drag, swipe removal, search, current-song and stop-after remap and
   saved-queue view smoke checks; queue order is preserved except the single drop move.
4. Restore exact captured baseline, remove own fixtures/rescan, verify raw+logical equality, guest
   sync, graceful emulator stop (`-KillEmulator`) and wait for actual exit; write `.orchestra/
   DEVICE_RELEASED`; then write `STATUS` = `DONE queue-block-drag-r13`.

## Device phase (lease GRANTED)

- 2026-12-28 09:17:25-08:00: Started sole AVD `ssilencce-mcp` silently with own helper copy
  (`-avd ssilencce-mcp -port 5554 -no-snapshot -no-boot-anim -no-audio`, default GPU);
  verified `ro.boot.qemu.avd_name=ssilencce-mcp`, `ro.serialno=EMULATOR37X1X11X0`, Android 16/API36;
  stream 3 volume 0 + muted before/after launch (`evidence/start-silent-log.txt`). MCP server started
  in its own app, `adb forward tcp:8080 tcp:8080`; every adb call `-s emulator-5554`.
- 2026-12-28 09:20:04-08:00: Captured COMPLETE populated baseline before any ssilencce mutation
  (`runtime/verify/results/run13/queue-block-drag-r13/baseline/`):
  `app-data.tar` 1,178,112 B SHA256 `8ad7a6b3fad8d6857d1a76b6d58fcad445188f328aaebe18eeeb9f61321704f4`;
  `ordered-rows.txt` SHA256 `41e37802ca5962abd0a89dd17f23d9fb8f1c3be081697d27ff320e0dd99a02c0`;
  `logical-dump.sql` 62,708 B SHA256 `16aafc6f037baea059597e188268d6bb53748b20f528e3b6ff65e1eb48829366`;
  counts History 56 / InclExcl 3 / NamedQueue 11 / NamedQueueItem 129 / PlayCount 52 / PlayEvent 220 /
  Playlist 2 / Queue 3 / Song 4 (setup complete, active queue `Sub Two`); MediaStore audio 58;
  original installed APK pulled `baseline-installed-base.apk` SHA256
  `fdc198844ad5e5e996b221f625388c00be4054765232814775c8b4f75a64b130` (versionName 1.4.0-beta.3.debug).
- 2026-12-28 09:22-08:00: Created disposable 120-row fixture named queue `R13 Block 120`
  (`r13-block-drag-fixture-0001`) in app DB (toBe restored from baseline tar); verified 120 ordered
  items (`evidence/fixture-queue-create.txt`). Verified RUN11 manifest APK SHA256
  `B2EDDE9482D0F7B3A716331809CF71547B7D6A39557E3161945B2EF41C5F5404` and installed with `install -r`.
- 2026-12-28 09:26-09:33-08:00: Pre-fix experiments on RUN11 APK with 120-row fixture queue:
  - First attempt at screen y=890 did not auto-scroll (outside effective bottom edge; block dropped
    at visible row Q5 Track15; order changed) -> not a valid edge-hold repro.
  - Calibration at screen y=850 (`edge_calibrate.py` `cal850`, `cal850up`): compact drag active,
    list scrolled, then rows expanded while drag ended; with UP after 2.0 s hold `order_changed=False`
    (drag cancelled, selection retained) -> pre-fix bug reproduced. Evidence:
    `evidence/cal850up-{hold1,hold2,after}.png`, `cal850up-summary.txt`. Fixture order reset via
    `reset_fixture_order.py` (verify `120|0|119`, first ids 438,437,436,431,434).
  - Clean pre-fix run with video/logging (`pre_fix_repro.py`, EDGE_Y=850) started but app/MCP was
    not on queue screen after relaunch -> `could not reach queue screen`; to retry after checking
    foreground/MCP state (not a source/build issue).
- Device checks still pending: clean pre-fix repro capture; own measurement APK install (-r) and
  100+ row long-distance block drag bottom edge + top edge (both directions), overlay visibility,
  drop at finger, selection cleared; regression smoke (single-row drag, compaction/anchor, swipe
  removal, search, current-song/stop-after remap, saved-queue views, idle no-polling); exact baseline
  restore (raw+logical+APK+settings+library), guest sync, graceful stop + actual emulator exit,
  `.orchestra/DEVICE_RELEASED` with baseline_restored=true emulator_stopped=true; then STATUS DONE.

## Device phase completion (2026-12-28 10:15-08:00)

- 2026-12-28 09:50-10:05-08:00: Clean pre-fix repro on RUN11 APK at edge y=850 complete:
  `order_changed=false`, `selection_after_top=2`, video 4,153,444 B
  (`evidence/pre-fix-summary.json`, `pre-fix-block-drag.mp4`, `cal850up-*`).
- 2026-12-28 09:40-09:55-08:00: Own measurement APK SHA256 `c27fadd0…` installed (`install -r`,
  device base.apk hash matched):
  - Bottom direction 120-row block drag: solution `(0,64)` single block move; selection cleared;
    overlay visible in hold1/hold2; current `last_index` 12->10 position 10440 unchanged
    (`evidence/post-bottom-120-*`).
  - Top direction 120-row block drag: solution `(19,1)` single block move; selection cleared;
    overlay visible during 2.0 s top-edge hold; released on rendered compact row y=420; current
    `last_index` 15->17 position 6530->6532 ms (`evidence/post-top-120-*`).
- 2026-12-28 09:55-10:05-08:00: Smoke checks on measurement APK (`evidence/smoke-results.json`):
  single-row drag PASS `(0->3)`, swipe removal+Undo PASS (120->119->120), queue search PASS
  (`Sub Two`, cleared with Back), saved-queue `Music` view PASS (`Not playing`, 53 songs, active
  queue unchanged), idle CPU 0% both samples with no app-process drag wake lock PASS; stop-after
  behavioral remap PASS (target `Q5 Track 10` old index 18 -> new 20, paused at 18051 ms active
  item 20; `evidence/stop-after-10-verified.json`).
- 2026-12-28 10:12-10:14-08:00: Exact restoration complete (`final-verification/VERIFY_RESULT.txt`):
  raw tar `8ad7a6b3…` equal, reextract equal, tree/file/extracted/reextract hashes equal, ordered
  rows `41e37802…` equal, logical dump `16aafc6f…` equal, integrity ok, settings diffs NONE,
  MediaStore 58 ids equal, music files equal, original APK SHA `fdc19884…` restored and matched,
  audio volume 0/muted, own fixture dirs absent, app stopped.
- 2026-12-28 10:14-10:15-08:00: Guest `sync` printed `synced`; own helper
  `mcp-emulator.ps1 stop -KillEmulator`; emulator/qemu actually exited at 10:15:20.324 after 18 s
  (process count 0, adb device not found); `.orchestra/DEVICE_RELEASED` written with
  `baseline_restored=true emulator_stopped=true` and proof paths/hashes.
- QA_REPORT.md written: PASS_COUNT=14 FAIL_COUNT=0 BLOCKED_COUNT=0. STATUS = DONE.
