# emulator-qa-recover-fw12c - RUN12 fw12c data recovery verification (QA-only)

## Why

The offline-retest QA reported PASS but its mandatory reconciliation found that the live `ssilencce-mcp`
emulator's primary player data had been lost before the preceding QA baseline captures: the player DB
schema was empty (0 rows in every entity table), prefs had `setup_wizard_completed=false`, and derived
files were reset, whereas the last verified complete downloads QA snapshot was populated (56 history,
11 named queues, 129 queue items, 2 playlists, 4 songs, 52 play counts, 220 play events, 204 prefs keys).
The subdirector explicitly authorizes recovering that FULL earlier verified known-good snapshot instead
of preserving the reset empty state, preserving the anomalous current state separately for undo first.

## What Changes

- QA-only recovery; no source, test, version, doc, metadata, README, history or APK rebuild changes.
- Verify AVD identity, launcher argv (own runtime copy of `mcp-emulator.ps1`: default GPU, `-no-audio`),
  persistent userdata path, installed DebugApk hash and manifest match; keep `com.ssilencce.debug`
  force-stopped; mute stream 3 (volume 0 + adj-mute) whenever adb is available.
- Capture the complete anomalous current app data (`shared_prefs`, `databases`, `files`) to own runtime
  tar for undo before touching the device.
- Verify known-good source tar hash/size/provenance (downloads baseline 1,176,064 B SHA256
  `43b89b5c...`) and complete contents against the original downloads restore proofs.
- Restore the FULL known-good snapshot while stopped; verify normalized full tree + all raw file
  hashes, complete on-device logical DB dump, all-table ordered rows, key ordered queues/playlists/stats
  tables, prefs/playback/index hashes, and 58 MediaStore audio rows with no own fixtures.
- SQLite reads can checkpoint WAL: re-extract the full original tar raw, verify raw hash equality again
  without SQLite, and `adb shell sync`.
- Graceful stop via own helper `-KillEmulator`, fresh cold start with the same persistent AVD/default
  GPU/`-no-audio`, mute and keep app stopped, verify ordered logical data/queues/playlists/stats/prefs
  survived (documenting boot-derived ephemeral changes honestly), then restore the exact full tar
  again, verify raw full-tree/hash equality, `adb shell sync`, graceful stop, confirm emulator stopped.
- Evidence only under `runtime/verify/results/run12-fw12c/recovery/`; reports under
  `openspec/changes/emulator-qa-recover-fw12c/`; STATUS DONE.
