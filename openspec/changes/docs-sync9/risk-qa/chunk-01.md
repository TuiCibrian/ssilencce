# Risk QA 01 — Queues and playback

Fresh opencode session. Run only this chunk. This is an assignment, not a record: no case has
been run by the planning worker.

## Mandatory environment

- Target only the `ssilencce-mcp` AVD; one QA session at a time. Confirm the previous `qa9-c02`
  session has ended/closed and no other QA session owns the AVD. If the AVD is busy, stop and
  report; do not share it.
- Start/stop only through
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1 start`
  / `stop -KillEmulator` (invocation only). Require `-no-audio` and the default GPU, no
  `-no-window`/swiftshader/angle. Never edit the launcher. Reuse a running `ssilencce-mcp` after
  the identity check.
- Never touch another AVD, the physical POCO, or PC audio.
- Before playback and after every app/emulator relaunch:
  `C:\Users\geode\AppData\Local\Android\Sdk\platform-tools\adb.exe -s <serial> shell cmd audio set-volume 3 0`
  and `... shell cmd audio adj-mute 3`. Verify `STREAM_MUSIC` is muted with volume `0` in
  `dumpsys audio`; verify playback only through `dumpsys media_session`/UI, never by listening.
- Evidence root:
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\runtime\verify\results\run9\risk-01\`.
- QA is evidence-only: no app/source/config/test edits, no Gradle builds, no history changes.
  Temporary scripts/dumps belong only in the evidence folder. Do not add test configurations.
- If the same interaction fails three times, stop and report; do not loop.

Record the installed integrated run-9 build (APK SHA-256, package `com.ssilencce.debug`, version)
and the AVD/serial at start. Do not install another build.

## Preconditions

- At least three saved queues exist (call them **A**, **B**, **C**, in the current manual order)
  with at least two songs each. If the emulator does not have them, create disposable queues from
  existing library sources through the app and record how; do not edit the database or preferences
  by hand.
- Playback is muted and a known song in queue A is current. Record:
  `active_named_queue_id`, `named_queue_order`, `play_again_repeats` from
  `run-as com.ssilencce.debug cat shared_prefs/com.ssilencce.debug_preferences.xml`, plus the
  `dumpsys media_session` state/position and the queue size.
- Queue-end mode and resume-next-queue are known; record them. Do not change them for cases 1–3.
- No Play again counters are pending before case 5.

## Cases

### 1. A non-active queue opens without switching playback — PASS/FAIL

1. With A active and song X playing, open the queue manager (Queue screen header / Queues list)
   and tap **B** (a non-active saved queue). A non-active row opens the read-only browse screen.
2. Do not tap any song. Wait 2–3 seconds.
3. Capture prefs, `dumpsys media_session` (state, position, queue size) and the browse UI dump.

Expected: the browse screen shows B's name, its song count and the hint
"Playback stays on the current queue until you tap a song." The active queue ID is still A, the
current media item is still X, the playback state/position are unchanged (normal progress is fine),
and B's rows are listed. No queue switch, no "Queue loaded" toast, no new named queue.

### 2. A song tap switches through the named-queue path — PASS/FAIL

1. Stay on the read-only B screen. Tap a known row at index `k` (record the title and `k`).
2. Wait for playback to start and capture prefs, `dumpsys media_session` and the queue screen.

Expected: `active_named_queue_id` is now B; the live timeline size equals B's item count and its
order matches B's saved media order; the current item is B's row `k` (started at the beginning);
playback is playing (unless a pre-existing setting deliberately starts paused — record it). The
queue screen title is B and does not say "Recovered queue" or an unnamed source. A remains saved
and unchanged. The atomic named-queue switch is the only path used.

### 3. Manual drag order persists after restart — PASS/FAIL

1. In the queue manager, drag the rows into a deliberate non-creation order, for example
   **B, C, A** (use the drag handle; wait until the UI settles).
2. Record the visible order and the `named_queue_order` JSON preference.
3. Force-stop the app, relaunch it, and re-apply the silence commands. Open the queue manager
   again.

Expected: the manager still shows **B, C, A**; `named_queue_order` contains exactly those queue
IDs in that order; no queue is duplicated or lost; queue names/contents are unchanged. The order is
read from preferences, not re-sorted by creation/LRU time.

### 4. NamedQueueChainPolicy and queue-end follow the manual order — PASS/FAIL

Use the order persisted in case 3.

1. Make B active (tap B; if it is already active, tap its last row in browse). Open the queue
   manager and use **Next**: expected the active queue becomes C. Use **Next** again: expected A.
   Use **Previous**: expected C. Record the active ID and queue title after each tap.
2. For the natural queue-end path, make B active at its **last row**. Set:
   - queue end = **Jump to next queue**;
   - "Resume the next queue from its last position" = **off**;
   - song end = normal **Play next song** (not Repeat/Stop).
3. Seek near the end of B's last song (for example the last 3 seconds) and let it end naturally;
   do not press next, stop or pause. Wait for the automatic transition and capture prefs/UI.

Expected: the manual Next/Previous buttons follow **B → C → A** (and previous back to C). At the
natural end of B, the active queue becomes **C** (the next queue in the manual order), not A or an
unsaved queue, and C starts at its first row because resume-next-queue is off. No wrap setting is
needed because B is not the last queue in the test order.

### 5. Play again counters consume at a natural row end; explicit stop is the negative control — PASS/FAIL

1. With B or C active and queue-end set to **Jump to next queue**, schedule **Play again** once on
   the **last row** of the active queue (row overflow → Play again). Confirm the counter is `1` in
   `play_again_repeats` and the row shows the scheduled-repeat indication.
2. Seek to the last few seconds of that row and let it end naturally (no next/stop/pause).
   Capture prefs and `dumpsys media_session` before and after.

Expected: the same row replays from the beginning (position resets, active queue unchanged, no jump
to the next queue) and the counter becomes `0`/the row indication disappears. This proves the
queue-end replay path consumes the counter before the queue-end jump.

3. Negative control: schedule **Play again** once on the same last row again. Arm **Pause after
   this song** for that row (row menu or player overflow), so an explicit stop position is set.
   Seek near the end and let it end. Capture prefs/state.

Expected: playback pauses/stops at the end instead of replaying, the counter **remains `1`**, and
no queue jump occurs. Explicit stop wins over the scheduled repeat. Clear the counter and disarm
the stop-after state after the case.

## Result and handoff

Write `notes.md` under the evidence folder with the required build/serial/mute data, a case table
with PASS/FAIL and evidence filenames, the exact queue IDs/order and counter JSON used, and any
finding IDs `R9-R1-<case>`. A failure stops this chunk: report it, do not start `risk-02`. A fixer
fixes it, the coordinator re-gates, and a fresh session retests only the failed case.

Cleanup: restore the queue-end mode/resume setting you changed, clear scheduled counters and any
disposable queues you created, and leave the AVD running and silent. Do not stop it; only the final
risk chunk stops the AVD.
