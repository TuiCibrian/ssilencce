# Tasks - fixer-queue-scroll9

- [x] Read `.orchestra/BRIEF.md`, `.orchestra/AGENT_PROTOCOL.md`, `AGENTS.md` and the
  R9-F1-1 evidence; confirmed the seeded `QueueScreen` already captured the origin but
  restored it too early.
- [x] Trace the clear paths (X `onQueryChange("")` and `BackHandler` -> `updateQueueQuery("")`)
  and the shown-queue paths (`viewedQueueId`, `activeNamedQueueId`, selector).
- [x] Move the origin into `pendingSearchRestore` on clear.
- [x] Restore only after the unfiltered item count is laid out
  (`snapshotFlow { listState.layoutInfo.totalItemsCount }`).
- [x] Discard a pending restore when a new search starts.
- [x] Drop the origin/pending restore on shown-queue identity changes and on selector
  queue switches.
- [x] Compile gate `.orchestra/build-gate.ps1` -> `BUILD SUCCESSFUL`, exit 0.
- [x] Self-review `git diff` against `.orchestra/PATCH_BASE`: one source file, 34 insertions,
  4 deletions; no debug code, no unused import, no unrelated edit.

Not run (per assignment): emulator/device/adb operations, lint, assemble, tests.
