# DOCS_DELTA — shuffle-inplace (run 7b)

## Decisions

- Special shuffle modes (`Now Playing > Shuffle mode > More shuffle modes`, and the library
  shuffle long-press that opens the same sheet) now operate only on the current active queue.
  The old full-library "Shuffle all" replacement is gone.
- The song that is playing keeps its MediaItem identity, playhead and play/pause intent and is
  moved to timeline index 0. The remaining queue indices are ranked by the selected criterion
  (weighted random for Most played / Favorites first / Forgotten / Recently added / Smart mix and
  the group-based most-played modes, uniform random for Pure random). Only songs already in the
  queue are used.
- The live shuffle/randomize order is turned off before the reorder so the criterion order is the
  actual playback order. The reorder uses the existing `MOVE_QUEUE_BLOCK` session command, which
  preserves the current item and stop-after, and the active named queue is persisted with the new
  order and resume index 0.
- No queue is created, replaced, switched or re-sourced. The sheet disables its modes when there
  is no active named queue or fewer than two queue songs and shows a current-queue hint.
- Missing library rows in the timeline keep their slot; they use the neutral empty song for
  weighting but still participate in the permutation.
- `ShuffleManager.applySmartShuffle` remains as the list-returning API (no UI caller) and now
  delegates to the same index ranking as `orderActiveQueue`.

## docs/FEATURES.md

Replace the last two sentences of the **Smart shuffle modes** bullet:

> Special-shuffle replacement rebuilds the weighted queue and starts playback at the first item
> (position 0); it does not preserve the previous current item, position or play/pause intent.
> Non-special/native shuffle behavior is unchanged.

with:

> Special shuffle modes reorder only the current active queue in place: no queue is created or
> switched, the playing song keeps its identity, playhead and play/pause intent and becomes the
> first row, and the remaining queue songs follow the selected criterion. The live
> shuffle/randomize order is turned off so the criterion order is the play order, and the
> reordered queue is persisted to the active named queue. The special-shuffle sheet shows a
> current-queue hint and disables its modes when no active queue can be reordered. Non-special /
> native shuffle behavior is unchanged.

In the **Playback modes** bullet, change:

> plus a More shuffle modes row that opens the existing special-shuffle UI

to:

> plus a More shuffle modes row that opens the existing special-shuffle UI, which reorders the
> current queue in place

## docs/CODE_MAP.md

Replace the `playback/shuffle/ShuffleManager.kt` entry with:

- `playback/shuffle/ShuffleManager.kt` — Implements smart/weighted shuffle modes (pure random, most
  played, favorites, forgotten, recent, combined, by-group) plus album-artist/composer most-played
  strategies and in-place active-queue ordering.
  - **Purpose:** Generate smart shuffle orders from play stats and permutations of the current
    queue.
  - **Responsibilities:** Weighted shuffle modes via ln weights, combined scoring,
    expandSongsBatch enrichment, shuffleByProvider group modes using the entity's configured
    within-group order through ShuffleGroupSortPolicy, album-artist/composer most-played weighting
    through ShuffleGroupKeyPolicy, and `orderActiveQueue` (current index first, remaining indices
    ranked by the selected mode, no entries added or dropped). `applySmartShuffle` is the
    list-returning wrapper over the same index ranking.
  - **Inputs:** List<Song>, SpecialShuffleMode, current queue index, providers, GroupShuffleMode,
    ShuffleGroupEntity, Repository stats.
  - **Outputs:** Shuffled List<Song> and active-queue index permutations.
  - **Dependencies:** Repository, ExpandedSong, ShuffleGroupKeyPolicy, ShuffleGroupSortPolicy,
    SpecialShuffleMode, GroupShuffleMode, ShuffleGroupEntity, SongProvider.
  - **Consumed by:** PlayerViewModel.
  - **Related files:** PlayerViewModel.kt, core model shuffle modes.
  - **Notes:** Scores ln(r)/weight sorted descending; falls back to shuffled on failure.
    Album-artist/composer weights use ln(summed group play count + 1) with the same 1.0 base
    weight as the existing artist/album modes. ByGroup sorts each group with the user-selected
    key/direction; BySong/FullRandom keep their existing per-song random order. `orderActiveQueue`
    keeps the currently playing index first and never changes the list size, so duplicates and
    unresolved timeline rows keep their positions.

Replace the `ui/screen/other/ShuffleModeBottomSheet.kt` entry with:

- `ui/screen/other/ShuffleModeBottomSheet.kt` - Compose bottom sheet choosing special shuffle modes
  for the active queue.
  - **Purpose:** Compose UI listing available SpecialShuffleMode options that reorder the current
    queue in place.
  - **Responsibilities:** Observe `queueFlow`/`activeNamedQueueIdFlow`/`shuffleOperationState`,
    filter composer-dependent modes with ShuffleModeAvailabilityPolicy for the current SDK,
    equal-height ShuffleModeItem rows, busy/progress states, current-queue/empty hints, and mode
    click triggers `openSpecialShuffle(mode)`; modes stay disabled without an active named queue
    or with fewer than two queue songs.
  - **Inputs:** PlayerViewModel, SpecialShuffleMode entries, current SDK int.
  - **Outputs:** playerViewModel.openSpecialShuffle(selected available mode).
  - **Dependencies:** Compose Material3, BottomSheetDialogSurface, SpecialShuffleMode,
    ShuffleModeAvailabilityPolicy, ShuffleOperationState, Build.
  - **Consumed by:** ShuffleModeFragment.
  - **Related files:** ShuffleModeFragment, PlayerViewModel, ShuffleModeAvailabilityPolicy.kt.
  - **Notes:** Filters MostPlayedComposers below Android 11/API 30 while keeping
    MostPlayedAlbumArtists available; equalizes row heights via onGloballyPositioned; crossfade
    spinner while shuffling.

Replace the `ui/screen/other/ShuffleModeFragment.kt` entry with:

- `ui/screen/other/ShuffleModeFragment.kt` — Compose BottomSheetDialogFragment wrapping
  ShuffleModeBottomSheet with the player ViewModel.
  - **Purpose:** Dialog wrapper hosting the Compose shuffle-mode sheet.
  - **Responsibilities:** Obtain the activity-scoped PlayerViewModel, inflate ComposeView with
    SsilencceTheme and ShuffleModeBottomSheet.
  - **Inputs:** Koin activityViewModel instance.
  - **Outputs:** Bottom sheet UI shown over library screens and the Now Playing floating card.
  - **Dependencies:** BottomSheetDialogFragment, ComposeView, SsilencceTheme.
  - **Consumed by:** AbsRecyclerViewFragment (SHUFFLE_MODE tag), ShuffleModeDialogFragment.
  - **Related files:** ShuffleModeBottomSheet, AbsRecyclerViewFragment, ShuffleModeDialog.kt.
  - **Notes:** —.

In the `ui/screen/player/PlayerViewModel.kt` entry:

- Add `in-place special-shuffle reordering` to **Responsibilities**.
- In **Outputs**, extend the `queueMessage` description with
  `special-shuffle reorder success/failure feedback`.
- In **Notes**, replace:

  > `openSpecialShuffle()` rebuilds the weighted queue and starts playback at item 0/position 0; it
  > does not capture or restore the current item, position or play/pause intent.

  with:

  > `openSpecialShuffle()` reorders only the current active queue: it maps the live timeline to
  > songs, ranks the remaining indices with the selected mode, keeps the playing item first, turns
  > shuffle/randomize off so the criterion is the play order, sends `MOVE_QUEUE_BLOCK`, and
  > persists the active named queue; it never creates or switches a queue. The library shuffle
  > long-press opens the same in-place sheet.

## docs/MISSING_FEATURES.md

No change: the feature remains implemented; only its behavior changed.

## AGENTS.md

No change required. The condensed map's `ui/screen/other/ (… shuffle modes …)` and
`playback/` entries still describe the touched files.

## ADR note (ADR-076 is owned by docs-sync)

Add to the ADR-076 decision text: "Special shuffle modes reorder only the active named queue in
place: the currently playing item keeps its identity, playhead and play/pause intent and becomes
first, the remaining queue songs follow the selected criterion, the live shuffle/randomize order
is turned off so that criterion order is the play order, and no queue is created, replaced or
switched."
