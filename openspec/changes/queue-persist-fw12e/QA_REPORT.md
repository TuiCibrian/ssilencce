# QA_REPORT — queue-persist-fw12e

Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\queue-persist-fw12e`
Evidence: `runtime/verify/results/run12-fw12e/queue-persist/` (`baseline/`, `evidence/`, `tools/`).
Device: sole silent `ssilencce-mcp` emulator (default GPU, `-no-audio`), stream 3 volume 0 + muted; no PC audio changes.

## Data preservation (hard gate)

- Baseline before mutation (`baseline/app-data.tar`, 1,287,168 B, SHA256
  `1c1f31ed96fba51b811ae8d987ce5c569bd1c4e692e836288cffc959d8505ade`): 11 named queues, 129 named-queue items, 2
  playlists, 56 history rows, 52 play counts, 220 play events, 3 legacy `QueueEntity` rows, 4 `SongEntity` rows,
  58 MediaStore audio rows, setup complete; active `Sub Two` (`d33148b5-3fd8-4745-b7eb-9e60f7aa3116`) rows
  `[138,348,337]`, resume index 2, position 95000 ms. Ordered rows SHA256
  `c9d0245e1d4fe7ebdb6133c4a2d97d761710b403b0121624106637bea4a7268c`; logical dump SHA256
  `85a97713610d4db348d97a50027452c4b6b359c54adfacad4114ad8f802221f0`.
- After measurements the app was force-stopped and the exact baseline tar restored (remove + extract app data dirs, guest
  sync). Re-captured verification (`evidence/post-restore-check-final/`):
  - `app-data.tar` SHA256 equals baseline `1c1f31ed...`; `file-hashes.txt` and `tree-listing.txt` hashes equal baseline;
    `preferences.xml`, `playback_state.xml`, `media-session.txt`, `settings-secure.txt`, `settings-system.txt`,
    `audio-volume3.txt` (`AudioManager.getStreamVolume(3) -> 0`) and `mediastore-audio-count.txt` (58) hashes equal
    baseline.
  - `ordered-rows.txt` and `logical-dump.sql` SHA256 equal baseline (`c9d0245e...` / `85a97713...`); all 18 table
    counts match (`NamedQueueEntity=11`, `NamedQueueItemEntity=129`, `PlaylistEntity=2`, `HistoryEntity=56`,
    `PlayCountEntity=52`, `PlayEventEntity=220`, `QueueEntity=3`, `SongEntity=4`, etc.).
  - `settings-global.txt` differs from baseline only by `Phenotype_boot_count` `117 -> 118` (Android system boot counter,
    not app data; pre-test and post-restore captures are identical). `audio-dumpsys.txt` is a dynamic event log and
    differs as expected.
- Guest `sync` completed; app pid empty; emulator/qemu exited gracefully via helper `-KillEmulator`; release recorded in
  `.orchestra/DEVICE_RELEASED` at `2026-12-20T13:50:44.3770018-08:00` ("Exact baseline restored, guest sync complete,
  emulator/qemu exited gracefully; verified raw hashes + logical dumps exact").

## Source/build verification

- Retained source delta vs `PATCH_BASE` (`5e589e39...`) is only:
  `playback/PersistentStorage.kt`, `playback/PlaybackStateWriter.kt`, `playback/PlaybackService.kt`,
  `ui/screen/player/PlayerViewModel.kt` (no schema/version/test/string changes, no debug instrumentation).
- Root causes fixed: 500 ms debounced `saveState` cancelling/restarting saves; async prefs `apply` and unbarriered Room
  writes; separate named-queue/mirror DAO calls; restore reading legacy `QueueEntity` + unscoped global shuffle prefs;
  direct active named-queue writes racing the writer; explicit block-move/shuffle/switch commands replying before durable
  persistence. See `DOCS_DELTA.md` for exact root causes and actual behavior.
- Fixed measurement DebugApk built through shared gate (`:app:assembleGithubDebug`), `x86_64` SHA256
  `26FE362355099B6C35D85562FEED5E64750F5BD87316B23F31F1532B86C3014E` (`evidence/fixed-apk-sha256.txt`), installed
  `adb install -r` only over the populated baseline.
- Final shared 3-flavor gate log (`C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\queue-persist-fw12e.log`,
  mtime `2026-12-20T13:51:33`, newer than newest source `2026-12-20T13:50:53`): `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` executed, `BUILD SUCCESSFUL in 26s`, no `e:`/
  `FAILED` lines. `scripts/ktlint.ps1 check` on the four touched Kotlin files exited 0 (`2026-12-20T13:55`). Focused
  self-review of the 4-file delta against `PATCH_BASE` found no debug code, unused imports, unrelated edits or blocking
  defects. Per the fw12e build-policy override, the shared `build-gate.ps1` now performs `gradlew --stop` under its single
  global slot; no separate manual `--stop` or rebuild was run for cleanup and the existing green evidence was reused.

## Measurements (numeric, retained evidence)

Pre-fix (baseline active `Sub Two` rows `[138,348,337]`, resume index 2):

- Drag row 1 to end, wait: `evidence/after-drag1.txt` shows persisted rows `[348,337,138]`, `resume_index=1`,
  `last_index=1`, `position_in_track=20035`, legacy mirror `[348,337,138]` (reorder persisted after the wait).
- Same drag followed by fast `am force-stop` + cold relaunch: `evidence/prefix-drag-forcestop-relaunch.txt` shows
  restored rows `[138,348,337]`, `resume_index=2`, `last_index=2`, legacy mirror `[138,348,337]`, media_session active
  item id 2 (Beta Two): the visible reorder was lost.

Post-fix (fixed APK):

- Registered drag + wait: `evidence/fix3-after-drag-wait.txt` rows `[348,337,138]`, `resume_index=1`, `last_index=1`,
  legacy mirror same; `evidence/fix4-fs250-relaunch.txt` after force-stop + relaunch keeps rows `[348,337,138]`,
  `resume_index=1`, `last_index=1`.
- Registered drag + immediate `am force-stop` + cold relaunch: `evidence/fix11-postkill-before-relaunch.txt` (pid
  empty) has rows `[337,138,348]`, `resume_index=0`, `last_index=0`, `position_in_track=20035`, `queue_id`
  `d33148b5-3fd8-4745-b7eb-9e60f7aa3116`, legacy mirror `[337,138,348]`; `evidence/fix12-cold-relaunch.txt` (pid 8544)
  restores identical rows `[337,138,348]`, `resume_index=0`, `last_index=0`, `position_in_track=20035`, media_session
  active item id 0 (Beta Two). Before/after: pre-fix old order `[138,348,337]`/index 2 vs post-fix new order
  `[337,138,348]`/index 0.
- Play next + force-stop + relaunch: `evidence/fix13-playnext-postkill.txt` changes rows from `[337,138,348]` to
  `[337,348,138]`, `resume_index=0`, legacy mirror `[337,348,138]`.
- Shuffle on + force-stop + relaunch: `evidence/fix15-shuffle-on.txt` rows `[337,348,138]`, `resume_index=0`,
  `shuffle_enabled=1`, `shuffle_state=shuffle`, `shuffle_order` data `[0,2,1]`, scoped `queue_id`; relaunch
  `evidence/fix15-shuffle-relaunch.txt` keeps rows `[337,348,138]`, `resume_index=0`, shuffle flag/state and permutation
  data `[0,2,1]` (wrapper seed regenerated from `-3096634812117783997` to `-874018265216186138`).
- Shuffle off + force-stop: `evidence/fix16-shuffle-off-postkill.txt` (pid empty) has `shuffle_enabled=0`,
  `shuffle_state=off`, no `shuffle_order`, rows `[337,348,138]`, `resume_index=0`; relaunch screenshot
  `evidence/fix16-shuffle-off-relaunch.png` retained (no text snapshot).

## Limitations

- Earlier runs `fix2`/`postfix`/`fix5`/`fix6`/`fix8` left the baseline order unchanged (swipe/drag not registered or
  discarded); only `fix3`/`fix4`/`fix11`/`fix12`/`fix13`/`fix15`/`fix16` are counted as registered mutations.
- Full five close-path matrix and full action matrix were not measured in this worker: no retained device evidence for
  back-out, swipe from recents, close-from-notification X, `am kill` while backgrounded, or dedicated block-move/special
  shuffle commands (force-stop + cold relaunch, drag, Play next, shuffle on/off were measured). Deferred to final QA.
- Device lease is released; no further device measurements were performed.
