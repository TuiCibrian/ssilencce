# DOCS_DELTA — fixer-residual-fw2

Apply after the integration of this patch on top of `b2bf629e`. This is a focused fix of the
run-9 fix-wave-2 queue/playlist behavior: no new feature, no Room schema, preference, string or
new-file change. The existing queue/playlist entries stay valid; the additions below keep them
exact.

## Root causes found (verified in the current tree)

- **DR-1 (drag stall with duplicates):** `reorderingQueue` was a plain `List<QueueSong>` under
  `neverEqualPolicy`. The visual list was rebuilt by `remember(displayQueue, reorderingQueue,
  queueQuery)`, whose keys compare with `equals`; `QueueSong` inherits `Song.equals`, which
  ignores the row `key`. Swapping two adjacent identical songs produced an equal list, the old
  `IndexedValue` rows were reused, the LazyColumn key order never changed and the reorderable
  library waited ~1 s for its second layout-info emission.
- **DR-2 (wrong-row actions):** after a drop the committed preview is kept on screen, but row
  taps and the row menu resolved their index from `displayQueueIndexByKey`, which still came from
  the pre-move `playQueue`/`viewedQueueRows`. Until the player/MediaController or Room reload
  published the move, `playSongAt`, `playNamedQueueSong`, pause-after, play-after, put-after and
  remove used the old stored index. Swipe was already gated; taps/menus were not.
- **DR-3 (preview crossing a queue switch):** `visibleQueue` preferred `reorderingQueue` over
  `displayQueue` regardless of the shown-queue identity, and the identity effect did not clear
  the preview, so a new queue header/loading state could render the previous queue's preview rows
  for up to the 100 ms debounce.
- **QS-2 residual:** the auto-locate guard reset wrote `suppressNextQueueAutoLocate = false`
  unconditionally; a delayed continuation from the previous epoch could clear a newer switch's
  guard in the same dispatch turn.
- **PH-2 (playlist reorder lost):** `GhostMode.filterSongs` returns a new list whenever ghost
  filtering is active even if it hides nothing. `applyQuickSearch` assigned that clone to the
  adapter while `onPause` persisted `allSongs`, so a drag mutated a different list and the saved
  order was unchanged. The lock action could also unlock the drag while ghost mode still hid
  songs.

## docs/FEATURES.md — Queue screen bullet

Append to the **Queue screen** bullet after the existing sentence
`Single-row drag is stable: the dragged row follows the finger, neighbours animate out of the way and the player queue move is committed once on drop at the row's final visual slot; player actions and the current-song highlight keep using the player-queue index.`:

` The visual preview invalidates on the row-key order, not on song equality, so dragging across adjacent identical songs continues without the reorderable layout wait. While a committed reorder is still ahead of the published player/saved-queue order, row taps, the index-based row overflow actions (pause after this song, play after current, put after current track, remove from queue) and new handle/block drags or selection long-presses are gated; song-keyed actions (Play again, load next and pause, add to playlist, share, delete from device, details) stay available. The gate is released as soon as the published rows carry the preview's song sequence, with the existing 2 s fallback for a move that never arrives, so the committed preview is never replaced by a snap-back. A shown-queue switch hides the previous queue's preview on the first composition instead of letting it show under the new header.`

## docs/FEATURES.md — Playlists bullet

Append to the **Playlist management** bullet (it currently reads
`- **Playlist management** — Drag & drop reordering, internal search, song counts, multi-select.`
and the pending fix-wave-2 deltas extend the handle wording; keep those) this sentence at the end
of the bullet:

` Reordering always persists the full original playlist order: when ghost mode is active but hides no song of the opened playlist, the adapter keeps the same allSongs instance that is saved on pause, and the drag stays locked whenever ghost mode actually hides songs (as it already does for search and the playlist lock).`

## docs/CODE_MAP.md — run-9 additions, "Queue order and shown queue"

Add under the existing `Updated ui/screen/queue/QueueScreen.kt` bullet:

- Updated `ui/screen/queue/QueueScreen.kt` (fix-wave 2): the in-progress/committed visual order
  is a private `ReorderPreview` (`List<QueueSong>` by delegation with identity equality), so
  `remember(displayQueue, previewQueue, queueQuery)` invalidates on every preview revision even
  when two identical songs swap and `Song.equals` alone would keep the previous indexed rows;
  `previewQueue` is the preview scoped to `reorderQueueIdentity == shownQueueIdentity` and is
  cleared by the shown-queue identity effect; `queueIndexActionsPending` gates row taps, the four
  index-based row-menu items and new single/block drag or selection starts until `displayQueue`
  carries the preview's sequence (one-shot acknowledgement effect, existing 2 s fallback), while
  song-keyed actions stay available; the QS-2 auto-locate guard reset captures its epoch and
  clears the flag only while that epoch is still current.

Add under the run-9 `Updated` entries for playlist/detail files:

- Updated `ui/screen/library/playlists/PlaylistDetailFragment.kt` (fix-wave 2):
  `applyQuickSearch` keeps the adapter on the `allSongs` instance whenever no song is ghost-hidden
  (`GhostMode.filterSongs` returns a new list whenever filtering is active), so a drag mutates the
  list `onPause` persists; hidden songs/search/playlist lock all keep the drag locked, including
  the lock menu action.

## Decisions

- **DR-2 uses the report's gated-action option**, not a key-resolved commit: while the preview is
  unacknowledged there is no synchronous store read that can distinguish "move not applied yet"
  from "applied but not published"; gating the index-based actions for that bounded window (as
  swipe already was) cannot play or remove a wrong row.
- **Acknowledgement is song-sequence equality** (`displayQueue == previewQueue`), which also
  covers a permutation of identical songs: every index of such an order resolves to an equivalent
  row. The preview is cleared on acknowledgement, so its key order never survives longer than the
  published order it represents; the 2 s fallback is unchanged.
- **No O(n) key map per recomposition:** the identity-equal wrapper is the revision snapshot; the
  visible list only rebuilds when the preview instance, the display list or the query changes.
  The audited other maps are already safe: `queueIndexByKey`/`queueKeyOrder` are key-order based,
  `queueKeys` and `songsDurationStr` are order-insensitive, `viewedQueueRows` keys off entries
  that carry `queueIndex`.
- **DR-3 clears the preview in the existing identity effect** and hides it during the first
  composition; null initialization, the 1.2 s epoch guard, the 140 ms fade-only swap gate and the
  frozen drag inputs are untouched.
- **PH-2 only changes which list instance the adapter uses and the hidden-song lock check**; the
  36 dp handle, the save-on-pause path and the drag gesture are unchanged.
- No Room schema, version, dependency, preference, string, locale or test-config change.

## docs/MISSING_FEATURES.md, AGENTS.md, ADRs

No feature/gap, ADR-count or architectural-decision change: this patch refines existing
ADR-082/ADR-083 deliverables. `AGENTS.md`, `docs/agents/domain.md` and the ADR texts need no
edit.
