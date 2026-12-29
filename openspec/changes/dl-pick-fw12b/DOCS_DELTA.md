# DOCS_DELTA — dl-pick-fw12b

## docs/FEATURES.md (section 12, Downloads)
Add a bullet after **Output files** (or extend the editable-form bullet in
**Audio matching & Choose version**):

- **Review & edit with library browsing** — Before a catalog download and in
  the pasted-YouTube metadata form, song metadata is reviewed/edited
  (destination folder, album-folder layout, shared album fields for
  collections, per-track title/artists/track number, cover). The Artist,
  Album artist, Album and Genre fields carry a **Browse library** button that
  opens the existing library list for that section in pick mode: scroll,
  quick-search and sort normally, tap to select (Artists, Album artists and
  Genres multi-select; Album single-select), then **Use selection** returns
  the values; Back cancels without changes and playback never starts while
  picking. Multiple values are joined with the configured multi-value tag
  separator (`Settings` tag-splitting separators, default `;`) so the library
  splits them back on read, and every field stays manually editable. Picking
  an Album also fills album artist, year and genre from that library album
  (genre = the album's most common song genre) and applies the album's cover
  through the same bounded-JPEG path as a gallery pick (clearable with
  "Use catalog cover"). The sheet/form state survives the picker round trip
  and process recreation.

## docs/CODE_MAP.md
New files (add per-file entries in the existing format):

- `app/src/main/java/com/ssilencce/ui/screen/library/LibraryPickContract.kt`
  — Purpose: shared contract for opening a library list as a value picker.
  Responsibilities: `DownloadsPickTarget` enum; nav-arg keys
  (`downloads_pick_mode`, `downloads_pick_context`); fragment-result keys and
  result-bundle builder (values, album id/artist/year/genre/cover URI);
  `Bundle.isPickMode()` / `Bundle.pickContext()` extensions; the toolbar
  confirm menu item (`PICK_CONFIRM_ITEM_ID`, check icon, always shown).
  Consumed by: Album/Artist/AlbumArtist/Genre list fragments (pick mode),
  DownloadsFragment (navigate + result listener).
- `app/src/main/java/com/ssilencce/ui/screen/download/DownloadsLibraryPick.kt`
  — Purpose: downloads-side picker glue. Responsibilities: field context keys
  (`review-artists-<n>`, `review-album`, `review-albumArtist`, `review-genre`,
  `yt-*`); `downloadsJoinedPickValues` (joins with the first configured
  tag-split separator from `Preferences.tagSplitSettings`, default `;`,
  word separators kept padded so they split back); the Compose
  `DownloadsBrowseLibraryButton` (library icon + "Browse library", spoken
  label names the section).
- `app/src/main/java/com/ssilencce/ui/screen/download/DownloadsDraftSnapshot.kt`
  — Purpose: process-recreation persistence of the editable downloads state.
  Responsibilities: `@Serializable DownloadsDraftSnapshot` (review draft,
  YouTube resolution + form fields); `DownloadsUiState.toDraftSnapshot()`;
  file store `download_review_snapshot.json` in `filesDir`
  (read/write/delete; null/empty deletes). No Room change.

Changed responsibilities (update existing entries):

- `ui/screen/download/DownloadsViewModel.kt` — `DownloadsTrackDraft` /
  `DownloadsReviewDraft` are now `@Serializable`; init restores the draft
  snapshot (IO) then persists it via a debounced (600 ms) state collector;
  new `persistDraftSnapshotNow(onDone)` (awaited write before navigating to a
  picker) and `applyLibraryPick(...)` (routes a picker result by field
  context; album picks fill album artist/year/genre and route the cover
  through `onReviewCoverPicked`/`onYtCoverPicked`).
- `ui/screen/download/DownloadsFragment.kt` — adds `browseLibrary(target,
  context)` navigation to `nav_artists`/`nav_album_artists`/`nav_albums`/
  `nav_genres` with pick args (launchSingleTop) and a fragment-result
  listener forwarding results to `DownloadsViewModel.applyLibraryPick`.
- `ui/screen/download/DownloadsScreen.kt` — `DownloadsRoute` takes
  `onBrowseLibrary`, wraps it with `persistDraftSnapshotNow`, threads it to
  the YouTube form and the review sheet.
- `ui/screen/download/DownloadsReviewEdit.kt` — `ReviewField` gains an
  optional browse button (field + button row); used for shared Album/Album
  artist/Genre and per-track Artists.
- `ui/screen/download/DownloadsYouTubeForm.kt` — `DownloadsFormField` gains
  the same optional browse button; used for Artists/Album/Album artist/Genre.
- `ui/adapters/album/AlbumAdapter.kt`, `ui/adapters/artist/ArtistAdapter.kt`,
  `ui/adapters/GenreAdapter.kt` — optional `pickMode` (default false, normal
  behaviour unchanged): tap/long-press toggles an adapter-owned selection
  (Album single-select by id; Artist/Genre multi-select by name), checked
  visuals (`isActivated` + "Selected" state description for TalkBack), play
  and overflow-menu affordances hidden, `onPickSelectionChanged` callback,
  `pickSelection()` accessor.
- `ui/screen/library/albums/AlbumListFragment.kt` — pick mode: play-all
  header (incl. its Play action) hidden, adapter wired to pick mode, toolbar
  "Use selection" confirm (enabled when a selection exists) returns the album
  name plus album artist/year/most-common genre/cover URI as a fragment
  result and pops back; `albumClick` is a no-op while picking.
- `ui/screen/library/artists/ArtistListFragment.kt` (covers Artists and
  Album artists) and `ui/screen/library/genres/GenresListFragment.kt` —
  same pick plumbing; confirm returns the selected names in selection order.
- `res/navigation/graph_main.xml` — `nav_albums`, `nav_artists`,
  `nav_album_artists`, `nav_genres` gain optional arguments
  `downloads_pick_mode` (boolean, default false) and
  `downloads_pick_context` (nullable string).
- `res/values/strings.xml` — `downloads_browse_library`,
  `downloads_browse_artists`, `downloads_browse_album_artists`,
  `downloads_browse_albums`, `downloads_browse_genres`,
  `downloads_pick_confirm`, `downloads_pick_selected`.

## docs/MISSING_FEATURES.md
No change (nothing here was listed as missing).

## AGENTS.md (Repository Code Map)
- In the `ui/screen/download/` entry (run-12 Compose downloads flow), append:
  "the Review & edit sheet and YouTube form fields (Artist, Album artist,
  Album, Genre) carry a Browse library button opening the matching library
  list in pick mode (`LibraryPickContract`); multi picks join with the
  configured tag-split separator, album picks also fill album artist/year/
  genre and apply the album cover as a bounded JPEG, and the editable draft
  is snapshotted to `filesDir/download_review_snapshot.json` so it survives
  the picker round trip and process recreation".
- In the `ui/screen/library/` area, note the four list fragments'
  `downloads_pick_mode` behaviour (selection instead of navigation, no
  playback affordances, toolbar confirm returning a fragment result).

## docs/agents/domain.md
No change (ADR count unchanged; no new ADR — this reuses existing patterns:
fragment results, JSON file stores, tag-split settings; no architectural
decision beyond the brief).

## ADR
None.

## Decisions
- **Snapshot persistence instead of `SavedStateHandle`:** the repo has no
  `SavedStateHandle` usage and no Koin saved-state wiring; a small JSON file
  in `filesDir` (written on IO, debounced collector + awaited pre-navigation
  write, restored at ViewModel init, deleted when the draft/form is gone)
  satisfies "survive the round trip and process recreation" with existing
  patterns and no DI change.
- **Join separator:** picks are joined with the first configured tag-split
  separator token from `Preferences.tagSplitSettings` (default `;` when none
  configured), regardless of whether splitting is enabled for that field —
  fields stay manually editable, so the user can adjust. Word separators
  (e.g. ` feat. `) keep their padding so the value splits back identically.
- **Album confirm is explicit, not tap-to-return:** uniform UX with the
  multi pickers — tapping selects/replaces the single album, the toolbar
  **Use selection** action returns it; tapping the selected album again
  deselects (confirm disabled).
- **Album cover "offer":** picking an album applies its cover via the
  existing gallery-cover path (bounded internal JPEG, preview visible in the
  sheet/form), clearable through the existing "Use catalog cover"/cover
  controls — no separate choice UI.
- **No pre-seeding:** the picker starts with an empty selection (the current
  field text is not parsed back into checked rows); confirm is enabled only
  after the user picks at least one value.
- **Selection identity:** albums by id (same-named albums by different
  artists stay distinct); artists/genres by name (their lists are already
  name-grouped).
- Folder checkboxes and owned-song detection were not touched (parallel
  `dl-owned-fw12b` scope); Review & edit edits stay local to the four fields
  plus the ViewModel pick/snapshot plumbing.
