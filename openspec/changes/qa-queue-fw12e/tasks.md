# Tasks - qa-queue-fw12e

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `BRIEF.md`, `DEVICE_LEASE.md`, kit `QA_COMMON.md` and `apks.json`.
- [x] Verify supplied final DebugApk sha256 `419117fce...94ea4`; install `-r` only preserving data.
- [x] Verify sole `ssilencce-mcp` AVD (`emulator-5554`), default GPU, `-no-audio`; every adb call serial-targeted; mute policy honored.
- [x] Capture complete populated raw baseline (tar/30 files/tree) + ordered logical dump/counts + prefs + settings + MediaStore before mutation.
- [x] Case 1: drag pickup matrix (single handle/long-press active+shown non-active top/middle/bottom, block multi-select top with frame proof; drop/autoscroll/commit-once/reveal; zero-move; top clamp; cancel/queue-switch/selection reset). Block top transient +54 px overshoot found (FAIL); true block middle/bottom not separately proven (bounded attempt).
- [x] Case 2: playlist fixture detail taps from different active queue; exact shown rows, started index, Next/Previous; PASS.
- [x] Case 3: shown non-active saved queue (`shuffle_enabled=1`) row tap; stored order, no mixes/reorder flash, Next/Previous; PASS.
- [x] Case 4: smart playlist Favorites tap + Album Alpha list tap; consistent shown order/queue identity; PASS.
- [x] Case 5: playback transport, queues, playlists, profile stats smoke + logcat fatal/ANR check; PASS.
- [x] Restore exact baseline tar, verify raw/reextract/logical/prefs/settings/MediaStore equality; remove own fixtures/temp dirs; guest sync.
- [x] Graceful helper stop; confirm actual emulator/qemu exit after 21.1 s; write `.orchestra/DEVICE_RELEASED`.
- [x] Write QA_REPORT.md, QA_SUMMARY.json, PROGRESS.md, DOCS_DELTA.md, STATUS.
