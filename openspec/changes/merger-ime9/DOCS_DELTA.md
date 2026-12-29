# merger-ime9 documentation delta

## Scope

This is a merge record, not a new feature. Apply the docs from both retained change records:

- `openspec/changes/ime-chrome/DOCS_DELTA.md` — the parent IME brief docs, unchanged and
  authoritative for the new helpers, the mini-player/pill IME behavior, the Back-x2 scroll
  restore and the ADR-083 addendum.
- `openspec/changes/queue-musicolet/DOCS_DELTA.md` — the seeded in-screen saved-queue selector,
  queue padding and QueueBrowse removal docs, unchanged.

The additions below record the reconciliation only; do not duplicate the parent bullets.

## docs/CODE_MAP.md — queue merge addendum

Update the existing `ui/screen/queue/QueueScreen.kt` entry (in addition to the parent
`ime-chrome` bullet that already says the queue search Back/clear path restores the pre-search
`LazyListState` position):

- The queue search query routes through `updateQueueQuery()`: it captures the first visible
  `LazyListState` index/offset before the first filtered rows replace the full list and
  `scrollToItem`s back to it when Back #2 or the clear action empties the query. The Back handler
  remains enabled while a shown saved queue has rows (`displayQueue`, not only the active
  `playQueue`), so the queue-musicolet in-screen selector keeps its search/clear contract. The
  saved origin is cleared when the shown queue changes, because that selector path already
  scrolls the new queue to the top.

## docs/FEATURES.md

Add to the queue section (section 8, **Queue screen**), next to the existing queue-search
sentence:

- Clearing the queue search (Back #2 or the field's clear action) restores the list position the
  user had before typing, including while a non-active saved queue is shown in place; switching
  the shown queue still starts that queue at the top.

The parent `ime-chrome` section-7 bullets (**Quick search follows the keyboard** and
**Quick-search scroll memory**) apply unchanged, including their "top-level lists, detail lists
and the queue" scope.

## docs/MISSING_FEATURES.md

No change: these were defects, not missing Musicolet features.

## ADR-083 addendum (docs-sync)

Apply the parent `ime-chrome` addendum unchanged (**IME source for the floating shell**,
**Keyboard chrome stacking**, **Search scroll restore**). Add one clarification to the search
scroll-restore paragraph:

- The queue search uses the same origin/restore contract, but its Back enablement follows the
  shown queue (`displayQueue`) so the queue-musicolet selector can clear its query without
  playback first becoming non-empty; the saved origin is dropped when the shown queue changes.

## Decisions

- **Shown-queue Back contract wins at the import boundary.** The parent patch targeted
  `playQueue.isNotEmpty()` in the queue Back handler. This worktree keeps
  `displayQueue.isNotEmpty()` so a saved non-active queue can still be searched and cleared even
  when the active playback queue is empty; the scroll restore is unchanged.
- **No stale origin across a queue switch.** The title-selector path resets the query and scrolls
  to the top, so it also clears `queueSearchOrigin`; otherwise a later clear could jump back to a
  position from the previously shown queue.
- **Parent IME behavior is imported as-is.** The mini-player lift stays Aurora-only; the legacy
  theme keeps its old peek. The IME is read from the shell root (`ImeInsets.bottom`) rather than
  the consumed per-child dispatch copy.
- **No separate browse screen.** `QueueBrowseFragment`, `QueueBrowseScreen` and
  `nav_queue_browse` stay removed; the queue-musicolet in-screen selector remains the only
  saved-queue view.
- **No Room/version/string change.** Queue search memory and the shown-queue id are UI state;
  Room stays v11. The merged code adds no new user-facing string.

## Verification

- `.orchestra/build-gate.ps1` → BUILD SUCCESSFUL (`:app:compileGithubDebugKotlin`).
- One focused diff review against `.orchestra/PATCH_BASE`: only the parent patch files, the two
  new IME/search helpers, the QueueScreen reconciliation and this change record differ from the
  inherited tree. No lint, emulator, device or test run; no main-repo/other-worktree/config,
  version, README, metadata or contributor change.
