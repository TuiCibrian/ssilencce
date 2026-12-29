# play-from-list-fw12e tasks

- [x] Root-cause audit of song-list tap paths and shown saved queue tap
- [x] `PlayerViewModel`: exact single-tap activation (no preserve-current, no Merge, start at tapped song)
- [x] `PlayerViewModel`: `openSongs` opens playlist/list taps in shown order (shuffle off)
- [x] `PlayerViewModel`: shown saved queue row tap plays stored order from tapped stored index (shuffle off)
- [x] `QueueScreen`: stored-row bridge + tapped-row highlight for saved-queue row tap
- [x] `TagsFragment`: row tap uses `songClickAction`
- [x] Proposal / tasks / DOCS_DELTA / QA_REPORT / STATUS
- [x] Format touched Kotlin/KTS (ktlint format + check)
- [x] Shared build gate: compile github/fdroid/playstore debug Kotlin (BUILD SUCCESSFUL) + gate stop
- [x] One focused self-review (`git diff` vs baseline)
- [x] Bounded silent device measurement (measurement-only continuation; no source edits):
  complete populated baseline captured (`runtime/verify/results/run12-fw12e/play-from-list/baseline/`),
  own fixed measurement APK built via shared gate (`:app:assembleGithubDebug`) and installed `-r` only,
  DB-only removable fixtures (2 playlists + saved-shuffle queue + baseline active Sub Two),
  before/fixed playlist tap, before/fixed shown saved queue tap, fixed Next/Previous + current-row,
  representative Album list tap, screenrecord no-reorder-flash proof, exact baseline restored +
  re-extracted after SQLite checks + guest sync + final raw equality, graceful helper stop with
  actual qemu exit 21.2 s, `.orchestra/DEVICE_RELEASED` written.
