# QA_REPORT — fixer-drag-fw12e1

Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\fixer-drag-fw12e1`
Own evidence: `runtime/verify/results/run12-fw12e/queue-drag-start/` (`baseline/`, `evidence/`,
`tools/`, `apk/`, `final-verification/`; excluded from patch).

## Device lease / silent rules

- Sole silent `ssilencce-mcp` lease used after the prior worker restored the original baseline and
  qemu exited (15:09:29). No physical device, main repo, user Music, PC audio or banned IDs.
- AVD `ssilencce-mcp` started with default GPU (process cmdline confirmed `-avd ssilencce-mcp
  -no-snapshot -no-boot-anim -no-audio`, no swiftshader/angle/no-window); stream 3 set volume 0 +
  `adj-mute` before launch and after the case (`AudioManager.getStreamVolume(3) -> 0`).
- Own measurement APK: `apk/fixed-measurement-x86_64.apk`, size 71,718,343, sha256
  `22a2c3eacebbed29545eb0dc5d70905c49476df8d3d9960a231e10cfe625e211`, built through shared gate
  `:app:assembleGithubDebug`. Installed `adb install -r` only over the populated baseline; device
  `sha256sum` of installed base.apk matched. No uninstall/clear/wipe.
- Final state: exact baseline restored and verified, own fixtures removed, guest `sync`, emulator
  stopped gracefully with helper `-KillEmulator` at 2026-12-20T15:40:13-08:00; emulator/qemu
  processes exited at 15:40:34.129-08:00 (20.9 s later); `adb devices` empty;
  `.orchestra/DEVICE_RELEASED` written.

## Retained detector/fixture verification (read-only reference before fixes)

- `qa-artifacts/fw12e/SOURCE-DRAG-FAIL.md` + original retained frames/JSON reviewed against raw
  frames: BEFORE compact `Sub Two C` title stayed at y=247 vs pointer y=296 (-49 px constant); failed
  AFTER first compact frame title y=310 (+14 px); frames 57..84 matched neighbour `Sub Two B` at
  score 0.94 and `Sub Two C` was visibly absent/covered by the 28 dp clip once compaction settled;
  row returned after cancel. Detector/fixture interpretation valid; no code was tuned to the
  detector alone.

## Registered device retest (1 case, the failed case only): `after-nonactive-top`

Setup (identical fixture): shown non-active saved queue `Music` ("Not playing", 53 songs; active
queue `Sub Two`), scrolled to top, first row `Sub Two C` handle center `(50,282)`. Input: DOWN
`(50,282)`, MOVE `(50,296)` (`+14`), hold 900 ms, CANCEL. 540x1200 12 Mbps screenrecord,
`evidence/after-nonactive-top.mp4` (210 extracted frames), `analysis-after-nonactive-top.json`,
`retest-summary.json`. State before/after saved (`state-fix-music-shown-top.txt`,
`state-fix-after-nonactive-top.txt`, same top rows `Music`/`Not playing`/`53 songs`/`Sub Two C`).

Numeric results (own template detector, template `(155,242)-(252,256)`, pointer y=296):

| metric | BEFORE baseline (retained) | failed AFTER (retained) | this fixed APK |
|---|---|---|---|
| first compact frame | i=45 y=247.0, err -49.0 | i=38 y=310.0, err +14.0 | **i=38 y=296.0, err 0.0, score 0.997** |
| compact hold frames | constant -49.0 | absent i=57..84 (B matched) | **46 contiguous frames i=38..83, y=296.0 all, err 0.0, score >=0.995** |
| missing picked-row frames | none | 28 frames | **none (missing list empty)** |
| after CANCEL | full row y=249 | full row y=252 then 249 | full row i=84 y=252, i=85+ y=249 |

- Picked `Sub Two C` remains rendered on every compact/held frame from first compact frame through
  cancel, centered at the pointer (max abs error 0.0 px in this fixture, vs +14 px and disappearing
  before).
- Raw frame inspection `frames-after-nonactive-top/f-039.png`, `f-070.png`, `f-084.png`: lifted
  highlighted `Sub Two C` row visible over the compact list through the hold; surrounding rows
  compacted to 38 px (29 dp Aurora pitch) pitch (frame 79 title runs 320.5, 357.5, 395.5, 433.5,
  471.5, ...); after cancel the full three-line row returns. Compact 28 dp behavior, highlight,
  border and non-current dimming preserved.
- Scope honesty: only this single failed case was device-retested (per narrow lease). Not executed
  on this APK and still pending final queue QA: active/middle/bottom pickups, long-press pickup,
  multi-select block drag, edge autoscroll/frozen fallback, commit-once drop/drop coordinate
  mapping, 220 ms reveal, top clamp, cancel/queue switch reset. Unit/device PASS is claimed only
  for the retested `after-nonactive-top` pickup; source-level coordinate/slop fixes also touch
  block/drop geometry and passed compilation/ktlint only.

## Build / verification (off-device)

- Format + check: `scripts/ktlint.ps1 format` and `check` on both touched Kotlin files, exit 0.
- Shared 1-slot gate (internal `gradlew --stop` under slot; never a manual stop):
  - First combined attempt compiled `:app:compileGithubDebugKotlin` and
    `:app:compileFdroidDebugKotlin` green, `:app:compilePlaystoreDebugKotlin` hit Java heap OOM.
  - Retry gate `:app:compilePlaystoreDebugKotlin`: BUILD SUCCESSFUL, exit 0.
  - Final single gate with all three flavors (`apk/gate-compile-all3.log`): `:app:compileGithubDebugKotlin`,
    `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` all UP-TO-DATE,
    BUILD SUCCESSFUL, exit 0 (8 s).
  - `apk/assemble-github.log`: shared gate `:app:assembleGithubDebug` BUILD SUCCESSFUL, exit 0;
    x86_64 APK built and hashed above.
- Focused self-review vs `PATCH_BASE` (492e96e9): delta is only `QueueScreen.kt` (342 changed
  lines incl. merged original queue-drag-start feature patch + this fix) and `QueueReorderDrag.kt`
  (39 lines incl. original helpers + KDoc) plus `openspec/changes/queue-drag-start-fw12e/*`
  (preserved original notes) and new `openspec/changes/fixer-drag-fw12e1/*`; no debug code, unused
  imports, version/test/string/config/docs edits.

## Baseline / restoration proof (PASS)

- Fresh complete baseline captured BEFORE any mutation (`baseline/app-data.tar`, 1,287,168 B,
  sha256 `1ae3d5abdb6367674d9191bced58c04f107a8c632e2223daaa5481706c937ec9`):
  ordered rows sha256 `c9d0245e1d4fe7ebdb6133c4a2d97d761710b403b0121624106637bea4a7268c`,
  logical dump sha256 `85a97713610d4db348d97a50027452c4b6b359c54adfacad4114ad8f802221f0`;
  counts `NamedQueueEntity=11, NamedQueueItemEntity=129, PlaylistEntity=2, HistoryEntity=56,
  PlayCountEntity=52, PlayEventEntity=220, InclExclEntity=3, QueueEntity=3, SongEntity=4`;
  MediaStore audio rows 58; stream 3 volume 0; setup populated (not reset). Expected hashes
  matched exactly before installing the APK.
- Restored with `tools/restore-baseline.ps1` (force-stop; rm shared_prefs/databases/files; extract
  exact baseline tar; remove temp tar; guest sync). Removed only own cache artifacts
  (`cache/okhttp-cache`, `cache/music_database.db.lck`, `cache/drag12e-*`); no `/sdcard`,
  `/data/local/tmp` or app fixtures remain (screenrecord remote removed after pull).
- `final-verification/VERIFY_RESULT.txt`: `tree_equal=True`, `file_hashes_equal=True`,
  `ordered_rows_equal=True`, `logical_dump_equal=True`, `integrity_check ok`,
  `reextract_raw_db_hashes_equal=True` (raw DB `0f9bb0f6…`, WAL `5c1cba63…`, SHM `9a631bf6…`),
  `settings_global_equal=True`, `settings_secure_equal=True`, `settings_system_equal=True`
  (`Phenotype_boot_count` unchanged, no reboot), `audio_volume3_equal=True`,
  `mediastore_count_equal=True`. Raw DB/WAL/SHM were re-extracted into
  `final-verification/app-data-reextract.tar` after SQLite verification; guest sync executed
  before stop.
