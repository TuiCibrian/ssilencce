# DOCS_DELTA — play-all-header (run 7b, wave 2)

## Decisions

- The H3 row is the only play-all/shuffle control on the scoped library screens. It shows the
  source song count, the source name (folders add `· incl. subfolders`), one glass 56 dp play-order
  circle (Off → Shuffle → Randomize → Off; icon and a11y label follow the saved mode) and one
  filled 56 dp Play circle. The mode button only saves the mode, per screen type; Play calls
  `PlayerViewModel.openQueue` through `playAllFromHeader`, so queue-unify Replace/Merge, the
  current-song preserve rule and refused-creation behavior are unchanged.
- `Randomize` starts the source queue shuffled first; the typed shuffle state is applied only
  after `openQueue` reports that this request actually accepted the source queue and that queue
  is still active. Off/Shuffle/Randomize always send their own `SET_SHUFFLE_STATE`, so Shuffle
  replaces an already-active Randomize order instead of retaining it. Refused queue creation,
  failed activation, superseded requests and cancellation never change the previous queue's
  shuffle state. The saved named queue keeps the existing boolean shuffle state; per-screen mode
  is a separate preference.
- Screens with the header: Songs list and Albums list (first list item above a ConcatAdapter),
  Folders root/every concrete hierarchy level (FileAdapter header), and every detail view
  (album, artist, album artist, composer, genre, year, folder, playlist). Album/artist use the
  existing detail header row (first RecyclerView item); genre/year/folder/playlist place the same
  row in their collapsing detail header. Playlist detail keeps the header outside its
  drag-drop-wrapped RecyclerView so reordering is untouched.
- Folders: the header is not shown in flat view, at multi-volume virtual roots, or during quick
  search (same shape as the run-7 helper). Folder play and its count include subfolders.
- Top-level Artists/Album artists/Composers/Genres/Years/Playlists lists lose their floating
  shuffle FAB without gaining the header (9A lists only Folders root, Songs and Albums).
- No Room schema change, no new ADR.

## docs/CODE_MAP.md

Add:

- `core/model/library/PlayAllMode.kt` — Library play-all order and screen ownership.
  - **Purpose:** Type the saved Off/Shuffle/Randomize choice and its per-screen preference key.
  - **Responsibilities:** `PlayAllMode.next()`, value parsing, `PlayAllScreenType` keys for songs,
    albums, folders, folder/album/artist/album-artist/composer/genre/year/playlist detail.
  - **Inputs:** Persisted preference values.
  - **Outputs:** `PlayAllMode`, `PlayAllScreenType`.
  - **Dependencies:** Kotlin stdlib.
  - **Consumed by:** `Preferences`, `LibraryPlayAllHeader`, library fragments.
  - **Related files:** `util/Preferences.kt`, `ui/component/compose/library/LibraryPlayAllHeader.kt`.

- `ui/component/compose/library/LibraryPlayAllHeader.kt` — Shared H3 library play-all header.
  - **Purpose:** One Compose row for every library source: count/source on the left, play-order
    circle and filled Play circle on the right.
  - **Responsibilities:** Render `<N> songs` + source subtitle (folders add `· incl. subfolders`),
    the 56 dp `AuroraDesign.floatingCircleSize` glass mode circle with the Off/Shuffle/Randomize
    glyph, the filled primary Play circle, and content descriptions for both actions.
  - **Inputs:** `LibraryPlayAllHeaderSpec` (count, source, mode, includeSubfolders, callbacks).
  - **Outputs:** Compose row; taps forwarded to the owner.
  - **Dependencies:** Compose Material3, `AuroraDesign`, `Preferences.isAuroraAppearance`,
    `x_songs`, `play_all_mode_label`, `play_all_subtitle_with_subfolders`.
  - **Consumed by:** `PlayAllHeaderAdapter`, album/artist/playlist/genre/year/folder fragments,
    `FoldersListFragment`.
  - **Related files:** `PlayAllHeaderAdapter.kt`, `PlayAllHeaderBinding.kt`, `PlayAllMode.kt`.

- `ui/component/compose/library/PlayAllHeaderBinding.kt` — Binds a detail-header `ComposeView`
  to a fragment-owned `LibraryPlayAllHeaderSpec` snapshot.
  - **Purpose:** Keep the header composition stable while count/mode updates recompose in place.
  - **Responsibilities:** `DisposeOnViewTreeLifecycleDestroyed`, `SsilencceTheme` wrapper.
  - **Inputs:** `State<LibraryPlayAllHeaderSpec?>`, optional Modifier.
  - **Outputs:** Configured ComposeView.
  - **Dependencies:** ComposeView, Compose runtime.
  - **Consumed by:** album/artist/playlist/genre/year/folder detail fragments.
  - **Related files:** `LibraryPlayAllHeader.kt`.

- `ui/adapters/PlayAllHeaderAdapter.kt` — RecyclerView host for the library play-all header.
  - **Purpose:** Place the H3 row as the first list item on Songs/Albums.
  - **Responsibilities:** Own the snapshot state, create the ComposeView holder, add/remove the
    row when the spec becomes non-null/null with `notifyDataSetChanged`.
  - **Inputs:** `LibraryPlayAllHeaderSpec?`.
  - **Outputs:** Header row item.
  - **Dependencies:** ComposeView, `LibraryPlayAllHeader`.
  - **Consumed by:** `AbsRecyclerViewFragment` (Songs/Albums).
  - **Related files:** `LibraryPlayAllHeader.kt`, `AbsRecyclerViewFragment.kt`.

- `ui/screen/library/PlayAllPlayback.kt` — Starts a library source in the header's saved order.
  - **Purpose:** Route Play through queue-unify while applying Off/Shuffle/Randomize.
  - **Responsibilities:** `PlayerViewModel.playAllFromHeader`; Off/Shuffle map to
    `openQueue(Off/On)`, and every mode applies its typed `SET_SHUFFLE_STATE` only from the
    `openQueue` acceptance callback, after checking the accepted queue id/source key still match
    the active queue. A refused, stale or cancelled request never touches the previous queue.
  - **Inputs:** songs, `QueueSource?`, `PlayAllMode`.
  - **Outputs:** Queue activation and the accepted queue's typed shuffle state.
  - **Dependencies:** PlayerViewModel.openQueue/setShuffleModeState, `QueueSource`,
    `QueueOpenAccepted`.
  - **Consumed by:** all header-bearing library fragments.
  - **Related files:** `PlayerViewModel.kt`, `QueueSource.kt`, `QueueOpenAccepted.kt`.

- `core/model/queue/QueueOpenAccepted.kt` — Identity of an accepted source-queue request.
  - **Purpose:** Distinguish an actually applied queue activation from a request coroutine that
    merely completed (refused, superseded or cancelled).
  - **Responsibilities:** Carry the accepted queue id and source key to the optional
    `PlayerViewModel.openQueue` acceptance callback.
  - **Inputs:** `openQueue` success paths.
  - **Outputs:** `QueueOpenAccepted(queueId, sourceKey)`.
  - **Dependencies:** Kotlin stdlib.
  - **Consumed by:** `PlayerViewModel.openQueue`, `PlayAllPlayback`.
  - **Related files:** `PlayerViewModel.kt`, `PlayAllPlayback.kt`.

Update:

- `ui/component/base/AbsRecyclerViewFragment.kt` — base fragment is now RecyclerView + toolbar +
  fast-scroller + mini-player margins + optional inline quick search; it has **no shuffle FAB**
  (layout, scroll-hide, balloon, FAB margin and ShuffleModeFragment hooks removed). It owns the
  optional `supportsPlayAllHeader`/`playAllHeaderSpec` contract, wraps the content adapter in a
  `ConcatAdapter` with `PlayAllHeaderAdapter`, gives position 0 the full grid span when the header
  is present, and refreshes the spec from its adapter-data observer and `onResume`.
- `ui/screen/library/songs/SongListFragment.kt` — header spec for the all-songs source
  (`QueueSource.allSongs`), per-`SongsList` mode; Play uses the visible songs.
- `ui/screen/library/albums/AlbumListFragment.kt` — header spec over the visible albums' songs
  (`QueueSource.allSongs`), per-`AlbumsList` mode; group-shuffle FAB removed.
- `ui/screen/library/folders/FoldersListFragment.kt` — Advance-Shuffle FAB removed; the file
  header now hosts `LibraryPlayAllHeader` with the cached recursive count, folder name and
  `includeSubfolders = true`; Play fetches the recursive set and uses the `FoldersRoot` mode.
- `ui/screen/library/folders/FolderDetailFragment.kt` — detail header H3 with recursive total
  count and `· incl. subfolders`; Play uses `songsByFolder(..., includeSubfolders = true)`.
- `ui/screen/library/albums/AlbumDetailFragment.kt`,
  `ui/screen/library/artists/ArtistDetailFragment.kt` — the `item_detail_header` play/shuffle/
  search buttons are replaced by the H3 row; mode is per album/artist/album-artist/composer;
  search stays in the toolbar in portrait and landscape.
- `ui/screen/library/genres/GenreDetailFragment.kt`,
  `ui/screen/library/years/YearDetailFragment.kt`,
  `ui/screen/library/playlists/PlaylistDetailFragment.kt` — H3 row replaces the detail play/
  shuffle buttons; Play uses the visible songs and the matching source.
- `ui/screen/library/genres/GenresListFragment.kt`,
  `ui/screen/library/artists/ArtistListFragment.kt`,
  `ui/screen/library/years/YearsListFragment.kt`,
  `ui/screen/library/playlists/PlaylistListFragment.kt` — floating shuffle FAB and its callbacks
  removed; no H3 row (not in 9A).
- `data/local/repository/FolderTree.kt`, `data/local/repository/SpecialRepository.kt` —
  `folderByPath` preserves the recursive `totalSongCount`/`subfolderCount`, so the folder-detail
  H3 count matches its recursive Play set.
- `ui/screen/player/PlayerViewModel.kt` — `openQueue` accepts an optional
  `onQueueAccepted: ((QueueOpenAccepted) -> Unit)?` that fires only after this request actually
  applied the source queue and is still the newest request; the callback is also carried by a
  deferred pending request. Existing callers keep the default and behavior unchanged.
- `util/Preferences.kt` — `playAllMode(PlayAllScreenType)` / `setPlayAllMode(...)`, default Off.
- `res/layout/fragment_main_recycler.xml` — shuffle FAB removed.
- `res/layout/item_detail_header.xml`, `res/layout-land/item_detail_header.xml` — the old play/
  shuffle/search action buttons are replaced by `playAllHeader` (ComposeView).
- `res/layout/fragment_detail_list.xml`, `res/layout-land/fragment_detail_list.xml` — add the
  default-hidden `playAllHeader` row above the legacy action group (the action group remains for
  `DetailListFragment`); scoped library details hide the action group and show the header.
- `res/values/strings.xml` — add `play_all_mode_label` and
  `play_all_subtitle_with_subfolders`; the existing `x_songs`, shuffle-mode titles and
  `folder_play_all_*` keys remain in place so translated locales do not gain ExtraTranslation.

Delete:

- `ui/screen/library/folders/FolderPlayAllRow.kt` (replaced by `LibraryPlayAllHeader`).

Replace the run-7 entry near line 8633 (`FolderPlayAllRow.kt`, `FoldersListFragment.kt`,
`FileAdapter.kt`, ...) with:

- `core/model/library/PlayAllMode.kt`, `core/model/queue/QueueOpenAccepted.kt`,
  `ui/component/compose/library/LibraryPlayAllHeader.kt`,
  `PlayAllHeaderBinding.kt`, `ui/adapters/PlayAllHeaderAdapter.kt`,
  `ui/screen/library/PlayAllPlayback.kt`, `ui/component/base/AbsRecyclerViewFragment.kt`,
  `ui/screen/player/PlayerViewModel.kt`,
  `FoldersListFragment.kt`, `FolderDetailFragment.kt`, album/artist/genre/year/playlist list and
  detail fragments, `res/layout*/item_detail_header.xml`,
  `res/layout*/fragment_detail_list.xml`, `res/layout/fragment_main_recycler.xml`,
  `util/Preferences.kt`, `res/values/strings.xml` — run-7b play-all header: the floating shuffle
  FAB is gone from every library list; a shared H3 row (count + source, 56 dp glass play-order
  circle, filled Play circle) is the first list item on Songs/Albums and Folders, and replaces the
  detail play/shuffle buttons on every detail view. The per-screen saved mode cycles Off →
  Shuffle → Randomize and only saves. Play uses queue-unify through an accepted-request callback,
  so each mode applies its typed shuffle state only to the queue this request accepted (never to a
  refused, stale or cancelled previous queue), and folders include subfolders. The recursive
  folder count is preserved by FolderTree/SpecialRepository. No Room schema change.

## docs/FEATURES.md

Add after the **Hierarchical folder browsing** bullet (section 4):

- **Library play-all header** — Every playable library list points at one source row instead of a
  floating shuffle button: Songs, Albums, each Folders level and every detail view (folder, album,
  artist, album artist, composer, genre, year, playlist) show `<N> songs` with the source name
  (folders add “· incl. subfolders”), a 56 dp glass play-order circle and a filled 56 dp Play
  circle. The order circle cycles Off → Shuffle → Randomize → Off, only saves the choice and shows
  the current mode glyph; the choice is remembered per screen type. Play starts the source through
  the unified named-queue path in that order: an already-playing song that belongs to the queue is
  not interrupted, otherwise the queue switches and starts; folders play their subfolders too.
  The old floating shuffle FAB, its scroll-hide/tip and the detail-header play/shuffle buttons are
  removed, while search stays in the toolbar. Accessible labels describe both circles. No Room
  schema change.

Replace the folder-header sentence in **Hierarchical folder browsing** (section 4) with:

- Every concrete folder level starts with the same H3 library header as the rest of the library:
  `<N> songs`, the folder name plus “· incl. subfolders”, the saved play-order circle and Play.
  Play and the cached recursive count cover the folder and every subfolder below it (ghost/
  exclusion-filtered, in the folder song sort order) through the normal source-queue path; the row
  also appears at a virtual root that maps to a single folder and is hidden in the flat folder
  view, at multi-volume roots and while a quick search is active. Folder rows keep their name-only
  line; playing one song still plays only the current level.

## docs/MISSING_FEATURES.md

No change: no previously missing feature is implemented by this brief.

## AGENTS.md

In the library screens paragraph, replace “every hierarchical folder level starts with a Compose
"Play all" header that plays the folder plus its subfolders (or the same set shuffled)” with
“every playable library list and detail view carries the shared H3 play-all header (song count,
source, saved Off/Shuffle/Randomize circle and Play); folders include subfolders and the floating
shuffle FAB is gone”. In the `ui/component/base` paragraph, note that
`AbsRecyclerViewFragment` no longer owns a shuffle FAB and instead hosts the optional
`PlayAllHeaderAdapter` first item.

## docs/agents/domain.md

No change (no new ADR; ADR count unchanged).

## ADRs

No new ADR. This reuses the existing queue-unify decision (ADR-076 text is owned by docs-sync)
and changes only library UI/preference presentation.
