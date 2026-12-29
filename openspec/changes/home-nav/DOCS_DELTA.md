# Documentation delta for home-nav

Apply these to the docs after merging. Do not copy this file itself into the docs.

## docs/FEATURES.md

### §4 Library — replace the **Home screen** bullet

- **Home screen** — Greeting header, last added, top tracks, history, shuffle all and suggestions.
  Aurora replaces the quick-action strip with a 2x2 tile grid: the fourth tile is labelled
  "Shuffle all" and keeps the real library song-count subtitle. Recent/top artist suggestions use
  a dedicated 112 dp rail layout so each artist image renders as a full circle with a centered
  name below; the legacy 156 dp artist grid item is unchanged elsewhere.

### §5 Playlists — add after **CRUD**

- **Playlists shortcuts header** — The Playlists tab starts with a full-span header above the user
  playlists: All songs, Favorites, Recently added, Recently played, Most played and Not played
  rows open the same detail-list route as Home (`nav_detail_list` with the matching `ContentType`;
  All songs opens the Songs tab). A "Your playlists" section title and a New playlist button follow,
  then the user playlists in list or grid mode. The header rows keep the full grid width at every
  grid size, and the no-playlists message is shown inline only when the library really has no user
  playlists (not when quick search filters them out).

### §9 UI, Themes & System — update the **Aurora appearance** bullet

- Change "six primary destinations" to "five primary destinations".
- Add: "The library drawer opens from the Home header menu icon and from a left-edge swipe on
  library top-level screens (not on the player sheet or screens with horizontal swipe rows).
  The retired top-bar More slot and its expansion row are gone; lyrics is available from the
  drawer's Sound & system group, and search, artists, playlists, settings, the library categories
  and the fixed queue destination remain reachable from the drawer."

### §9 UI, Themes & System — update the **Navigation customization** bullet

- Change "the Aurora top bar entries, the Aurora More menu entries, the Aurora library-drawer groups
  (Library, Discover and Sound & system) and the legacy bottom tabs" to "the Aurora top bar entries,
  the Aurora library-drawer groups (Library, Discover and Sound & system) and the legacy bottom tabs".
- Append: "Saved Aurora top-bar states that still contain the retired `more` token are migrated by
  dropping it when read."

## docs/MISSING_FEATURES.md

No changes: these are UI/navigation refinements and no listed gap is fully closed by them.

## docs/CODE_MAP.md

Update existing entries:

- `ui/adapters/PlaylistAdapter.kt` — change the purpose line to "Multi-select playlist adapter with
  the Playlists shortcut header and user rows." Add to responsibilities: "Mixed view types: six
  `PlaylistHeaderItem` shortcut rows, a Your playlists section title, a New playlist button, an
  optional inline no-playlists row and the existing playlist rows; full-span header positions are
  exposed through `isHeaderPosition(position)` for the grid layout manager." Inputs gain "header and
  new-playlist callbacks and `showEmptyState`". Notes: "Stable ids are negative for header rows and
  `playListId` for playlists; `getIdentifier` returns null for header positions."
- `ui/adapters/HomeAdapter.kt` — note that Aurora rail children are 112 dp and the Home artist rail
  uses `item_artist_rail` (square image sized to the child) instead of the fixed 156 dp
  `item_artist` item.
- `ui/screen/library/playlists/PlaylistListFragment.kt` — responsibilities add "applyQuickSearch
  also drives the inline empty state; header clicks route All songs to nav_songs and the five
  content rows through nav_detail_list/detailArgs; New playlist opens CreatePlaylistDialog; the
  GridLayoutManager span lookup keeps header rows at full span."
- `ui/screen/library/home/HomeFragment.kt` — responsibilities add "Aurora Home header menu icon
  opens the drawer and the Aurora artist suggestion adapter uses item_artist_rail; legacy keeps the
  search navigation icon."
- `ui/component/compose/aurora/AuroraNavigation.kt` — change the summary to "Five-destination
  ribbon, grouped library drawer and unavailable rows." Responsibilities: remove "Primary/More
  navigation" and the More state; add "left-edge drawer access is owned by the activity". Inputs:
  destination/player availability, category list and navigation/search/top-tracks/last-added
  callbacks. Notes: the drawer's Sound & system group includes the lyrics destination; the retired
  More row is gone.
- `ui/component/compose/aurora/AuroraHomeActions.kt` — notes: the shuffle tile uses
  `shuffle_all_action` ("Shuffle all") while the shared `shuffle_action` key remains for other
  surfaces.
- `core/model/navigation/NavigationCustomization.kt` — responsibilities: five-entry Aurora ribbon
  catalog (More removed), drawer groups including the lyrics entry, and an Aurora-bar editor page
  with only the ribbon group.
- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — responsibilities: replace "More scrim" with
  "left-edge drawer swipe"; add the edge-swipe eligibility (library top-level destinations only,
  collapsed sheet, not the visible player sheet) and the dispatch-time horizontal gesture.
- `util/Preferences.kt` — note that `navigationCustomization` rewrites Aurora ribbon values that
  still contain the retired `more` / `-more` token.

## AGENTS.md

Repository Code Map updates:

- In the `ui/adapters/` bullet, mention the Playlists shortcut header inside `PlaylistAdapter` and
  the Aurora `item_artist_rail` used by Home suggestions.
- In the `ui/component/compose/aurora/` bullet, change "six-destination navigation, grouped
  vector-mark drawer" to "five-destination navigation, grouped vector-mark drawer", remove the
  "More" mention from the configurable entries, and note that the drawer opens from the Home header
  menu icon and a left-edge swipe on library top-level screens.
- In the `ui/screen/` library bullet, mention the Playlists tab shortcut header (All songs,
  Favorites, Recently added, Recently played, Most played, Not played, Your playlists, New
  playlist).
- In the `util/Preferences.kt` bullet, no list change is needed; the navigation customization
  migration is an internal detail.

## docs/agents/domain.md

No ADR was added; no count or reference changes.

## Decisions

- **Lyrics moved to the drawer's Sound & system group.** The removed More row had no other home;
  the drawer already held search (Discover), artists/playlists (Library) and settings (System), and
  the drawer itself is the library entry. Lyrics was the only missing destination, so it was added
  first in the Sound & system group. Existing saved drawer states keep their order and receive the
  lyrics entry through the normal "new entries appended" migration. The entry is always enabled;
  the lyrics screen already owns the no-current-song empty state.
- **Edge swipe is intentionally limited.** It starts only within 20 dp of the left edge on library
  top-level destinations, with the sheet collapsed and the touch outside the visible sheet, and it
  is not enabled on the queue/queues screens because their rows use start-to-end swipe-to-dismiss.
  The app does not claim the system left-edge back gesture; with gesture navigation the system may
  consume the edge swipe, so the Home header menu icon remains the guaranteed drawer entry point.
- **Header rows live in `PlaylistAdapter` rather than a ConcatAdapter.** The base list fragment's
  empty-view logic reads the single adapter's item count, and grid-size changes recreate that
  adapter; mixed view types plus a span-size lookup keep the header full-width in list and grid
  modes without breaking the existing empty state or adapter recreation. The inline empty row is
  driven by the unfiltered playlist list, so quick-search filtering never shows "No playlists".
- **The shuffle tile has its own string key.** `shuffle_all_action` is new and only the Aurora home
  tile uses it; `shuffle_action` still supplies the legacy Home tile and other surfaces.
- **No ADR.** These are UI/navigation refinements within ADR-036/ADR-037; no architectural decision
  or persistence change was introduced.
