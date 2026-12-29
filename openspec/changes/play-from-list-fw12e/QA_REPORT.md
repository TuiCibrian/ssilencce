# QA_REPORT - play-from-list-fw12e

Worker: `play-from-list-fw12e` (RUN 12 fix wave 5; source done, bounded measurement-only continuation).
Device: sole silent `ssilencce-mcp` AVD (default GPU, `-no-audio`), stream 3 volume 0 + muted after
launches, no PC audio, no physical device/main repo/user Music, no downloads. Evidence root:
`runtime/verify/results/run12-fw12e/play-from-list/` (`baseline/`, `evidence/`, `apk/`, `tools/`).

## Device verification status: PASS (bounded <=5 cases; source unchanged)

Lease: `.orchestra/DEVICE_LEASE.md` GRANTED to this worker after queue-persist restore. Build:
OWN fixed measurement APK via shared gate `:app:assembleGithubDebug` (BUILD SUCCESSFUL 1m03s,
exit=0, log `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\play-from-list-fw12e.log`);
copied to `apk/play-from-list-fixed-x86_64.apk`, SHA256
`7EF13CA8ECA60C6F0A9EC0D809D0D4EF36AC9871C74500DBEA9187A5C3743712`; installed `adb install -r`
only. BEFORE measurements used the persist-installed APK (base APK SHA256 `8ae9eb50...`, no
play-list fix). No source edits in this continuation; no tests/config/version/doc-main edits.

### Baseline capture (before any mutation, app force-stopped)

Location: `runtime/verify/results/run12-fw12e/play-from-list/baseline/`.

- Raw app-data tar `app-data.tar`: 1,287,168 B, SHA256
  `55964efa46be39c0bd6a67b8a894ebdef2c12e1d202b8d5bc4487c03a76b5671`.
- Table counts: History 56, NamedQueue 11, NamedQueueItem 129, PlayCount 52, PlayEvent 220,
  Playlist 2, Song 4, Queue 3, InclExcl 3; all other tables 0 (18 tables total). MediaStore audio
  rows 58; setup complete; active `Sub Two` `[138,348,337]`.
- Ordered logical rows SHA256 `c9d0245e1d4fe7ebdb6133c4a2d97d761710b403b0121624106637bea4a7268c`;
  canonical logical dump SHA256 `85a97713610d4db348d97a50027452c4b6b359c54adfacad4114ad8f802221f0`.
- Removable DB-only fixtures added for the bounded cases (no media files, no rescan needed):
  playlists `PF12E List A` `[430,433,436]` (Rock One, Sub One A, Sub Two A), `PF12E List B`
  `[375,377,379]`; saved queue `pf12e-saved-shuffle` `[436,430,433,375,377]` with
  `shuffle_enabled=1`, `created_at=0` (selector top); prefs `named_queue_order` updated to put
  fixture id first. Baseline active `Sub Two` was the distinct active queue fixture.

### Case results

| Case | BEFORE (persist APK, no fix) | FIXED (measurement APK) |
|---|---|---|
| 1. Playlist tap (2 playlist fixtures + distinct active queue) | **Reproduced**: `before-c1-state0-fixtures.txt` active Sub Two `[138,348,337]`; `before-c1-step1-tap-SubOneA.txt` tap Sub One A -> PF12E List A `[430,433,436]`, resume 1, shuffle off, playing; `before-c1-step2-tap-RockOne.txt` tap Rock One -> still resume 1 (Sub One A), pos 13679 ms, tapped row ignored. | **PASS**: `fixed-c1-step1-tap-SubOneA.txt` -> PF12E List A `[430,433,436]`, resume 1, shuffle off, playing, pos 390 ms; `fixed-c1-step2-tap-RockOne.txt` -> resume 0 (Rock One), pos 369 ms, playing, order unchanged `[430,433,436]`, shuffle off. Screenshots `20-fixed-c1-step2.png`. |
| 2. Shown non-active saved queue tap exact rows/order | **Reproduced**: `before-c2-tap-Q5Track01-in-SavedShuffle.txt` tap Q5 Track 01 (stored index 3) -> `shuffle_mode=true`, `shuffle_state=shuffle`, shuffle order `[0,3,1,4,2]`, UI reordered to `[Sub Two A, Q5 Track 01, Rock One, Q5 Track 02, Sub One A]`; screenshot `19-before-c2-after-tap.png`, state `mcp-19-before-c2-after-tap.txt`. | **PASS** (clean run from active Q5 Sync): `fixed-c2-clean-tap-Q5Track01.txt` -> active `pf12e-saved-shuffle`, stored rows `[436,430,433,375,377]`, resume_index 3 (Q5 Track 01), shuffle off, playing, pos 799 ms; UI `mcp-30-fixed-c2-clean.txt` header `PF12E Saved Shuffle` 4/5, rows exact stored order, mini player Q5 Track 01; screenshot `26-fixed-c2-clean.png`. |
| 3. Next/Previous + current-row selection | n/a (fixed check) | **PASS**: `fixed-c3-next.txt` media Next -> resume 4 (Q5 Track 02), rows unchanged `[436,430,433,375,377]`, shuffle off, playing, pos 390 ms; `fixed-c3-previous.txt` media Previous -> resume 3 (Q5 Track 01), rows unchanged, shuffle off, playing, pos 355 ms; current row = tapped stored index 3 (4/5 header + mini player Q5 Track 01); screenshots `27-fixed-c3-next.png`, `28-fixed-c3-previous.png`. |
| 4. Representative other list tap (Album Alpha) | n/a (fixed check) | **PASS**: album detail rows `[Alpha One 334, Alpha Two 335]`, tap Alpha Two -> `fixed-c4-tap-AlphaTwo-album.txt` active `Alpha Album` rows `[334,335]`, resume 1, shuffle off, playing, pos 395 ms; mini player Alpha Two (`mcp-33-fixed-c4-after.txt`, screenshot `29-fixed-c4-album.png`). |
| 5. No-reorder-flash switch proof | n/a | **PASS (recorded switch)**: `flash-samples-fixed-savedtap/pf_flash.mp4` + `flash-frames/frame-001..045.png` (10 fps) + `flash-frames/contact-sheet.png`. Tap Q5 Track 01 in shown saved queue while old active PF12E List A had mini player Rock One: frames 1-3 show `Not playing`, 5 songs, stored rows `Sub Two A, Rock One, Sub One A, Q5 Track 01, Q5 Track 02`; frames 5-7 show tapped row outline and header `4/5` playing; frames 7-39 keep the same stored row order with no departed List A order/reorder flash; mini player updates to Q5 Track 01. `flash-samples-fixed-savedtap/sample-01..15` also all show stored rows and `4/5`. |

Honest limitations: bounded <=5 cases; global shuffle-ON playlist tap, Favorites smart-playlist
tap and every library list path were not separately device-re-executed (off-device source audit
covers them; fixed case 2 covers saved-shuffle override). Fixed measurement APK remains installed
(`-r` only; app-data baseline restored and verified); UI verification via accessibility tree,
screenshots/screenrecord, DB/playback_state/media_session snapshots; no sound produced.

### Baseline restoration / release proof

- Exact baseline tar restored while app force-stopped, then verified (`evidence/post-restore-check/`):
  re-captured raw tar SHA256 equals `55964efa...`; tree-listing, file-hashes, ordered-rows,
  logical-dump, table-counts, prefs, playback_state, MediaStore 58 rows, audio-volume3, wm-size
  and windows-focus all equal baseline (`evidence/post-restore-compare.txt`, all `equal=True`).
  Settings diffs: only global `Phenotype_boot_count` 118 -> 119; secure/system 0 diffs.
- Re-extracted raw captured baseline after SQLite checks; guest `sync` ok; final raw-only check
  (`evidence/post-restore-final-raw/`): tar SHA256 equals `55964efa...`, tree equal=True, file
  hashes equal=True, app `pidof` empty, `STREAM_MUSIC` muted true and stream3 volume 0.
- Graceful own-helper stop `scripts/mcp-emulator.ps1 stop -KillEmulator`: actual emulator/qemu
  exit confirmed after 21,174 ms, remaining processes none, `adb devices` empty
  (`evidence/emulator-stop.txt`). `.orchestra/DEVICE_RELEASED` written
  `2026-12-20T14:22:11-08:00`. Own fixtures are gone via exact baseline restore (ordered/prefs
  equality); no media files were added.
