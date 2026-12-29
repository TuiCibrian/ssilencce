# Tasks — shuffle-inplace

- [x] Add an in-place ordering API to `ShuffleManager` (current index first, remaining indices by criterion, availability fallback).
- [x] Replace `PlayerViewModel.openSpecialShuffle` with an active-queue in-place path that maps the current timeline to songs, plans moves, turns shuffle off, sends `MOVE_QUEUE_BLOCK`, and reports success/failure.
- [x] Update the special-shuffle sheet to target the active queue, disable modes without a reorderable queue, and show the current-queue hint.
- [x] Add English strings next to the existing shuffle-mode strings.
- [x] Compile gate green.
- [x] Self-review diff and write DOCS_DELTA.
