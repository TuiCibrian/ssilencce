# play-from-list-fw12e progress

## COMPLETE (source off-device DONE + bounded silent device measurement DONE)
- Source fix already DONE + all-3-flavor compile green; this continuation was measurement-only, no
  source edits.
- Lease owned/used silently; baseline captured before mutation at
  `runtime/verify/results/run12-fw12e/play-from-list/baseline/` (tar 1,287,168 B SHA256
  `55964efa...`; ordered rows `c9d0245e...`; logical dump `85a97713...`; 11 queues/129 items/
  2 playlists/56 history/52 play counts/220 events/58 MediaStore rows; setup complete).
- Fixed measurement APK built via shared gate `:app:assembleGithubDebug` (BUILD SUCCESSFUL; no
  manual stop), x86_64 SHA256 `7EF13CA8ECA60C6F0A9EC0D809D0D4EF36AC9871C74500DBEA9187A5C3743712`,
  installed `-r` only.
- DB-only removable fixtures: playlists `PF12E List A` [430,433,436], `PF12E List B`
  [375,377,379], saved queue `pf12e-saved-shuffle` [436,430,433,375,377] (shuffle_enabled=1,
  created_at=0); baseline active Sub Two [138,348,337] used as distinct active queue fixture.
- Cases: BEFORE reproduced preserve-current playlist tap and saved-shuffle queue reapply; FIXED
  PASS for (1) playlist tap exact order/start row, (2) shown saved queue exact stored order/
  resume_index/shuffle off, (3) Next/Previous order + current-row selection, (4) Album Alpha
  representative list tap, (5) screenrecord frame proof no reorder flash on saved-queue switch.
- Exact baseline restored, post-restore raw/logical/prefs/settings/media checks exact (only global
  Phenotype_boot_count 118->119), raw baseline re-extracted after SQLite checks, guest sync,
  final raw tar/tree/file hashes exact, app stopped, stream3 volume 0 + muted; graceful helper
  `-KillEmulator` actual qemu exit confirmed (21,174 ms), adb devices empty.
- `.orchestra/DEVICE_RELEASED` written `2026-12-20T14:22:11-08:00`; QA_REPORT/DOCS_DELTA/tasks/
  STATUS updated DONE play-from-list-fw12e.
