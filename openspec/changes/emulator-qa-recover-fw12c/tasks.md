# tasks - emulator-qa-recover-fw12c

- [x] Read AGENT_PROTOCOL/BRIEF, kit QA-OFFLINE-RETEST reconciliation section, offline recover-proof, downloads provenance logs/manifest
- [x] Copy baseline tar/dump/proof files to own sources; verify source tar SHA256 `43b89b5c...` size 1,176,064 B and postqa-final-device tar identical SHA
- [x] Start fresh silent AVD via own copies (`tools/mcp-emulator.ps1`, `start-silent.ps1`), default GPU/`-no-audio`; verify AVD name `ssilencce-mcp`, emulator/qemu argv, persistent userdata qcow2 path, APK SHA vs manifest; mute stream 3
- [x] Keep app force-stopped; capture complete anomalous current app data tar/tree/hashes/prefs/table counts for undo before mutation
- [x] Verify known-good tar complete contents (35 entry tree lines, 29 files), 9/9 key file hashes vs restore log, table counts, logical dump hash `d2feee...`
- [x] Restore FULL known-good `shared_prefs`/`databases`/`files` while stopped; verify pre-SQLite raw device tar SHA equalled original `43b89b5c...`, normalized tree 35/35 match, 29/29 raw file hashes match, absent files absent
- [x] Run on-device SQLite logical dump (`d2feee...`), table counts (all 18 tables match), ordered rows (`23144e80...`), canonical dump (`f5093b6f...`), same-binary key ordered tables (`1f3b0c9a...`, 169/169 lines), prefs 204 keys (`04cabf...`), playback/index hashes, 58 MediaStore rows/no own fixtures
- [x] Re-extract full original tar after SQLite reads, verify raw tree/file hashes without SQLite (`43b89b5c...`, 29/29), `adb shell sync`
- [x] Graceful pre-coldboot stop via own helper `-KillEmulator`, wait for qemu exit, confirm no emulator/qemu processes and empty adb devices
- [x] Fresh cold start same persistent AVD/default GPU/`-no-audio`, mute stream 3, keep app force-stopped, verify AVD/argv/APK; capture postcold raw tree (only ephemeral `music_database.db-shm` differs), prefs raw hash `04cabf...`, ordered rows/dump/key tables all identical, MediaStore 58 rows
- [x] Restore exact full approved tar again after verification, verify raw full-tree/hash equality (`43b89b5c...`, 29/29 files), `adb shell sync`, graceful final stop, confirm emulator stopped and audio muted
- [x] Write proposal/tasks/DOCS_DELTA/QA_REPORT/STATUS DONE; self-review diff limited to QA evidence/openspec files, no source edits/commits
