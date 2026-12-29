# DOCS_DELTA - emulator-qa-recover-fw12c

QA-only data recovery verification: no source changes and no documentation updates required.
Full report: `openspec/changes/emulator-qa-recover-fw12c/QA_REPORT.md`.
Raw evidence (not exported): `runtime/verify/results/run12-fw12c/recovery/`.

## Decisions / notes

- **Authorized recovery performed.** Per the explicit subdirector authorization, the FULL earlier
  verified known-good snapshot (`emulator-qa-downloads-fw12c/.../downloads/evidence/baseline-app-data.tar`,
  1,176,064 B, SHA256 `43b89b5c62775f7cf8674fb4ced091aeb0150383b056931726bc29b62911d1ab`, whose
  postqa-final device tar has the identical SHA and exact-restore log proves full-tree equality) was
  restored over the anomalous empty player state for `shared_prefs`, `databases` and `files`.
- **Anomalous state preserved for undo first.** `evidence/anomalous-current-app-data.tar` (226,304 B,
  SHA256 `1ac23da1bbc3eda293e65a9d219a5ce0d19640e6a61847ab436928a9eeb4a03e`) holds the complete current
  anomalous app data captured with the app force-stopped before restore; all entity tables were empty
  (0 rows) and prefs had 184 keys with `setup_wizard_completed=false`.
- **Persistence proven.** Cold restart of the same persistent `ssilencce-mcp` AVD (default GPU,
  `-no-audio`) preserved all raw files except the ephemeral SQLite `databases/music_database.db-shm`
  (rebuilt across boot, 32768 B, hash `cd43ce51...` vs baseline `9cc03676...`); logical DB dump/ordered
  rows/queues/playlists/stats/prefs and 58 MediaStore rows were identical. Exact full tar was restored
  again after verification, raw-hash verified, synced and the emulator gracefully stopped.
- **No app/source/APK fix** was attempted or needed; APK remains the manifest DebugApk
  SHA256 `b651338b...`; protected ids were never touched; no files were written under the user's Music
  folder or main repository; emulator is stopped.
