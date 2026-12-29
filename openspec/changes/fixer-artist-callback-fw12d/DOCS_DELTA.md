# DOCS_DELTA — fixer-artist-callback-fw12d

## Root cause

- `ArtistAdapter` prepares `ArtistImageMenu` (Set/Reset artist image) in its row/grid popup and
  single-artist selection CAB and routes clicks through `IArtistCallback.artistMenuItemClick`.
  `ArtistDetailFragment` (similar-artist rows) and `DetailListFragment` (Top artists / Recent
  artists grids) overrode that callback with `false`, so the prepared entries (and the other artist
  menu actions) were visible but dropped without launching the existing
  `AbsMainActivityFragment` picker/reset flow or any artist menu action. All other artist surfaces
  already delegated to `Artist.onArtistMenu`.

## Decisions

- Both dead callbacks now delegate with the exact clicked `Artist` parameter (for
  `ArtistDetailFragment` this is the clicked similar artist, not the page's `getArtist()`; for
  `DetailListFragment` and single-artist CAB it is the clicked/selected row artist) to
  `artist.onArtistMenu(this, menuItem)`. The call is guarded by
  `isAdded && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)` and returns `false`
  otherwise, so the fragment that registered the Activity Result launchers is the lifecycle-safe
  host and a detached/stopped fragment cannot launch the picker or reset coroutine. Existing
  `onArtistImageChanged()` hooks on both fragments already refresh the header/similar-artist adapter
  and detail-list artist adapter after set/reset.
- Audit result: `HomeFragment`, `GenreDetailFragment`, `ArtistListFragment` (`IArtistCallback`) and
  `SearchFragment` (`ISearchCallback`) already route `artist.onArtistMenu(this, menuItem)`;
  `YearAdapter` hides both actions; no other `IArtistCallback` implementations exist. No further
  dead route was found. Composers remain hidden by `ArtistImageMenu` and rejected by
  `onArtistMenu`; no legacy tag-editor activity is revived and no drawer artist surface was added.
- The obsolete "artist-image popup callback limit" observation in
  `openspec/changes/docs-sync-fw12d/DOCS_DELTA.md` and the matching limitation text in the
  maintained docs are superseded by this fix. That historical openspec record is not edited here.

## docs/FEATURES.md

Replace the parenthetical limitation and expand the reachable surfaces in the **Custom artist
images** bullet:

Old:

> The artist detail overflow (Aurora and legacy shared toolbar), the artist row/grid option popup on the Artists, Album artists and Composers lists, Home artist suggestions, genre detail artist lists and Search artist rows, and the single-artist long-press selection menu on artist lists offer **Set Artist image** and **Reset Artist image** for regular, album and split (`TagSplitResolver`) artists; composers hide both, and Set requires a non-empty artist name/song list while Reset appears only while a custom image exists. (Generic detail-list and similar-artist row popups reuse the same artist menu and refresh their images on change, but their `artistMenuItemClick` callbacks return false, so the entries there do not launch the picker/reset.)

New:

> The artist detail overflow (Aurora and legacy shared toolbar), the artist row/grid option popup on the Artists, Album artists and Composers lists, Home artist suggestions, genre detail artist lists, Search artist rows, the similar-artist row popup on artist detail, the artist grid popup on detail lists (Top artists and Recent artists), and the single-artist long-press selection menu on artist lists, Home suggestions, genre detail artist lists, detail-list artist grids and similar-artist rows offer **Set Artist image** and **Reset Artist image** for regular, album and split (`TagSplitResolver`) artists; composers hide both, and Set requires a non-empty artist name/song list while Reset appears only while a custom image exists.

## docs/CODE_MAP.md

Replace the `ArtistDetailFragment.kt` bullet under "Artist images (reachable actions, identity keying,
refresh and backup)":

Old:

> - `ui/screen/library/artists/ArtistDetailFragment.kt` - `onCreateMenu`/`onPrepareMenu` call `ArtistImageMenu.prepare(menu, getArtist())` (Aurora and legacy shared toolbar); `onArtistImageChanged()` invalidates the options menu and rebinds header item 0 plus the similar-artists `ArtistAdapter`; overflow clicks fall through to `getArtist().onArtistMenu`. Note: its `IArtistCallback.artistMenuItemClick` for the similar-artists adapter returns false, so those rows show the prepared entries but do not launch picker/reset.

New:

> - `ui/screen/library/artists/ArtistDetailFragment.kt` - `onCreateMenu`/`onPrepareMenu` call `ArtistImageMenu.prepare(menu, getArtist())` (Aurora and legacy shared toolbar); `onArtistImageChanged()` invalidates the options menu and rebinds header item 0 plus the similar-artists `ArtistAdapter`; overflow clicks fall through to `getArtist().onArtistMenu`. `IArtistCallback.artistMenuItemClick` routes the clicked similar-artist row through `artist.onArtistMenu(this, menuItem)` when the fragment host is attached and at least STARTED (returns false otherwise), so Set/Reset and the other artist menu actions launch from similar-artist popups/CAB.

Replace the combined artist-surface bullet:

Old:

> - `ui/screen/library/artists/ArtistListFragment.kt` (Artists + Album artists + Composers), `ui/screen/library/home/HomeFragment.kt`, `ui/screen/library/search/SearchFragment.kt`, `ui/screen/library/genres/GenreDetailFragment.kt`, `ui/screen/other/DetailListFragment.kt` - Override `onArtistImageChanged()` to notify their artist adapters (Home also rebinds the `HomeAdapter` including the 112 dp Aurora artist rail; Genre detail refreshes artist/album-artist/composer adapters; Search refreshes the search adapter; detail lists refresh their artist adapter). Artist-list, Home, Search and Genre detail `artistMenuItemClick` route to `artist.onArtistMenu`; `DetailListFragment.artistMenuItemClick` returns false, so its generic artist popup refreshes images but does not launch picker/reset. There is no artist-image surface in the Aurora navigation drawer (its header is only the local profile avatar), so no drawer refresh hook exists.

New:

> - `ui/screen/library/artists/ArtistListFragment.kt` (Artists + Album artists + Composers), `ui/screen/library/home/HomeFragment.kt`, `ui/screen/library/search/SearchFragment.kt`, `ui/screen/library/genres/GenreDetailFragment.kt`, `ui/screen/other/DetailListFragment.kt` - Override `onArtistImageChanged()` to notify their artist adapters (Home also rebinds the `HomeAdapter` including the 112 dp Aurora artist rail; Genre detail refreshes artist/album-artist/composer adapters; Search refreshes the search adapter; detail lists refresh their artist adapter). Artist-list, Home, Search, Genre detail, `ArtistDetailFragment` (similar artists) and `DetailListFragment` `artistMenuItemClick` route the actual clicked artist through `artist.onArtistMenu(this, menuItem)`; `ArtistDetailFragment` and `DetailListFragment` guard on an attached/STARTED fragment host. Set/Reset artist image and the shared artist menu actions therefore launch from all `ArtistAdapter` and Search artist popups/CABs; composers hide both via `ArtistImageMenu`/`onArtistMenu`. There is no artist-image surface in the Aurora navigation drawer (its header is only the local profile avatar), so no drawer refresh hook exists.

Replace the artist-image verification bullet under "Verification (fw12d)":

Old (last sentence):

> Source review also found the reused artist popups in `ArtistDetailFragment` (similar artists) and `DetailListFragment` display the prepared Set/Reset entries while their `artistMenuItemClick` callbacks return false; the reachable launch paths are artist detail overflow, Artists/Album artists/Composers list popups and single-artist CAB, Home suggestions, genre detail artist lists, Search artist rows and the single-artist selection menu.

New:

> All `IArtistCallback` implementations (Artists list, Home, Genre detail, `ArtistDetailFragment` similar artists, `DetailListFragment`) and `SearchFragment`'s `ISearchCallback` route the actual clicked artist through `artist.onArtistMenu(this, menuItem)`; the former dead callbacks in `ArtistDetailFragment` and `DetailListFragment` are fixed with an attached/STARTED host guard, so the reachable launch paths are artist detail overflow, Artists/Album artists/Composers list popups and single-artist CAB, Home suggestions, genre detail artist lists, Search artist rows, detail-list artist grids (Top artists / Recent artists), similar-artist rows on artist detail and the single-artist selection menu on all `ArtistAdapter` surfaces.

## AGENTS.md

In the `ui/screen/` bullet, update the artist-image sentence:

Old:

> `ArtistDetailFragment` prepares Set/Reset artist image in the shared Aurora/legacy overflow menu (`onCreateMenu`/`onPrepareMenu`), invalidates options and rebinds the header/similar-artists on `onArtistImageChanged()`; `ArtistListFragment`, `HomeFragment`, `SearchFragment`, `GenreDetailFragment` and `DetailListFragment` refresh their artist adapters on the same change hook (no artist-image surface exists in the Aurora drawer).

New:

> `ArtistDetailFragment` prepares Set/Reset artist image in the shared Aurora/legacy overflow menu (`onCreateMenu`/`onPrepareMenu`), invalidates options and rebinds the header/similar-artists on `onArtistImageChanged()`; `ArtistListFragment`, `HomeFragment`, `SearchFragment`, `GenreDetailFragment` and `DetailListFragment` refresh their artist adapters on the same change hook, and similar-artist rows and detail-list artist grids route row/CAB actions (including Set/Reset artist image) through `Artist.onArtistMenu` with the clicked artist and attached/STARTED fragment host (no artist-image surface exists in the Aurora drawer).

## docs/MISSING_FEATURES.md / docs/agents/domain.md / ADRs

- No MISSING_FEATURES.md gap removed; no domain.md change; no new ADR (no architectural change).

## Verification

- Format: `powershell -NoProfile -ExecutionPolicy Bypass -File scripts\ktlint.ps1 format` on
  `ArtistDetailFragment.kt` and `DetailListFragment.kt`; `ktlint.ps1 check` on both passed.
- Compile gate: shared gate with `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` — **BUILD SUCCESSFUL, exit 0**
  (first run hit a transient Kotlin backend `OutOfMemoryError` on the playstore task after
  github/fdroid; retry passed with all three tasks present in the log, `compileGithubDebugKotlin`
  and `compileFdroidDebugKotlin` UP-TO-DATE, `compilePlaystoreDebugKotlin` executed;
  log `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\fixer-artist-callback-fw12d.log`).
- Focused self-review vs `.orchestra/PATCH_BASE` (`e073fd4d45c58313726ebac135f23bd4e60b38e9`):
  only `ArtistDetailFragment.kt`, `DetailListFragment.kt` and the new
  `openspec/changes/fixer-artist-callback-fw12d/` files changed; `git diff --check` clean. No
  maintained docs, versions, tests, README, metadata, contributor info, translated strings or git
  history touched.
- Source-only; no device/adb/emulator used (no lease).
