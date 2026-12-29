# DOCS_DELTA — qa-persist-fw12e (QA only; no maintained docs edited)

QA-only session. No changes to `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, `docs/CODE_MAP.md`, `AGENTS.md`,
`docs/agents/domain.md` or ADRs. No documentation edit is required for the QA itself.

## Results for subdirector

- All five qa-persist cases executed on final DebugApk
  `419117FCE53205E3D8DC6332E4A76414CD2F999CB79BCC57741345E692C94EA4` (GitHub debug):
  Case 1 PASS, Case 2 PASS, Case 3 PASS, Case 4 PASS, Case 5 PASS. No functional queue-persistence failure
  requiring a source fixer was found.
- Verified behavior: active named queue order (DB rows + legacy mirror), visible UI order (timeline or shuffle
  permutation), shuffle flags/state/permutation data, current song/index/position and media-session state persist
  across Back+relaunch, swipe recents/cold relaunch, notification Close X/relaunch, `am force-stop`/cold relaunch
  and `am kill` background process death/cold relaunch; corner actions drag, block drag, Play next, Remove from
  queue, shuffle on/off and special shuffle Most played all registered and persisted.

## Non-blocking observations / notes for docs or POCO checks (no source fix requested)

- On cold restore/relaunch the internal serialized shuffle wrapper `seed` is regenerated while the persisted
  permutation `data` array, visible order, current item/index/position and shuffle state are preserved
  (Case 2: seed -6020123841598401900→4226112462582090738; Case 5: -4415...→3556...→1855...).
- Special shuffle (Most played) reorders the active queue with the current item first and remaining rows
  weighted-random; paused playhead drifted +6 ms between pre-action and post-action snapshots (5216→5222 ms) then
  remained exact across `am force-stop`/cold relaunch.
- Recents swipe removed the task and killed the old app process; WorkManager `SystemJobService` immediately
  spawned a new empty process (no task/service/session/notification) before relaunch.
- `am kill` is only effective once no bound/running own service remains (first Case 5 attempt was a no-op while
  `SystemJobService` was bound; retry after services count 0 killed the process).
- Attempt-1 Case 3 confirmed baseline repeat queue-end policy (`repeat_queue_end=jump_to_next_queue`,
  `repeat_resume_next_queue=true`): playing a near-ended track through queue end switched active queue to the
  next saved queue (`Favorites`) and added one play event. Final Case 3 notification-X run was executed on active
  Sub Two after returning via queue selector -> Resume selected queue. Evidence for attempt 1 retained under
  `runtime/verify/results/run12-fw12e/qa-persist-fw12e-resume/evidence/attempt1-queue-end/`.
- Data restoration: original baseline raw byte-exact (`09905422...`, 1,325,568 B, 30 files/6 dirs), normalized
  manifest `fed98942...`, 30/30 on-device file hashes, ordered rows `154aab7d...`, full SQL dump `0b516b05...`,
  prefs `04cabf5b...` (204 keys, setup complete), 58 MediaStore rows; guest sync; emulator/qemu exited at
  2026-12-21 06:32:05.610; lease released in `.orchestra/DEVICE_RELEASED`. Proof:
  `runtime/verify/results/run12-fw12e/qa-persist-fw12e-resume/evidence/final-restoration-proof.md`.
