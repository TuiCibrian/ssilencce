# DOCS_DELTA — fixer-review-fw2

Apply after the integration of `queue-switch-fw2`, `queue-drag-fw2`, `ime-sync-fw2`,
`empty-icon-fw2`, `playlist-handle-fw2` and this patch. These entries replace the pending
`queue-switch-fw2` / `playlist-handle-fw2` wording before docs-sync writes the docs: use the
"Final text" blocks below **instead of** the corresponding `with:` block in those delta files.
Quoted doc text is given so the docs worker can match it exactly.

## Root causes (from the early /codecheck findings, verified in the current tree)

- **QS-1 (medium, shuffle policy):** the run-9 queue-switch patch replaced the pre-existing
  `setStandardShuffleEnabled()` default seed (`player.currentMediaItemIndex`) with a hardcoded
  `firstIndex = 0` for every behavior. `ImprovedShuffleOrder(keepPrefix = true)` — the
  "Only shuffle songs below the current song" path — interprets `firstIndex` as the *end of the
  ordered prefix*, not as a rotation anchor. Seeding 0 therefore kept only stored row 0 ordered
  and shuffled rows 1..last, including the rows the setting promises to keep. `AllSongs` was
  unaffected (keepPrefix=false, where 0 is the intended no-rotation anchor).
- **QS-2 (low, state machine):** the auto-locate guard was a boolean whose reset effect was keyed
  on the boolean itself; setting it `true` while already `true` did not restart the timer, so a
  rapid second switch only had the remainder of the first window.
- **QS-3 (low, state machine):** `null` was used both for "not initialized yet" and for a valid
  identity (no active named queue), so the first real saved-queue selection on an empty queue
  screen was swallowed by the initialization branch.
- **QS-4 (low, animation):** `animateItem` placement was gated on the edit booleans plus a swap
  state only set inside a `LaunchedEffect`; the first composition after an identity change could
  still carry placement animation, and the post-drop hold / swipe-pending state was not scoped to
  the shown queue.
- **QS-5 / PH-1 (low, docs):** the deltas overclaimed that the queue "keeps showing its stored
  order" under shuffle and that the playlist 36 dp column is "the same as the queue rows" (the
  queue song row uses a 48 dp handle box; the queue manager 32/48 dp).

## queue-switch-fw2 — final `docs/FEATURES.md` Queue screen sentence

Use this text for the first `with:` block (queue-switch-fw2/DOCS_DELTA.md line 12), which
replaces the source sentence `switching the shown queue still starts that queue at the top.`:

`switching the shown queue still starts that queue at the top, uses one 140 ms list fade (the AuroraMotion content-swap token) with no slide, no per-row placement animation and no auto-locate scroll, and never rewrites the saved row order — tapping a song in the shown non-active queue activates that queue at the tapped stored index; the saved row order and the tapped playback index are preserved, while with shuffle on the live queue view follows the shuffle walk (anchored at stored row 0; with Only shuffle songs below the current song the rows up to and including the tapped row stay in stored order and only the rows after it are shuffled), so the tapped row can appear elsewhere after activation and the Locate pill is the recovery.`

Use this text for the second `with:` block (queue-switch-fw2/DOCS_DELTA.md line 17), which
replaces the source sentence `Tapping one of its songs switches to that queue at that row through the existing atomic named-queue switch.`:

`Tapping one of its songs switches to that queue at that row through the existing atomic named-queue switch; the switch keeps the saved media order (no "tapped song first" rotation), keeps the Play again counters by media id, leaves same-source Replace/Merge untouched, and starts playback at the tapped stored index (previous/next follow the stored order while shuffle is off). Under standard shuffle the live view follows the shuffle walk anchored at stored row 0, except with Only shuffle songs below the current song, whose ordered prefix ends at the tapped/restored row; only the saved order and the tapped index are guaranteed. The whole shown-queue change is one short list fade; per-row placement animations (animateItem) remain only for in-queue edits such as drag and swipe removal and are synchronously disabled on the first composition of the new queue's rows.`

Append to the same Queue screen bullet, after the saved-order sentence:

`With shuffle on, the queue screen is not auto-scrolled to the tapped/current row after the swap fade: the visible offset is kept and the Locate pill scrolls back to the current row.`

## queue-switch-fw2 — final `docs/CODE_MAP.md` Notes

For `playback/PlaybackService.kt` **Notes** (queue-switch-fw2/DOCS_DELTA.md line 32), apply:

`The named-queue switch anchors the restored ImprovedShuffleOrder at stored row 0 for AllSongs (setStandardShuffleEnabled(..., firstIndex = 0)), so the queue display never presents the saved order as if the tapped/restored row had become its first item; with ShuffleBehavior.BelowCurrent it seeds firstIndex with the mapped restored/tapped startIndex instead, because ImprovedShuffleOrder(keepPrefix = true) treats that value as the end of the ordered prefix and the setting promises to keep every row up to the current one in stored order. Playback always starts at the requested startIndex, the timeline is always setMediaItems in stored order, and the outgoing/target snapshots and Play again counters are unchanged.`

For `ui/screen/queue/QueueScreen.kt` **Responsibilities** (queue-switch-fw2/DOCS_DELTA.md line 27), apply:

`A shown-queue change (shownQueueIdentity) triggers exactly one 140 ms list fade driven in graphicsLayer (no per-frame recomposition) — including the first real saved-queue selection from a null (no active queue) identity, tracked by hasSeenShownQueueIdentity — resets the list to the top without an animated scroll, and suppresses the one auto-locate pass that would otherwise follow the previous timeline; every switch/activation bumps an epoch that restarts its own bounded 1.2 s guard. animateItem placement is enabled only while an in-queue edit is active (reorderInfo, reorderingQueue, block drag, swipe removal) or during a bounded 500 ms post-drop hold, is synchronously disabled on the first composition of a new shown queue (derived identity change, before the swap effect runs), and the stale edit hold is cleared when the shown queue changes; the per-row colour/dim/corner animations snap during the fade instead of running their 400 ms tween.`

## queue-switch-fw2 — final `AGENTS.md` and ADR-082 wording

In the `AGENTS.md` `playback/` PlaybackService bullet, apply (instead of queue-switch-fw2/DOCS_DELTA.md line 43's appended clause):

` (the restored shuffle order is anchored at stored row 0 so a tap at row N never rotates the saved queue; with Only shuffle songs below the current song the ordered prefix ends at the tapped/restored row instead, as that behavior defines)`

In `docs/architecture/ADR-082-queue-manual-order-and-browse.md`, for the **A song tap is the only switch** amendment (queue-switch-fw2/DOCS_DELTA.md line 52), apply:

` The switch preserves the saved media order exactly: the timeline is rebuilt in stored order, the restored shuffle order is anchored at stored row 0 for the normal shuffle behavior instead of the tapped/restored row (so the queue is not presented rotated), while the Only-shuffle-songs-below-current behavior still seeds the ordered-prefix boundary with the tapped/restored row; the outgoing/target snapshots and Play again counters are kept as before. With shuffle on, only the saved order and the tapped playback index are guaranteed — the live queue view follows the shuffle walk.`

## queue-switch-fw2 — final Decisions text

Replace the **No scroll fling** decision (queue-switch-fw2/DOCS_DELTA.md line 60) with:

`- **No scroll fling.** The manager selection no longer issues its own scrollToItem(0); a fade effect resets the position instantly only when the shown-queue identity changes (selecting the already-shown active queue or activating a browsed queue keeps the list position), and the auto-locate effect skips one pass after an identity change or browse activation with a fresh bounded 1.2 s guard per switch/activation (epoch-driven).`

Add after the **animateItem stays for edits** decision:

`- **No swap placement leak.** The identity change is derived during composition, so animateItem is already off for the first composition of the new queue's rows even when a post-drop hold or a swipe-removal Undo from the previous queue is still pending; a shown-queue change also clears the stale edit hold.`

In the **Stored order is the contract** decision, replace `The switch now anchors the order at row 0;` with:

`The switch now anchors the order at row 0 for the normal shuffle behavior and at the mapped restored/tapped row when Only shuffle songs below the current song is active (that behavior's ordered prefix must end at the current row);`

## playlist-handle-fw2 — final `docs/FEATURES.md` Playlists bullet

Use this text for the `with:` block at playlist-handle-fw2/DOCS_DELTA.md line 21:

`- **Playlist management** — Drag & drop reordering with the reorder handle first on the left (the same ic_drag_handle_24dp icon, in a 36 dp leading column), followed by cover, title/data and the overflow menu; reordering persists on pause. The 36 dp column is the requested visual width; it is not the queue row's 48 dp handle hit box, and as a pre-existing limitation the handle is a non-focusable image with no TalkBack reorder action. The handle is hidden while playlists are locked, while a quick-search filter is active, or while ghost mode hides songs. Internal search, song counts and multi-select are unchanged.`

## playlist-handle-fw2 — final `docs/CODE_MAP.md` item_list.xml responsibilities

Use this text for the replacement at playlist-handle-fw2/DOCS_DELTA.md line 32:

`- **Responsibilities:** Hidden-by-default extra text view bound by SongListInfoBinder; item_list.xml also hosts the leading 36 dp drag_view used by playlist reordering (first child, so the row reads handle, cover, title/data, overflow) and keeps it gone for every other list sharing the layout. The 36 dp width is the playlist's requested visual column, not the queue song row's 48 dp handle hit box nor the queue manager's 32/48 dp; the handle has no content description or accessibility reorder action (pre-existing limitation).`

## Decisions

- **QS-1 scope:** only the restored-shuffle seed changes. Saved media order, the tapped/restored
  playback index, Play Again counters and the same-source Replace/Merge path are untouched.
  `AllSongs` keeps the row-zero anchor; `BelowCurrent` uses the mapped restored row as the
  ordered-prefix boundary (no rotation of the timeline, and the saved queue is still not presented
  as if the tapped row were first when the behavior is not active).
- **QS-2/QS-3:** every switch/activation gets a fresh 1.2 s guard (epoch-keyed reset); the first
  real saved-queue selection after a null identity fades like any other switch. No new timer or
  background work; both effects are one-shot.
- **QS-4:** the synchronous identity-change gate is derived during composition instead of waiting
  for the swap effect, and the stale edit hold is cleared on a shown-queue change. Drag
  invariants (frozen geometry/padding, handle release guard, no auto-locate during drag) and the
  shared IME pill offset are unchanged.
- **QS-5 is accepted as a documented shuffle limitation.** After activating a shuffled queue the
  list keeps its offset (the user tapped a visible row) and the Locate pill is the recovery; no
  new automatic scroll behavior was added, matching the limited-QA scope.
- **PH-1 is report-only.** The 36 dp playlist column stays as the user explicitly requested; no
  48 dp expansion or new reorder accessibility action was added. The docs no longer claim it
  matches the queue rows.

## docs/MISSING_FEATURES.md, AGENTS.md count, docs/agents/domain.md, ADRs

No feature/gap or counted-doc change: this is a focused fix of run-9 deliverables. The only ADR
change is the wording amendment to ADR-082 quoted above; no new ADR is needed.
