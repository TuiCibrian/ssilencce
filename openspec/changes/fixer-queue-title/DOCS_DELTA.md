# fixer-queue-title — docs delta

## Change

- `app/src/main/java/com/ssilencce/ui/screen/player/PlayerViewModel.kt`: in the existing
  lifecycle-bound `repeatPreferenceListener`, added one branch that mirrors
  `ACTIVE_NAMED_QUEUE_ID` writes into `_activeNamedQueueId`:

  ```kotlin
  if (key == ACTIVE_NAMED_QUEUE_ID) {
      _activeNamedQueueId.value = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
  }
  ```

  Reading with a `null` default also covers preference removal (`remove` / `putString(key, null)`),
  so the flow emits `null` when the authoritative binding is cleared. The listener was already
  registered in `init` and unregistered in `onCleared`; registration, lifecycle and threading are
  unchanged. No new event, command, polling loop or ViewModel recreation is involved.
  `StateFlow` drops the equal-value writes produced by ViewModel-initiated actions.

## Impact

- Service-driven queue-end chains (and any other same-process write of `ACTIVE_NAMED_QUEUE_ID`)
  now update the already-visible QueueScreen title, the Queues manager active row, scheduled
  Play again counters and `activeNamedQueueIdOrNull()` without an activity restart.
- Manual switch, delete/remove-active, restore and same-source Replace/Merge behavior is
  unchanged: those paths already write the same preference and the listener only mirrors it.
  Queue-local repeat counters and chain policy are untouched.
- Single file, three added lines; no resources, strings, schema, version or docs changed.

## Verification

- Source-only: `git diff` against `.orchestra/PATCH_BASE` shows only the three added lines.
- `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1`: BUILD
  SUCCESSFUL, exit 0 (warnings only). No device/emulator, lint, assemble or runtime action was
  performed by this worker. No runtime PASS is claimed.
- Post-integration runtime verification (device owner; not executed here), per the Q8 audit:
  1. With `repeat_queue_end=jump_to_next_queue`, open Queue, switch to `Alpha Album` (header
     `Alpha Album`), keep the screen visible and let the service chain to `Long Album`.
  2. Expected after fix: the visible header changes to `Long Album`, the Queues manager marks
     `Long Album` Active, rename/remove target `Long Album`, and scheduled-repeat
     badges/rows follow `Long Album`; no close/reopen required.
  3. Controls: manual switch still updates immediately; deleting/removing the active queue
     clears the title and follows the existing fallback; restore and same-source
     Replace/Merge stay unchanged. If the title still sticks, capture whether
     `ACTIVE_NAMED_QUEUE_ID` changed and whether `Long Album` is present in queue summaries.

## Doc updates

- `docs/CODE_MAP.md` — `PlayerViewModel` now mirrors `ACTIVE_NAMED_QUEUE_ID` writes through the
  existing lifecycle-bound preference listener and publishes them through
  `activeNamedQueueIdFlow`; `QueueScreen` derives its title, manager active row and
  scheduled-repeat state from that flow.
- `docs/FEATURES.md` — the unified named-queue bullet notes that a service-driven queue-end chain
  refreshes a visible queue title, manager row, rename/remove targets and scheduled-repeat badges
  without closing or recreating the screen.
- `AGENTS.md` — the player map notes the observed active binding.
- `docs/architecture/ADR-076-unified-named-queues.md` — the authoritative binding is observed and
  service/ViewModel writes converge.
- No new ADR, Room schema, version, resource or source change. Runtime Q8/Q9 remains QA-owned and
  pending; this worker claims no runtime pass.

## Decisions

- Fixed the existing listener instead of adding a queue-binding session event or observing the
  preference in QueueScreen, so every current consumer (title, dialogs, counters, later
  ViewModel actions) follows the authoritative binding at once with no playback refactoring.
- Used the injected `preferences` instance and the already imported `ACTIVE_NAMED_QUEUE_ID`
  constant; no API or dependency changes.
