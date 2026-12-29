# CODECHECK-RESIDUAL-VERIFICATION - review-fw2

Date: 2026-12-09.
Worker: review-fw2. Read-only focused verification; no app code edits, no reseed, no builds, no
devices/emulators, no internal agents.

- Baseline verified tree: `b2bf629ee9f7f2247fc3decfff7cbdb954130302` (the tree covered by
  `CODECHECK.md` / `CODECHECK-VERIFICATION.md`).
- Final residual tree: `6cd121410c2353a8e215b6798f01cb4bd8857b7f` (exact pin).
- Source delta between the two pins: only
  `app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt` and
  `app/src/main/java/com/ssilencce/ui/screen/library/playlists/PlaylistDetailFragment.kt`.
  `docs/CODE_MAP.md`, `docs/FEATURES.md`, `openspec/changes/docs-fw2/` and
  `openspec/changes/fixer-residual-fw2/` are separate documentation/metadata changes; they were
  not used as source evidence here.

The full baseline and five-feature review is not repeated. This file verifies only the residual
fixer delta and its direct interactions.

## Verdict

**PASS with low limits; no blocking residual.** All five requested closures are present:
DR-1 (duplicate preview invalidation), DR-2 (wrong-row actions during the committed preview),
DR-3 (preview crossing a queue switch), PH-2 (playlist order persistence under ghost filtering)
and QS-2 (epoch reset race). QS-1..QS-4, the drag invariants, the IME source and the
queue-order/no-rotation invariant are preserved. One concrete low accessibility/UX residual is
introduced by the new action gate (the row stays clickable/announced while the pending branch
does nothing); the other low visual/order/gate-latency limits in the same preview window are
inherited or intentional. None can play or remove the wrong row.

## DR-1 - CLOSED - duplicate preview invalidates by identity

Source at `6cd121410c2353a8e215b6798f01cb4bd8857b7f`:

- `QueueScreen.kt:227-229` adds `private class ReorderPreview(songs: List<QueueSong>) :
  List<QueueSong> by songs`. It does not override `equals`/`hashCode`, so equality is identity.
- `QueueScreen.kt:392` stores `reorderingQueue` as `ReorderPreview?` (still with
  `neverEqualPolicy`); every drag move assigns a new wrapper (`:861-865`), and the committed
  order after a drop is wrapped at `:764-767`.
- `QueueScreen.kt:512-524` rebuilds `visibleQueue` with
  `remember(displayQueue, previewQueue, queueQuery)`. `previewQueue` is the wrapper itself
  (`:399`), so an adjacent-identical swap changes the remember key by identity even though
  `QueueSong` inherits `Song.equals` (which excludes `key`). The LazyColumn sees the swapped row
  keys and relays out; the reorderable library no longer waits for its 1 s layout timeout.
- The preview is cleared by `:981-986` as soon as the published `displayQueue` carries the
  preview sequence, or by the existing 2 s fallback (`:992-996`).

Reproducer from the baseline report, now resolved: queue `[A, A, B, C]`, drag one A across the
other and continue dragging. The first swap is now a real layout revision; there is no
duplicate-only 1 s stall. No DR-1 residual found.

## DR-2 - CLOSED for wrong-row actions; low interaction limits remain

Source:

- `QueueScreen.kt:404-406` computes
  `queueIndexActionsPending = previewQueue != null && reorderInfo == null && displayQueue !=
  previewQueue`. `displayQueue` is the left operand, so the comparison is structural song
  equality; a preview that differs only by duplicate-key swaps is equivalent and does not need
  the gate.
- While pending, the gate disables:
  - single-row handle drag (`isDragEnabled`, `:1627-1631`);
  - block/selection drag (`:1632-1636`);
  - selection long-press (`:1794`);
  - row taps (`:1873-1889`; the pending branch intentionally does nothing);
  - both row menus' pause-after/play-after/put-after/remove actions
    (`:2024` and `:2163` pass `indexActionsEnabled = !pending`; `AuroraQueueItemMenu` at
    `:3286-3376` and `QueueItemMenu` at `:3429-3490` apply it).
  Song-keyed actions (Play again, load next and pause, add to playlist/share/delete/details) stay
  available; they do not consume `displayQueueIndexByKey`.
- The prompt releases the gate when `displayQueue == previewQueue` (`:981-986`) or after the
  bounded 2 s fallback (`:992-996`); the committed preview is not snapped back in the normal
  publish path. Swipe was already gated by `reorderingQueue == null` (`:1811-1818`).

This removes the wrong play/remove/play-after/put-after path from the baseline. Remaining low
limits in the same window (not blocking):

1. **New low accessibility/UX residual.** The row body remains `combinedClickable(role =
   Button)` (`:1871-1897`); while `queueIndexActionsPending` the click branch is a no-op and the
   selection semantics/onLongClick are still exposed. TalkBack can announce an activation or
   long-click that does nothing for the pending window (normally short; up to the 2 s failed-move
   fallback). Suggested hardening: pass `enabled = !queueIndexActionsPending` to the row's
   `combinedClickable` (selection is already gated) or add `semantics { disabled() }` while
   pending. This is the only concrete defect introduced by the residual fixer; it cannot perform
   a wrong action.
2. **Inherited visual/locate limit.** The current-song row itself stays correct because
   `effectiveIndex` is keyed by the current song's row key (`:1555,1558-1572`); the row's white
   card border follows the song. The rows-before-current dim boundary still uses the published
   player index/order (`:1558-1572`), and the locate-pill visibility and auto-locate scroll use
   the published index as a visual list index (`:1033-1050`), so during the short pending window
   the dim boundary can look out of place and the locate pass can scroll to the old visual slot.
   Cosmetic/scroll only; no wrong row action and no wrong current song. This was present with the
   preview hold before the residual fix.
3. **Inherited header order limit.** The header "Add to playlist" uses
   `onAddToPlaylistClick(displayQueue)` (`:1300` and `:1458`), so using it during the pending
   window adds the already-published order rather than the visible preview order. Low likelihood
   and order-only; row add-to-playlist is song-keyed and correct. No index/action safety issue.
4. **Designed gate latency.** The same gate disables new single/block drag starts and selection
   long-presses until acknowledgement (`:1627-1636`), so the old "preview as the next drag's
   starting order" path is not reachable while a committed preview is pending. This is the
   fixer's intended serialization, not a geometry regression; consecutive QA reorders can start
   again as soon as the queue publishes (normally well inside a human repeat-drag interval; the
   2 s fallback only follows a failed move).
5. **Shuffle acknowledgement limit.** Under standard shuffle the published shuffle walk can differ
   from the preview order even after the timeline move, so `displayQueue == previewQueue` may stay
   false until the 2 s fallback. Index actions remain gated (safe) and the preview is then
   released; this is a low UX latency under shuffle, not a wrong-row path, and follows from the
   pre-existing preview-hold/shuffle mapping rather than from the residual fixer's gate.

## DR-3 - CLOSED for shown-queue identity changes; low same-identity limit

Source:

- `QueueScreen.kt:399` scopes the preview to the shown queue:
  `previewQueue = reorderingQueue?.takeIf { reorderQueueIdentity == shownQueueIdentity }`.
  While the identity differs, the preview is not used for rendering or actions, on the very
  first composition after the switch.
- `QueueScreen.kt:512-513` uses `previewQueue` as the visible source; `:590-601` clears the
  preview, `reorderInfo` and `reorderCurrentIndex` in the shown-queue identity effect.
- `QueueScreen.kt:963-975` still clears after `QUEUE_DEBOUNCE` when `displayQueue` changes, and
  `:981-986` clears on acknowledgement; `:992-996` is the bounded fallback.

This closes the reported old-preview-under-new-header case for named/viewed queue switches. Low
remaining limit: a queue-content change that keeps the same `shownQueueIdentity` (including a
null identity, e.g., an active queue replaced under the same id) is not an identity change; the
old preview can remain until the 100 ms `displayQueue` debounce or the new acknowledgement
effect clears it. This is inherited from the preview hold, not introduced here, and no row action
is wrong after the gate.

## PH-2 - CLOSED - playlist order persists under ghost filtering

Source:

- `PlaylistDetailFragment.kt:183-190` keeps the adapter on the exact `allSongs` instance when no
  song is ghost-hidden:
  `adapter.dataSet = if (hasHiddenSongs) visibleSongs else allSongs`. When ghost filtering is
  active but hides nothing, the adapter now mutates the same list that `onPause` saves.
- The lock action now also checks hidden songs (`:315-318`:
  `lockedPlaylists || quickSearchQuery.isNotBlank() ||
  GhostMode.filterSongs(allSongs).size != allSongs.size`), so the drag cannot be unlocked over a
  filtered list.
- `onPause` still persists `allSongs` (`:363-369`); `PlaylistSongAdapter.onMoveItem` mutates the
  adapter list (`PlaylistSongAdapter.kt:56-57,91-96`, unchanged), so the no-hidden case now
  persists the reordered full list. Hidden-song/search/locked playlists keep the drag locked and
  continue to save the unfiltered `allSongs`.

Reproducer from the baseline report, now resolved: ghost mode active, no song of the open
playlist hidden, drag a song, leave and reopen; the new order is persisted. Low UX note: when
ghost mode hides songs, the lock toggle can still show the generic "playlist unlocked" toast
while the drag remains locked by policy; the lock icon corrects on the next menu open. This is
not a reorder/persistence defect.

## QS-2 - CLOSED - epoch-checked auto-locate reset

Source:

- `QueueScreen.kt:651-657` captures `val epoch = queueAutoLocateGuardEpoch` before the 1.2 s
  delay and clears `suppressNextQueueAutoLocate` only when
  `epoch == queueAutoLocateGuardEpoch`. A stale continuation from a previous switch can no longer
  clear a newer switch's guard, including when both run in the same dispatch turn.
- Every switch/activation still bumps the epoch (`suppressQueueAutoLocate`, `:574-577`; calls at
  `:596` and `:637`), so each gets its own full bounded window. The auto-locate effect still
  skips before its 100 ms debounce (`:1033-1041`).

No QS-2 residual found.

## Preserved QS-1..QS-4, drag, IME and order invariants

- **QS-1 (BelowCurrent shuffle seed):** `PlaybackService.kt` is absent from the
  `b2bf629e -> 6cd1214` delta, so the verified conditional ordered-prefix fix is unchanged
  (`PlaybackService.kt:3624-3633` at `b2bf629e`). No timeline rotation; saved order, tapped
  index, Play Again counters and same-source Replace/Merge remain untouched.
- **QS-3 null identity:** `hasSeenShownQueueIdentity` and `shownQueueIdentityChanged`
  (`QueueScreen.kt:541-560`) are unchanged; the first real saved-queue selection still fades and
  the first composition remains initialization.
- **QS-4 placement gate:** `shownQueueIdentityChanged` is still part of `queueSwapAnimating`
  (`:554-556`); `queueRowsAnimatePlacement` (`:559-570`) still disables placement on the first
  new-queue composition. The residual identity effect additionally clears the stale preview and
  edit hold (`:590-601`), which is compatible.
- **Drag invariants:** the residual delta does not touch the frozen layout (`:428,476-509`),
  release-pointer resolver (`QueueReorderDrag.kt:60-76`), handle press guard
  (`:1712-1725`), swipe gate (`:1811-1818`), auto-locate/scroll skip during drag
  (`:1041,1072`) or the row-height stability rule. The only drag-start behavior change is the
  intended `queueIndexActionsPending` gate on new single/block drags and selection; the preview
  wrapper is the DR-1 data fix and does not alter the geometry/pointer invariants.
- **IME invariants:** no IME file is in the residual delta; `QueueScreen.kt:2259` still uses
  `Modifier.searchPillChromeOffset()` for the shell queue, the dialog path still passes
  `followShellChrome = false`, and the shared `ImeChromeAnimation`/mini-player peek formulas are
  unchanged from `b2bf629e`.
- **Queue order:** no `PlaybackService` or named-queue repository change; the residual fixer only
  changes visual preview state and playlist adapter selection. Playback start continues to use
  the stored order (`setMediaItems(restoredItems, startIndex, ...)`).

## Unchanged report-only limits

- **PH-1:** the 36 dp playlist visual column is preserved; `item_list.xml` / the playlist handle
  adapter are not in the residual delta. The 36 dp width is still below 48 dp and the handle has
  no TalkBack reorder action (pre-existing). Report-only, per the user decision; no source change
  requested.
- **QS-5:** the live shuffled view and saved-order wording is documentation-only; docs-fw2 owns
  the correction; no source change in this delta.
- **Empty-state icon:** not in the residual delta; the centered shared components remain as
  verified at `b2bf629e`.
- **IME limits:** the `DISPATCH_MODE_STOP` root ownership, detach/re-attach listener edge and
  close-start end-state timing are unchanged from `b2bf629e`; no new IME regression.
- No new preference, Room schema, string, version, test, README/metadata or contributor change.
  The residual fixer's source delta is local to queue preview/gating and the playlist adapter
  instance/lock selection.

## Gate and evidence

- The fixer `openspec/changes/fixer-residual-fw2/STATUS` at `6cd121410c2353a8e215b6798f01cb4bd8857b7f`
  is `DONE`; its tasks record a green `.orchestra/build-gate.ps1` and touched-file ktlint.
- This verification did not rerun builds or lint and did not use devices, per the read-only
  assignment; the coordinator owns the final full4taskgate and four-case QA.
- No app code, `.orchestra`, runtime/verify/results, PNG, hook or config file was edited by this
  verification. Source evidence was read from the exact git tree object.
