# merger-ime9 tasks

- [x] Read `.orchestra/BRIEF.md`, `.orchestra/AGENT_PROTOCOL.md` and the parent `ime-chrome`
      brief/records.
- [x] Apply `patches/ime-chrome.patch` in this worktree (all files except `QueueScreen.kt`
      applied cleanly).
- [x] Add the parent `ImeInsets.bottom(view)` helper (root window insets + visible-frame
      fallback).
- [x] Move the shell insets listener to the shell root and publish the real IME height.
- [x] Raise the Aurora mini-player peek with the IME (`IME + mini player + bottom-search
      accessory`) and restore the navigation-row stack when the keyboard hides.
- [x] Restore the pre-search list scroll on query clear for top-level lists
      (`AbsRecyclerViewFragment`).
- [x] Restore the pre-search list scroll on query clear for detail-screen lists
      (`QuickSearchHost`).
- [x] Reconcile `QueueScreen.kt`: keep the `queue-musicolet` shown-queue Back contract
      (`displayQueue`) and add `updateQueueQuery()` scroll capture/restore for the queue search.
- [x] Clear the saved queue-search origin when the shown queue changes (the selector already
      scrolls that path to the top).
- [x] Preserve queue-musicolet behavior and padding; no `QueueBrowseFragment`/`QueueBrowseScreen`
      or `nav_queue_browse` reintroduced.
- [x] Retain the parent `ime-chrome` proposal/tasks/DOCS_DELTA/STATUS records.
- [x] Compile gate green (`.orchestra/build-gate.ps1` → BUILD SUCCESSFUL).
- [x] One focused self-review against `.orchestra/PATCH_BASE` (no unrelated edits, debug code,
      unused imports, strings, Room, version or docs changes).
