# queue-persist-fw12e progress

- Lease: GRANTED during measurement (sole silent `ssilencce-mcp`, default GPU/`-no-audio`, stream 3 volume 0 + muted);
  released at `.orchestra/DEVICE_RELEASED` `2026-12-20T13:50:44.3770018-08:00` after exact baseline restore, guest sync
  and graceful emulator/qemu exit. This continuation made no device/adb/emulator or source changes.
- Baseline captured BEFORE mutation with app force-stopped: `runtime/verify/results/run12-fw12e/queue-persist/baseline/app-data.tar`
  (SHA256 `1c1f31ed...`, 1,287,168 B; 11 named queues, 129 items, 2 playlists, 56 history, 52 play counts, 220 events,
  QueueEntity 3 rows, 58 MediaStore audio rows, setup complete, active `Sub Two` rows `[138,348,337]`, resume index 2,
  position 95000 ms).
- Pre-fix measurement reproduced the 500 ms debounce loss: drag + 900 ms wait persisted `[348,337,138]`
  (`after-drag1.txt`), while fast force-stop + cold relaunch restored old `[138,348,337]` index 2
  (`prefix-drag-forcestop-relaunch.txt`).
- Fixed source retained in 4 files: immediate next-main-loop-turn coalesced commit (no timer/per-frame write), serialized
  application-owned Room transaction + `SharedPreferences.commit` writer with `runOrdered` active-queue barrier,
  authoritative active-named-queue restore with `queue_id`-scoped shuffle state/order and stale-binding cleanup, durable
  barriers for `MOVE_QUEUE_BLOCK`/special shuffle and named-queue switch.
- Fixed measurement APK built via shared gate (`x86_64` SHA256 `26FE362355099B6C35D85562FEED5E64750F5BD87316B23F31F1532B86C3014E`),
  installed `-r` over populated baseline. Verified registered drag + force-stop persisted `[337,138,348]`/resume 0 and
  cold relaunch restored same order/current (`fix11`, `fix12`); Play next (`fix13`) and shuffle on/off (`fix15`, `fix16`)
  also survived force-stop + relaunch. Earlier fixed drag/wait runs `fix3`/`fix4` persisted `[348,337,138]`/resume 1.
  Temporary instrumentation absent from final source.
- Exact baseline restored immediately after measurements and verified: `post-restore-check-final` raw file hashes + tree
  exact, ordered rows/logical dump SHA256 exact (`c9d0245e...` / `85a97713...`), all 18 table counts match (11 queues/
  129 items etc.), MediaStore 58, baseline archive hash unchanged. Only `settings-global.txt` `Phenotype_boot_count`
  117->118 differs (system boot counter); `audio-dumpsys.txt` dynamic log differs as expected. Guest `sync` done;
  emulator/qemu gracefully stopped and exited; lease released.
- Final verification: touched Kotlin `scripts/ktlint.ps1 check` exit 0 (2026-12-20T13:55); shared 3-flavor gate log
  (`...\ssilencce-orchestra\logs\queue-persist-fw12e.log`, mtime 13:51:33 newer than newest source 13:50:53) executed
  `compileGithubDebugKotlin`, `compileFdroidDebugKotlin`, `compilePlaystoreDebugKotlin`, `BUILD SUCCESSFUL in 26s`, no
  errors; focused diff review vs `PATCH_BASE` complete (only 4 source files + own openspec/evidence; no debug code/
  unrelated edits/blocking defects); per fw12e build-policy override, shared `build-gate.ps1` now runs `gradlew --stop`
  under its single global slot, so no separate manual `--stop` or rebuild was run and existing green evidence was reused;
  docs written, STATUS DONE.
