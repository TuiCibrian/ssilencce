# Documentation delta for queue-switch-fw2

Apply these after merging. Do not copy this file itself into the docs.

## docs/FEATURES.md

### §1 Playback & Audio — Queue screen bullet

Replace:
`switching the shown queue still starts that queue at the top.`
with:
`switching the shown queue still starts that queue at the top, uses one 140 ms list fade (the AuroraMotion content-swap token) with no slide, no per-row placement animation and no auto-locate scroll, and never rewrites the saved row order — tapping a song in the shown non-active queue activates that queue at the tapped stored index while the queue keeps showing and persisting its stored order (the restored shuffle order is anchored at stored row 0).`

Replace:
`Tapping one of its songs switches to that queue at that row through the existing atomic named-queue switch.`
with:
`Tapping one of its songs switches to that queue at that row through the existing atomic named-queue switch; the switch keeps the saved media order (no "tapped song first" rotation), keeps the Play again counters by media id, leaves same-source Replace/Merge untouched, and starts playback at the tapped stored index (previous/next follow the stored order while shuffle is off). The whole shown-queue change is one short list fade; per-row placement animations (animateItem) remain only for in-queue edits such as drag and swipe removal.`

## docs/CODE_MAP.md

- `ui/theme/AuroraMotion.kt` - replace
  `**Responsibilities:** `AURORA_NAVIGATION_ANIMATION_MS` (260), `AuroraNavigationEasing` (CubicBezier .4,0,.2,1) and `auroraNavigationTween(delayMillis)`.`
  with
  `**Responsibilities:** `AURORA_NAVIGATION_ANIMATION_MS` (260), `AURORA_CONTENT_SWAP_ANIMATION_MS` (140, fade-only content set replacement), `AuroraNavigationEasing` (CubicBezier .4,0,.2,1), `auroraNavigationTween(delayMillis)` and `auroraContentSwapTween()`.`

- `ui/screen/queue/QueueScreen.kt` - add to **Responsibilities** (after the `playNamedQueueSong` clause):
  `A shown-queue change (`shownQueueIdentity`) triggers exactly one 140 ms list fade driven in `graphicsLayer` (no per-frame recomposition), resets the list to the top without an animated scroll and suppresses the one auto-locate pass that would otherwise follow the previous timeline; `animateItem` placement is enabled only while an in-queue edit is active (`reorderInfo`, `reorderingQueue`, block drag, swipe removal) or during a bounded 500 ms post-drop hold, and the per-row colour/dim/corner animations snap during the fade instead of running their 400 ms tween.`
  Add to **Notes**:
  `The browse load waits for `displayedQueueLoading` to become false before the fade so the rows — not the loading spinner — are what fades in; activating a browsed queue also fades the header rebuild without resetting the list position.`

- `playback/PlaybackService.kt` - add to **Notes** (near the named-queue switch sentence):
  `The named-queue switch anchors the restored `ImprovedShuffleOrder` at stored row 0 (`setStandardShuffleEnabled(..., firstIndex = 0)`), so the queue display never presents the saved order as if the tapped/restored row had become its first item; playback still starts at the requested `startIndex`, the timeline is always `setMediaItems` in stored order, and the outgoing/target snapshots and Play again counters are unchanged.`

## AGENTS.md

Repository Code Map updates:

- In the `ui/` bullet (`queue/`), append after `and the dedicated `ic_queue_24dp` queue glyph`:
  `; a shown-queue change is one 140 ms list fade with no row placement animation or auto-scroll, and a song tap keeps the saved row order (the restored shuffle order is anchored at row 0)`
- In the `ui/theme/` sentence that lists `AuroraMotion.kt`, append:
  `AuroraMotion also exposes the 140 ms fade-only `auroraContentSwapTween` used by the queue list when the shown queue changes.`
- In the `playback/` `PlaybackService.kt` bullet, append after `the shared `playOnLoad`/`startPlaying` named-queue switch`:
  ` (the restored shuffle order is anchored at stored row 0 so a tap at row N never rotates the saved queue)`.

## docs/MISSING_FEATURES.md

No change: this is a fix/polish of an existing queue-screen feature, not a new or removed gap.

## docs/architecture/ADR-082-queue-manual-order-and-browse.md (amendment, no new ADR)

- In the **A song tap is the only switch** bullet, append after `starts at the tapped saved queue index.`:
  ` The switch preserves the saved media order exactly: the timeline is rebuilt in stored order, the restored shuffle order is anchored at stored row 0 instead of the tapped/restored row (so the queue is not presented rotated), and the outgoing/target snapshots and Play again counters are kept as before.`
- In **Consequences**, add:
  `A shown-queue change is presented with one short list fade; per-row `animateItem` placement is reserved for in-queue edits, so the swap cannot slide every matching row to a new slot or fling the freshly shown list.`

## Decisions

- **Fade-only swap.** A single 140 ms `auroraContentSwapTween()` list fade replaces the previous mix of per-row `animateItem` placement (220/180 ms) with the 400 ms row colour/dim/corner tweens and scripted scrolls. The alpha is read in `graphicsLayer` so the animation does not recompose the screen each frame.
- **`animateItem` stays for edits.** Placement is enabled only while `reorderInfo`/`reorderingQueue`/block drag/swipe removal is active (plus a 500 ms hold after a drop) so drag neighbours and swipe gap closing keep their motion.
- **No scroll fling.** The manager selection no longer issues its own `scrollToItem(0)`; the fade effect resets the position instantly, and the auto-locate effect skips the first pass after an identity change or browse activation (bounded 1.2 s guard).
- **Stored order is the contract.** Tapping a row of a non-active queue still uses `playNamedQueueSong(queueId, storedQueueIndex)` and the existing atomic switch. The only order rewrite found was the shuffle display seed: `setStandardShuffleEnabled` rebuilt `ImprovedShuffleOrder` with `firstIndex = currentMediaItemIndex`, so under shuffle the effective list started at the tapped/restored row (and the persisted shuffle-order preference kept that rotation across restarts). The switch now anchors the order at row 0; the timeline, persisted named-queue rows, resume index, Play again counters and same-source Replace/Merge paths are unchanged.
- **No Room or preference schema change.** All new state is screen-local; the shuffle order keeps using the existing `PersistentStorage` preference payload.
- **Scope note.** `QueueFragment`/`QueuesFragment`/`PlayerViewModel.switchToNamedQueueInternal` needed no code change; they already route the row tap through `playNamedQueueSong` with the stored index. The fix is confined to `QueueScreen`, `AuroraMotion` and the service's shuffle-order seed.
