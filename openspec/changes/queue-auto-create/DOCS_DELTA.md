# Docs delta — queue-auto-create

## docs/FEATURES.md

### Replace in §1 (State persistence / named queues)
- Replace every occurrence of `Limits are 100 queues` with `Limits are 20 queues`.
- Replace `unless the opt-in Auto-delete oldest saved queue preference is on: then saving the 101st queue deletes the least recently used saved queue` with `Auto-delete oldest saved queue (on by default, can be turned off): saving the 21st queue deletes the least recently used saved queue`.
- Replace `enforce the 100-queue cap` with `enforce the 20-queue cap`.

### Add to §1 (Queue behavior), after the existing **Queue behavior** bullet
- **Automatic queue per source** — Starting playback from any library list (album, artist, genre, year, folder, playlist, search, all songs, smart lists and home rails, shuffle-all) creates a named queue for that source and activates it, so the previous queue and its position are kept. Tapping a song from the active queue's own source only jumps inside that queue instead of rebuilding it. A same-name queue is replaced and activated. Callers without a source use `Queue N`. Queue sources (`type + id/identifier + display name`) persist as a JSON preference map (no Room schema change). Named queues are capped at 20; creating another queue evicts the least recently used inactive queue and shows the max-queues toast (Musicolet behaviour, ADR-071).
- **Playlist queue live update** — Named queues started from a playlist follow playlist edits: added songs are appended once, removed songs are dropped unless that song is currently playing, and modifications made by playlist reordering do not reorder the queue. When the affected queue is active, the player timeline is updated in place (`addMediaItems`/`removeMediaItem`) without interrupting playback. Favorites playlists are covered through the favorites toggle and the Favorites smart-list source (ADR-071).

## docs/MISSING_FEATURES.md

- §2 Queues still says "No remaining feature gaps"; keep it, but replace the §13 queue-screen comparison line `ssilencce: named queues, queue-local search, highlighted current song, position/total` with `ssilencce: automatic per-source named queues (album/artist/genre/year/folder/playlist/search/all songs/smart lists), queue-local search, highlighted current song, position/total`.
- Appendix A/FEATURES references to `100-queue cap`/`100 queues` in backup restore descriptions become `20-queue cap`/`20 queues`.

## docs/CODE_MAP.md

### New files
- `core/model/queue/QueueSource.kt` — Purpose: serializable descriptor of the library list a named queue was created from. Responsibilities: source type, optional entity id or string identifier, localized display name and a stable `key` used for same-source matching; companion constructors per entity. Inputs: entity ids/names from callers. Outputs: `QueueSource` values and keys. Dependencies: kotlinx.serialization. Consumed by: `PlayerViewModel`, `QueueSourceStore`, `PlaylistQueueSync`, UI adapters/fragments. Related: `data/local/repository/QueueSourceStore.kt`. Notes: no Android types; safe to persist.
- `data/local/repository/QueueSourceStore.kt` — Purpose: persists the named-queue-id → `QueueSource` mapping outside Room. Responsibilities: read/write one JSON document in the default `SharedPreferences`, in-memory cache, playlist/favorites lookups, prune on deletion. Inputs: queue ids and `QueueSource` values. Outputs: stored sources and matching queue ids. Dependencies: `SharedPreferences`, kotlinx.serialization, `QueueSource`. Consumed by: `PlayerViewModel`, `PlaylistQueueSync`. Related: ADR-071. Notes: single process; writes use `apply`.
- `data/local/repository/PlaylistQueueSync.kt` — Purpose: propagates playlist content changes to playlist-sourced named queues and optionally to the live timeline. Responsibilities: resolve affected queues, apply add/remove (skip the playing item), update the DB through `NamedQueueRepository`, invoke the attached service handler for the active queue; failures never fail the playlist mutation. Inputs: playlist id, added/removed song ids, favorites flag. Outputs: updated queue rows and timeline add/remove callbacks. Dependencies: `NamedQueueRepository`, `QueueSourceStore`, `SharedPreferences`, `ACTIVE_NAMED_QUEUE_ID`. Consumed by: `RealPlaylistRepository`, `LibraryViewModel`, `PlaybackService`. Related: ADR-071. Notes: handler is null outside the playback service (DB-only updates).

### Updated files
- `data/local/repository/NamedQueueRepository.kt` — add `createOrReplaceByName` (same-name replace + LRU eviction for automatic starts), `updatePlaylistQueues` (append/remove with playing-item protection and resume remap) and the related result data classes.
- `data/local/repository/QueueNamePolicy.kt` — `MAX_NAMED_QUEUES` is 20; document the automatic-start eviction rule.
- `data/local/repository/PlaylistRepository.kt` — `RealPlaylistRepository` takes `PlaylistQueueSync` and syncs the Favorites playlist on favorite add/remove.
- `ui/screen/player/PlayerViewModel.kt` — source-aware `openQueue`/`openSongs`/`openPlaylist`/`openAndShuffleQueue`, automatic named-queue creation and same-source jump, same-name replacement, LRU eviction toast via `appMessage`, source-map maintenance on save/rename/delete, and the `startPlaying` named-queue switch extra.
- `playback/PlaybackService.kt` — registers the `PlaylistQueueSync` handler (add/remove on the live timeline, DB updated by the coordinator) and honors `startPlaying` on named-queue switches.
- `ui/screen/library/LibraryViewModel.kt` — syncs playlist queues after add-to-playlist and remove-from-playlist.
- `ui/adapters/song/SongAdapter.kt` — `queueSource` property passed to `openSongs`.
- `ui/component/menu/MenuItemClickExt.kt` — optional `QueueSource` on `onSongsMenu` and sources on album/artist/playlist menu play actions.
- Entity/detail adapters and fragments (`AlbumAdapter`, `ArtistAdapter`, `AlbumDetailFragment`, `ArtistDetailFragment`, `GenreDetailFragment`, `YearDetailFragment`, `FolderDetailFragment`, `FoldersListFragment`, `PlaylistDetailFragment`, `SongListFragment`, `DetailListFragment`, `HomeFragment`, `SearchFragment`/`SearchViewModel`, `GhostSearchFragment`, `YearsListFragment`) — build and pass the source descriptor for their lists.
- `ui/screen/MainActivity.kt` — globally toasts `PlayerViewModel.appMessage` (max-queues eviction) so it is visible from any screen.
- `util/Preferences.kt` — `autoDeleteOldestNamedQueue` defaults to true (the 20-queue eviction is the new default; the setting can opt out).

## ADR — docs/architecture/ADR-071-automatic-source-named-queues.md

Status: Accepted (run 5)

Context: Musicolet keeps a separate named queue for every library source the user starts playback from. ssilencce previously replaced the active named queue in place on every `PlayerViewModel.openQueue`, losing the previous queue and its position. Queue sources also need to be persisted so the same album/folder/search resumes its own queue, and playlist edits must keep playlist queues in sync without touching Room's schema.

Decision: Introduce a serializable `QueueSource` descriptor (`type`, optional `entityId`/`identifier`, localized `displayName`, stable `key`). Starting playback from a source creates or replaces (same name) a named queue through `NamedQueueRepository.createOrReplaceByName` and activates it through the existing atomic `SWITCH_NAMED_QUEUE` service command, with a `startPlaying` extra; a source-key match seeks inside the current queue instead. The id → source map lives in a single JSON document in `SharedPreferences` (`QueueSourceStore`), specifically to avoid a Room migration for optional metadata. Named queues are capped at 20 and automatic starts evict the least recently used inactive queue (the outgoing active queue is protected). Playlist-sourced queues are updated by `PlaylistQueueSync`: it mutates the queue rows and asks the playback service (when attached) to mirror add/remove operations onto the live timeline, never removing the playing item; playlist reordering is not propagated.

Consequences: Every play start creates or activates a queue; users keep up to 20 source queues and get the Musicolet max-queues toast. The previous queue's position is preserved by the existing outgoing-snapshot save. Playlist edits never interrupt playback. The source map is best-effort metadata (no Room FK), so stale entries are pruned opportunistically and queues saved before this feature have no source until replayed. Cast playback falls back to a timeline replacement when the atomic switch is unsupported. No Room schema change.

## docs/agents/domain.md

- Update the ADR count from 70 to 72 and reference ADR-071 under queue/playback decisions; ADR-072 covers the notification lifecycle.

## Decisions

- Generic callers (no meaningful source) create `Queue N` queues, as required by the brief.
- The 20-queue eviction applies to automatic queue starts always; manual saves respect the existing `auto_delete_oldest_named_queue` setting, whose default is now true.
- Playlist reordering never reorders a named queue (only explicit adds/removals sync).
- Favorites use a dedicated `Favorites` source in list/detail playback, and the favorite toggle also updates queues started from the Favorites playlist entity, so both playback paths stay in sync.

## Integration note (run-5 merge)

- `playback/PlaybackService.kt` — `SWITCH_NAMED_QUEUE` now reconciles both caller extras: `playOnLoad` (the queue-screen X loads the next saved queue paused) and `startPlaying` (automatic source starts may start paused). Playback starts only when both are true (each defaults to true); the resolved flag is applied with `playWhenReady` before `prepare()`, so neither caller can accidentally auto-play. Update the CODE_MAP entry to name both extras.
- `ui/screen/player/PlayerViewModel.kt` — `removeActiveNamedQueue` also prunes the deleted queue's `QueueSourceStore` entry, matching `deleteNamedQueue`.
