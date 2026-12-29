# QA REPORT - emulator-qa-recover-fw12c (RUN12 fw12c data recovery)

**Status: PASS** - full earlier verified known-good `ssilencce-mcp` app-data snapshot recovered after the
QA stop/start data loss, persisted across a cold emulator restart, restored again raw-exact, synced and
emulator stopped gracefully. QA-only; no source fixes, no APK rebuild, no UI edits/playback/downloads.

Raw evidence: `runtime/verify/results/run12-fw12c/recovery/evidence/` (99 files)
Tools (own runtime copies): `runtime/verify/results/run12-fw12c/recovery/tools/`
Sources/provenance copies: `runtime/verify/results/run12-fw12c/recovery/sources/`

---

## 1. Environment, AVD identity and safeguards

- Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\emulator-qa-recover-fw12c`. Only
  `runtime/verify/results/run12-fw12c/recovery/` and `openspec/changes/emulator-qa-recover-fw12c/`
  were written; no tracked source/doc/version/history edits or commits.
- Only AVD `ssilencce-mcp` (`emulator-5554`) was used; `adb -s emulator-5554 emu avd name` returned
  `ssilencce-mcp` + `OK` in both sessions (`evidence/adb-emu-avd-name.txt`,
  `evidence/postcold-adb-emu-avd-name.txt`, `evidence/coldboot-start-summary.txt`). Device properties:
  `sdk_gphone64_x86_64` / `emu64xa`, Android 16 / API 36, `ro.boot.qemu.avd_name=ssilencce-mcp`
  (`evidence/identity-phase1.txt`, `evidence/identity-phase3.txt`).
- Started/restarted only through own runtime copies (`tools/mcp-emulator.ps1` copied unmodified from
  `scripts/mcp-emulator.ps1`; `tools/start-silent.ps1` invokes it). Captured live argv for both
  `emulator.exe` and `qemu-system-x86_64.exe` in both boots:
  `-avd ssilencce-mcp -no-snapshot -no-boot-anim -no-audio` (no `-gpu` override = default GPU; runtime
  `hardware-qemu.ini` shows `hw.gpu.enabled=true`, `hw.gpu.mode=host`; no swiftshader/angle/-no-window;
  no `-read-only`/`-wipe-data`) (`evidence/processes-phase1-running.txt`,
  `evidence/processes-phase3-running.txt`, `evidence/host-avd-phase1.txt`, `evidence/host-avd-phase3.txt`).
- Persistent userdata verified: `hardware-qemu.ini` resolves
  `disk.dataPartition.path=C:\Users\geode\.android\avd\..\avd\ssilencce-mcp.avd\userdata-qemu.img`,
  `userdata.useQcow2=true`; actual non-readonly `userdata-qemu.img.qcow2` is 7,309,688,832 bytes under
  `C:\Users\geode\.android\avd\ssilencce-mcp.avd`; `/data` is ext4 `rw` on `/dev/block/dm-55`; no
  read-only/ephemeral userdata, wipe or image deletion. Existing pre-restore data persisted in the
  image across the first restart, and post-coldboot persistence is proven in section 4.
  (`config.ini` is the static AVD template with `disk.dataPartition.path=<temp>`/`useQcow2=no`; the
  runtime-resolved `hardware-qemu.ini` and actual 7.3 GB qcow2 prove the persistent path.)
- Installed APK untouched: `pm path` base.apk SHA256
  `b651338b39d19a81795f213e1525d7287a5eb8fa0fce66baacae1e6070dea28f` equals manifest DebugApk
  `B651338B39D19A81795F213E1525D7287A5EB8FA0FCE66BAACAE1E6070DEA28F` (`Tree 85e34c04...`);
  `versionName=1.4.0-beta.3.debug`, `firstInstallTime=2026-11-25 16:22:38`,
  `lastUpdateTime=2026-12-16 19:02:50` (`evidence/phase1-summary.txt`, `phase1-package.txt`). No
  install/uninstall/clear/downgrade/rebuild was run.
- NO SOUND: emulator always launched with `-no-audio`; `adb shell cmd audio set-volume 3 0` and
  `cmd audio adj-mute 3` run after start/relaunch and at cleanup. Recorded state each time:
  `get-stream-volume 3 -> 0`, `VOLUME GROUP AUDIO_STREAM_MUSIC: Muted: true`, `Current: 2 (speaker): 0`
  (`evidence/audio-mute-*.txt`; final `audio-mute-stop-final-before.txt`). No app launch, playback or
  download was performed. During the cold start, an early pre-boot mute call hit an AudioService
  `NullPointerException` because NotificationManager was not ready; the mute succeeded after
  `boot_completed=1` at 19:47:58 (`evidence/coldboot-start-log.txt`). The app was never launched by QA.

## 2. Anomalous state captured for undo (before any restore mutation)

- `evidence/anomalous-current-app-data.tar` = complete app data (`shared_prefs`, `databases`, `files`)
  captured with `run-as com.ssilencce.debug tar cf - shared_prefs databases files` while force-stopped
  (`pidof` empty): size **226,304 B**, SHA256
  `1ac23da1bbc3eda293e65a9d219a5ce0d19640e6a61847ab436928a9eeb4a03e`
  (`evidence/anomalous-current-tar-sha256.txt`, `anomalous-current-tree.txt`, 35 tree lines,
  `anomalous-current-runas-ls.txt`).
- State confirmed anomalous: every entity table = 0 rows (History 0, PlayCount 0, PlayEvent 0,
  Playlist 0, Song 0, NamedQueue 0, NamedQueueItem 0, Queue 0, InclExcl 0, Lyrics 0, TrackPosition 0,
  song_playback_params 0, song_appearance 0, user_profile 0, download_job 0, lyrics_status 0;
  `evidence/anomalous-current-table-counts.txt`); prefs 11,101 B SHA256
  `1a6d65ea4e624fc77d6217268c7a4fcafe9d22f5edf3ae57436a0a0e0df19b1f`, 184 keys,
  `setup_wizard_completed=false`, `active_named_queue_id` absent
  (`evidence/anomalous-current-prefs-summary.txt`).
- Disclosure: at first identity check the app process was already running after boot (`pidof=1623`);
  it was force-stopped before capturing the anomalous tar. Compared with the offline worker's earlier
  `reconcile-current` tree, two derived files differ in this capture (`files/datastore/appWidgetLayout-3`
  260 B `e21490fd...` vs 258 B `354a5d31...`; `shared_prefs/playback_state.xml` 445 B `b65464fe...`
  vs 445 B `ede49667...`). The preserved tar is the exact complete anomalous state as found at
  recovery time (not reconstructed) and serves as the byte-exact undo source. Main DB/logical data
  remained empty.
- Undo recipe (if ever needed): with emulator running and app force-stopped,
  `adb -s emulator-5554 push ...\evidence\anomalous-current-app-data.tar /data/local/tmp/anomalous.tar`,
  `adb -s emulator-5554 shell "run-as com.ssilencce.debug rm -rf shared_prefs databases files"`,
  `adb -s emulator-5554 shell "run-as com.ssilencce.debug tar xf /data/local/tmp/anomalous.tar"`,
  remove the pushed tar, `adb shell sync`.

## 3. Known-good source provenance and complete content verification

Source (read-only): `C:\Users\geode\Documents\Repos\ssilencce-wt\emulator-qa-downloads-fw12c\runtime\verify\results\run12-fw12c\downloads\evidence\baseline-app-data.tar`
(copied to `recovery/sources/known-good-baseline-app-data.tar`).

- Size **1,176,064 B**, SHA256 **`43b89b5c62775f7cf8674fb4ced091aeb0150383b056931726bc29b62911d1ab`**
  - matches the brief and the downloads evidence. Its `postqa-final-device-app-data.tar` has the
  identical size/SHA256 (`evidence/provenance-downloads-source-hashes.txt`).
- Provenance logs verified: `postqa-final-exact-restore-log.txt` (SHA256 `2b22637d...`) ends with
  `final full app-data tree match=True`; `postqa-final-exact-restore-summary.txt` (SHA256 `3c84adbe...`)
  records exact raw restoration with tree match and 7/7 key hashes; `baseline-full-dump.sql` and
  `postqa-restored-full-dump.sql` both have size 62,156 B SHA256
  `d2feee01511a3e60fe73a6c90d2e2891c1eaf1e8d530b5f665fd9ca4ec0e82e7`.
- Independent verification from the tar: 35 normalized tree lines (6 dirs + 29 files), tree equals
  downloads `postqa-final-tree-baseline.txt` (`match=True`, `evidence/known-good-baseline-tree.txt`);
  all 9 key files match the downloads restore log exactly (DB `0f9bb0f6...`, WAL `c17ad9c6...`, SHM
  `9cc03676...`, prefs `04cabf5b...`, playback_state `9a1e15ff...`, crash prefs `8362d8b2...`,
  extra_tags_index `25615106...`, appWidgetLayout-2 `0467a490...` 250 B,
  appWidgetLayout-3 `e21490fd...` 260 B). Baseline table counts match downloads baseline counts exactly
  (`evidence/known-good-baseline-table-counts.txt`): HistoryEntity=56, InclExclEntity=3, LyricsEntity=0,
  NamedQueueEntity=11, NamedQueueItemEntity=129, PlayCountEntity=52, PlayEventEntity=220, PlaylistEntity=2,
  QueueEntity=3, SongEntity=4, TrackPositionEntity=0, android_metadata=1, download_job=0, lyrics_status=0,
  room_master_table=1, song_appearance=0, song_playback_params=0, user_profile=0.
- Baseline prefs: 14,729 B SHA256 `04cabf5b1d6b3ad7fb7386a270ab07042c618f22b1f1bb6191dac2c969d69182`,
  204 keys, `setup_wizard_completed = true`, `downloads_wifi_only = true`,
  `downloads_notice_shown = ABSENT`, `lyrics_translation_favorite_languages = ABSENT`,
  `downloads_paused = ABSENT`, `active_named_queue_id = d33148b5-3fd8-4745-b7eb-9e60f7aa3116`
  (`evidence/known-good-baseline-prefs-summary.txt`).

## 4. Restore and verification (first boot session)

Restore method (while app force-stopped, `pidof` empty): push known-good tar to
`/data/local/tmp/recover-fw12c-baseline.tar`, `run-as com.ssilencce.debug rm -rf shared_prefs databases files`,
`run-as com.ssilencce.debug tar xf /data/local/tmp/recover-fw12c-baseline.tar`, remove pushed tar.

| Check | Result | Evidence |
|---|---|---|
| Pre-SQLite raw device tar (`shared_prefs`+`databases`+`files`) | 1,176,064 B, SHA256 **`43b89b5c62775f7cf8674fb4ced091aeb0150383b056931726bc29b62911d1ab`** = exact original tar SHA; normalized tree 35/35 lines equal; **29/29 raw file hashes match** (run-as sha256sum, no SQLite) | `restored-pre-sqlite-app-data.tar`, `restored-pre-sqlite-tree.txt`, `restored-pre-sqlite-tree-cmp.txt`, `restored-pre-sqlite-device-file-hashes.txt` |
| Absent files check | `files/download_review_snapshot.json`, `files/lyrics_translations` absent | `restored-pre-sqlite-absent-check.txt` |
| On-device SQLite logical dump | 62,156 B, SHA256 **`d2feee01511a3e60fe73a6c90d2e2891c1eaf1e8d530b5f665fd9ca4ec0e82e7`** = original downloads baseline dump exactly | `restored-full-dump.sql`, `phase2-summary.txt` |
| All 18 table counts | Exact match to original downloads baseline counts (56/11/129/2/4/52/220/3/3...) | `restored-table-counts.txt`, `phase2-summary.txt` |
| Ordered rows (all tables, rowid order) | File SHA256 **`23144e80e55e8b8516bb09322c229a54a4105270e5314881f0c05b8af182b665`** = baseline copy; 43,257 B, 18 tables | `restored-ordered-rows.txt`, `known-good-baseline-ordered-rows.txt` |
| Independent canonical logical dump | SHA256 `f5093b6f75224d8899452512a8a3e29b60605c94e9f2d208bbfcf06ddf09946e` restored = baseline | `phase2-log.txt` |
| Key ordered tables/queues/playlists/stats (same device sqlite3 binary, restored vs baseline copy in `/data/local/tmp`) | **169/169 lines match**; SHA256 `1f3b0c9a4f9a5d46ecc17758e56b3ef5758f57fd3b77965bc665240063851d98` both | `restored-key-tables-device.txt`, `baseline-key-tables-ondevice.txt` |
| Baseline copy `.dump` via device sqlite3 | `d2feee...` matches original downloads dump | `baseline-copy-ondevice-full-dump.sql` |
| Prefs/playback/index | prefs `04cabf5b...` (14,729 B, 204 keys, setup complete); playback_state `9a1e15ff...`; extra_tags_index `25615106...`; layouts `0467a490...`/`e21490fd...` all match | `restored-prefs-summary.txt`, `phase2-summary.txt` |
| External MediaStore/fixtures | **58 audio rows**, 0 own/pipeline QA fixtures, no forbidden output dir, Music listing matches pre-restore | `restored-mediastore-audio.txt`, `restored-music-ls.txt`, `restored-music-qa-ls.txt` |
| Post-SQLite raw re-extract | Device tar SHA again **`43b89b5c...`** exact; tree 35/35 match; 29/29 raw file hashes match; `adb shell sync` exit 0 | `restored-final-app-data.tar`, `restored-final-tree-cmp.txt`, `restored-final-device-file-hashes.txt` |

Recovered ordered data visible in `restored-key-tables-device.txt` / `restored-full-dump.sql`:
- 11 named queues: `Rock`, `Alpha Album`, `Q5 Sync`, `Music`, `All songs`, `Beta Album`, `Favorites`,
  `Sub Two`, `Search: Rock`, `Q5 Album 01`, `Long Album`; 129 ordered `NamedQueueItemEntity` rows.
- 2 playlists: `Favorites`, `Q5 Sync`; 4 `SongEntity` rows; 3 `InclExclEntity`; 3 `QueueEntity` rows.
- 56 `HistoryEntity` rows, 52 `PlayCountEntity` rows, 220 `PlayEventEntity` rows, 1 `android_metadata`
  row, 1 `room_master_table` row; all other tables 0.
- Prefs: 204 keys, setup complete, active queue `d33148b5-3fd8-4745-b7eb-9e60f7aa3116`.

## 5. Cold restart persistence proof

- **Pre-stop:** forced app stopped (`pidof` empty), explicit guest `sync` (two calls, exit 0), then
  own helper `mcp-emulator.ps1 stop -KillEmulator` printed `Emulator stopped` at 19:46:12; qcow2 mtime
  advanced to 19:46:12.446. Processes took ~21 s to finish shutting down; my stop script's 12 s grace
  was shorter, so it issued an explicit `adb -s emulator-5554 emu kill` at 19:46:27 which harmlessly
  failed (`could not connect to TCP port 5554 ... actively refused` - port already closed); no hard
  kill was used and all emulator/qemu processes exited at 19:46:33. `adb devices` empty.
  (`stop-pre-coldboot-log.txt`, `stop-pre-coldboot-summary.txt`, `post-stop` snapshots.)
- **Fresh cold start:** 19:47:15 via own helper copy with identical persistent AVD/default GPU/
  `-no-audio`; adb online 19:47:36; `boot_completed=1` 19:47:51; helper exited 19:47:57; emulator/qemu
  argv and AVD identity re-verified. Helper stderr shows MCP trampoline activity class missing (MCP
  package not installed in this AVD; unrelated, helper still launches emulator). App `pidof` was empty
  before force-stop; mute verified `Muted: true`, speaker 0 after boot; app kept force-stopped
  (`coldboot-start-log.txt`, `coldboot-start-summary.txt`, `identity-phase3.txt`).
- **Postcold verification before any restore or SQLite read** (`phase3-summary.txt`,
  `postcold-raw-app-data.tar`, `postcold-raw-tree-cmp.txt`, `postcold-ordered-rows.txt`,
  `postcold-full-dump.sql`):
  - Raw device tar SHA `0a3c3cac3e425475049a000fbf3f8f9efa010ff2654aa99b5c8af12b80d9b4a9` differs from
    baseline in **only one file**: `databases/music_database.db-shm` 32,768 B SHA `cd43ce51b2fc0189...`
    vs baseline `9cc03676...`. All 28/29 other raw files are byte-identical, including
    `music_database.db` `0f9bb0f6...`, `music_database.db-wal` `c17ad9c6...`, prefs `04cabf5b...`,
    `playback_state.xml` `9a1e15ff...`, `extra_tags_index.json` `25615106...`, all datastore files and
    crash logs. (SHM is SQLite's transient WAL-index shared-memory file; the actual DB, WAL and user
    data are identical.)
  - Prefs probes intact: 204 keys, `setup_wizard_completed=true`, `downloads_wifi_only=true`, active
    queue id `d33148b5-...`; prefs raw SHA matches baseline.
  - Logical DB survived: raw copy ordered rows SHA **`23144e80...`** = baseline; canonical dump
    `f5093b6f...` = baseline; copy table counts match; on-device `.dump` SHA **`d2feee01...`** =
    original downloads baseline (62,156 B); on-device table counts match; same-binary key ordered
    tables 169/169 lines match (`postcold-key-tables-device.txt` SHA `1f3b0c9a...` =
    `postcold-baseline-key-tables-ondevice.txt`).
  - MediaStore **58** audio rows, 0 own/pipeline fixtures; `/storage/emulated/0/Music` listing byte-equal
    to phase 2; app top-level/cache listings show only cache-scope artifacts touched at boot (0-byte
    `cache/music_database.db.lck` timestamp 19:48; cache is outside the baseline tar scope).
- **Final re-restore after verification:** app force-stopped (`pidof` empty); exact full approved tar
  extracted again over `shared_prefs`/`databases`/`files`; raw verification WITHOUT SQLite: normalized
  tree 35/35 match, device tar SHA **`43b89b5c62775f7cf8674fb4ced091aeb0150383b056931726bc29b62911d1ab`**
  (identical to approved tar), **29/29 raw file hashes match**; `adb shell sync` exit 0; `pidof` empty;
  mute true (`postcold-final-app-data.tar`, `postcold-final-tree-cmp.txt`,
  `postcold-final-device-file-hashes.txt`, `phase3-summary.txt`).
- **Final graceful stop:** 19:49:16 guest sync + force-stop + own helper `-KillEmulator`; this time
  60 s grace waited for natural exit (`helper stop completed and emulator/qemu processes exited`);
  no fallback needed; all processes exited by 19:49:37; `adb devices` empty; qcow2 mtime advanced to
  19:49:16.553; audio mute state recorded before stop (`Muted: true`, speaker 0)
  (`stop-final-log.txt`, `stop-final-summary.txt`, `processes-after-stop-final.txt`,
  `stop-final-adb-devices.txt`). Emulator is stopped and final data state equals the approved tar.
- Boot-derived ephemeral changes documented honestly: only `databases/music_database.db-shm` raw
  difference at postcold check, plus cache-scope `cache/music_database.db.lck` 0-byte write and
  cache/directory timestamps; no user/entity data changed, and the final re-extract restored the
  approved snapshot raw-exact.

## 6. Constraints, limitations and decisions

- QA-only data recovery; no source fixes, no functional feature QA, no APK rebuild, no reinstall/
  uninstall/clear/downgrade, no tests/versions/README/metadata/contributor edits, no commits/history
  changes.
- No physical device; only emulator `ssilencce-mcp`. No files were written under
  `C:/Users/geode/Documents/Música` or main repository. Protected ids `___5em4BNjg` / `H5eOMgssfbU`
  were never downloaded, enqueued or referenced in data.
- Snapshot scope is exactly the approved tar's `shared_prefs`, `databases`, `files`; other app dirs
  (`cache`, `no_backup`, `code_cache`) were untouched except boot-derived cache artifacts noted above.
- `mcp-emulator.ps1` start's MCP trampoline component was not present (`Activity class ... does not
  exist`); it did not affect emulator launch or data recovery. MCP was not used for device actions;
  direct adb through own scripts was used.
- The earlier anomalous data-loss root cause was not investigated (per brief, no broad investigation
  or speculative app fix). The reset empty state was preserved in `anomalous-current-app-data.tar` for
  undo before the authorized known-good restore.

## 7. Evidence index (`runtime/verify/results/run12-fw12c/recovery/`)

- `tools/`: `mcp-emulator.ps1` (own copy), `common.ps1`, `dbproof.py`, `prefsproof.py`,
  `01-start-capture.ps1`, `02-restore-verify.ps1`, `start-silent.ps1`, `03-coldboot-verify.ps1`,
  `stop-graceful.ps1`.
- `sources/`: `known-good-baseline-app-data.tar`, `original-downloads-baseline-full-dump.sql`,
  `original-downloads-baseline-table-counts.txt`, `original-downloads-postqa-final-exact-restore-log.txt`,
  `original-downloads-postqa-final-exact-restore-summary.txt`,
  `original-downloads-postqa-final-tree-baseline.txt`.
- `evidence/` highlights: `identity-phase1.txt`, `identity-postcold.txt`, `identity-phase3.txt`,
  `host-avd-phase1.txt`, `host-avd-phase3.txt`, `processes-*-running.txt`,
  `provenance-downloads-source-hashes.txt`, `known-good-baseline-*`, `anomalous-current-*`,
  `phase1-summary.txt`, `phase2-summary.txt`, `phase3-summary.txt`, `restored-*`, `postcold-*`,
  `stop-*-summary.txt`, `stop-*-log.txt`, `audio-mute-*.txt`, `processes-after-stop-*.txt`,
  `stop-final-adb-devices.txt`.
