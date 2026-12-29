# triage-category-scroll9

## Why

R9-F1-T1: the classic Appearance > Library categories picker did not scroll, so categories below
the fold (including Queues) could not be reached or selected. The three recorded swipes were
valid list-area gestures (`250,980 -> 250,620`, `250,920 -> 250,640`, `300,1000 -> 300,500`) and
left the list content unchanged. The five-category selection cap is not the cause: hidden
categories still need to be reachable to swap into the five visible slots. Pre-migration
AlertDialog evidence (`255..257-library-categories*.xml`) shows the same list scrolling down to
Queues.

## What Changes

- Keep nested scrolling enabled on the draggable RecyclerViews hosted by the shared platform
  sheet: `CategoriesPreferenceDialog` and the identical `ExtraInfoPreferenceDialog`. This lets
  the shared `SheetSwipeToDismiss` list-first nested-scroll bridge consume the swipe; the sheet's
  drag-to-dismiss takes over only at the list edge.
- No queue gesture, nested-scrolling, sheet drag-down, translation identity, Room, preference,
  version or shared UI default changes.
