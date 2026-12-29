# Risk QA 02 — Named-queue backup and restore

Fresh opencode session. Run only this chunk. No case has been run by the planning worker.

## Mandatory environment

- Target only the `ssilencce-mcp` AVD; one QA session at a time. Confirm no other QA session owns
  the AVD; if it is busy, stop and report.
- Start/stop only through
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1 start`
  / `stop -KillEmulator` (invocation only). Require `-no-audio` and the default GPU, no
  `-no-window`/swiftshader/angle. Never edit the launcher. Reuse a running `ssilencce-mcp` after
  the identity check.
- Never touch another AVD, the physical POCO, or PC audio.
- Before playback and after every app/emulator relaunch:
  `C:\Users\geode\AppData\Local\Android\Sdk\platform-tools\adb.exe -s <serial> shell cmd audio set-volume 3 0`
  and `... shell cmd audio adj-mute 3`. Verify `STREAM_MUSIC` muted/0. Playback is verified only by
  `dumpsys media_session`/UI, never by listening.
- Evidence root:
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\runtime\verify\results\run9\risk-02\`.
- QA is evidence-only: no app/source/config/test edits, no Gradle builds, no history changes.
  Temporary probes/scripts/ZIP rewrites belong only in the evidence folder. No test configurations.
- If the same interaction fails three times, stop and report; do not loop.

Record the installed integrated run-9 build (APK SHA-256, package `com.ssilencce.debug`, version)
and the AVD/serial at start. Do not install another build.

This chunk tests **only the Queues content type**. Do not restore or validate unrelated media,
lyrics, playlists, statistics or profile content. A normal backup may contain those entries; the
restore selection must be Queues only.

## Preconditions

- At least three saved queues exist with known names/IDs and at least one song each. If needed,
  create disposable `R9Risk` queues through the app and record them. Do not edit the database or
  preferences by hand.
- Record the baseline profile name and playlist count (UI) so an unrelated restore would be
  visible.
- Record the current `named_queue_order`, `play_again_repeats` and the queue manager order.
- The app is muted; no playback is required for the backup cases.

## Cases

### 1. Current backup roundtrip preserves manual queue order and valid queue IDs — PASS/FAIL

1. Set a deliberate non-creation manual order, for example **B, C, A**, in the queue manager.
   Record the visible order and `named_queue_order`.
2. Settings → Advanced → **Backup app data** → save `R9-current-<timestamp>.bmgbak` (SAF).
   Pull the archive to the evidence folder and record its SHA-256.
3. Inspect `queues/named_queues.json` (ZIP entry) with PowerShell:
   - three entries, unique non-blank `id` values;
   - names and `mediaIds` match the manager/browse screens;
   - `orderIndex` is present and follows the manual order (0 = B, 1 = C, 2 = A);
   - the `playAgain` field is present (it may be empty).
4. Delete all saved queues through the manager (record each deletion). Confirm the manager is empty
   and `named_queue_order` is empty/contains no live IDs.
5. Settings → **Restore backup** → choose the archive → select **only Queues** → restore.
6. Capture the restore summary, manager order, prefs and the browse screen of each queue.

Expected: all three queues are restored with the same names, IDs and media IDs; no duplicates and
no blank/invalid IDs; the manager and `named_queue_order` show the manual order **B, C, A** from
the `orderIndex` values, not creation/LRU order. The profile name and playlist count are unchanged
because only Queues was selected.

### 2. Run-8 backup compatibility, sensible legacy ordering, no data loss — PASS/FAIL

1. Obtain a run-8-format archive:
   - **Preferred:** a genuine run-8 `.bmgbak` already present in run-8 evidence or the AVD's
     Downloads. Record its path and SHA-256.
   - **If none exists:** copy the case-1 archive to
     `legacy-run8.bmgbak` in the evidence folder and rewrite **only the copy's**
     `queues/named_queues.json` by removing every `orderIndex` field. Run-8's
     `NamedQueueBackupEntry` has no `orderIndex` (see
     `_integration8/.../BackupEntryModels.kt`); `playAgain` stays. Record the before/after SHA-256
     and the exact rewrite command. This is a deterministic run-8-schema fixture, not an edit to
     app data.
2. Record the legacy archive's queue entries (IDs, names, mediaIds and Play again maps).
3. Delete all saved queues, then restore **only Queues** from the legacy archive.
4. Capture the manager order, prefs, restore summary and each restored queue's browse screen.

Expected: no crash; every queue in the legacy archive is restored with the same names, IDs and
media IDs and no queue is dropped; any stored `playAgain` maps are preserved. The legacy archive
has no `orderIndex`, so it restores in **archive order** (a sensible deterministic order), not
creation time, LRU or a shuffled order. `named_queue_order` contains the restored IDs in that
order. Missing library media IDs may make a song unplayable, but the queue entry/media ID must not
be dropped. No unrelated content is restored.

### 3. Scheduled Play again counters survive the queue backup roundtrip — PASS/FAIL

1. On a restored queue, schedule **Play again** twice on one known song (row overflow → Play again
   twice). Confirm `play_again_repeats` contains `queueId → mediaId → 2` and the row indication
   shows the pending count.
2. Create a fresh backup `R9-counters-<timestamp>.bmgbak`, pull it and inspect
   `queues/named_queues.json`: that queue's `playAgain` map must contain the media ID with value 2.
3. Delete all saved queues, then restore **only Queues** from that archive.
4. Read `play_again_repeats` from prefs and open the restored queue's browse/queue view.

Expected: the counter is restored as `2` for the same queue ID and media ID; the row indication is
present; no counter is attached to another queue/song; no unrelated content is restored. This is
the existing per-queue backup field; if it is absent, record a finding instead of re-scheduling by
hand.

## Result and handoff

Write `notes.md` under the evidence folder with build/serial/mute data, the ZIP entry listing,
the relevant JSON excerpts (IDs/orderIndex/mediaIds/playAgain), the archive SHA-256 values, a case
table with PASS/FAIL and evidence filenames, and any finding IDs `R9-R2-<case>`. A failure stops
this chunk: report it, do not start `risk-03`. Fixer → compile re-gate → failed-only retest in a
fresh session.

Do not rewrite `QA_STATE.md`. Clean up disposable archives/queues only if the coordinator asks;
record what remains. Leave the AVD running and silent.
