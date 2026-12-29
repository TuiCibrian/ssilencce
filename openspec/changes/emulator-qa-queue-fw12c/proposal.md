# emulator-qa-queue-fw12c — fresh QA chunk 2 (queue)

## Why

Run 12 fix wave 3 (`queue-menu-fw12c`, `queue-drag-fw12c`, `queue-repeat-fw12c`) changed the
queue Play next semantics, menu labels/migration, queue row covers, compact drag with edge
auto-scroll, and the Locate pill offset. This fresh QA session verifies the five assigned queue
cases on the final integration DebugApk (`qa-artifacts/fw12c/apks.json`, tree
`24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`, SHA256 `36787BD4...CDE8A`) using only the leased
`ssilencce-mcp` AVD.

## What Changes

QA only, no source changes or code fixes:
- Verify APK hash/package, NO SOUND (stream 3 volume 0 + muted), preserve data.
- Case 1: Play next on an already-played row in the active queue and on a shown non-active saved
  queue; verify timeline/order, resume index, non-activation and persistence after relaunch.
- Case 2: one Play next action across queue row menus (active/non-active), song menu, Now Playing
  overflow and Song menu customization.
- Case 3: temporary own 220-track fixture with distinct embedded covers, 273-row active queue,
  bounded scrolling and cover load checks with memory/logcat.
- Case 4: compact drag (28 dp title-only rows), edge auto-scroll/reorder on drop, commit-once
  probe and persistence after relaunch.
- Case 5: Locate pill spacing measurements with mini player, source/reachability check for the
  without-mini-player branch, and IME motion attempt (documenting the emulator Gboard floating
  keyboard limitation).
- Restore own fixtures/state, stop the emulator with `-KillEmulator`, write `QA_REPORT.md`,
  `DOCS_DELTA.md` and `STATUS`.
