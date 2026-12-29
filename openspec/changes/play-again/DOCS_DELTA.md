# Docs delta — play-again

Worker: `play-again`. No docs files were edited in this worktree (per protocol); apply the
bullets below with the docs-sync agent.

## docs/FEATURES.md

Add a new bullet at the end of the **Queue screen** subsection (section 5, after the main
"Queue screen" bullet that ends with the Aurora compact glass `Locate` pill / re-tapping the
Queue tab):

- **Play again (scheduled repeats)** - The queue row overflow menu (Aurora and classic) and the
  Now Playing overflow menu add one scheduled repeat to that row ("Play again"); pressing it
  again increments the counter (max 99) and never duplicates a queue row. While repeats are
  pending the row thumbnail shows a small numeric circle on its top-right corner, and Now
  Playing shows a glass chip under the artist with "Plays N more times"; tapping the chip removes
  one repeat or all of them. Counters are queue-local (keyed by named queue + media id, stored in
  a JSON preference), survive restarts, are included in the named-queue backup entry and the
  Settings backup, and are dropped when the queue is deleted/evicted, the row/file is removed or
  the queue content is replaced. One counter is consumed at the real end of the item (automatic
  end, repeat transition or queue end) and the same item restarts immediately, so shuffle and
  randomize keep working without adding timeline rows. Explicit stop requests (sleep timer, stop
  after this song, stop position, load-next-and-pause) keep priority over a scheduled repeat;
  Cast playback does not consume counters (they stay for local playback).

Add a bullet at the end of the **Now Playing Screen** section (section 7, near the overflow /
quick-access descriptions):

- **Play again chip** - When the current row has scheduled repeats, the Aurora Now Playing
  metadata shows a glass chip under the artist ("Plays N more times"). Tapping it opens Remove one
  repeat (when more than one is pending) and Remove all repeats; the counter badge on the queue
  row thumbnail uses the same value. The Now Playing overflow also offers Play again, which adds
  one repeat to the current queue row. Legacy player styles keep the overflow action and the queue
  badge; the chip is part of the Compose Aurora chrome.

## docs/MISSING_FEATURES.md

No change needed for the current file (it has no "Play again" / roadmap F1 bullet). If a future
revision lists scheduled per-row repeats / Roadmap F1 as missing, remove that bullet: the queue
counter, badge, Now Playing chip, consumption with shuffle/randomize, removal pruning and
backup/restore are implemented.

## docs/CODE_MAP.md

Add a new entry in the `data/local/repository/` group, after `QueueSourceStore.kt`:

- **`PlayAgainStore.kt`**
  - **Purpose:** Persist scheduled "Play again" repeat counters per named queue and row.
  - **Responsibilities:** JSON document `queue id -> media id -> remaining plays` in the default
    preferences; reactive `countsFlow`; add/remove-one/remove-all/consume; prune to queue content,
    delete/evict/clear, copy on Save as and replace on backup restore; max 99 per row.
  - **Inputs:** queue id, media id, collection of valid media ids.
  - **Outputs:** `StateFlow<Map<String, Map<String, Int>>>`, resulting counters, consume boolean.
  - **Dependencies:** SharedPreferences, kotlinx.serialization.
  - **Consumed by:** `PlayerViewModel` (queue menus, Now Playing, pruning), `PlaybackService`
    (consumes at end of item/queue, source replace/eviction), `PlaylistQueueSync`, `BackupHelper`.
  - **Related files:** `QueueSourceStore.kt`, `NamedQueueRepository.kt`, `BackupEntryModels.kt`.

Add a new entry in the `ui/component/compose/` group (near the other small Compose components):

- **`playagain/ScheduledRepeatIndicators.kt`**
  - **Purpose:** Compose indicators/actions for scheduled repeats.
  - **Responsibilities:** `ScheduledRepeatBadge` (numeric glass circle for a queue row thumbnail,
    plural accessibility description) and `ScheduledRepeatChip` (glass "Plays N more times" pill
    with a dropdown offering remove one/all).
  - **Inputs:** count; remove callbacks.
  - **Outputs:** Compose UI.
  - **Dependencies:** Compose Material 3, `AuroraDesign`, `R.string`/`R.plurals` play-again keys.
  - **Consumed by:** `QueueScreen`, `AuroraPlayerScreen`.
  - **Related files:** `QueueScreen.kt`, `AuroraPlayerScreen.kt`.

Update existing entries:

- **`PlaybackService.kt`** — append to Notes: scheduled "Play again" counters are consumed once
  at the real end of the item (AUTO/REPEAT transitions and queue end) and the same item is
  re-seeked/restarted; the seek that performs the replay does not bump the interrupted item's
  skip count; explicit stop/sleep-timer flags win over a repeat; Cast transitions do not consume;
  source replace/eviction prunes counters through `PlayAgainStore`.
- **`PlayerViewModel.kt`** — append to Responsibilities/Notes: exposes
  `playAgainCountsFlow` for the active named queue, `schedulePlayAgain(mediaId)` /
  `schedulePlayAgainForCurrentSong()`, `removeScheduledRepeats(...)`, prunes counters on row
  removal, clear, queue delete/evict/rename-replace, source replace, missing-file removal and
  Save as copy.
- **`QueueScreen.kt`** — append to Notes: row overflow starts with Play again; the thumbnail shows
  the numeric repeat badge in Aurora and classic rows.
- **`AuroraPlayerScreen.kt`** — append to Notes: metadata shows the Plays N more times chip under
  the artist; overflow includes Play again.
- **`BackupHelper.kt` / `BackupEntryModels.kt`** — append: `NamedQueueBackupEntry` carries the
  optional `playAgain` map; backups write counters per queue and restore replaces the counters,
  filtered to the restored media ids (old backups decode with an empty map).
- **`PlaylistQueueSync.kt`** — append: playlist removals also drop the removed rows' repeat
  counters.
- **`MainModule.kt`** — note the `PlayAgainStore` singleton and the new constructor arguments for
  `PlaylistQueueSync`/`PlayerViewModel`.

## AGENTS.md (condensed Repository Code Map)

In the `data/` → `data/local/repository/` line, after the queue-source description, add:
`PlayAgainStore` (queue-id + media-id scheduled-repeat counters in a JSON preference, reactive
flow, consume at natural end, prune/copy/backup).

In the `playback/` → `playback/PlaybackService.kt` description, add after the named-queue
sentence: "Scheduled Play again counters are consumed at the real end of the row (auto transition,
repeat transition or queue end) and the row restarts in place; explicit stop requests win and
Cast does not consume."

In the `ui/` → `ui/screen/` queue description, add: "Queue rows show a numeric scheduled-repeat
badge on the thumbnail and Play again in the row overflow; the Aurora Now Playing metadata shows a
'Plays N more times' chip with remove one/all."

In the `util/` → BackupHelper line, add: "named-queue backup entries carry per-row scheduled
repeat counters."

## docs/agents/domain.md

No ADR count change: no new ADR is required. The counter store follows the existing JSON
preference pattern already accepted for queue sources (ADR-041/ADR-071) and adds no Room schema
change or new architectural layer.

## Decisions

- Counters are queue-local and keyed by `queueId + mediaId` (the run 7b scope note); a duplicate
  media id in one queue shares its counter (no duplicate rows are ever created).
- A counter is consumed only when the row reaches its real end. A manual skip does not consume it;
  crossfade manual-skip commits are detected by comparing the last known position with the track
  duration so they are not treated as natural ends.
- Explicit stop requests keep priority: sleep timer stop-at-current, stop-after-this-song, stop
  position and load-next-and-pause are not overridden by a scheduled repeat.
- Cast playback leaves counters untouched (they are consumed on local playback).
- The Now Playing chip is Aurora/Compose-only (new UI rule); legacy player styles still get the
  Now Playing overflow action and the queue-row badge.
- Counters are backed up both inside the Settings preference file (existing behavior) and in each
  named-queue backup entry, so a Queues-only restore keeps them.
