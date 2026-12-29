# Queue screen polish + shared Aurora search field

## Why

The run-6 user request standardizes the queue screen and every search input on the Aurora
search pill. The current queue has a left-side drag handle regression (whole-row long-press
drag), a lyrics glyph the user asked to remove, an unreliable one-direction swipe-to-remove
that blocks other rows behind a global pending flag, and a full-width black search strip that
does not follow the bottom-search placement contract.

## What Changes

- Queue rows (Aurora): left drag handle (36 dp slot, immediate drag, multi-select block drag
  from the same handle), cover, title/artist/album, duration, overflow. Lyrics glyph removed.
  Whole-row long-press drag removed; long-press enters selection mode again. `QueueRowDragGesture.kt`
  deleted.
- Swipe-to-remove: bidirectional horizontal drag with a 40 % positional threshold and a velocity
  threshold, error-tinted reveal that fades with progress, per-row pending gate keyed by song
  key, undo restore, `animateItem()` collapse, disabled while locked/searching/selecting/dragging,
  and a state that always returns to settled so reused rows are never stuck.
- Queue search: standard Aurora search pill (`QuickSearchBar`, placeholder "Search in queue")
  pinned `navigationHeightWithInsets + 8 dp` above the bottom, animated with the shared 260 ms
  FastOutSlowIn easing; no black strip or divider. Snackbar and "Go to current track" sit above
  the mini player. List padding clears mini player + search accessory via `getMiniPlayerMargin()`.
- `QuickSearchBar` becomes the single 48 dp / 24 dp-radius glass pill with optional placeholder;
  all list/detail quick search bars, Ghost search and the main Search screen `search_view`
  EditText use it (XML through `AuroraLegacyStyling`).
