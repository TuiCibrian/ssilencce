# DOCS_DELTA — queue-menu-fw12c

## Root causes

- **Queue row covers blank/placeholder (MediaImage).** `MediaImage` created a
  `rememberConstraintsSizeResolver()` and attached it only to the success-branch `Image`
  (`modifier.then(sizeResolver)`). While `state` was Loading/Error it rendered `MediaPlaceholder`
  without the resolver modifier. Coil's `ConstraintsSizeResolver.size()` suspends until the first
  layout constraints arrive; because the loading placeholder removed the resolver node from the
  layout tree, the request could never resolve its size and stayed in Loading forever. The race
  depended on whether the initial Loading state recomposed the row before its first layout, which
  is why covers loaded sometimes and not others (Now Playing uses the ImageView loader, unaffected).
  Fix: `MediaImage` has one root `Box(modifier.then(sizeResolver))` that is present in every state
  (placeholder or image), with the request remembered on `(model, context, sizeResolver)`. Coil now
  resolves the row's bounded laid-out size (46/48 dp) and decodes a thumbnail at that size instead
  of a full-size image; no per-recomposition request churn.
- **Duplicate Play next entries.** Song/playlist-song menus had both `action_play_next`
  (`action_queue_next`) and `action_play_after_current` (`queue_action_play_after_current`); the
  queue row menus had both `queue_action_play_after_current` and `put_after_current_track`; the
  Song menu-customization group had both `play_next` and `play_after_current`. Now Playing's menu
  had no Play next duplicate. Removed `action_play_after_current` from both song menu XMLs, its
  click handler and the Song catalog item; removed both old queue-row entries and kept one Play
  next entry using `action_queue_next` (English now "Play next") for active and non-active shown
  queues.
- **Play next above current / non-active shown queue.** `playItemAfterCurrent` always used the
  effective next row's timeline index as the move target; when the moved row was above the current
  item, removing it shifted the current item down and inserting at the old next index placed the
  row after the old next row instead of after current. The target is now the current timeline
  index for rows before current (`moveMediaItem(from, current)`), and the next timeline index for
  rows after current. `playAfterCurrentSong` applies the same correction for an existing copy
  above current. Active named-queue persistence uses the existing `onTimelineChanged ->
  PersistentStorage.saveState(true)` path (same as drag reorder), so the timeline and saved active
  queue stay consistent. The non-active shown queue is edited through `NamedQueueRepository`.
- **Saved menu-customization migration.** `MenuCustomizationState.fromPreference` now resolves
  legacy key aliases per group (`Song`: `play_after_current -> play_next`). Mapped tokens keep their
  first saved order position; the merged key is hidden only when every saved occurrence was hidden
  (so a user who kept one of the duplicate actions visible keeps Play next visible). Saving the
  menu writes only the new keys.

## Decisions

- **Non-active shown queue "current song".** A saved queue shown without switching playback has no
  playing row. Its stored resume item (`NamedQueueEntity.resumeIndex`, the row playback resumes at)
  is treated as the "current song" for Play next: the selected stored row moves immediately after
  it via `NamedQueueRepository.moveItemAfterResume(queueId, fromIndex)`, without activating the
  queue; the resume item keeps its identity and the repository updates its stored index in the
  same Room transaction. The Play next entry is disabled on the resume row itself.
- **Obsolete English strings kept.** `put_after_current_track` and
  `queue_action_play_after_current` remain defined in `app/src/main/res/values/strings.xml` even
  though no UI references them, because localized values files still contain those keys and
  removing the default entries would introduce `ExtraTranslation` lint errors. Non-English
  strings were not touched.
- **No Room schema change, no ADR.** The repository transaction reuses existing named-queue
  tables; existing ADR-082 already covers edits on a shown saved queue. No new architectural
  decision was introduced.

## docs/FEATURES.md

- Replace in the Queue screen bullet (section 7 / queue screen) the per-item menu description with:
  `per-item menu (Play again first, Pause after this song, a single Play next entry, Load next and pause, Remove from queue)`
  and add: `Play next moves the row directly after the current song (also for rows above the current song, already played) while keeping every other row's order and persisting the active named queue; on a shown non-active saved queue it moves the stored row directly after that queue's stored resume row without activating it.`
- Add to the Queue screen bullet: `Queue row covers use the shared bounded MediaImage loader whose size resolver stays attached in every state, so thumbnails decode at the row's laid-out size and no longer stay blank/placeholder.`
- Replace mentions of the removed duplicate entries in the menu/queue rows documentation:
  remove `Play after current song`/`Put after current track` from the Play next/queue-action lists
  and keep only `Play next` (song menus, playlist-song menus, queue row menus and Song menu
  customization; legacy saved customization key `play_after_current` migrates to `play_next`).

## docs/CODE_MAP.md

- `ui/component/compose/MediaImage.kt` — **Responsibilities:** add `single root Box carrying modifier.then(rememberConstraintsSizeResolver) in placeholder/loading/success states; remembered ImageRequest on (model, context, sizeResolver); bounded thumbnail decode at laid-out size`. **Notes:** replace any statement that the size resolver is only on the success Image; record the cover-loading root cause.
- `ui/screen/queue/QueueScreen.kt` — **Responsibilities/Notes:** update per-item menu to one Play next entry enabled for `itemIndex != queueRowCurrentIndex` (rows above current included); removed `onPlayAfterCurrentClick`/`onPutAfterCurrentTrackClick`; `viewedBrowser: NamedQueueBrowser` carries `resumeIndex` used as the shown non-active queue's current row; `playNextQueueSong` calls `playItemAfterCurrent` for active queue or `playNextNamedQueueItem` for the shown saved queue and bumps `viewedQueueRevision` on change.
- `ui/screen/player/PlayerViewModel.kt` — **Responsibilities:** update Play next description: `playItemAfterCurrent` keeps rows above current supported (target current timeline index when `fromIndex < currentIndex`, next timeline index otherwise); `playAfterCurrentSong` same correction for an existing copy; `loadNamedQueueSongs` replaced by `loadNamedQueueBrowser(queueId): NamedQueueBrowser` (rows + stored resumeIndex); added `playNextNamedQueueItem(queueId, fromIndex) -> Boolean`; removed `moveToNextPosition`.
- `data/local/repository/NamedQueueRepository.kt` — **Responsibilities:** add `moveItemAfterResume(queueId, fromIndex): Boolean` (single Room transaction; moves stored item directly after the stored resume item, preserves resume media id via `writeItemOrder`, no-op/false for resume row or already-next row, never activates the queue).
- `data/model/NamedQueueBrowserEntry.kt` — **Responsibilities/Notes:** add `NamedQueueBrowser(entries, resumeIndex)` alongside `NamedQueueBrowserEntry`.
- `core/model/menu/MenuCustomizationGroup.kt` — **Responsibilities/Notes:** Song group items no longer include `play_after_current`; enum gained `legacyKeyAliases` mapping `play_after_current -> play_next`; `fromPreference` migrates aliases, keeps first order position and hides a merged key only when every saved occurrence was hidden.
- `ui/component/menu/MenuItemClickExt.kt` — **Responsibilities:** remove `R.id.action_play_after_current` branch from `Song.onSongMenu`.
- `res/menu/menu_item_song.xml`, `res/menu/menu_item_playlist_song.xml` — remove `action_play_after_current` item; keep `action_play_next` (`action_queue_next`, English "Queue next" renamed to "Play next").
- `res/values/strings.xml` — `action_queue_next` English value changed to `Play next`; `put_after_current_track` and `queue_action_play_after_current` remain defined but unused to preserve translated locale coverage.

## docs/MISSING_FEATURES.md

- No changes required.

## AGENTS.md / docs/agents/domain.md

- No changes required beyond any existing queue screen summary wording that lists the old duplicate row actions; if mentioned, list only `Play next` (with rows above current and shown non-active queue via stored resume row) and note bounded MediaImage covers.

## ADR

- No new ADR required.
