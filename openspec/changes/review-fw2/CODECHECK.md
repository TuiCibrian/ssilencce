# CODECHECK - review-fw2 (read-only review override)

Date: 2026-12-09.
Worker: review-fw2. This review is read-only: no app code edits, no reseed, no builds, no lint,
no devices/emulators, no internal agents.

Authoritative source pin: tree `b2bf629ee9f7f2247fc3decfff7cbdb954130302`.
My seeded review snapshot: tree `33ec7db89ace0e83e14b62e9613efb1ebf58208e` (`.orchestra/PATCH_BASE`).
Feature comparison base: tree `a3fb108c3e0750db337f8bdd0f34053f9d22b323`.

The full five-feature review below was performed on the seeded integrated snapshot; the only
files changed between that seed and the authoritative pin are `PlaybackService.kt` and
`QueueScreen.kt` (plus the `fixer-review-fw2` change record), verified with
`git diff 33ec7db8 b2bf629e`. All line references are from `b2bf629e`; the fixer delta is
verified separately in `CODECHECK-VERIFICATION.md`.

## Verdict

**PASS with limits.** The five Wave-2 fix features are implemented and coherent on their main
paths, and the QS-1..QS-4 corrections at `b2bf629e` close the early-review regressions. Four new
residual findings remain in the merged drag/playlist interactions (DR-1, DR-2, DR-3, PH-2).
DR-1 (adjacent duplicates) is the closest to the brief's drag acceptance (which explicitly
includes duplicate songs); DR-2 (stale index during the post-drop preview hold) is a narrow but
real wrong-action window. IME, empty-state and the left-handle layout pass with documented
limits. QS-5 and PH-1 are documentation-only; docs-fw2 is correcting them. PH-1's 36 dp visual
column and pre-existing TalkBack limitation are report-only per the user decision.

## New findings

### DR-1 - Medium - Duplicate-row drag still stalls even with `neverEqualPolicy`

`app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt:373-379` gives the in-progress
order `neverEqualPolicy()`, but the visible list is still rebuilt through
`QueueScreen.kt:487-501`:

```
val visibleQueue = remember(displayQueue, reorderingQueue, queueQuery) {
    val source = reorderingQueue ?: displayQueue
    ...
}
```

`QueueSong` (`data/model/QueueSong.kt:23-24`) inherits `Song.equals`
(`data/model/Song.kt:157-177`), which excludes the row `key` and compares only song fields. When
the drag swaps two adjacent identical songs, the new `reorderingQueue` is structurally equal to
the previous one. `neverEqualPolicy` forces a recomposition, but this `remember` compares its
keys with `equals`, returns the old `IndexedValue` list, and the LazyColumn key order never
changes. The reorderable library's `moveItems` waits for two layout-info emissions with a 1 s
timeout (`MoveItemsLayoutInfoUpdateMaxWaitDuration`), so the next move stalls for that timeout.
The duplicate-state change is therefore not actually relayed out.

Reproducer: queue `[A, A, B, C]` (or `[A, B, A]` after the two As become adjacent); drag one A
across the other with the left handle, then continue the drag. The first swap does not change
the layout, the library waits ~1 s, and the drag feels stuck. This is the reproducible class the
brief calls out ("duplicate songs present").

Suggested fix: key the visible list on the preview key order, not on list equality, e.g.
`remember(displayQueue, reorderingQueue?.map { it.key }, queueQuery)`, or carry a monotonically
increasing preview revision. The `neverEqualPolicy` is necessary but not sufficient by itself.

### DR-2 - Medium (high impact, narrow window) - Committed preview is interactive with stale indices

After a drop, `commitQueueReorder` deliberately keeps the committed order on screen until the
player/DB publishes the move (`QueueScreen.kt:732-737`). During that window the row/menu actions
still resolve their index from `displayQueueIndexByKey` (`QueueScreen.kt:409-417`), which is
still derived from the pre-move `playQueue`/`viewedQueueRows`:

- row tap: `effectiveIndex` at `QueueScreen.kt:1514`, then
  `playSongAt(effectiveIndex)` / `playNamedQueueSong(queueId, effectiveIndex)` at
  `QueueScreen.kt:1828-1837`;
- row menu: `itemIndex = effectiveIndex` and the remove/play-after-current handlers at
  `QueueScreen.kt:1971` and `QueueScreen.kt:2110` (the menu implementations consume the same
  index).

For the active queue, `moveSong` is sent through the `MediaController` and `queueFlow` follows
asynchronously; for a shown non-active queue, `viewedQueueRevision++` only reloads after the
Room transaction and the browser query complete. Until then the screen shows the new order with
the old index map.

Reproducer: saved non-active queue `[A, B, C]`. Drag A below C (the preview shows `[B, C, A]`)
and tap the visually first row B after the Room move has been applied but before the browser
reload publishes the new order. `viewedQueueRows.indexByKey[B]` is still 1, so
`playNamedQueueSong(queueId, 1)` starts C (the new stored row 1). Tapping the visually last row A
passes the old index 0 and starts B (the new stored row 0). The same stale index is used by
"Remove from queue", "Play after current" and the other row menu actions. Swipe is already gated
on `reorderingQueue == null` (`QueueScreen.kt:1766-1777`), but taps and menus are not. Before
the Room move completes the old index still matches the old stored order; the defect is the
in-between window that the committed preview deliberately keeps visible.

Suggested fix: while a committed preview is ahead of the published queue, either (a) resolve row
actions through the pending preview order (and, for a non-active queue, re-resolve stored indices
after publication), or (b) disable row tap/menu actions for the same bounded window that already
disables swipe. The simplest safe option is (b); the old behavior avoided this by clearing the
preview on drop, at the cost of the snap-back the fix is meant to remove.

### DR-3 - Low - Old queue preview can survive into a newly shown queue

`visibleQueue` prefers `reorderingQueue` over `displayQueue` (`QueueScreen.kt:487-501`). The
shown-queue identity effect does not clear the preview (`QueueScreen.kt:557-596`); the preview is
cleared only by `LaunchedEffect(displayQueue)` after `QUEUE_DEBOUNCE` (100 ms) and only when
`reorderInfo == null` (`QueueScreen.kt:929-941`), or by the 2 s fallback
(`QueueScreen.kt:948-956`). If the user changes the shown queue inside the post-drop hold, the
new header/loading state is composed while `visibleQueue` still returns the previous queue's
preview rows.

Reproducer: drop a reordered active row, then immediately select another saved queue in the
title selector. For up to the 100 ms debounce (longer while the saved queue loads) the new queue
title/loading state can be shown above the old queue's rows. Switching to a queue whose rows
arrive quickly still fades the right rows; the transient wrong-row frame is the issue.

Suggested fix: clear `reorderingQueue`/`reorderOrigin`/`reorderQueueIdentity` in the shown-queue
identity effect after the initialization check, or make `visibleQueue` use `displayQueue` while
`shownQueueIdentityChanged` is true. This also removes the stale-source interaction with the
QS-4 placement gate.

### PH-2 - Medium - Playlist reorder is lost when ghost filtering is active but hides no songs

`PlaylistDetailFragment.kt:183-187` sets `adapter.dataSet = visibleSongs`; `GhostMode.filterSongs`
returns a **new** list whenever ghost filtering is active (`GhostMode.kt:60-61,125`). The drag is
enabled when `hasHiddenSongs` is false, even though the adapter is now a different list instance
from `allSongs`. `PlaylistSongAdapter.onMoveItem` mutates only the adapter list
(`PlaylistSongAdapter.kt:56-57,91-96`), while `onPause` persists `allSongs`
(`PlaylistDetailFragment.kt:358-363`). The reorder is therefore not saved in this case.

Reproducer: enable Ghost mode with at least one ghost folder that contains no songs in the
opened playlist. Open the playlist (drag unlocked), move a song, leave the screen, and reopen it:
the old order returns. With ghost filtering inactive, or with at least one hidden song (drag
locked), the current path saves correctly.

Suggested fix: when no song is hidden, keep the adapter on the `allSongs` instance
(`adapter.dataSet = if (hasHiddenSongs) visibleSongs else allSongs`), or persist the adapter's
full unfiltered list (the query is blank whenever drag is enabled). The comment in `onPause`
already requires "never the filtered adapter subset".

## Inherited findings and fixer closure at b2bf629e

The early review (`review-early-fw2`) findings are not duplicated as new IDs here.
Their current state is:

- **QS-1 (Medium) - CLOSED.** `PlaybackService.kt:3624-3633` now computes
  `shuffleFirstIndex = startIndex` when `Preferences.shuffleBehavior == ShuffleBehavior.BelowCurrent`
  and `0` otherwise; `startIndex` is the mapped restored/tapped row from
  `PlaybackService.kt:3546-3553`. `buildImprovedShuffleOrder` passes `keepPrefix =
  BelowCurrent` (`PlaybackService.kt:3089-3098`), and
  `ImprovedShuffleOrder.calculateListWithOrderedPrefix` (`ImprovedShuffleOrder.kt:257-273`)
  treats `firstIndex` as the inclusive prefix end. The timeline is still
  `setMediaItems(restoredItems, startIndex, ...)` in stored order
  (`PlaybackService.kt:3611`); saved rows, tapped index, Play Again counters and the same-source
  Replace/Merge path are untouched. Boundary cases (0, last row, missing mapped row, zero length)
  are covered in `CODECHECK-VERIFICATION.md`.
- **QS-2 (Low) - CLOSED for the reported rapid-switch case; one Low hardening residual.**
  `suppressQueueAutoLocate()` (`QueueScreen.kt:552-555`) bumps an epoch on every identity change
  and activation (`:568`, `:606`); the reset effect is keyed on the epoch
  (`QueueScreen.kt:618-623`), so each switch restarts the full 1.2 s window. Residual: the
  reset effect writes `suppressNextQueueAutoLocate = false` unconditionally; if a new switch
  lands exactly as the old 1.2 s delay resumes, the stale continuation can clear the new guard.
  Capture the epoch and clear only if it is still current, or re-assert `true` at the start of
  the new effect.
- **QS-3 (Low) - CLOSED.** `hasSeenShownQueueIdentity` (`QueueScreen.kt:519`) separates
  initialization from the valid `null` identity; `shownQueueIdentityChanged` is derived in
  composition (`:532-534`), and the identity effect initializes once and fades every later change
  (`:562-596`). The first real saved-queue selection after a null identity now fades. Screen
  recreation still starts uninitialized by design (no fade), which is correct.
- **QS-4 (Low) - CLOSED.** `shownQueueIdentityChanged` is synchronous and part of
  `queueSwapAnimating` (`QueueScreen.kt:532-540`), so `animateItem` is off on the first
  composition of the new queue's rows even when a post-drop hold or swipe snackbar from the old
  queue is pending; the identity effect clears the stale `queueRowEditsAnimating` hold
  (`:570`). The drag/IME invariants are unchanged (see the per-feature section and verification
  file). The stale preview/index interactions are DR-2/DR-3, not a re-open of QS-4.
- **QS-5 (Low) - report-only / docs.** The live queue under shuffle follows the shuffle walk;
  only the saved order and tapped index are guaranteed, and the Locate pill is the recovery.
  docs-fw2 is applying the corrected wording.
- **PH-1 (Low) - report-only.** The requested 36 dp leading visual column is preserved. Its
  36 dp width is below the 48 dp target and the handle has no TalkBack reorder action, both
  pre-existing; the docs must no longer claim it matches the queue rows. docs-fw2 owns that
  correction.

## Per-feature review

### queue-switch-fw2 - PASS with QS-5/PH-1 docs limits

- Stored order/tapped index: a shown non-active row maps to its stored `queueIndex` through
  `viewedQueueRows.indexByKey` (`QueueScreen.kt:332-346`), the click passes it to
  `playNamedQueueSong` (`:1837`), and the service maps it to the restored index before
  `setMediaItems` (`PlaybackService.kt:3546-3553,3611`). The timeline is never rotated.
- Play Again: `PlayAgainStore` remains keyed by queue id + media id and is not touched by the
  switch; the target activation does not retain/clear counters.
- Outgoing/target snapshot: the outgoing save/verify loop and the atomic binding are unchanged;
  the timeline is marked applied before the new shuffle seed, and a later setup failure is
  logged without rolling back the committed target.
- Fade: one 140 ms `auroraContentSwapTween` (`AuroraMotion.kt`), list alpha in
  `graphicsLayer` (`QueueScreen.kt:1349`), per-row colour/dim/corner specs snap during the swap,
  placement animation is edits-only, and the manager no longer issues its own scroll. The first
  real identity change now fades (QS-3); every switch restarts the guard (QS-2, with the low
  hardening note).
- Limits: QS-1 BelowCurrent is closed; QS-5 (shuffle live view) is a documented limitation;
  QS-2 residual is Low; the QS-4 gate is correct. No new queue-switch defect found.
- Top Wave 2 override: playback start never rewrites the queue order. The switch still calls
  `setMediaItems(restoredItems, startIndex, ...)` in stored order; only the shuffle-order seed
  changes (0 for normal shuffle, the restored/tapped row for BelowCurrent), and the named-queue
  rows, resume metadata and Play Again counters are untouched. Under shuffle the live view is a
  shuffle walk, not a rewrite; QS-5 documents that.

### queue-drag-fw2 - PASS with DR-1..DR-3

The root causes documented in the patch are supported by the source: stale `draggableHandle`
callbacks are routed through `rememberUpdatedState` (`QueueScreen.kt:634-640`), the drop is
resolved from the release pointer over stationary layout rows
(`QueueReorderDrag.kt:60-76`, `QueueScreen.kt:684-708`), the pre-drag order is captured
(`QueueScreen.kt:379,1716`), and the layout inputs are frozen from pointer down
(`:403,451-456,478-484`). The row height no longer changes at drag start (`:1815-1825`), the
handle press suppresses the row long-press (`:1652-1679,1844`), and swipe is gated by the held
handle and an active preview (`:1766-1777`). Auto-locate and scroll-to-current skip an active
drag (`:1000-1007,1031-1038`). Commit-by-key and the media-id guard are correct.

The three residuals are the incomplete duplicate relay (DR-1), the stale index map during the
post-drop hold (DR-2), and the old preview crossing a shown-queue switch (DR-3). The drop
geometry itself is sound for short/long/auto-scrolled/first-last drops when the preview relay
works; no separate index bug was found in `resolveQueueDropIndex` or in the block-drag target
resolver. Auto-scroll uses the frozen chrome inset and the release resolver clamps to the last
row above the unobstructed content edge, so top/bottom auto-scrolled drops map through the
pre-drag row index; a filtered list cannot drag (`isDragEnabled` requires a blank query), and the
block-drag target resolves effective queue indices. The only auto-scroll edge is the
keyboard-open/blank-query case listed with the IME limits.

### ime-sync-fw2 - PASS with limits (no runtime recording)

- One shared source: `ImeChromeAnimation` registers one `WindowInsetsAnimationCompat` callback on
  the shell root and emits the interpolated IME height to
  `AbsSlidingMusicPanelActivity.imeChromeBottomInset` and the View listeners
  (`ImeChromeAnimation.kt:48-83`; `AbsSlidingMusicPanelActivity.kt:226-272,1033-1085`).
  The collapsed peek and the field/pill use the same `max(navigation row, IME)` offset
  (`AbsSlidingMusicPanelActivity.kt:948-965`; `AbsRecyclerViewFragment.kt:325-340`;
  `QuickSearchSupport.kt:194-205`; `FloatingChrome.kt:90-106`; `QueueScreen.kt:2204-2208`).
- Compose queue pill reads the frame value in the layout phase (`FloatingChrome.kt:104`), so the
  queue list is not recomposed per frame. View hosts write the margin directly and cancel a
  running navigation tween; the 260 ms motion remains only for keyboard-hidden navigation/More
  changes (`AbsRecyclerViewFragment.kt:137-144`; `QuickSearchSupport.kt:127-137`).
- Per-screen coverage matches the audit: queue destination uses the frame pill; the dialog queue
  passes `followShellChrome = false` and keeps its own window inset path; top-level lists use
  `AbsRecyclerViewFragment`; detail lists use `QuickSearchHost`; library search has a top field,
  Ghost search a top-of-content field with `imePadding()`, and settings search a sheet dialog
  field. No pinned bottom field was found on the latter three.
- Limits/verification notes: no runtime recording was possible in this read-only review, so the
  acceptance that the pill and mini player "move as one block" is source-level only. The
  callback is installed with `DISPATCH_MODE_STOP` on the shell root (`ImeChromeAnimation.kt:59`),
  which intentionally owns animation dispatch for this window; any future descendant
  `WindowInsetsAnimationCompat` consumer would not receive progress. `bindImeChromeFrames`
  removes the listener on detach and does not re-add it on a later attach
  (`ImeChromeAnimation.kt:92-106`), which is a latent lifecycle edge if a field view is reused
  after detach without re-running setup. The platform's pre-animation end-state dispatch makes
  `imeBottomInset` flip to the end state before the close animation finishes; the frame listener
  normally cancels the resulting navigation tween on the next frame, but a one-frame close-start
  snap should be watched in device QA. No per-frame composition or polling was introduced;
  work is limited to the keyboard animation.

### empty-icon-fw2 - PASS

`AuroraEmptyStateView.kt:59-65` now adds the 32 dp glyph with
`FrameLayout.LayoutParams(..., Gravity.CENTER)` instead of the enclosing `LinearLayout`
params, so View/XML empty states (Search "No results", library lists, Home, playlist detail and
the empty playlist row) centre the icon on both axes. `EmptyView.kt:65-79` keeps the Compose
circle an explicit square (`iconSize + 32 dp * 2`) with centre alignment, preserving the previous
112 dp container for the default 48 dp icon. The 72 dp circle / 32 dp glyph dimensions are
unchanged, all current callers use the default icon size, and the sweep found no other
empty-state circle. No runtime screenshot was taken; visual QA remains with the QA worker.

### playlist-handle-fw2 - PASS with PH-1 (report-only) and PH-2

`res/layout/item_list.xml:17-26` is now the first child and is `gone` by default; the row reads
handle, cover, title/data, overflow, and only `PlaylistSongAdapter` shows the handle
(`PlaylistSongAdapter.kt:64-84,155`). Hit-testing stays on the same view, moves mutate the
adapter list, and `onPause` persists the full list. No other playlist reorder surface was found
(`PlaylistEditorModal` edits metadata only). PH-1 is the pre-existing 36 dp/touch/TalkBack limit
and the false "same as queue rows" docs claim; the user explicitly requested the 36 dp visual
column, so it stays. PH-2 is the ghost-filtering persistence edge above.

## Skills

### code-security - PASS

No untrusted input, storage, network, crypto or file-path change. Queue indices are validated
before use (`finalIndex in origin.indices`, `NamedQueueRepository.moveItem` index checks), and
the shuffle anchor is bounded by `coerceIn(0, length - 1)`. No new exported surface, permission
or intent.

### compose-performance-audit - PASS with the DR-1 limit

The swap alpha is read in `graphicsLayer` (draw phase); placement animation is edits-only; the
IME pill is read in the layout phase; state writes from pointer/IME callbacks are outside
composition. No polling or background work was added; the 1.2 s and 500 ms effects are one-shot.
The duplicate `remember` in DR-1 is a correctness issue that also costs the library's 1 s layout
wait. The per-frame IME path writes margins/peek only while the system animates the keyboard;
no per-frame recomposition of the queue/list was found.

### android-accessibility - PASS except PH-1 (report-only)

Queue song/manager handles are 48 dp-class labelled targets; the playlist handle remains a
36 dp non-focusable image with no reorder action (pre-existing, accepted as report-only). Empty
state glyphs are decorative and the real text carries the message. No new accessibility
regression was introduced by the five patches.

### code-review - Standards - PASS with a maintainability limit

Repo rules are respected: Compose-first UI, no new strings/preference keys/Room schema, no
version/test/README/metadata/contributor changes, English comments, local diffs. The new
`QueueReorderDrag.kt` extraction is good. The queue swap state is spread over several booleans,
two epochs and four effects; the QS-2 residual shows why a single small state holder/enum would
be easier to reason about, but this is a judgement call, not a hard violation. The
`setStandardShuffleEnabled` default parameter remains unused (only the explicit call exists).

### code-review - Spec - PASS with DR-1..DR-3/PH-2

All five brief tasks are present: queue switch storage/fade/guard; drag geometry/keys/freeze/
handle/swipe; IME single source/per-screen propagation; empty-state centring; playlist leading
handle. The spec's acceptance is met on the main paths; DR-1 is the duplicate acceptance edge,
DR-2 the post-drop action edge, DR-3 the switch-during-hold edge, PH-2 the ghost-filtering
persistence edge. QS-1..QS-4 are closed at `b2bf629e`; QS-5/PH-1 are docs-only.

## Verification limits

- No builds, lint, emulator, device or screen recording was run (review-only override). The
  fixer's `STATUS` and tasks record a green compile gate and touched-file ktlint; the coordinator
  owns the final lint/full4taskgate.
- The full feature review was against the seeded integrated snapshot (`33ec7db8`), and the
  fixer delta was verified against the authoritative tree (`b2bf629e`) via git objects only.
  No app code, `.orchestra`, runtime/verify/results or PNG files were touched.
- Docs corrections are owned by docs-fw2; this report does not edit docs/FEATURES.md,
  docs/CODE_MAP.md, AGENTS.md, ADRs or MISSING_FEATURES.
