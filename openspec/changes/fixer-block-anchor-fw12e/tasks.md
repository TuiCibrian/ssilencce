# Tasks — fixer-block-anchor-fw12e

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, brief, `qa-artifacts/fw12e/qa-queue-fw12e.{json,md}` and
      retained raw `analysis-c1-block2-top.json`/state evidence; confirm FAIL details and first-frame
      anchor success.
- [x] Inspect current queue drag/compaction source (`QueueScreen.kt`, `QueueReorderDrag.kt`) and the
      inherited `fixer-drag-fw12e1` changes; identify actual root cause of the block bounce
      (`animateItem` placement lag double-compensating the anchor `graphicsLayer`).
- [x] Create `openspec/changes/fixer-block-anchor-fw12e/` proposal/tasks.
- [x] Implement minimal anchor fix: skip `animateItem` placement animation on block-dragged selected
      rows while `blockDragActive` (their anchor-compensation `graphicsLayer` already positions them).
- [x] Format + check touched Kotlin (`scripts/ktlint.ps1 format`/`check`, exit 0).
- [x] Shared one-slot gates for all three flavor Kotlin compiles green (combined gate, playstore OOM
      retry, final combined 3-flavor + assemble gate exit 0; gate handled internal daemon stop).
- [x] Build own measurement APK v1 (`assembleGithubDebug` via shared gate; x86_64 sha256
      `29212e1847b215bf8af1757ada947807c2bda0615fe1a3410333ff47b9d9ac3d`).
- [x] Device lease (ssilencce-mcp only, silent): captured complete populated baseline before any
      mutation and verified expected population (11 named queues/129 items/2 playlists/56 history/
      52 playcounts/220 events/58 MediaStore tracks/setup complete; tar `7960f2e0...`, ordered rows
      `619301da...`, logical dump `a9a3c2ca...`). Installed own APK with `-r` and verified device
      base.apk hash; audio stream 3 volume 0 + muted before/after every launch.
- [x] Measurement (1) true-block top `c1-block-top` (v1 APK): verified `2 selected` (state-pre),
      anchor handle (50,482), pointer y=496; first compact y=496.5, 43 compact frames all y=496.5
      (range 0.0 px), 0 missing frames -> PASS.
- [x] Measurement (2) true-block middle `c1-block-middle` (v1 APK): positively verified `2 selected`
      at top after scrolling (`QA M4A` + `QA FLAC`), anchor handle (50,764), pointer y=778; 46
      compact-window frames all y=775.0 (range 0.0 px; static -3.0 px glyph-template offset), 0
      missing -> anchor stable PASS. First Q5-title capture archived under `evidence/first-middle-q5/`.
- [x] Measurement (3) true-block bottom `c1-block-bottom` (v1 APK): positively verified `2 selected`
      at top (`Sunset` + `Sunrise`), anchor handle (50,726), pointer y=740; 45-frame compact window
      all y=736.0 (range 0.0 px; static -4.0 px glyph offset); one frame scored 0.844 at the same
      y=736.0 (detector confidence dip) -> anchor stable PASS.
- [x] Measurement (5) single-row regression control `c1-single-top` (v1 APK): 45 compact frames
      y=296.0 / err 0.0 px, 0 missing, DB unchanged -> PASS.
- [x] Measurement (4) block drop/reveal/autoscroll: first two attempts archived
      (`first-drop-empty-target/`, `second-drop-cancelled/`). Found block-drop reveal resolved the
      stale pre-move index (no preview order for block drags); implemented bounded reveal wait
      (latest preview/display order/offset/bottom + originOrder snapshot up to 1200 ms).
- [x] Format + shared one-slot rebuild gate (3 compiles + assemble) BUILD SUCCESSFUL after unique
      reveal state names; rebuilt own measurement APK v2 x86_64 sha256
      `c0ab84f9a74d3fb755fb6a0d002bf07a64b59b75ca4c52e1bb7862039528d74c`; installed `-r`, device
      base.apk hash matched.
- [x] Measurement (4) on v2 APK `c1-block-drop`: positively verified `2 selected` at top
      (`Sub Two A` + `Rock Two` on the queue after the earlier bounded attempt); autoscroll during
      bottom-edge hold, then drop on compact row: block `[436,431]` moved 0 -> 16 exactly once,
      53 rows preserved, selection cleared, dropped rows revealed on screen at bounds
      `[154,106,254,138]`/`[154,217,245,249]` -> PASS; current track remapped index 4 -> 2 with
      position 11020 unchanged, active queue unchanged (`Music`).
- [x] Restored exact baseline tar (`shared_prefs`, `databases`, `files`), removed own device temp
      dirs; verified raw tar/re-extract hashes, tree, device+extracted+re-extract file hashes,
      ordered rows, logical dump, sqlite integrity ok, settings global/secure/system diffs NONE,
      MediaStore 58 IDs equal, music files equal, audio volume 3 = 0; guest `sync` exit 0; final
      after-cleanup tar equals baseline `7960f2e0...`.
- [x] Graceful own-helper `mcp-emulator.ps1 stop -KillEmulator` at 2026-12-21T09:00:37-08:00;
      actual emulator/qemu exit detected at 09:00:58-08:00 (21.1 s); `adb devices` empty; wrote
      `.orchestra/DEVICE_RELEASED`.
- [x] Focused self-review diff vs seeded tree: only `QueueScreen.kt` (+37/-7) and
      `QueueReorderDrag.kt` (+6) source changes plus new openspec change folder; no debug code,
      unused imports, versions, tests, strings, preferences, schema or maintained-doc edits.
- [x] Write `DOCS_DELTA.md`, `QA_REPORT.md`, `PROGRESS.md`, `tasks.md`, `STATUS`.
