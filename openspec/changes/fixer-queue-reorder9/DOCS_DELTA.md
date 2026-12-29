# Docs Delta

No documentation bullets are required. This change fixes the persistence of the existing
show-another-saved-queue drag-to-reorder behavior; it adds no user-facing feature, preference, ADR
decision or schema change. `docs/CODE_MAP.md` already lists `QueueScreen.kt` as the owner of the
unified named-queue screen and its drag reordering.

## Decisions

- Kept `NamedQueueRepository.moveItem(fromIndex, toIndex)` as the single stored-order mutator
  (List.move semantics: remove the source, insert at the target). The screen now translates the
  drop slot through the pre-drag displayed order using the stable row key, matching that contract
  for plain, missing-song and duplicate-media-id queues.
- The inactive queue is edited without activating it, so playback and the active queue are
  untouched.
