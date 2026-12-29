# DOCS_DELTA — queue-drag-fw12c

Worker: `queue-drag-fw12c` (RUN 12 fix wave 3). No docs files were edited in this worktree.
Room stays v12; no schema, preference, string, dependency or version change. No new ADR.

## Root causes

1. **Locate pill too high and inconsistent with/without the mini player.**
   `QueueScreen` placed the pill with `padding(bottom = bottomPadding + 8.dp)`, where
   `floatingChromeBottomPadding()` uses `FloatingChromePadding.contentBottomPadding` (chrome stack
   plus `EXTRA_SPACE_DP = 16` tap margin). That put the pill 24 dp above the mini player when it
   was shown and about 32 dp above the search pill when it was not (the accessory height already
   includes one top gap). The legacy/dialog-hosted path used a fixed 16 dp bottom padding and
   overlapped the 48 dp bottom search pill.
2. **Locate pill did not follow the keyboard.** The pill only used the composition padding, with
   no `imeChromeBottomInset` term. When the keyboard opened, the pinned search pill and collapsed
   mini player rose frame by frame from `ImeChromeAnimation` (ime-sync-fw2) while the Locate pill
   stayed behind the IME.
3. **No compact drag mode.** Queue rows stayed at full height (48–64 dp, cover + meta + menus)
   while dragging, so only a few rows were visible; reaching far rows in 1000+ row queues meant
   long edge-scroll runs.
4. **Edge auto-scroll had no hold-time acceleration.** The reorderable library's default scroller
   only scales speed by proximity (viewport-based constant pixel/s) and the block-drag loop used a
   fixed `7 dp` per frame step (frame-rate dependent, no hold ramp). Long edge holds did not speed
   up.
5. **Per-swap overhead during drag.** `visibleQueue` wrapped every row in `IndexedValue` on every
   preview swap (including when the query was blank, which is always true while dragging) and
   `queueKeyOrder` rebuilt a 1000-element list on every composition. That is avoidable churn on
   long queues.

## What changed

- `ui/component/compose/FloatingChrome.kt`: new `Modifier.floatingChromeStackOffset(gap = 8.dp)`
  places a bottom-pinned element above the topmost floating chrome element. It anchors on
  `max(animated navigation height, frame IME height)` using the same `auroraNavigationTween()`
  and layout-phase `imeChromeBottomInset` read as `Modifier.searchPillChromeOffset()`, and uses
  the live mini-player margin when the mini player is shown (`mini player + search accessory`)
  or `bottomSearchAccessoryHeight - gap` otherwise, then adds `gap` (8 dp) above the topmost
  chrome. The Locate pill therefore sits 8 dp above the mini player when shown and 8 dp above the
  search pill when not, and rises/falls in the same frame as both while the IME animates without
  recomposing the screen per frame.
- `ui/screen/queue/QueueScreen.kt`:
  - When a queue drag starts (`reorderInfo != null` from the handle drag or `blockDragActive` from
    a long-press multi-selection block drag), all rows render compact one-line rows (28 dp, title
    only, no cover/artist/album/duration/menu) and animate to/from full height over 180 ms with
    `Modifier.animateContentSize`; full content is clipped only during the transition so the
    30 dp scheduled-repeat badge remains unclipped at rest. Both Aurora and classic rows keep the
    drag handle at the same composable slot/node in both layouts so the drag pointer node is
    never disposed when compaction toggles. The current-song inset is omitted in compact mode so
    every compact row has the same height.
  - Edge auto-scroll: `QueueEdgeAutoScrollPolicy` defines proximity (64 dp zone), hold ramp
    (1.2 s to 6x) and base speed (420 dp/s for block drag). The block-drag loop uses frame
    timestamps (frame-rate independent) and accumulates hold direction/time across frames; the
    single-row reorderable uses a custom `rememberScroller` pixel-per-second provider multiplying
    the library's default `viewport * 0.05` and its proximity multiplier by the hold multiplier.
    `QueueEdgeHoldTracker` is updated from the LazyColumn Initial-pass pointer samples (no Compose
    state, no recomposition per frame) and resets on drag start/stop/clear/queue switch.
  - On drop, rows animate back and a 220 ms `LaunchedEffect` reveals the dropped row with a
    minimal `animateScrollBy` if it is outside the unobstructed content area (above the top 8 dp
    margin or under the bottom chrome/locate-pill content padding), falling back to
    `animateScrollToItem` when the row is not composed. Commit remains once-on-drop through
    `commitQueueReorder` (active queue `moveSong` / shown non-active queue
    `moveNamedQueueItem` + `viewedQueueRevision`); block drops reveal the top selected row key.
  - Long-queue housekeeping: when the query is blank the unfiltered `queueSource` (preview or
    displayed queue) is passed directly to `itemsIndexed` (filtered results keep a parallel
    original-index list only while searching); `queueKeyOrder` is remembered on `playQueue`;
    dragged-row membership uses the `queueKeys` set.
  - Locate pill: shell-hosted path uses `Modifier.floatingChromeStackOffset(gap = 8.dp)`;
    dialog-hosted path (`followShellChrome = false`) sits `searchBottomPadding + 48 dp + 8 dp`
    (8 dp above its own 48 dp search pill).
- `ui/screen/queue/QueueReorderDrag.kt`: added `QueueDropReveal`, `QueueEdgeAutoScrollPolicy`,
  `QueueEdgeHoldTracker`; existing drop/block-drag geometry unchanged.

## Decisions

- **Compact scope:** compaction is tied to an active queue drag (single-row handle drag, i.e.
  `reorderInfo != null`, or a multi-select block drag, i.e. `blockDragActive`), not to plain
  selection long-presses or taps, so releasing without dragging never flashes the whole list.
  The handle remains visible as the grip glyph; all other metadata, cover, duration and menus are
  removed. 28 dp is 44–58 % of the 48–64 dp full rows.
- **No new preference:** compact drag is the default whenever a drag starts (explicit brief
  behavior, matching run 5's "requested behavior is the new default" rule); no switch is added.
- **Edge auto-scroll tuning:** 1.2 s ramp to 6x hold multiplier with the existing proximity curve;
  single-row relies on the library's 48 dp trigger/proximity (default) and adds hold acceleration
  via its public `Scroller` provider; the block loop keeps its existing 64 dp trigger. Scrolling
  still runs through the shared unobstructed content edge above the floating chrome.
- **Drop reveal:** waits 220 ms for the 180 ms expansion, then scrolls only the minimum needed
  using the list's bottom content padding (including a visible Locate pill reserve); a new drag
  cancels the reveal. Shown non-active saved-queue drags still persist through
  `NamedQueueRepository` via `moveNamedQueueItem` unchanged.
- **Legacy locate pill:** now sits above its own search pill in the dialog-hosted queue instead
  of overlapping it.
- **No Room/preference/string/ADR:** UI-only queue behavior; no schema or shared contract change.

## docs/FEATURES.md

In the **Queue screen** bullet (section 5), replace the drag/locate sentences with/append:

- `Queue rows can be dragged by the left handle; long-press enters selection and a multi-row
  selection drags as one block from the handle. When a drag starts every visible row animates
  (180 ms) to a compact one-line 28 dp row (title only, no cover, artist, album, duration or
  menu) so many more rows fit; on drop rows animate back to full height and the dropped row is
  kept fully visible above the floating chrome.`
- `Edge auto-scroll accelerates with proximity and continuous edge-hold time for both single-row
  and block drags (frame-rate independent block loop; custom hold-time provider for the
  reorderable single-row scroller); reordering in 1000+ row queues stays lazy and avoids per-swap
  indexed wrappers, commits once on drop, and the shown non-active saved queue still persists
  through NamedQueueRepository.`
- `A compact glass Locate pill (my-location glyph, hairline border) sits at the bottom end 8 dp
  above the topmost floating chrome (the collapsed mini player when shown, otherwise the pinned
  bottom search field) and follows the keyboard in the same frame as the search pill and mini
  player through the shared frame-synchronised IME source; it keeps the same visibility rules,
  and re-tapping the Queue bottom-navigation entry scrolls smoothly back to the current song
  (the existing IScrollHelper re-selection hook, ignored while the queue search filter is
  active).`

## docs/CODE_MAP.md

Update existing entries:

- `ui/component/compose/FloatingChrome.kt` — add: `Modifier.floatingChromeStackOffset(gap = 8.dp)`
  positions a bottom-pinned element (the queue Locate pill) 8 dp above the topmost floating
  chrome element: animated navigation/More height, frame-synchronised `imeChromeBottomInset` read
  in the layout phase, and the live mini-player margin (`mini + search accessory`) or
  `bottomSearchAccessoryHeight - gap` when no mini player is shown. Same 260 ms navigation tween
  as `searchPillChromeOffset`, no per-frame recomposition.
- `ui/screen/queue/QueueScreen.kt` — add to Responsibilities/Notes: compact queue drag
  (28 dp title-only rows in both Aurora and classic, 180 ms `animateContentSize` height
  transition with transition-only clipping, stable drag-handle node, uniform compact height and
  current-song inset omitted while dragging); block-drag loop frame-time based with proximity +
  hold multiplier; single-row custom `rememberScroller` hold-time provider and pointer-driven
  `QueueEdgeHoldTracker`; 220 ms drop reveal via minimal `animateScrollBy`/fallback
  `animateScrollToItem` using the bottom content padding; unfiltered queue list passed directly
  to `itemsIndexed` (no per-swap `IndexedValue` wrapper), `queueKeyOrder` remembered on
  `playQueue`; Locate pill uses `floatingChromeStackOffset(8.dp)` in the shell and
  `searchBottomPadding + 48.dp + 8.dp` in the dialog-hosted queue.
- `ui/screen/queue/QueueReorderDrag.kt` — add to Responsibilities: `QueueDropReveal`,
  `QueueEdgeAutoScrollPolicy` (64 dp edge zone, 420 dp/s block base speed, 1.2 s hold ramp to
  6x multiplier, proximity/hold/speed math) and `QueueEdgeHoldTracker` (non-Compose edge-hold
  tracker for the reorderable scroller).
- No changes to `ui/component/base/AbsSlidingMusicPanelActivity.kt` or `ImeChromeAnimation.kt`
  (reused unchanged).

## docs/MISSING_FEATURES.md

No change: this is a queue UX/defect fix, not a missing Musicolet feature.

## AGENTS.md / docs/agents/domain.md

No ADR count change. If the condensed queue area is refreshed, mention: queue drag compacts rows
to one-line 28 dp while dragging (180 ms), edge auto-scroll accelerates with proximity and hold
time, dropped rows reveal after expansion, and the Locate pill uses
`FloatingChrome.kt`'s `floatingChromeStackOffset` (8 dp above the mini player/search pill, frame
synchronised with the IME).

## Verification

- Formatted touched Kotlin files with `scripts/ktlint.ps1 format`; `scripts/ktlint.ps1 check`
  clean on `QueueScreen.kt`, `QueueReorderDrag.kt`, `FloatingChrome.kt`.
- Shared two-slot build gate green for `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin` and `:app:compilePlaystoreDebugKotlin` (run individually because
  a combined three-task Gradle invocation hit the Kotlin daemon heap limit while parallel
  compiling existing files; each task exits 0).
- No emulator/device run (not assigned QA).
