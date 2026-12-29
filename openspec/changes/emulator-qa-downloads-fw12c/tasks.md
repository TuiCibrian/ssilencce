# tasks — emulator-qa-downloads-fw12c

- [x] Start fresh silent ssilencce-mcp (default GPU, `-no-audio`) through own `tools/mcp-emulator.ps1`; mute stream 3 (volume 0 + adj-mute)
- [x] Verify DebugApk SHA256 matches kit manifest (local + device `base.apk`)
- [x] Capture complete baseline while app stopped (app-data tar, DB/WAL/SHM, prefs, playback state, extra tags index, logical dump, table counts, listings, MediaStore, package, audio, settings)
- [x] Case 1: youtu.be share URL with leading-underscore id resolves metadata in pre-enqueue editable form; never enqueued
- [x] Case 2: watch URL with `list` + `start_radio` resolves metadata in pre-enqueue editable form; never enqueued
- [x] Case 3: Back returns to Downloads home; snapshot cleared; force-stop/relaunch + reopen Downloads stays on home
- [x] Case 4: safe unrelated job fails offline, queue shows short reason/Copy details/Retry; clipboard diagnostics verified; retry + cancel behavior verified; no output file
- [x] Case 5: two own `.mp3+.lrc` fixtures; per-song target language persists across switching and relaunch; picker favorites and Settings > Lyrics sheet add/remove/reorder persist across relaunch
- [x] Remove own fixtures + rescan (MediaStore back to 58 rows); restore exact baseline app data and verify hashes/tree/logical dump
- [x] Stop emulator with `-KillEmulator`; verify no device/process remains
- [x] Write QA_REPORT.md, DOCS_DELTA.md, STATUS (DONE)
