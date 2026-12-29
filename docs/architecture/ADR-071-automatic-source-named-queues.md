# ADR-071: Automatic Source Named Queues and Playlist Sync

## Status

Accepted (run 5). Amends the queue-opening behavior of ADR-041: named queues, their
storage/switch model and queue-local search remain as decided there, but a playback start no
longer replaces the active named queue in place. The same-name replacement/in-place seek rule
and the separate playing-queue model are superseded by ADR-076 (run 7b); automatic source
queues, the JSON source map, playlist sync, the 20-queue cap/LRU policy, the
`playOnLoad`/`startPlaying` switch and the named chain remain in force. Related decisions:
ADR-045 (ordered session snapshots), ADR-046 (await-before-binding queue switches), ADR-056
(shuffle state) and ADR-072 (System notification default).

## Context

Musicolet keeps a separate queue for every library source the user starts playback from, so
starting another album, folder, playlist or search does not discard the previous queue or its
position. ssilencce previously called `PlayerViewModel.openQueue` for every playback start with
no source identity; the active named queue was replaced in place. Queue sources also need to be
remembered across restarts so the same album/folder/search resumes its own queue, and playlist
edits must keep playlist queues in sync without changing Room's schema. Two run-5 workers
independently added caller flags to the named-queue switch, so the merged command also had to
reconcile those extras.

## Decision

- Add a serializable `QueueSource` descriptor (`type`, optional `entityId` or `identifier`, a
  localized `displayName`, and a stable `key`). Types cover all songs, album, artist, genre,
  year, folder, playlist, favorites, search and smart lists.
- Starting playback from a source calls `NamedQueueRepository.createOrReplaceByName` and
  activates the queue through the existing atomic `SWITCH_NAMED_QUEUE` service command. A
  source-key match with the active queue seeks inside the existing (possibly edited) queue
  instead of rebuilding it. A different source with the same display name replaces that named
  queue. Callers without a meaningful source use the generic `Queue N` name.
- Persist the named-queue-id → source map as one JSON document in the default
  `SharedPreferences` (`QueueSourceStore`), specifically to avoid a Room migration for optional
  metadata. Entries are decoded on demand, pruned on delete/rename/replace/remove-others and on
  automatic eviction, and queues saved before this feature simply have no source until replayed.
- Keep the existing 20-queue hard cap. Automatic starts always evict the least recently used
  inactive queue (the outgoing active queue is protected) and show the max-queues toast; manual
  saves respect the default-on `Auto-delete oldest saved queue` setting and otherwise fail with
  the explicit limit error.
- Keep playlist-sourced queues aligned through `PlaylistQueueSync`: added songs are appended
  once, removed songs are dropped unless that song is currently playing, and playlist reordering
  is not propagated. The database update runs even when playback is not active; when the affected
  queue is active and the playback service is attached, the same add/remove operations are
  mirrored into the live timeline without interrupting playback. Favorites are covered by the
  favorites toggle and the Favorites smart-list source.
- The shared `SWITCH_NAMED_QUEUE` command accepts both caller extras added during run 5:
  `playOnLoad` (the queue-screen X opens the next saved queue paused) and `startPlaying`
  (automatic source starts may start paused). Each defaults to true; playback starts only when
  both are true, and the resolved flag is applied with `playWhenReady` before `prepare()` so
  neither caller can accidentally auto-play.
- Queue-end repeat may advance to the next saved queue through `NamedQueueChainPolicy` when the
  queue-end choice is `Jump to next queue`; the repeat pair itself is global (`RepeatPolicy`),
  not stored per named queue. The queue-screen removal path (`removeActiveNamedQueue`) deletes
  the saved queue, loads the next saved queue paused, or stops/clears playback when none remains,
  and prunes the deleted queue's source entry.
- Keep the existing Room schema. `QueueEntity` remains the single active timeline; named queues
  remain snapshots loaded into it.

## Consequences

- Every playback start creates or activates a queue, so the previous queue and its position are
  preserved by the existing outgoing-snapshot save (ADR-046). Users keep up to 20 source queues;
  automatic starts can evict the least recently used inactive queue and its position.
- Tapping a song from the active queue's own source jumps inside that queue, preserving edits
  made there. A queue started from a different source is a separate snapshot.
- Playlist edits never interrupt playback. The live mirror is best-effort: the handler is null
  outside the playback service, and a sync failure never fails the playlist mutation.
  Reordering, import/replace and backup restore do not synthesize add/remove operations, so a
  playlist queue follows explicit adds/removes only.
- The source map is optional metadata with no Room foreign key; stale entries are pruned
  opportunistically rather than transactionally. Settings restore can replace the preference
  file, after which the map reflects the restored document.
- Cast playback falls back to a timeline replacement when the atomic named-queue switch is
  unsupported; the active named-queue binding is then adopted by the fallback path.
- This ADR is source-verified only. No device/emulator QA of automatic source queues, playlist
  sync or the queue-screen removal flow was run in run 5; runtime behavior remains pending.

## Related

- ADR-036 (Aurora availability language), ADR-041 (named queues and queue-local search),
  ADR-045 (session commands/snapshots), ADR-046 (queue-switch ordering), ADR-056 (shuffle).
- `openspec/changes/queue-auto-create/`, `openspec/changes/queue-screen/`,
  `openspec/changes/repeat-two-axis/`.
