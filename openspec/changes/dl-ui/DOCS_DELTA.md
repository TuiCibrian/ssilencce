# DOCS_DELTA — dl-ui (run 12, downloads Compose UI)

Implements the dl-ui brief against the unchanged revision-2 contract (`MusicCatalog`, `DownloadManager`,
`YouTubeMusicMatcher`, `DownloadsFeature`; no Spotify credentials anywhere — code, strings or docs).
The canvas artifact required sign-in and could not be read; the brief's textual screen descriptions were
followed instead. Room stays v11; no version/test/metadata/README changes.

## Shared-preference alignment for dl-pipeline (exact names)

Published in `util/Preferences.kt` (compile-safe typed access; pipeline reads/writes these, UI only
surfaces `downloadsWifiOnly` in Settings and calls `DownloadManager.pauseAll()/resumeAll()`):

- `Preferences.downloadsWifiOnly` — key `downloads_wifi_only`, default `true`.
- `Preferences.downloadsPaused` — key `downloads_paused`, default `false` (pipeline-owned pause state).
- `Preferences.downloadsNoticeShown` — key `downloads_notice_shown`, default `false` (**UI-owned**).
- Reset-notice preference key: `downloads_reset_notice` (not a stored setting).

## Decisions

- **One nav destination, internal pages.** `R.id.nav_downloads` hosts `DownloadsFragment`; Home/Search/
  Detail/Queue/YouTubeForm are pages in `DownloadsUiState.page` (no serializable nav arguments needed for
  `DownloadCollection`). System Back and header Back from any sub-page return to Home; Home Back exits.
- **Link routing.** YouTube links → `YouTubeMusicMatcher.resolveUrl` → form page (screen 6). Spotify/
  Deezer track links → `MusicCatalog.resolve` → `enqueueTrack` directly; album/playlist links → detail
  page (screen 3). Detail "Download N new" calls `DownloadManager.enqueue(collection, createPlaylist)`
  with the whole collection (the manager skips already-present songs per the shared header).
- **`MusicCatalog` resolved lazily.** The ViewModel constructor takes only the always-bound
  `DownloadManager`/`YouTubeMusicMatcher`/`SongRepository`; the catalog is fetched per call via
  `GlobalContext.getOrNull()?.get<MusicCatalog>()` inside `runCatching`. Until dl-metadata binds
  `MusicCatalog`, search/resolve show the `downloads_catalog_unavailable` message instead of crashing;
  no signature change is needed when the binding lands.
- **Presence counts.** Row actions read a ViewModel-held presence map fed by `DownloadManager.presence`
  subscriptions per result/detail page, plus a job match (`downloadsJobFor` by deezerId/spotifyId/ISRC,
  then title+artist) for the queued ring %, cancel and "Choose version" states. "Finished today" filters
  by `DownloadJob.createdAt` (the only timestamp in the contract).
- **Preview player.** The choose-version sheet owns a plain `ExoPlayer` (no audio-focus handling, so it
  never ducks/steals focus), plays 15 s from the start via `previewStream` (fallback `audioStream`),
  pauses the main player through the fragment hook, and releases on sheet disposal.
- **Notice semantics.** Shown once per acceptance: "I understand" persists `downloads_notice_shown`;
  "Not now" dismisses for the session only. Settings › Downloads › "Show the downloads notice again"
  resets the flag.
- **Manifest technique.** AGP's Kotlin DSL `manifest.srcFiles(...)` does not exist in this build
  (unresolved reference at gate), and each flavor merges one manifest file. So: fdroid =
  `manifest.srcFile("src/downloads/AndroidManifest.xml")` (alias only); github =
  `manifest.srcFile("src/github/AndroidManifest.xml")` (new file duplicating the cast meta-data plus the
  same alias); playstore keeps `src/cast/AndroidManifest.xml` (no alias, verified in the merged
  manifest). The alias targets `MainActivity`; `MainActivity.openDownloadsLink` additionally checks
  `DownloadsFeature.isAvailable` and only intercepts SEND/VIEW intents whose text is a Spotify/Deezer/
  YouTube link, leaving all other VIEW/SEND handling untouched.
- **Navigation entries.** Added `downloadsOnly` items (key `downloads` in AuroraRibbon + AuroraMore,
  `drawer_downloads` in AuroraDrawerDiscover, all `ic_download_24dp` / `R.string.downloads_label`).
  `NavigationCustomizationItem.isAvailable` now also requires `DownloadsFeature.isAvailable` for those
  items, so they vanish from the ribbon/More/drawer **and** the navigation editor on playstore. The
  legacy (non-Aurora) tab bar has no Downloads entry (brief specifies drawer + More); the destination,
  share intent and Settings › Downloads remain reachable there.
- **Settings.** New `SettingsScreen.Downloads` + root row (hidden on playstore via the injected
  `DownloadsFeature`), `preferences_screen_downloads.xml` (Wi-Fi-only switch default on, fixed
  "2 songs at a time" info row, notice reset), and a `SettingsSearchIndex` filter so settings search
  hides the screen when unavailable.
- **Recent tap plays** resolves `job.outputPath` through `SongRepository.songByFilePath` (the pipeline
  rescans finished folders) and opens it as a one-song queue via the activity `PlayerViewModel`;
  missing file shows `downloads_not_in_library_yet`.

## Verification

Green via `.orchestra/build-gate.ps1` (exit 0 each): `:app:compileGithubDebugKotlin`,
`:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin`, and
`:app:processGithubDebugMainManifest` / `processFdroidDebugMainManifest` / `processPlaystoreDebugMainManifest`.
Merged-manifest check: `DownloadsActivity` alias present in github+fdroid, absent in playstore; cast
options provider present in github+playstore, absent in fdroid. Emulator screenshots were **not** taken
(only the emulator-qa worker operates devices); playstore entry-point absence is by the catalog gating
and manifest checks above.

## Docs bullets for docs-sync

### `docs/CODE_MAP.md` — add entries

- `ui/screen/download/DownloadsFragment.kt` — plain Fragment host of the Downloads flow (ComposeView,
  GhostSearch shape); consumes one-shot share links (`DownloadShareLinks`) and forwards Recent playback
  and preview-pause hooks to the activity `PlayerViewModel`.
- `ui/screen/download/DownloadsViewModel.kt` — Downloads page state machine (home link, catalog search
  paging at 350 ms debounce, album/playlist detail, presence subscriptions, queue/recent flows,
  choose-version matching, from-YouTube form incl. final-path preview); `MusicCatalog` is resolved
  lazily/null-safely until its binding lands.
- `ui/screen/download/DownloadsScreen.kt` — screen 1 (link card with Paste, progress strip, Recent 10
  with lyrics-status chips, queue/settings floating circles) plus the route, shared header and the
  one-time responsibility notice.
- `ui/screen/download/DownloadsSearch.kt` — screen 2 (Songs/Albums/Playlists tabs over the Deezer
  catalog, bottom `QuickSearchBar` pill with `searchPillChromeOffset`, presence row actions).
- `ui/screen/download/DownloadsDetail.kt` — screen 3 (cover header, "Download N new", already-in-library
  count, create-playlist `AuroraSwitchRow` default on, per-track states incl. Choose version).
- `ui/screen/download/DownloadsChooseVersionSheet.kt` — screen 4 (`AuroraSheet` with radio candidates:
  Song/Video tag, duration diff, score %, paste-YouTube-URL, Skip/Download this; dedicated 15 s
  focus-free `ExoPlayer` preview).
- `ui/screen/download/DownloadsQueue.kt` — screen 5 (In progress / Needs attention / Queued / Finished
  today sections; Pause all/Resume all/Clear finished/Retry errors; per-row cancel/retry/choose).
- `ui/screen/download/DownloadsYouTubeForm.kt` — screen 6 (candidate preview card, editable
  title/artists/album/year/cover-URL fields, cover picker, sanitized final-path preview).
- `ui/screen/download/DownloadsComponents.kt` — shared 56 dp floating circles with queue badge, covers,
  presence action (download / queued ring with % / in-library), lyrics chips, stage labels.
- `ui/screen/download/DownloadShareLinks.kt` — one-shot holder handing a shared Spotify/Deezer/YouTube
  link from `MainActivity` to `DownloadsFragment`.
- `util/Preferences.kt` — run-12 keys: `downloadsWifiOnly` (`downloads_wifi_only`, default true),
  `downloadsPaused` (`downloads_paused`, pipeline-owned), `downloadsNoticeShown`
  (`downloads_notice_shown`, UI-owned).
- `core/model/navigation/NavigationCustomization.kt` — `NavigationCustomizationItem.downloadsOnly`
  gating (hidden when `DownloadsFeature` is unavailable) and Downloads entries in the ribbon, More and
  drawer-discover groups.
- `res/xml/preferences_screen_downloads.xml` + `SettingsScreen.Downloads` + `DownloadsPreferencesFragment`
  — Settings › Downloads (Wi-Fi only, fixed-2 info, notice reset), hidden on playstore.
- `app/src/downloads/AndroidManifest.xml` / `app/src/github/AndroidManifest.xml` — share/View alias for
  open.spotify.com and Deezer links in github/fdroid only (see Decisions for the one-file-per-flavor
  manifest technique).

### `docs/FEATURES.md` — new section (Downloads, github/fdroid only)

- **Downloads home** — paste a Spotify, Deezer or YouTube link (or share one into the app), a search
  entry, a live progress strip into the queue, and the last 10 downloads with lyrics-status chips
  (tap plays). One-time responsibility notice about YouTube ToS/copyright.
- **Catalog search** — Search-music bottom pill over the Deezer catalog with Songs/Albums/Playlists
  tabs and paged results; rows show download, queued-% (tap cancels) or in-library states.
- **Album/playlist detail** — cover header, "Download N new", already-in-library count, create-playlist
  toggle (default on), per-track states including "Choose version".
- **Choose a version** — low-confidence matches open a sheet with Song/Video tags, duration diffs and
  match scores, a 15-second preview player, paste-a-YouTube-link, Skip and Download this.
- **Download queue** — In progress (step text + progress), Needs attention, Queued and Finished today
  sections with pause all/resume all, clear finished and retry errors.
- **From YouTube** — a pasted YouTube/YouTube Music link opens an editable metadata form (title,
  artists, album, year, cover URL or picked image) with a final-path preview.
- **Settings › Downloads** — download on Wi-Fi only (default on), fixed 2 simultaneous downloads,
  reset of the one-time notice. The whole feature is absent on the playstore build.

### `docs/MISSING_FEATURES.md`

- No change from this brief alone (the feature gap closes only when the pipeline/metadata workers land;
  docs-sync reconciles across run-12 deltas).

### `AGENTS.md` — Repository Code Map

- `ui/screen/download/` entry: Downloads flow (run 12) — home/search/detail/queue/choose-version/
  from-YouTube Compose screens over `MusicCatalog`/`DownloadManager`/`YouTubeMusicMatcher`, gated by
  `DownloadsFeature` (hidden on playstore); shared Spotify/Deezer link alias in the github/fdroid
  manifests only.
- `util/Preferences.kt`: add the three run-12 downloads keys named above.

### ADR (docs-sync assigns the number; amends the dl-contracts run-12 ADR)

- Add: "The downloads UI is a single nav destination with internal pages; catalog access is resolved
  lazily (null-safe) so the UI compiles and opens before the `MusicCatalog` binding lands. Flavor
  entry points (navigation catalog items via `downloadsOnly`, Settings screen, share alias manifest)
  are all gated on `DownloadsFeature.isAvailable`; the github flavor merges a combined
  cast+downloads manifest because AGP merges one manifest file per flavor in this DSL."
