# DOCS_DELTA — emulator-qa-queue-fw12c

## Summary

QA-only verification of five queue cases on the final integration DebugApk (`apks.json` Tree
`24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`, SHA256 `36787BD4...CDE8A`). No source files,
docs or metadata were modified. Results: Case 1 PASS, Case 2 PASS, Case 3 PASS, Case 4 PASS,
Case 5 **BLOCKED** (Locate-pill spacing with mini player PASS; without-mini-player state not
UI-reachable in the Aurora shell; IME motion could not be observed because the AVD Gboard runs
as a floating hardware-keyboard toolbar/keyboard and delivers no IME insets).

## Decisions / notes

- Verified on-device `base.apk` SHA256 matched the supplied DebugApk manifest already; did not
  reinstall or clear app data.
- Case 3 used an own temporary 220-track MP3 fixture with unique embedded covers (16 s duration
  to pass the existing 15 s minimum song-length filter) in `/sdcard/Music/QA/QueueFw12c`;
  all fixture files were removed and MediaStore rescanned afterwards.
- Case 4 compact drag and edge auto-scroll were automated with `input motionevent`; both the
  long edge-hold drop and one short commit-once drag were run once each (no drag loop). The
  known injected-drag limit was not hit; POCO touch/visual check is still recommended.
- Case 5: the without-mini-player `floatingChromeStackOffset` fallback (`margin == 0`) is not
  reachable from the Aurora shell queue while a current track exists (Locate requires an active
  queue current row and the mini player is then shown); classic dialog-hosted queue was not
  switched to. IME motion testing was blocked by Gboard floating mode on the physical-keyboard
  AVD; `show_ime_with_hard_keyboard` was restored to its baseline value `0`. POCO visual check
  requested in `QA_REPORT.md`.
- Cleanup restored app prefs and `playback_state.xml` byte-for-byte, restored the affected queue
  DB tables to captured baseline values (Sub Two, Beta Album, All songs 53-row order, queue
  entity), removed the one test HistoryEntity row, removed own fixtures, and stopped the
  emulator with `stop -KillEmulator`.

## docs/FEATURES.md

No change (QA verification only; changes already documented by feature workers).

## docs/MISSING_FEATURES.md

No change.

## docs/CODE_MAP.md

No change.

## docs/agents/domain.md

No change; no ADR.

## AGENTS.md

No change.
