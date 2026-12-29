# Docs delta — fixer-queue-edge (run 7 A2 runtime fix)

## Root cause (A2 edge auto-scroll)

- The queue LazyColumn is drawn edge-to-edge under the floating mini player, the queue search
  pill and the bottom navigation bar, but both drag paths measured their bottom scroll edge
  against the raw `LazyListState` viewport that extends behind that chrome.
- `rememberReorderableLazyListState` was called with the default zero `scrollThresholdPadding`,
  so its 48 dp bottom trigger stayed under the overlays. The block-drag loop likewise used
  `viewportHeight - 64dp` from the raw viewport bottom. A 36 dp handle can only reach the last
  unobstructed row (~90–130 dp above the raw viewport bottom), so the pointer never crossed the
  trigger: the dragged row swapped down to the last visible slot (index 7–9) and the viewport
  stood still for the 12 s swipe and the 5 s holds at y=875/930/1040/1140.
- No queue move is involved in the failure; the drop path was already correct.

## Change (only `ui/screen/queue/QueueScreen.kt`)

- Added a stable `queueEdgeBottomInset` matching the list's base bottom content inset:
  Aurora `miniMargin.totalMarginWithNavigation + 16dp`, non-Aurora `72dp` (16 dp locate gap +
  56 dp search pill). It deliberately does not include the animated locate-pill/content padding,
  so the reorderable state is not recreated mid-drag.
- Passed `PaddingValues(bottom = queueEdgeBottomInset)` as `scrollThresholdPadding` to
  `rememberReorderableLazyListState`: the library's distance-scaled smooth edge scroll now starts
  at the unobstructed content bottom, which the last visible handle can reach.
- The block-drag frame loop subtracts the same inset before computing its bottom edge, so block
  drags scroll at the same reachable boundary; selected rows keep compensating `scrollBy` and the
  drop target is still key-resolved from live layout bounds.

## Preserved behaviors

- Finger-following raised row, neighbour `animateItem` placement, midpoint swaps, per-swap rebase
  and slow precise landing are untouched (A1's drop stays above the new edge).
- One `moveSong` / `moveQueueBlock` commit on drop only; current-song highlight, playback and
  queue-index-by-key semantics unchanged; fast drags and bidirectional swipe removal unchanged.
- Upward edge keeps the library's raw top threshold (48 dp below the list top), reachable once the
  Aurora header scrolls away.

## Documentation delta

- `docs/CODE_MAP.md` — append to the `ui/screen/queue/QueueScreen.kt` notes: "The single-row
  reorderable and block-drag auto-scroll both use the unobstructed content bottom
  (`scrollThresholdPadding` = base mini-player/search/navigation inset; block loop subtracts the
  same inset) instead of the raw viewport bottom hidden under the floating chrome; holding a
  handle in that edge scrolls smoothly and the release slot is the committed move."
- `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, ADRs, `AGENTS.md`: no change (runtime
  correction of the existing queue drag behavior; no new setting, screen, schema or decision).
