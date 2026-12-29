# QA session `qa-persist-fw12e` (RUN 12 fw12e final QA chunk, fresh resume)

## Why

Final on-device QA of fw12e queue persistence/close paths on the supplied final DebugApk using the sole
silent `ssilencce-mcp` emulator lease. Fresh resume session after interrupted session; restore and verify
exact interrupted original baseline BEFORE any testing, then execute all five cases, restore exact baseline,
sync, gracefully stop emulator and release lease. QA-only: no source fixes, no builds, no maintained docs edits.

## What changes

- Report-only evidence, scripts, QA report and summary under own openspec/runtime resume folders
  (`runtime/verify/results/run12-fw12e/qa-persist-fw12e-resume/`, `openspec/changes/qa-persist-fw12e/`).
- Five close-path cases: (1) drag -> Back/relaunch, (2) block drag + shuffle -> swipe recents/cold relaunch,
  (3) shuffle off + Play next + playback notification Close X/relaunch, (4) special shuffle Most played ->
  `am force-stop`/cold relaunch, (5) remove + shuffle -> Home `am kill` process death/cold relaunch.
- Exact original baseline restore/verification (raw tar/manifest/device hashes, complete ordered logical dump,
  prefs, settings, MediaStore), guest sync, graceful `-KillEmulator` with actual qemu exit, `.orchestra/DEVICE_RELEASED`.
- Findings/nuances recorded honestly; overall PASS; no source or maintained-doc changes.
