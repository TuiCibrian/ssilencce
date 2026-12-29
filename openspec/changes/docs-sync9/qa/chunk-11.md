# QA chunk 11 — Queue order across relaunch/next-queue + backup/restore

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-11\`.

## Preconditions

Three or more saved queues; a run-8 backup archive (read-only reference) is available for restore
testing; a disposable current backup can be created.

## Cases

1. **Manual order across relaunch.** Reorder queues A/B/C to C/A/B; force-stop and relaunch the app
   (do not clear data). **Expected:** manager, queue browser and chain still show C/A/B; no queue ids,
   content or resume positions changed.
2. **Next-queue chain.** From the active queue set the queue-end behavior to Jump to next queue (or
   invoke the manager's Next), then let a test song end. **Expected:** the next queue follows the
   manual order (C → A → B), resumes its saved position, and wraps per the option; a single queue
   restarts in place.
3. **Named-queue backup.** Create a manual backup including Queues; inspect the archive entry (or
   restore on a clean install). **Expected:** each entry has the optional order index; restoring
   appends ids in that order; names/resume counters round-trip.
4. **Run-8 archive restore.** Restore Queues from the read-only run-8 archive (no order index).
   **Expected:** entries restore in archive order without error; no crash/migration; new queue
   order can be edited afterwards.
5. **Restore cancel.** Start a restore and press CANCEL/back before confirming. **Expected:** no
   data is imported, current queues/settings remain, no partial write or crash.

## Result

`notes.md` case table + archive entry listing + evidence; FAIL IDs `R9-11-<n>`.
