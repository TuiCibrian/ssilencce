# DOCS_DELTA — queue-unify (run 7b)

## Decisions

- Same-source playback reuse is keyed by `QueueSource.key` (type + id/identifier), not by queue
  name. `QueueSameSourceBehavior.Replace` is the default and **always** rebuilds the target queue
  from the source's current content in the requested order, including when that source is already
  active. `Merge` keeps the existing target order and appends only source songs it lacks.
- The no-interruption rule is decided solely by the **currently playing** media id being present in
  the resulting target queue. If it is present, its identity, playhead and play/pause intent are
  preserved through that rebuild/switch (in-place `removeMediaItem`/`moveMediaItem`/`addMediaItem`
  for an active queue, or a named-queue switch with the current index/position for another queue).
  If it is absent, the requested song is activated/started. A tapped song that happens to be in an
  edited active queue is not a preserve signal.
- Active-named invariant: every source playback must have a named binding before its timeline
  replaces the active one. If an automatic queue cannot be created (20-queue limit with
  auto-delete-oldest off), the request is refused/aborted, the existing limit error is surfaced,
  and the previous active queue, timeline and playback intent stay untouched. No unnamed playing
  queue is ever created as a fallback.
- This invariant is enforced at every MediaSession timeline entry point, not only
  `PlayerViewModel.openQueue`: `PlaybackService.onSetMediaItems` binds AAOS/Auto source paths,
  library-root intents (`playMediaId(SONGS/TOP_TRACKS/...)`) and unrecognized external-controller
  requests to a source-keyed named queue. `CURRENT_QUEUE` requests keep the existing binding.
  App-UID concrete-song `setMediaItems` calls already carry the binding and do not rebind; a
  concrete list that does not match the bound queue is still rebound to a named session queue.
  Shuffle-all/server-driven group/special shuffle paths save the outgoing queue and bind a named
  `Shuffle all` queue before setting their timeline.
- "Add to queue" and "Play next" never create a queue. Without an active named queue they show the
  existing `queue_action_unavailable` message. The requested songs are deduplicated once, in request
  order, and form one block. Every requested copy already in the queue is removed from its old
  position (except the current occurrence, which stays in the timeline) and placed once in the
  block (the queued MediaItem is reused), so existing requested songs move instead of duplicating.
  Unrequested songs, including the currently playing item, stay in the queue exactly once and in
  their existing relative order. Add-to-queue appends the block at
  the end. Play-next inserts the block immediately after the current item in the active timeline
  order; when the current item is itself requested, the block starts at the current item's
  position, the current occurrence is kept and moved with `moveMediaItem` to its requested slot,
  and the request order is preserved. The current item is never removed or re-added, so its
  identity, playhead and play/pause intent are retained. With an empty timeline (saved queue only),
  the same dedup/move contract is applied to the saved named-queue rows; the saved current item is
  the anchor (its saved index is clamped into range when stale), the saved resume position is kept,
  and the queue is activated paused. Shuffle/randomize mode and its existing order are left
  untouched.
- Deleting the active queue switches to the remaining queue with the greatest `updated_at`
  (most recently used), paused at its stored resume index/position. Deleting the last queue clears
  the timeline and closes the notification.
- Header/queues-browser rename rejects an existing name with
  `named_queue_name_duplicate`; the queue-manager row keeps its existing Keep both/Replace dialog
  through the suffixing rename path.
- Legacy migration: an active binding that still resolves wins and the migration is marked done.
  Otherwise the legacy `QueueEntity` rows are matched against an existing named queue by exact
  ordered media ids; a match is bound active and gets the legacy resume index/position. With no
  match, a `Recovered queue` named queue is created (unique suffix if needed). The
  `legacy_playing_queue_migrated` marker is committed synchronously; a repeat run is a no-op and
  also rebinds an exact existing match, so it stays idempotent.
- No Room schema change. Named-queue source metadata stays in the `named_queue_sources` JSON
  preference; active binding stays in `active_named_queue_id`.
- Named-chain, repeat, A-B repeat, crossfade, Cast fallback, restore barrier, ghost filtering,
  widgets and manual creation-order queue listing keep their existing behavior.

## Corrected API contract for wave2 callers

- Call `PlayerViewModel.openQueue(queue, position, startPlaying, shuffleMode, source)` for every
  source playback. It owns Replace/Merge, active-named binding and the current-song preserve rule.
  Pass the source descriptor; do not call `MediaController.setMediaItems` directly from a wave2
  surface.
- A source key is stable for the source (type + entity id/identifier). Reusing the same key is what
  makes Replace/Merge apply; a null source creates a generic `Queue N` and has no same-source
  semantics.
- For service/AAOS/external timeline entry, use `PlaybackService.onSetMediaItems` (or a named-queue
  switch command). `onSetMediaItems` binds source paths, library roots, external requests and
  concrete lists that do not match the active queue; a direct `MediaController.setMediaItems` with
  concrete song ids is only valid after the caller has already bound a named queue. Shuffle entry
  points call `bindSessionQueue` (outgoing saved, named `Shuffle all` queue bound) before setting
  their own shuffled timeline.
- Add/Play next call `queueNext(...)`/`enqueue(...)`; they edit only the active named queue, never
  create one, keep the current item in place (or move it with `moveMediaItem` when it is itself
  requested), and never remove it. The unique requested block is appended by Add and inserted after
  the current item by Play next; request order is preserved.
- Do not add a UI fallback that clears `active_named_queue_id` to play an unnamed list. A refused
  queue creation must leave the current queue/timeline/playback untouched and report the limit.


## docs/CODE_MAP.md

Add:

- `core/model/queue/QueueSameSourceBehavior.kt` — `Replace`/`Merge` policy for a play request whose
  source already owns a named queue.
  - **Purpose:** Keep the same-source queue update rule typed and out of the UI.
  - **Responsibilities:** Declare the Replace default and Merge alternative.
  - **Inputs:** —.
  - **Outputs:** Enum consumed by `Preferences.queueSameSourceBehavior`.
  - **Dependencies:** Kotlin stdlib only.
  - **Consumed by:** `Preferences`, `PlayerViewModel.openQueue`.
  - **Related files:** `util/Preferences.kt`, `ui/screen/player/PlayerViewModel.kt`.

- `playback/LegacyPlayingQueueMigration.kt` — One-shot, idempotent migration of the pre-unification
  `QueueEntity` playing queue into a named queue.
  - **Purpose:** Bind an existing playing queue to the unified named-queue model without a Room
    schema change.
  - **Responsibilities:** Skip when `legacy_playing_queue_migrated` is set or the active binding
    resolves; match an existing named queue by exact ordered media ids and apply the legacy resume
    index/position; otherwise create `Recovered queue`; commit the binding and marker together;
    serialize concurrent callers with a `Mutex`.
  - **Inputs:** `QueueDao`, `NamedQueueDao`, app `SharedPreferences`, `playback_state`
    `SharedPreferences`, localized recovered name.
  - **Outputs:** Active `active_named_queue_id`, `legacy_playing_queue_migrated`, optional new
    named queue + items.
  - **Dependencies:** QueueDao, NamedQueueDao, QueueNamePolicy, PersistentStorage playback-state
    keys, kotlinx.coroutines Mutex.
  - **Consumed by:** `App.onCreate`, `PersistentStorage.restoreState`.
  - **Related files:** `PersistentStorage.kt`, `MainModule.kt`, `App.kt`.

Update:

- `core/model/queue/QueueSource.kt` — add `AlbumArtist` and `Composer` source kinds plus
  `QueueSource.albumArtist(name, displayName)` and `QueueSource.composer(name, displayName)`
  factories (name-keyed identifiers, so they never collide with numeric artist ids).
- `data/local/repository/NamedQueueRepository.kt` — `rename(..., uniqueSuffixOnDuplicate = true)`;
  passing false validates against `QueueNamePolicy` and throws `NamedQueueNameException(Duplicate)`
  instead of suffixing. `create` is now the automatic-start path, so the PLAY path no longer
  replaces a queue by display name.
- `ui/screen/player/PlayerViewModel.kt` — source-key Replace/Merge with the resulting queue always
  rebuilt from current source content (Merge appends); the currently playing media id decides
  preserve vs. requested-song start. Active queue updates use in-place
  `removeMediaItem`/`moveMediaItem`/`addMediaItem` so the current item is never re-added; other
  queues switch with the current index/position or the tapped song. `addToActiveQueue` deduplicates
  the requested songs into one request-order block, removes existing requested copies from their
  old positions (reusing their MediaItem), appends the block for Add, inserts it after the current
  item for Play next, keeps every unrequested song (including the current item) once, and moves the
  current occurrence with `moveMediaItem` when it is itself requested; with a saved-only empty
  timeline the same contract updates the saved queue and resume index. No active queue means no
  create. A refused queue creation leaves playback untouched. Also `renameNamedQueueStrict` and MRU
  active-queue deletion.
- `playback/PersistentStorage.kt` — inject `LegacyPlayingQueueMigration` and run it before
  `PlaybackStateWriter.awaitPendingWrites()`/queue restoration; `PREFERENCE_NAME` is now exposed
  for the migration Koin binding.
- `playback/library/LibraryProvider.kt` — constructor now takes `SharedPreferences` and
  `NamedQueueRepository`; the `CURRENT_QUEUE` root title is the active queue name and falls back to
  `queue_label`.
- `playback/PlaybackService.kt` — constructs `LibraryProvider` with preferences + named-queue
  repository. `onSetMediaItems` now binds every non-`CURRENT_QUEUE` source request (AAOS/Auto paths,
  library roots, external controllers) to a source-keyed named queue before returning the timeline;
  it applies Replace/Merge, preserves the current song/playhead when present in the target, saves
  the outgoing queue, protects old-timeline attribution with the expected-switch guard, and throws
  on a refused creation so the previous timeline stays active. A Toast surfaces the existing
  limit error for service-originated requests.
- `ui/screen/queue/QueueScreen.kt` — queue header title is the active queue name; header overflow
  gains Rename queue (strict duplicate error) in both Aurora and legacy headers.
- `ui/screen/queue/QueuesFragment.kt` — remove the separate Playing queue row; the active queue is
  the marked row in the named-queue list. Row rename uses the strict path.
- `ui/screen/lockscreen/LockScreenPlayerScreen.kt` — queue panel/title and queue button use the
  active queue name or `queue_label`.
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` — queue overflow entry uses the active queue name
  or `queue_label`.
- `core/model/action/NowPlayingAction.kt`, `core/model/action/QuickAccessAction.kt`,
  `ui/screen/MainActivity.kt`, `App.kt`, `MainModule.kt`, `ui/adapters/artist/ArtistAdapter.kt`,
  `ui/screen/library/artists/ArtistDetailFragment.kt`,
  `ui/screen/library/artists/ArtistListFragment.kt` — queue labels use `queue_label`; artist
  adapter/detail pass Artist/AlbumArtist/Composer sources accordingly.
- `res/values/strings.xml`, `res/values/arrays.xml`,
  `res/xml/preferences_screen_playback.xml`, `res/menu/menu_*detail.xml`,
  `res/menu/menu_now_playing.xml`, `res/layout*/fragment_*_player.xml` —
  `queue_label=Queue`; queue category/menu/content-description labels move off
  `playing_queue_label`; new `queue_same_source_title` + Replace/Merge entries/values
  (`pref_queue_same_source_*`, key `queue_same_source_behavior`, default `Replace`),
  `queue_source_recovered`, `named_queue_name_duplicate`, and queue wording in
  swipe/clear-queue summaries.

Replace the run-5 combined entry near line 8602 with:

- `core/model/queue/QueueSource.kt`, `core/model/queue/QueueSameSourceBehavior.kt`,
  `data/local/repository/QueueSourceStore.kt`, `data/local/repository/PlaylistQueueSync.kt`,
  `data/local/repository/NamedQueueRepository.kt`, `playback/LegacyPlayingQueueMigration.kt`,
  `ui/screen/player/PlayerViewModel.kt`, `playback/PlaybackService.kt` — unified per-source named
  queues: every source start reuses the queue whose source key matches, always rebuilds Replace
  (default) from the current source order or Merge-appends missing songs, and keeps the outgoing
  queue/position. The song currently playing decides whether playback is preserved (it is in the
  resulting queue) or the requested song starts. Add/Play next edit only the active queue, keep the
  current item and every unrequested song once, and place the unique requested block in request
  order (appended by Add, after the current item by Play next, or at the current item's position
  when the request includes it). `onSetMediaItems` enforces the
  same binding for AAOS/Auto, library-root and external-controller timelines; a refused creation
  aborts instead of playing unnamed. Deleting the active queue loads the most recently used
  remaining queue paused; deleting the last queue clears playback. A one-shot idempotent migration
  binds the legacy `QueueEntity` queue to an exact matching named queue or `Recovered queue`. The
  source map remains a JSON preference document, the 20-queue cap remains in force, and there is no
  Room schema change (ADR-076).

## docs/FEATURES.md

Replace the "Automatic queue per source" bullet with:

- **Unified named queues (one queue per source)** — There is no separate playing queue. Starting
  playback from any library list (song list, album, artist, album artist, composer, genre, year,
  folder including subfolders, playlist, smart list, favorites, search) creates or reuses the named
  queue titled after that source and makes it active; a search queue is titled `Search: <query>`.
  The previous queue keeps its own last song and position. A source that already owns a queue
  follows Settings > Playback > **When a queue for the same source exists**: **Replace** (default,
  always rebuilds from the source's current content in the requested order, including when that
  source is already active) or **Merge** (append missing songs). If the song currently playing is
  in the resulting queue, its identity, playhead and play/pause state are preserved; otherwise the
  requested song starts. Named queues are capped at 20 and creating another queue follows the
  existing auto-delete-oldest setting. If creation is refused, playback keeps the previous active
  queue and timeline; no unnamed queue is started. Sources live in a JSON
  `type + id/identifier + display name` map (no Room schema change) and the previously separate
  playing queue is migrated once to an exact matching named queue or `Recovered queue`. All
  MediaSession/AAOS/Auto/external timeline entries bind a source queue first. **Add to queue** and
  **Play next** target only the active queue, never create one, keep the current item in place (or
  move it with `moveMediaItem` when it is itself requested), and insert the unique requested block
  once in request order — appended at the end for Add, immediately after the current item for Play
  next; unrequested songs are never removed or duplicated. The saved-only empty timeline applies the
  same contract to the saved queue, paused at its saved song/position. Titles on the queue screen,
  queues browser, player overflow, lock screen and Android Auto queue node show the active queue
  name; Rename is available from the queue header overflow and the queues browser row with a clear
  duplicate-name error (ADR-076).

In the Queue screen bullet (line ~143), replace “One active playback queue, plus persistent named
queues … (ADR-041)” with:

- One active named queue, plus the remaining named queues; every queue can be saved, renamed,
  merged, deleted and switched with its own resume position. Deleting the active queue loads the
  most recently used remaining queue paused at its saved song/position; deleting the last queue
  clears playback and the notification. Duplicate rename/save names offer Keep both (suffix),
  Replace existing or Rename; header rename reports a duplicate name instead of suffixing
  (ADR-041, ADR-076).

Append to the Lock screen player bullet (line ~145): the queue panel title is the active queue
name, with a neutral Queue fallback when no named queue is active.

In the 7 player styles bullet (line ~126), change “queue” in the Aurora overflow list to “the
active queue name”.

In the Queue and playlist icons bullet (line ~168), change “the Queues browser playing-queue row”
to “the marked active row in the Queues browser”.

In the Android Auto bullet (line ~188), replace “current playback queue” with “current playback
queue named after the active queue”.

## docs/MISSING_FEATURES.md

Replace the §13 queue-screen comparison sentence:

- ssilencce: unified per-source named queues (album, artist, album artist, composer, genre, year,
  folder, playlist, search, all songs and smart lists), a Replace/Merge setting for an existing
  same-source queue, no separate playing queue, queue-local search, highlighted current song,
  position/total, …

No gap is removed from Part 1/2: §2 Queues already states there are no remaining gaps.

## ADR-076 (docs-sync owns the file)

Expected decision text: "Unified named queues". There is exactly one playback queue, always one of
the named queues; a source start owns a stable `QueueSource.key`, Replace (default) always rebuilds
from current source content and Merge appends, the currently playing song in the resulting queue
decides preserve vs. requested-song start, every MediaSession/AAOS/external setMediaItems entry
binds a source queue first, a refused creation never starts an unnamed queue, Add/Play next never
create a queue and place the unique requested block in request order (appended by Add, after the
current item by Play next) while keeping every unrequested song including the current item once,
active-queue deletion falls back to the most recently used remaining queue paused, and the legacy
`QueueEntity` queue is migrated idempotently. No Room schema change (reuses named-queue tables plus
the JSON source map).
Mark the "Playing queue plus separate saved queues" parts of ADR-041/ADR-071 as superseded by
ADR-076; keep their persistence/switch/chain/limit decisions where unchanged.
