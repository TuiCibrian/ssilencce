# DOCS_DELTA — emulator-qa-player2-fw12d (QA only)

QA-only resumed session. No source, maintained docs, ADR, version, test, metadata,
contributor, locale or `.orchestra/` edits; no source fixes/instrumentation/rebuilds/commits.
No documentation changes are required for this QA itself (feature docs already carry the
run-12 fw12d behavior). All evidence lives under
`runtime/verify/results/run12-fw12d/player2/`; none is part of source patches.

## Result summary

- Case 1: **PASS** cited from prior interrupted session `emulator-qa-player-fw12d` (same
  manifest DebugApk SHA256 `8842D502492AB17C268629897BC6EE7280469FF8AD51E5268D05985F6AB4FBBF`);
  not rerun per brief.
- Case 2: **PASS** (editor entries/aspects, zoom 1..4/pan/reset/Done/Cancel, per-song +
  per-mode isolation, relaunch persistence, matrix-only proofs).
- Case 3: **PASS** (song-video + config + visibility backup roundtrip byte-identical,
  clip-only compatibility, malformed/oversize rejected untouched, clamping verified on the
  actual fixture song id; one QA toolcraft correction documented below).
- Case 4: **PASS** (Show cover/Show video per song without deleting clip, global switch,
  real-LRC inline/fullscreen lyrics over fullscreen video with AA contrast + scrim motion,
  InCover release while lyrics cover, collapse/app-hidden/screen-off resume).
- Case 5: **PASS** (byte-identical 1920x1080 MP4 + GIF import, 50 MiB cap toast/no file,
  full-resolution GIF center-crop matrix geometry, live animation + bounded memory +
  screen-off resume, feature measurement provenance quoted for decoded/buffer/view numbers).

No product defect or fixer action was found. No FAIL/BLOCKED case.

## Decisions / observations for the Director

- **Fresh baseline vs prior baseline:** our raw baseline tar is
  `1fd48588401498730bb279358f012bee2d76b9bf63e52e496bff06b9df530d63` (1,287,168 B), versus
  prior `d0e7f240...ccd7ca`; only SQLite's derived shared-memory file
  `databases/music_database.db-shm` hash differs (`9a631bf6...3343` vs `c9c24f21...2358`).
  All logical rows/counts, ordered rows SHA `0a50f2e3...225a`, canonical dump
  `9fcccaed...5c67f`, prefs SHA `04cabf5b...69182` (204 keys/14,729 B), 58 audio rows, 149
  image rows and setup/active-queue state match. Snapshot restored byte-identically at end.
- **Case 3 toolcraft correction (not app failure):** the copied `craft_zips.py` hardcoded
  the previous session's fixture song id `1829` in the sanitize config-only archive. First
  sanitize restore therefore added a positive but orphan `1829` config entry (restore merge
  behavior worked as designed) while the real fixture song `1850` was unchanged. We rebuilt
  the archive with key `1850` (`QA_case3_sanitize_1850.bmgbak` SHA `f92ebbd8...5472`),
  verified `1850` clamps inCover scale 9→4/offsets ±5→±1, fullscreen scale 0.1→1, offsets
  −2→−1/2.5→1, drops bogus `displayMode:"Bogus"`, and omits default `showVideo:true`; then
  restored the round-trip archive again (1850/1852 entries equal original; only orphan 1829
  remained in volatile QA state). Whole-baseline restore removed it. No app source changed.
- **30-frame 1920x1080 GIF fixture:** final APK rejects the earlier 30-frame fixture
  (62,208,000 cumulative frame pixels > 32M budget from `fixer-gif-budget-fw12d`) with
  "This GIF is too large or has too many frames to play safely." and stores no file; a
  12-frame 1920x1080 GIF (24,883,200 px ≤ budget) imports byte-identically and animates.
  This matches the integrated policy (1080p accepted up to 16 frames), not a regression.
- **Final APK instrumentation-free limits:** internal Coil/decoded-bitmap fields, internal
  ExoPlayer decoded track/Surface buffer sizes, GIF `ImageDecoder` target and release log
  lines cannot be sampled on the final manifest APK. Decoded/buffer/view and matrix numbers
  are quoted from the feature measurement APKs with provenance
  (`qa-artifacts/fw12d/COVER-MEASUREMENTS.md`, `VIDEO-MEASUREMENTS.md`,
  `openspec/changes/np-cover-quality-fw12d/QA_REPORT.md`,
  `openspec/changes/song-video-v2-fw12d/QA_REPORT.md`; probe APKs were never installed in
  this session). Final artifact proof is pixel/geometry/motion/contrast numeric evidence,
  config/file hashes, UI bounds, memory dumps, lifecycle screenshots and no-crash logs.
- **Release-on-collapse/hidden/screen-off:** final artifact cannot log clip release;
  observable proof is collapse to Home/mini player, playback continuing while hidden/screen
  off, resume motion frames for video/GIF, no crash, plus source (`CoverPagerFragment`
  `onPause`/`onStop`/visibility `releaseAndHide`) and feature probe release logs. Recorded as
  an honest limit, not invented internals.
- **Capture timing observation:** MCP screenshot/state latency (~seconds on emulator) made
  media positions advance between frames; real LRC fixture lines/text still appear in all
  lyric captures. Inline contrast was computed over sampled text rectangles (all 8.58–19.91:1
  AA); fullscreen bounds matched the logged line rectangles exactly (6.32–8.92:1 AA).
- **Post-relaunch playback state:** immediately after force-stop/relaunch the media session
  reported `state=NONE, queueTitle=null, size=0` before queue selection; selecting Cover from
  the active queue restored playback and all prefs/config persisted. Not a defect.
- **GIF memory:** `dumpsys meminfo` Total PSS was 271,088 KB before GIF, 274,081 KB during
  live fullscreen GIF (+2,993 KB), 257,627 KB during InCover GIF, 264,160 KB after
  screen-off resume; no unbounded growth/crash observed. Emulator reports `Graphics: 0` KB
  (software rendering), so frame allocations are reflected in Java/Native PSS instead.
- **No source/doc edits:** `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`,
  `docs/CODE_MAP.md`, `docs/agents/domain.md`, `AGENTS.md`, ADRs untouched; no ADR needed.

## Data preservation decision

- Baseline captured 2026-12-19 09:08:59 while app force-stopped; raw tar SHA
  `1fd48588...d63`, size 1,287,168 B; raw DB/WAL/SHM saved in
  `evidence/baseline-db-raw/`; tree 35 lines / 29 device file hashes; ordered/logical proofs
  above; settings/display captured; 58 audio + 149 image rows; `/sdcard/Music/QA` 5 baseline
  dirs, `/sdcard/Download` empty.
- Own fixtures removed before restore; MediaStore rescan returned exactly 58 audio, 0 video,
  149 image rows identical to baseline; own backup files removed from device.
- Exact baseline tar restored while app stopped (`restore-final-*`): tar SHA equal before and
  after sync, tree/file hashes/ordered/logical/prefs equal, `final-verify` raw re-extract
  SHA `1fd48588...d63` equal, MediaStore/display overrides equal baseline, guest `sync`
  exit 0, app pid empty, mute verified.
- Emulator stopped gracefully with own helper `stop -KillEmulator`; helper reported
  "Emulator stopped", actual emulator/qemu processes exited ~21.7 s later, remaining 0,
  `adb devices` empty; no device use after stop.
