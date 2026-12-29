# DOCS_DELTA - fixer-queue-scroll9

Status: implementation correction of behavior already documented; no ADR or architecture change.

## Why no feature-facing doc change

- `docs/FEATURES.md` already states:
  - "Quick-search scroll memory - Back #2 (clear) or the field's clear action restores the
    list position the user had before typing the query, for top-level lists, detail lists and
    the queue."
  - Queue screen: "Clearing the queue search (Back #2 or the field's clear action) restores the
    list position the user had before typing, including while a non-active saved queue is
    shown in place; switching the shown queue still starts that queue at the top."
  The fix makes these statements true for the active and shown saved queue. No text change.
- `docs/MISSING_FEATURES.md`: R9-F1-1 was a QA finding, not a listed missing feature. No change.
- `docs/agents/domain.md`, `AGENTS.md`, ADRs: no new architectural decision, dependency,
  schema or preference. No change.

## Exact CODE_MAP.md edit (docs agent)

In `docs/CODE_MAP.md`, `ui/screen/queue/QueueScreen.kt` entry, Notes paragraph, replace:

> The queue search query routes through `updateQueueQuery()`: it captures the first visible
> `LazyListState` index/offset before the first filtered rows replace the full list and
> `scrollToItem`s back to it when Back #2 or the clear action empties the query. The Back handler
> stays enabled while the shown queue has rows (`displayQueue`, not only the active `playQueue`),
> so a saved non-active queue can still be searched and cleared; the saved origin is cleared when
> the shown queue changes because that selector path already scrolls the new queue to the top.

with:

> The queue search query routes through `updateQueueQuery()`: it captures the first visible
> `LazyListState` index/offset before the first filtered rows replace the full list, keeps it as a
> pending restore when Back #2 or the clear action empties the query, and applies `scrollToItem`
> only once the unfiltered item count is laid out, so a short filtered list cannot clamp the
> restore back to the top. The Back handler stays enabled while the shown queue has rows
> (`displayQueue`, not only the active `playQueue`), so a saved non-active queue can still be
> searched and cleared; the saved origin and any pending restore are cleared when the shown queue
> identity changes, because that selector path already scrolls the new queue to the top.

## Decisions

- Kept the fix inside `QueueScreen.kt`; no new preference, dependency, Room or string.
- The restore waits for `totalItemsCount >= displayQueue.size + queueContentOffset` instead of
  posting a fixed delay, so it works for any filter result size and both the active and
  in-place saved queue.
- Store queue-switch invalidation keys on the effective shown identity
  (`activeNamedQueueId` when the live queue is shown, otherwise `viewedQueueId`), not on the
  playback active id, so a service-driven active-queue chain change while another saved queue
  is shown does not discard that saved queue's origin.
- Selection-bar offset changes during search are out of this finding's scope; the reported
  paths (no selection) restore the exact captured index/offset.

## Verification

- `.orchestra/build-gate.ps1` -> `BUILD SUCCESSFUL in 1m 41s`, exit 0.
- `git diff fb8d693a...` -> 1 file changed, 34 insertions, 4 deletions.
