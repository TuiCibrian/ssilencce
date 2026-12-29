# QA chunk 10 — Queue, manager, browse without switching, song-tap switch

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-10\`.

## Preconditions

At least three named saved queues, one active and playing; each has several rows.

## Cases

1. **Queue screen.** Open the active queue; scroll to the last row, use locate, rename via header,
   drag one row, search. **Expected:** current row highlighted; last row clears chrome/search pill;
   one-commit drag; search filtering keeps playback indices; rename duplicate error is inline.
2. **Queues manager.** Open the Queues category/manager; drag a saved queue's row handle and drop.
   **Expected:** only that row moves; one commit on drop; order persists after leaving/reopening;
   48 dp drag handle; active queue and song keep playing.
3. **Browse without switching.** Tap a non-active saved queue. **Expected:** the read-only browser
   opens with name/count and the "playback stays on current queue" hint; the current song keeps
   playing in the old queue; Back returns to the manager; no playback command was sent.
4. **Song tap switches.** In that browser tap a row other than the first. **Expected:** the target
   queue becomes active and starts at the tapped saved index; title/binding/badges update; no
   duplicate queue is created; previous queue keeps its resume state.
5. **Active vs remove.** Tap the active queue row in the manager; then use the queue header X and
   cancel, then confirm. **Expected:** active row opens the live queue; X cancel keeps playback;
   confirm removes the active saved queue and loads the most recent remaining one paused (or
   stops/clears when it was the last).

## Result

`notes.md` case table + evidence; FAIL IDs `R9-10-<n>`.
