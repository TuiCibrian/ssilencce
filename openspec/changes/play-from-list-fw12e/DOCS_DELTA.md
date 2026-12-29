# DOCS_DELTA - play-from-list-fw12e

Worker: `play-from-list-fw12e` (RUN 12 fix wave 5; source worker plus bounded silent
measurement-only continuation, no source edits in continuation). No maintained docs files were
edited in this worktree. Room stays v12; no schema, preference, string, dependency, version or
test change. No new ADR.

## Touched files

- `app/src/main/java/com/ssilencce/ui/screen/player/PlayerViewModel.kt`
- `app/src/main/java/com/ssilencce/ui/screen/queue/QueueScreen.kt`
- `app/src/main/java/com/ssilencce/ui/screen/tags/TagsFragment.kt`

## Root causes

1. **Tapped song ignored by preserve-current rule.** `PlayerViewModel.openQueue` computed
   `preserveCurrentPlayback = currentMediaId != null && targetMediaIds.contains(currentMediaId)`
   in the existing source-queue branch. When the currently playing song belonged to the tapped
   playlist/list (very common with overlapping lists or the same list reopened), a row tap kept
   the old song, old playhead and old play/pause state, regardless of the tapped row. With the
   queue already active, `applyActiveQueueTimeline` only reordered around the playing item and
   never started the tapped song.
2. **Single list taps inherited shuffle / mixed order.** `openSongs` called
   `openQueue(..., shuffleMode = OpenShuffleMode.Remember)` (the default). With shuffle on (or a
   saved queue flag re-applied), tapping a row in Playlist detail or another list opened the list
   in a shuffled order instead of the shown order.
3. **Shown saved queue row tap re-applied saved shuffle.** `playNamedQueueSong` called
   `switchToNamedQueueInternal` which always sent `shuffleEnabled = target.queue.shuffleEnabled`.
   A shown non-active saved queue is browsed in stored order, but tapping a row re-enabled its
   saved shuffle flag (many queues are stored with `shuffle_enabled=true` from Remember Shuffle),
   so the played/displayed order was reordered ("mixed") instead of the viewed order.
4. **Same-source Merge applied to single taps.** When the Merge setting was on, a single list tap
   went through the same-source merge branch, keeping existing snapshot rows and appending the
   tapped list instead of playing exactly the viewed list in shown order.
5. **Inconsistent Tags tap action.** `TagsFragment.playSong` used
   `Preferences.playOptionClickBehavior` (row-menu Play setting) instead of
   `Preferences.songClickAction`, unlike `SongAdapter` row taps.

## What changed

- `ui/screen/player/PlayerViewModel.kt`
  - `openQueue` gains `startAtRequested: Boolean = false` (also stored in `PendingQueue` and
    replayed after controller connection). When true: same-source `Merge` is skipped (the source
    queue is rebuilt from the requested list in the given order), `preserveCurrentPlayback` is
    forced false, and playback starts at `position` from 0 with `startPlaying`.
  - `openSongs` (`PlayWholeList` and `PlayOnlyThisSong`) now passes `shuffleMode = OpenShuffleMode.Off`
    and `startAtRequested = true`, so every single-row song-list tap (playlist detail incl. smart
    playlists via `DetailListFragment`, album, artist, genre, folder, year, Tags, search, home
    suggestions, folder flat rows) activates the viewed list in shown order, starting at the
    tapped song, playing, with shuffle off, and without merging into an existing snapshot.
  - `playNamedQueueSong` passes `shuffleEnabledOverride = false` to
    `switchToNamedQueueInternal`, so a shown non-active saved queue row tap switches to exactly
    that queue in stored order at the tapped stored index. Resume selected queue / chain / delete
    fallback keep restoring the saved `shuffleEnabled` flag.
  - Play-all header (`PlayAllPlayback`), `onSongsMenu` Play, `DetailListFragment` Play, album
    Play button, shuffle actions and external/Auto paths keep their existing Merge/Replace,
    preserve-current and typed shuffle behavior.
- `ui/screen/queue/QueueScreen.kt`
  - Row tap on a shown non-active saved queue records the tapped queue id and stored row index
    (`viewedTapQueueId` / `viewedTapRowIndex`). While the accepted timeline is pending, the
    already-shown stored rows stay as the key-for-key bridge even when the saved queue's
    `shuffleEnabled` flag was true (the tap switch forces it off), and the highlight moves to the
    tapped stored row immediately. State is cleared on shown-queue selection change/identity
    change and when the active timeline settles.
  - The existing fw12d pending/loading guard (`queueTimelineQueueIdFlow`, `activeTimelinePending`,
    stored-row bridge, `viewedQueueId` reset) is preserved.
- `ui/screen/tags/TagsFragment.kt`
  - `playSong` row tap uses `Preferences.songClickAction` (same rule as `SongAdapter` rows).

## Decisions

- **Shown order wins for single-song taps.** An explicit row tap always opens the viewed list in
  the order shown with shuffle off, overriding the old Remember Shuffle inheritance for list row
  taps (the user reported mixed order from playlist screens and the queue selector). The
  Remember Shuffle preference/key is untouched and still applies to remaining Remember-mode
  opens (for example the artist row Play button). This is recorded as a documented behavior change
  for docs-sync.
- **Single taps bypass same-source Merge.** A single-row tap rebuilds the source queue from the
  viewed list in shown order (Replace); Merge/Replace still applies to bulk Play-all/Play/Shuffle
  actions so the explicit "When a queue for the same source exists" setting remains meaningful
  for those entry points.
- **Play-all no-interruption rule kept.** Bulk actions keep preserving a currently playing song
  that survives in the resulting queue; only single-row taps always start at the tapped song.
- **Saved queue Resume keeps saved shuffle.** Only a row tap on a shown saved queue forces stored
  order/shuffle off; Resume selected queue, queue chain and delete-fallback still restore the
  saved queue's `shuffleEnabled` flag so fw12d shuffled-target loading behavior is unchanged.
- **Device verification executed (bounded <=5 cases, measurement-only):** after lease grant,
  the silent `ssilencce-mcp` baseline was captured before mutation
  (`runtime/verify/results/run12-fw12e/play-from-list/baseline/`), own fixed measurement APK
  (`7EF13CA8...`) was built via shared `:app:assembleGithubDebug` and installed `-r` only, and
  DB-only removable fixtures were used (2 playlists `PF12E List A`/`B`, saved-shuffle queue,
  baseline active `Sub Two`). BEFORE (persist APK without fix) reproduced preserve-current on a
  second playlist row tap and saved-shuffle reapply on a shown saved-queue row tap; FIXED passed
  exact playlist tap (shown order, start row, fresh position), shown saved-queue tap (stored
  order, resume_index, shuffle off, no departed rows), media Next/Previous order + current-row
  selection, representative Album Alpha tap, and screenrecord frame proof of no reorder flash.
  Exact baseline restored raw/logical/prefs/settings (only global `Phenotype_boot_count`
  118->119), re-extracted raw baseline after SQLite checks, guest sync, final raw tar/tree/hash
  equality, graceful helper stop actual qemu exit 21.2 s, `.orchestra/DEVICE_RELEASED` written
  `2026-12-20T14:22:11-08:00`. No source changes in this continuation; see `QA_REPORT.md`.

## Documentation updates for docs-sync

### docs/FEATURES.md

- In **Unified named queues (one queue per source)**, replace the sentence about preservation:
  "If the song currently playing is in the resulting queue, its identity, playhead and play/pause
  state are preserved; otherwise the requested song starts." with wording that keeps that rule
  for bulk Play-all/Play/Shuffle source starts, and add: "Tapping a song row in any library list
  (playlist detail incl. Favorites/Recently added/Most played smart lists, album, artist, album
  artist, composer, genre, year, folder, Tags, search, home suggestions, folder flat rows, shown
  saved queue) is an explicit single-song activation: the viewed list becomes the active queue in
  the exact order shown, starting at the tapped song, playing from 0, with shuffle off. Single
  taps never preserve another playing song and never apply same-source Merge; the source queue is
  rebuilt (Replace) from the viewed list in shown order, so the played queue is exactly the one
  being viewed at the tapped row. Tags row taps follow the configured tap-on-song action
  (`songClickAction`)."
- In **Queue screen**, update the shown saved queue tap sentence: a row tap calls
  `playNamedQueueSong(queueId, storedIndex)` which switches to that saved queue in stored order at
  the tapped stored index with shuffle forced off (even if the saved queue previously had
  `shuffle_enabled=true`), so Next/Previous follow the stored order and the viewed list never
  reorders; the screen bridges the already-shown stored rows key-for-key (including for queues
  saved with shuffle on) and highlights the tapped stored row until the accepted timeline arrives,
  keeping the fw12d no-reorder-flash contract. Under standard shuffle, this applies only when the
  saved queue is activated by Resume/chain (those keep restoring the saved `shuffleEnabled` flag);
  a row tap always uses stored order with shuffle off. Replace the old "Under standard shuffle the
  live view follows the shuffle walk anchored at stored row 0..." wording for row taps
  accordingly.
- In **Smart shuffle modes** / **Queue behavior**, clarify Remember Shuffle applies to
  Remember-mode opens that still use it (for example the artist row Play button), not to library
  song-row taps, which always open in shown order with shuffle off.

### docs/CODE_MAP.md

- `ui/screen/player/PlayerViewModel.kt`: document `openQueue(..., startAtRequested: Boolean = false)`
  (and its `PendingQueue` field): when true, skip same-source Merge, skip preserve-current, start
  at the requested song from 0, playing; `openSongs` PlayWholeList/PlayOnlyThisSong pass
  `OpenShuffleMode.Off` + `startAtRequested = true`; `playNamedQueueSong` passes
  `shuffleEnabledOverride = false` to `switchToNamedQueueInternal` (optional override; default
  still restores `target.queue.shuffleEnabled`).
- `ui/screen/queue/QueueScreen.kt`: document `viewedTapQueueId`/`viewedTapRowIndex`: a shown
  non-active saved queue row tap bridges the stored rows key-for-key and highlights the tapped
  stored index even when the saved queue's `shuffleEnabled` was true; state clears on shown-queue
  change/identity change and when the active timeline settles.
- `ui/screen/tags/TagsFragment.kt`: row tap (`playSong`) uses `Preferences.songClickAction`
  consistently with `SongAdapter` rows.

### docs/architecture/ADR-076-unified-named-queues.md

- Amend Decision bullet "The no-interruption rule is decided solely by the media id that is
  currently playing..." with: "This no-interruption rule applies to bulk source starts (play-all
  header, menu Play/Shuffle actions, external/Auto entries). An explicit single-song row tap is
  always a requested-song start: it replaces the source queue with the viewed list in shown order
  (Merge is not applied), ignores the currently playing song for preservation, turns shuffle off
  and plays from the tapped song at position 0 (run-12 fw12e)."

### docs/architecture/ADR-082-queue-manual-order-and-browse.md

- Amend "A song tap is the only switch." with: "A row tap on a shown saved queue switches in the
  saved stored order at the tapped stored index with shuffle forced off, regardless of the saved
  queue's `shuffle_enabled` flag; the screen bridges the shown stored rows key-for-key and
  highlights the tapped stored row while the accepted timeline is pending. Resume selected queue,
  queue chain and delete-fallback still restore the saved `shuffleEnabled` flag (run-12 fw12e)."

### docs/MISSING_FEATURES.md / docs/agents/domain.md / AGENTS.md

- `docs/MISSING_FEATURES.md`: no change (no listed gap closed).
- `docs/agents/domain.md`: no ADR count change, no new ADR.
- `AGENTS.md` condensed `ui/screen/player/` bullet: mention single-song list taps use
  `openQueue(..., startAtRequested = true)` with `OpenShuffleMode.Off` (exact shown order, no
  Merge, no preserve-current, start at tapped song) and `playNamedQueueSong` forces stored-order
  shuffle off; `ui/screen/queue/` bullet: mention stored-row bridge/highlight for shown saved
  queue row taps.
