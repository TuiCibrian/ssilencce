# DOCS_DELTA — artist-image-fw12d

## Root cause

- The batch tag-editor migration removed the last menu entry for `ArtistTagEditorActivity`, leaving
  `TagEditorViewModel.setArtistImage/resetArtistImage` unreachable, so no UI could set or reset a
  custom artist image.
- `CustomArtistImageManager` keyed flag/file lookup strictly by the exact `(Artist.id, Artist.name)`
  pair of the calling screen. Split-tag artists use synthetic `TagSplitPolicy` IDs, album artists
  resolve by name, and Home/search/list/detail surfaces can present different IDs (or whitespace/
  case-normalized names) for the same logical artist, so an image saved from one surface could be
  missed by another. No change event existed either, and the signature only changed Coil's key on
  the next independent load, leaving visible views stale.
- `BackupHelper.restoreCustomArtistPrefs` overwrote `shared_prefs/custom_artist_images.xml` on disk
  behind the process's cached `SharedPreferences` instance and did not bump artist signatures, so
  restored images could be ignored or served from a stale Coil cache entry until a process restart.

## Decisions

- Keep the existing `#<id>#<name>.jpeg` file names and `custom_artist_images.xml` / backup archive
  layout for backward compatibility. Add a lazily built, preference-listener-invalidated index that
  maps a normalized sanitized display-name suffix (`<name>.jpeg`, whitespace-collapsed, lowercase)
  to all stored files; exact `(id, name)` flags still win, and cross-surface lookups/removals match
  the normalized suffix. Setting overwrites one canonical file and removes duplicates; reset removes
  all matching files/flags. Signatures are stored under the same normalized suffix key (with legacy
  raw-name signature fallback on read), and every set/reset increments the signature monotonically.
- `CustomArtistImageManager` exposes a `changes` `SharedFlow` and monotonic `revision`.
  `AbsMainActivityFragment` collects changes while STARTED and checks the revision in `onStart`, so
  active or resumed artist surfaces rebind their image requests with the new Coil key.
- API 30+ launches `ActivityResultContracts.PickVisualMedia.ImageOnly`; API < 30 uses
  `ActivityResultContracts.GetContent("image/*")` (no new permissions). A cancelled picker is
  silent; set/reset success. failure and "nothing to reset" use AuroraFeedback with four new English
  strings.
- Composer entities hide both actions; all non-composer artists (real, album, various and split
  synthetic IDs) expose them. Reset is prepared dynamically from `hasCustomImage`.
- Custom artist image actions stay uncatalogued in `MenuCustomizationGroup` (the existing filter
  preserves uncatalogued actions) and are added to the single-artist CAB so long-press list/grid
  rows offer them without changing multi-selection behavior.
- Restore of `custom_artist_images.xml` now parses/validates the XML through the existing
  `parsePreferencesXml` path and commits with the live `SharedPreferences` API (with rollback on
  failure); after any successful artist-image restore the manager bumps signatures for known images
  and emits a change, and `restoreBackup` returns true so the existing Settings restore flow
  recreates the activity. Archive contents/format are unchanged.
- No Room schema change, no new preferences, no dependency/version change, no ADR.

## docs/FEATURES.md

Add after the **Covers** bullet (in the Library section):

"- **Custom artist images** - The artist detail overflow (Aurora and legacy), the artist row/grid
option popup (including Search artist long-press) and the single-artist long-press selection menu
offer **Set Artist image** and **Reset Artist image** for regular, album and split (`TagSplitResolver`)
artists; composers hide both and Reset appears only while a custom image exists. The system Photo
Picker (`ActivityResultContracts.PickVisualMedia`, images only) is used on Android 11+ with a
permission-free `GetContent` image picker fallback on older versions. Images are saved through
`CustomArtistImageManager` using the artist identity shared with `ArtistImageFetcher`, matched
across MediaStore, album-artist and split synthetic IDs by normalized display name; setting/resetting
bumps the stored signature so Coil memory/disk keys invalidate, emits a change event that refreshes
active artist lists, the detail header, the Home artist rail, search and other artist surfaces, and
reports success/failure through Aurora feedback. Backup/restore keeps the existing custom-artist
archive entries, restores the image flags through the live SharedPreferences API, bumps signatures
so restored images appear without stale cache entries, and recreates the UI."

## docs/CODE_MAP.md

- Replace `coil/CustomArtistImageManager.kt` entry responsibilities/notes with:
  - **Responsibilities:** Checks/gets/sets/removes custom artist images for `(artistId, artistName)`
    and `Artist`/`ArtistImage`, resolving existing images by exact `#<id>#<name>.jpeg` flag first
    and then by a lazily built, listener-invalidated normalized sanitized-name index (handles split
    synthetic IDs, album artists and whitespace/case variations); keeps the existing file naming and
    prefs (`custom_artist_images`, `artist_signatures`), migrates duplicate matches on set/reset,
    bumps a monotonic signature per canonical name, emits `changes` + `revision`, notifies
    `Artists.EXTERNAL_CONTENT_URI`, and provides `onArtistImagesRestored()` for backup restore.
  - **Dependencies:** SingletonImageLoader.execute, FileUtil, SharedPreferences,
    MediaStore.Audio.Artists, coroutines/SharedFlow, `toJPG`/`sanitize`.
  - **Consumed by:** ArtistImageFetcher, ArtistImageKeyer, AbsMainActivityFragment,
    TagEditorViewModel, BackupHelper.
  - **Notes:** 2048 px JPEG written on IO; signature keyed by canonical `.jpeg` suffix, legacy raw
    name signature read fallback; restore bumps all known signatures.
- Update `coil/fetcher/ArtistImageFetcher.kt` notes: custom image check/file resolution now matches
  the normalized artist name across surface IDs via `CustomArtistImageManager`.
- Update `coil/store/KeyerStore.kt`/`ArtistImageKeyer` note: key uses `hasCustomImage` + canonical
  signature so set/reset changes invalidate memory/disk keys.
- Update `ui/component/base/AbsMainActivityFragment.kt`:
  - **Responsibilities:** add Photo Picker (`PickVisualMedia` ImageOnly on API 30+) and permission-free
    `GetContent("image/*")` fallback on API < 30, saved/restored pending artist target, AuroraFeedback
    set/reset flows, and `CustomArtistImageManager.changes`/revision collection calling
    `onArtistImageChanged()` while STARTED and on resume when the revision changed.
  - **Inputs:** add `CustomArtistImageManager`, picked image URI, `Artist`.
  - **Outputs:** add `requestArtistImagePick`, `requestArtistImageReset`,
    `onArtistImageChanged` hook.
  - **Dependencies:** add `CustomArtistImageManager`, `AuroraFeedback`, `ActivityResultContracts`.
- Add new entry `ui/component/menu/ArtistImageMenu.kt`:
  - **Purpose:** Shared visibility rules for artist menu custom image actions.
  - **Responsibilities:** `prepare(menu, artist)` shows Set for non-empty non-composer artists and
    Reset only when `hasCustomImage` is true; `hide(menu)` clears both for adapters reusing the
    artist menu.
  - **Inputs:** `Menu`, nullable `Artist`.
  - **Dependencies:** `CustomArtistImageManager` via Koin `GlobalContext`, `Artist`.
  - **Consumed by:** ArtistAdapter, SearchAdapter, YearAdapter, ArtistDetailFragment.
- Update `ui/component/menu/MenuItemClickExt.kt` responsibilities: `Artist.onArtistMenu` handles
  `action_set_artist_image` / `action_reset_artist_image` by calling the host fragment's
  `requestArtistImagePick` / `requestArtistImageReset` (composers return false).
- Update `ui/adapters/artist/ArtistAdapter.kt` responsibilities: popup prepares `ArtistImageMenu`;
  single-artist CAB prepares Set/Reset via `onPrepareActionModeMenu` and routes those action ids to
  `artistMenuItemClick` instead of multi-song actions.
- Update `ui/adapters/SearchAdapter.kt` notes: artist row long-press/popup prepares
  `ArtistImageMenu` (hides image actions for composers and Reset without a custom image).
- Update `ui/adapters/YearAdapter.kt` notes: hides the artist-image actions inherited from the reused
  `menu_item_artist` popup.
- Update `ui/component/base/AbsMultiSelectAdapter.kt` responsibilities: exposes `selectedItems()` and
  invalidates an existing ActionMode when selection size changes so menu visibility refreshes.
- Update `ui/screen/library/artists/ArtistDetailFragment.kt` responsibilities: prepares the artist
  image overflow items (Aurora and legacy shared toolbar) in create/prepare menu, invalidates options
  after loading or image changes, and rebinds the header/similar-artists on `onArtistImageChanged`.
- Update `util/BackupHelper.kt` responsibilities/notes: `custom_artist_images.xml` restore parses and
  commits via the live `SharedPreferences` instance with rollback, calls
  `CustomArtistImageManager.onArtistImagesRestored()` after artist-image restores, and includes
  artist-image restores in the return value that triggers UI recreation (archive entries unchanged;
  custom artist image archive classification unchanged).
- Update `res/menu/` summary: `menu_item_artist.xml` and `menu_artist_detail.xml` add
  `action_set_artist_image` / `action_reset_artist_image`; `menu_media_selection.xml` adds both
  hidden by default for single-artist CAB use.
- Update `res/values/strings.xml` note: adds `artist_image_updated`,
  `artist_image_update_failed`, `artist_image_reset`, `artist_image_reset_failed` next to existing
  `set_artist_image` / `reset_artist_image` (English base file only).

## docs/MISSING_FEATURES.md / AGENTS.md / docs/agents/domain.md / ADRs

- No MISSING_FEATURES gap removed, no AGENTS.md or domain.md change, no new ADR.

## Verification

- `scripts/ktlint.ps1 format` on all touched Kotlin files — pass.
- Shared two-slot gate with `:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin
  :app:compilePlaystoreDebugKotlin` — BUILD SUCCESSFUL (first attempt transient Kotlin backend OOM;
  retry passed).
- Source-only; no device/emulator used (no lease granted to this worker).
