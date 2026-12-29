# DOCS_DELTA — folders-playall (run 9, wave 1)

Apply these to the docs after merging. Do not copy this file itself into the docs.

## docs/FEATURES.md

Update the **Hierarchical folder browsing** bullet (section 4), replacing the sentences about the
folder header with:

- The fixed Aurora header names the current folder level (the root folder name such as "Music" or
  "Folders" at a multi-root virtual root); its breadcrumb keeps the parent levels and both stay
  readable while the list scrolls under them. Every concrete folder level starts with the same H3
  library header as the rest of the library: `<N> songs`, "Includes subfolders", the saved
  play-order circle and Play. The row fades and blurs progressively as the list scrolls (fade only
  below API 31) instead of colliding with the fixed header. Play and the cached recursive count
  cover the folder and every subfolder below it (ghost/exclusion-filtered, in the folder song sort
  order) through the normal source-queue path; the row also appears at a virtual root that maps to a
  single folder and is hidden in the flat folder view, at multi-volume roots and while a quick
  search is active. Folder rows keep their name-only line; playing one song still plays only the
  current level.

Update the **Library play-all header** bullet (section 4), replacing the sentence that describes
the circle cycling:

- The order circle opens the same centred shuffle chooser as Now Playing (Off / Shuffle /
  Randomize with icons, summaries and radio buttons, followed by More shuffle modes). Choosing a
  direct mode saves it per screen type; choosing a special mode from the existing special-mode
  sheet also saves it per screen type, marks it with a check and shows its glyph in the circle.
  Play orders the songs of that source only with the chosen special order (shuffle off) before the
  unified named-queue path starts it; no other queue is reordered. The circle no longer cycles; the
  choice is remembered per screen type and old Off/Shuffle/Randomize values migrate unchanged.

No other `docs/FEATURES.md` bullet changes.

## docs/MISSING_FEATURES.md

No bullet is removed: the library play-all header was not listed as missing, and the Now Playing
special modes already existed. No reword needed.

## docs/CODE_MAP.md

Add these entries next to the existing play-all/library entries:

- `ui/component/compose/shuffle/ShuffleModeChooser.kt`
  - **Purpose:** Shared shuffle chooser composables for Now Playing and the library play-all
    headers.
  - **Responsibilities:** `ShuffleDirectMode` (Off/Shuffle/Randomize with title, summary and icon),
    `ShuffleModeDialogContent` (centred 18 dp card, scrim, radio rows, divider and More row) and
    `SpecialShuffleModeRows` (hint + scrollable special-mode rows with shared icons, titles,
    descriptions, optional loading spinner, disabled alpha and selected check).
  - **Inputs:** selected direct/special mode, availability/busy/enabled flags, hint resource and
    callbacks.
  - **Outputs:** Composable dialog/sheet content; no persistence.
  - **Dependencies:** Compose Material3, AuroraDesign, Preferences.isAuroraAppearance,
    SpecialShuffleMode, shuffle strings.
  - **Consumed by:** `ui/screen/player/ShuffleModeDialog.kt`,
    `ui/screen/other/ShuffleModeBottomSheet.kt`,
    `ui/component/compose/library/PlayAllModePicker.kt`.
  - **Related files:** `ShuffleModeDialog.kt`, `ShuffleModeBottomSheet.kt`,
    `PlayAllModePicker.kt`.

- `ui/component/compose/library/PlayAllModePicker.kt`
  - **Purpose:** Library play-all mode chooser overlay.
  - **Responsibilities:** Wrap `ShuffleModeDialogContent` in a full-screen transparent Compose
    dialog (dim 0, own scrim) for step 1 and `SpecialShuffleModeRows` in the shared bottom-sheet
    surface/drag handle for step 2; filter composer-dependent modes by SDK; mark the selected
    special mode.
  - **Inputs:** current `PlayAllMode`, song count, callbacks.
  - **Outputs:** Composable overlays; the owner persists the selected mode.
  - **Dependencies:** Compose Dialog, BottomSheetDialogSurface, `ShuffleModeChooser`, Aurora theme.
  - **Consumed by:** `LibraryPlayAllHeader.kt`.
  - **Related files:** `LibraryPlayAllHeader.kt`, `ShuffleModeChooser.kt`.

- `ui/theme/AuroraPlayAllHeaderFade.kt`
  - **Purpose:** Progressive fade/blur for a library play-all row scrolling under the fixed Aurora
    header.
  - **Responsibilities:** Find the tagged play-all row at adapter position 0, derive 0..1 progress
    from the list scroll offset with the AuroraHeaderScroll threshold/blur formula, apply alpha and
    API 31+ RenderEffect blur, snap under reduced motion and reset on uninstall.
  - **Inputs:** RecyclerView and a target provider.
  - **Outputs:** View alpha/RenderEffect updates only while Aurora and attached.
  - **Dependencies:** RecyclerView, Preferences, `isAuroraReducedMotion`, `R.id.play_all_header_view`.
  - **Consumed by:** `AbsRecyclerViewFragment`.
  - **Related files:** `AuroraHeaderScroll.kt`, `AbsRecyclerViewFragment.kt`.

Update these entries:

- `core/model/library/PlayAllMode.kt` — replace the responsibilities/notes: `PlayAllMode` is now a
  sealed type (`Off`, `Shuffle`, `Randomize`, `Special(SpecialShuffleMode)`) with `specialMode`,
  `directShuffleState`, `fromValue` (`special:<Mode>` plus legacy `off`/`shuffle`/`randomize`) and
  `fromShuffleState`; `PlayAllScreenType` keys are unchanged. The header no longer cycles; it opens
  the shared chooser and saves the chosen direct or special mode per screen type.
- `ui/component/compose/library/LibraryPlayAllHeader.kt` — the spec gains `onModeSelected` and
  `showSourceName` (Folders hides the source name because it is the fixed toolbar title); the mode
  circle opens `PlayAllModeDialog`, then `PlayAllSpecialModeSheet`, and the icon/description follow
  the direct or special mode.
- `ui/adapters/PlayAllHeaderAdapter.kt` — tags its ComposeView with
  `R.id.play_all_header_view` so the fade controller can identify the row.
- `ui/component/base/AbsRecyclerViewFragment.kt` — installs `AuroraPlayAllHeaderFade` for list
  headers (`fadesPlayAllHeader`, defaulting to `supportsPlayAllHeader`) and removes it on
  `onDestroyView`.
- `ui/theme/AuroraHeaderScroll.kt` — reads `R.id.aurora_keep_title_visible` to keep a screen title
  readable while scrolling (Folders uses it) and exposes `isAuroraReducedMotion` internally.
- `ui/screen/player/ShuffleModeDialog.kt` — Now Playing now delegates its card to the shared
  `ShuffleModeDialogContent`, keeping its exact look and behavior.
- `ui/screen/other/ShuffleModeBottomSheet.kt` — Now Playing now delegates its rows to the shared
  `SpecialShuffleModeRows`; the sheet surface, hint, busy/disabled behavior and callbacks are
  unchanged.
- `ui/screen/player/PlayerViewModel.kt` — adds `orderSongsForPlayAll(songs, mode)`, which runs
  `ShuffleManager.applySmartShuffle` off the main thread for one source.
- `ui/screen/library/PlayAllPlayback.kt` — a special `PlayAllMode` orders the source songs, opens
  the queue with shuffle off and confirms the accepted queue; direct modes keep the existing path.
- `ui/screen/library/folders/FoldersListFragment.kt` — sets the toolbar title to the current folder
  name (root folder name or "Folders"), keeps it through `aurora_keep_title_visible`, shows only the
  ancestor breadcrumbs in the fixed app bar, tags the play-all row for the fade controller and uses
  the shared mode chooser.
- `ui/screen/library/folders/FolderDetailFragment.kt` — keeps the collapsing/toolbar folder title
  readable through `aurora_keep_title_visible` and hides the play-all card's duplicate source name
  in Aurora (the card keeps "Includes subfolders").
- `ui/screen/library/folders/FolderBreadcrumbBar.kt` — `currentIsLast` (default true) lets Folders
  render ancestors as links without marking the last ancestor as current.
- The album/artist/genre/year/playlist/folder detail and songs/albums list fragments replace the
  removed `cyclePlayAllMode()` with `onModeSelected` persistence and refresh.

## AGENTS.md

In the `ui/component/compose/library` clause of the Repository Code Map, replace the H3 header note
with: "the shared H3 play-all header shows the count/source, a play-order circle that opens the Now
Playing shuffle chooser (direct + special modes, persisted per screen type) and Play; Folders keeps
the current folder name and ancestor breadcrumbs in the fixed Aurora header and fades/blurs the
play-all row as it scrolls". In the `ui/theme` clause, mention `AuroraPlayAllHeaderFade` next to
`AuroraHeaderScroll`.

## docs/agents/domain.md

No change: ADR count and references stay the same (no new architectural decision).

## ADRs

No new ADR. This reuses the existing Aurora header treatment (ADR-036/037/073), the unified queue
path (ADR-076) and the existing special shuffle preference model; only presentation and a sealed
mode value change.

## Decisions

- **Folders title is the current level.** The toolbar title shows `FileSystemQuery.name` (root
  folder name such as "Music") and falls back to "Folders" for multi-root/virtual roots; the
  breadcrumb shows ancestors only so the current name is not duplicated. The title stays readable
  on scroll via the `aurora_keep_title_visible` tag; the folder detail uses the same tag for its
  collapsing/toolbar title. Other Aurora screens keep their fade. The play-all card hides its
  duplicate source name in Aurora on the Folders tab/detail and keeps "Includes subfolders"; legacy
  keeps the previous source-name line.
- **The play-all row stays a list row.** It keeps scrolling with its source list and gains the same
  progressive fade/blur treatment as the Aurora header title instead of being moved into the app
  bar, which would leave a fixed empty card area after scrolling. Songs and Albums list headers get
  the same treatment for consistency; detail headers keep their existing collapsing-header
  behavior.
- **Direct rows are shared verbatim with Now Playing.** The library step 1 uses the extracted
  `ShuffleModeDialogContent`; step 2 uses the extracted `SpecialShuffleModeRows` inside the same
  bottom-sheet surface and drag handle. The only library-only addition is a check on the selected
  special mode; Now Playing passes no selected special mode, so its behavior is unchanged.
- **A special choice is a saved order, not an immediate queue reorder.** It is applied to the
  source's songs when Play is pressed, with shuffle off, so it cannot reorder the currently playing
  queue just by opening the chooser. Direct Shuffle still selects standard shuffle; Randomize still
  applies after queue acceptance only.
- **Persistence encoding.** `special:<EnumName>` in the existing per-screen preference key; old
  `off`/`shuffle`/`randomize` strings parse exactly as before and unknown values fall back to Off.
- **Composer mode availability.** The library special sheet uses the same
  `ShuffleModeAvailabilityPolicy` filter (hidden below API 30) as Now Playing.
