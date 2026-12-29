# DOCS_DELTA — ux-feedback (run 9)

Status: implemented and compile-green. No Room schema change, no version change, English
`values/strings.xml` only, no tests.

## 1. Proposed ADR — “One feedback host, one state language, 48 dp icon controls”

Create `docs/architecture/ADR-084-aurora-feedback-and-state-primitives.md` (number proposed
after ui-kit's ADR-083; renumber if docs-sync has already assigned a different next number).
Set **Status:** Accepted (run 9, explicit user decision).

### Context

User-action results were split between ~252 Toast call sites and 41 Snackbar uses with no
shared position, no shared surface and no Undo outside the queue swipe. Loading used 23
different Compose circular indicators (16–48 dp, 2–2.5 dp strokes) plus the View wavy
indicator. Several list/detail screens had text-only empty labels. Several icon-only
controls had 28–44 dp hit targets. The newly introduced `ui-kit` owns the modal/sheet
pair; this ADR owns the remaining repeated UX primitives.

### Decision

- `Context.showToast` and `Fragment.showToast` remain the only call-site API. They route to
  `AuroraFeedback` (`ui/component/feedback/`), which posts one on-demand Compose overlay
  (`AuroraSnackbarHost`) into the resumed activity's content root. The host sits above the
  mini player and bottom chrome through `FeedbackBottomInsetProvider` (peek height or
  navigation height), adds navigation-bar and IME padding, deduplicates repeated text and
  caps the pending queue. Long results and Undo use `SnackbarDuration.Long`.
- A platform Toast is used only when no host can be shown: no resumed activity
  (service/background) or the invisible `SongVideoPickerActivity` picker host. A visible
  `DialogFragment` gets its own overlay inside the dialog decor window, so sheet/dialog
  results stay visible; these are documented exceptions, not UI paths.
- Reversible UI actions offer Undo through `AuroraFeedback.showAction`: playlist-song
  removal re-inserts the exact `SongEntity` rows, saved-queue deletion restores the captured
  snapshot as a saved (not re-activated) queue, pinned-lyric removal re-adds the line.
  Row-removal flows that need the choice result keep their local snackbar host (queue swipe).
- One Compose loading glyph: `AuroraLoadingIndicator` with 18/24/28/32/48 dp call sizes and
  the shared primary color. One empty-state pair: Compose `AuroraEmptyState` and View
  `AuroraEmptyStateView` (tonal icon circle, title, optional summary and primary action).
  Determinate linear progress stays a progress indicator, not a loading state.
- `AuroraIconButton` is the icon-only control primitive: mandatory content description,
  at least 48 dp hit target, visual 36/40 dp circle, optional tonal container. Shared modal
  rows reserve at least 48 dp through `heightIn`; drag handles are 48 dp.

### Consequences

New UI must use these primitives instead of raw Toast, local Material snackbar hosts with
different surfaces, one-off circular indicators or sub-48 icon boxes. `ui-dialogs-*` should
keep their own busy spinners inside modal content but must not introduce another global
message surface. Compose `Dialog` windows are not detectable by the registry; a result raised
while one is open uses the activity host behind it, so dialog content should avoid global
messages (or host its own action inline). No polling, no background work and no Room change.

## 2. `docs/FEATURES.md`

Insert into **section 9. UI, Themes & System**, after the
`**Aurora equalizer layout**` bullet:

- **Action feedback** — Every result of a user action raised while an app screen is
  visible uses one Aurora snackbar surface above the mini player and bottom navigation
  (and above the pinned search accessory), with navigation-bar/IME insets, duplicate
  suppression and a bounded queue. DialogFragment windows host the same surface in their
  own decor window. Toasts remain only for service/background callers and the invisible
  video-picker host. Reversible actions offer Undo: queue swipe removal (existing),
  playlist-song removal, saved-queue deletion and pinned favorite-lyric removal.
- **Empty and loading states** — One empty-state language (tonal icon, title, optional
  summary and primary action) is shared by Home, every library list/detail screen, search,
  playlists, the queue manager, the queue browser, the setup folder picker and notes
  bookmarks; one loading glyph is used by Compose screens while the View indicators keep
  the existing wavy style. Determinate export/scan progress remains a linear progress bar.
- **Touch targets and icon semantics** — Icon-only controls use a shared primitive that
  keeps the 36/40 dp visual circle but expands the touch target to 48 dp and requires a
  content description (profile lyric controls, recap close, quick-search clear,
  cancel-seek, drawer edit remove and banner dismiss included). Queue and queue-manager
  drag handles and shared modal action/switch rows are at least 48 dp.

No `docs/MISSING_FEATURES.md` entries to remove; these behaviours were not tracked there.

## 3. `docs/CODE_MAP.md`

Add these entries (keep the existing per-file format):

- `ui/component/feedback/AuroraFeedback.kt` — App-wide feedback entry point.
  - **Purpose:** Route user-action results to the shared Aurora host with a Toast fallback.
  - **Responsibilities:** `show(text)`, `show(@StringRes, args)`, `showAction(...)` with
    Undo label; thread-safe dispatch through the host registry; resource resolution at
    display time.
  - **Inputs:** message text/resource + args, long flag, action label, action callback.
  - **Outputs:** enqueued snackbar or platform Toast.
  - **Dependencies:** `FeedbackHostRegistry`, `AuroraSnackbarHost`, Android Toast.
  - **Consumed by:** `extensions/ContextExt.kt`, `LibraryViewModel`, `PlayerViewModel`,
    `ProfileViewModel`, queue/profile/player surfaces.
  - **Related files:** `FeedbackHostRegistry.kt`, `AuroraSnackbar.kt`,
    `AbsSlidingMusicPanelActivity.kt`.
  - **Notes:** Toast is reserved for no resumed activity or the invisible picker activity;
    visible DialogFragments get a dialog-window overlay. No Room/background work.

- `ui/component/feedback/FeedbackHostRegistry.kt` — Activity-scoped host owner.
  - **Purpose:** Track the resumed activity and attach one transparent feedback overlay.
  - **Responsibilities:** application lifecycle callbacks, topmost visible-dialog lookup,
    on-demand activity/dialog `FeedbackOverlayView` creation/removal, ViewTree owner setup,
    per-activity bottom-inset refresh.
  - **Inputs:** `Application`, `FeedbackMessage`, activity lifecycle events.
  - **Outputs:** overlay enqueue or Toast fallback.
  - **Dependencies:** `ComponentActivity`, `DialogFragment`, `ViewTreeLifecycleOwner`,
    `AuroraSnackbarOverlay`.
  - **Consumed by:** `AuroraFeedback`, `App.kt`.
  - **Related files:** `AuroraSnackbar.kt`, `AuroraFeedback.kt`.
  - **Notes:** overlay is added only on first message and released with the activity or
    dialog window; no polling or retained Compose tree.

- `ui/component/feedback/AuroraSnackbar.kt` — Shared snackbar surface and window overlay.
  - **Purpose:** Render the Aurora snackbar and host it above bottom chrome.
  - **Responsibilities:** `AuroraSnackbarOverlay` (ComposeView in a FrameLayout, channel
    drain, inset + chrome bottom padding, dedupe/cap), `AuroraSnackbarHost(hostState)`,
    glass/tonal surface with 16 dp corners, action button and polite live region.
  - **Inputs:** `SnackbarHostState`, `FeedbackMessage`, chrome bottom px.
  - **Outputs:** visible snackbar; local scaffolds use the same host composable.
  - **Dependencies:** Material3 SnackbarHost/SnackbarData, `SsilencceTheme`,
    `AuroraDesign`, `Preferences.isAuroraAppearance`.
  - **Consumed by:** `AuroraFeedback`, `QueueScreen`, `EqualizerScreen`,
    `AudioCutterScreen`.
  - **Related files:** `AuroraFeedback.kt`, `FeedbackHostRegistry.kt`.
  - **Notes:** the View fallback overlay is full-window but not clickable outside the
    snackbar; local queue/equalizer/cutter scaffolds use the same surface and radius.

- `ui/component/compose/AuroraStateViews.kt` — Shared state primitives.
  - **Purpose:** One loading glyph and one empty state.
  - **Responsibilities:** `AuroraLoadingIndicator` (18–48 dp, shared stroke/color) and
    `AuroraEmptyState` (icon/title/summary/action).
  - **Inputs:** modifier, size, color, title, subtitle, icon res, action.
  - **Outputs:** Compose progress/empty composables.
  - **Dependencies:** Material3 indicator APIs, `EmptyView`, painterResource.
  - **Consumed by:** list/detail/profile/queue/editor screens, `QueueBrowseScreen`,
    `SongNotesScreen`, `SetupFolderPicker`.
  - **Related files:** `EmptyView.kt`, `ui/component/views/AuroraEmptyStateView.kt`.
  - **Notes:** determinate linear progress remains distinct from loading.

- `ui/component/compose/AuroraIconButton.kt` — 48 dp icon-only control.
  - **Purpose:** Keep the compact visual circle while guaranteeing the Material touch
    target and an accessible name.
  - **Responsibilities:** 48 dp minimum clickable box, 36/40 dp visual circle, required
    `contentDescription`, enabled tint/alpha, optional container color.
  - **Inputs:** onClick, description, icon res, visual/icon size, colors, enabled.
  - **Outputs:** Compose icon button.
  - **Dependencies:** Compose clickable/semantics, Material3 Icon.
  - **Consumed by:** `ProfileFavoriteLyricCarousel`, `ProfileRecapStory`,
    `QuickSearchBar`, `MiniPlayerScreen`, `AuroraPlayerScreen`, `LockScreenPlayerScreen`.
  - **Related files:** `ProfileFavoriteLyricCarousel.kt`, `ProfileRecapStory.kt`.
  - **Notes:** the visual size never doubles as the hit target.

- `ui/component/views/AuroraEmptyStateView.kt` — View/XML empty state.
  - **Purpose:** Mirror `AuroraEmptyState` for RecyclerView/list layouts.
  - **Responsibilities:** 72 dp tonal icon circle, title, optional summary and primary
    action; `setTitle`/`setText` (source-compatible), `setMessage`, `setAction`, XML attrs
    `emptyIcon`/`emptyTitle`.
  - **Inputs:** XML attrs or setters.
  - **Outputs:** empty-state View.
  - **Dependencies:** `GradientDrawable`, MaterialColors, MaterialButton, `dp`.
  - **Consumed by:** `fragment_main_recycler.xml`, `fragment_detail_list.xml` (port/land),
    `fragment_search.xml`, `fragment_playlist_detail.xml`, `home_content.xml`,
    `item_playlist_empty.xml`, `AbsRecyclerViewFragment`.
  - **Related files:** `AuroraStateViews.kt`, `EmptyView.kt`.
  - **Notes:** keeps the old binding ids (`@android:id/empty`) and `setText` source
    compatibility.

Update existing entries:

- `extensions/ContextExt.kt` — replace “toasts” in the purpose with “user feedback:
  `showToast` routes to `AuroraFeedback` and only falls back to a platform Toast when no
  activity host can be shown” and add `AuroraFeedback` to dependencies.
- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — add
  `FeedbackBottomInsetProvider` to responsibilities: reports the collapsed peek/search/nav
  height (excluding the navigation-bar inset) so the global snackbar sits above bottom
  chrome.
- `ui/component/base/AbsRecyclerViewFragment.kt` — note that `checkIsEmpty` sets the shared
  `AuroraEmptyStateView` title instead of the old `emptyText`.
- `data/local/repository/NamedQueueRepository.kt` — add `restore(snapshot)` for the Undo
  action; restores the captured queue as a saved queue and never re-activates it.
- `ui/screen/library/LibraryViewModel.kt` — note playlist-song removal shows an Undo
  action that re-inserts the removed `SongEntity` rows and re-syncs playlist queues.
- `ui/screen/profile/ProfileViewModel.kt` — note pinned-lyric removal shows an Undo action
  that re-adds the line through `UserProfileStore.saveFavoriteLyric`.
- `ui/screen/player/PlayerViewModel.kt` — note non-active named-queue deletion captures the
  queue snapshot before deleting and offers Undo through the shared host.
- `ui/component/compose/EmptyView.kt` — note it is the base used by
  `AuroraEmptyState` and the View/XML mirror.

## 4. `AGENTS.md` (condensed code map)

- In the `ui/component/compose/` bullet, after the QuickSearchBar sentence add:
  “`feedback/` owns the app-wide Aurora snackbar (`AuroraFeedback`, `FeedbackHostRegistry`,
  `AuroraSnackbarHost`) placed above the mini player/bottom chrome; `AuroraLoadingIndicator`,
  `AuroraEmptyState` and `AuroraIconButton` (48 dp hit target + required description) are the
  shared state/control primitives. `AuroraEmptyStateView` mirrors the empty state for
  View/XML lists.”
- In the `ui/component/views/` bullet, add `AuroraEmptyStateView` to the listed legacy
  views with the line “shared View/XML empty state (tonal icon, title, optional action)”.
- In the `extensions/` bullet, change the Context entry to note “`showToast` routes UI
  results to the Aurora feedback host (Toast only for background/service and the invisible
  video picker)”; visible DialogFragments host the same snackbar in their own window.

## 5. `docs/agents/domain.md`

After ADR-083 (ui-kit) is applied, add the proposed ADR-084 and update the ADR line/count to
include it. Suggested appended sentence for the long ADR paragraph:

“ADR-084 extends the shared UI standard with one app-wide Aurora feedback host (snackbar in
live UI and DialogFragment windows, Toast only for background callers and the invisible video
picker), one loading/empty-state pair and a 48 dp icon-only control primitive.”

Adjust `- docs/architecture/ADR-*.md - 81 ADRs, ADR-001 through ADR-081` to the final count
and range after docs-sync assigns the number (proposed `84 ADRs, ADR-001 through ADR-084`).

## 6. Sweep — findings and fixes

| # | Area | Finding | Fix | Files |
| --- | --- | --- | --- | --- |
| 1 | Messages | ~252 Toast call sites vs 41 Snackbar uses; no shared position/surface/Undo | `Context.showToast`/`Fragment.showToast` route to `AuroraFeedback`; one Aurora host above bottom chrome, or in the topmost DialogFragment window; Toast only for background/invisible picker | `feedback/*`, `ContextExt.kt`, `App.kt`, `AbsSlidingMusicPanelActivity.kt` |
| 2 | Local Snackbars | `DetailListFragment` manually translated a Material Snackbar above the mini player; queue/equalizer/audio-cutter hosts had different surfaces | Detail list uses the global host; the three local hosts use `AuroraSnackbarHost` (queue keeps its contextual Undo state) | `DetailListFragment.kt`, `QueueScreen.kt`, `EqualizerScreen.kt`, `AudioCutterScreen.kt` |
| 3 | Empty lists | Six View screens used three different text-only labels (headline 5, headline 6, body), and queue/queue-browser/notes Compose lists used plain text | One `AuroraEmptyStateView` (icon+title) in `fragment_main_recycler`, `fragment_detail_list` port/land, `fragment_search`, `fragment_playlist_detail`, `home_content`, `item_playlist_empty`; one `AuroraEmptyState` in queue, queue manager/browser, notes bookmarks, setup folder picker | layouts + `AbsRecyclerViewFragment.kt`, queue/notes/setup screens |
| 4 | Loading | 23 Compose circular indicators with five sizes and two stroke widths | All Compose circular loading now calls `AuroraLoadingIndicator`; the View/XML lists keep the single wavy Material style | `AuroraStateViews.kt` + 14 screens |
| 5 | Touch targets | 28 dp banner dismiss, 36/40 dp profile lyric/recap buttons, 40 dp quick-search clear, 40 dp cancel-seek, 40 dp drawer edit remove, 40 dp lyrics-sync buttons, 44 dp expressive-player action buttons, 44 dp queue-manager drag handle, 36 dp queue-row handle width, 44 dp notification color dots and UI-customizer preview toggle | `AuroraIconButton` (48 dp hit, 36/40 visual), explicit 48 dp boxes/wrappers, 48 dp drag handles, expressive buttons 48 dp layout with 4 dp insets (40 dp visual), `heightIn(48)` on shared switch/action rows and scheduled-repeat chip | see §6.1 |
| 6 | Icon semantics | Add-to-playlist clear icon had `contentDescription = null` | `stringResource(R.string.clear_action)`; automated scan of all `IconButton` bodies found no remaining null description | `AddToPlaylistDialog.kt` |
| 7 | Shared rows | `AuroraSwitchRow` and `AuroraActionRow` intrinsic height could be 44 dp; scheduled-repeat chip was a ~26 dp clickable | `heightIn(min = 48.dp)` on both rows; 48 dp click wrapper with 26 dp visual chip | `container/AuroraRows.kt`, `playagain/ScheduledRepeatIndicators.kt` |
| 8 | Search fields | Library lists use the 48 dp `QuickSearchBar` pill; Settings search uses an `OutlinedTextField` inside a centered modal; the Search destination keeps its own voice/filter field | Left as different jobs (modal input vs list accessory vs full search screen); documented, no unsafe merge | `QuickSearchBar.kt`, `SettingsSearchDialog.kt`, `SearchFragment.kt` |
| 9 | Headers | The Queues manager is a top-level nav category with an in-list title (no back button) while other top-level Compose screens use `CollapsibleAppBarScaffold` | Left unchanged: adding a back button would be wrong for a top-level destination; its empty/loading language is unified instead | `QueuesFragment.kt` |
| 10 | Switches/checkboxes | Switches are used for immediate settings; checkboxes only in multi-select lists; no setting was found using a checkbox for an on/off preference | No change; confirmed consistent | app-wide scan |

### 6.1 Touch-target audit (fixed)

`AuroraIconButton` applied to:
- `ProfileFavoriteLyricCarousel`: 40 dp manage/remove, 36 dp move up/down/delete.
- `ProfileRecapStory`: 36 dp close (shared and standalone header).
- `QuickSearchBar`: 40 dp clear.
- `MiniPlayerScreen`, `AuroraPlayerScreen`, `LockScreenPlayerScreen`: 40 dp cancel-seek.
- `AuroraNavigation`: 40 dp drawer edit remove → 48 dp box (visual 22 dp marker kept).
- `UiCustomizerScreen`: 28 dp banner dismiss → 48 dp box (24 dp icon kept).
- `LyricsSyncEditor`: 40 dp hold-repeat circle → 48 dp click box, 40 dp visual circle.
- `fragment_expressive_player.xml` (port/land): six 44 dp MaterialButtons → 48 dp layout
  with 4 dp insets, preserving the 40 dp visual circle.
- `NotificationBackgroundColorDialog`: 44 dp color dots → 48 dp click wrappers with 44 dp
  visual dots.
- `UiCustomizerScreen`: 44 dp preview play/pause → 48 dp click wrapper with 44 dp visual
  circle.
- `QueuesFragment`: 44 dp drag handle → 48 dp.
- `QueueScreen`: 36×48 dp row drag handle → 48×48 dp.

### 6.2 Documented Toast exceptions

1. `AuroraFeedback` fallback when no resumed app activity exists (services, background
   work, app finishing).
2. `SongVideoPickerActivity`: invisible picker host with no content UI.

No other `Toast.makeText` call remains in `app/src/main`. Visible `DialogFragment` windows
get an overlay inside their own decor window; Compose `Dialog` windows are not detectable and
should not raise global results while open.

## 7. Decisions (ambiguities resolved)

- **Keep the `showToast` API** instead of editing ~252 call sites: the extension is now the
  routing seam, so background callers keep localisation/behavior and UI callers gain the
  snackbar without riskier mass edits.
- **DialogFragment windows get their own host** so a sheet/dialog result is not hidden
  behind the dialog; Compose `Dialog` windows are outside the fragment lookup and should
  keep results inline until a Compose dialog host exists.
- **Queue swipe Undo keeps its local host** because the flow needs the action result to gate
  the removed row; it now uses the shared Aurora surface and sits above the queue search
  pill. The global host owns all other Undo flows.
- **Undo restore semantics:** playlist re-inserts the exact rows; saved queue is restored
  as a saved queue with the original id and never re-activated; pinned lyric is re-added at
  the front (the store's `saveFavoriteLyric` order), not its old carousel slot.
- **No new Room fields/version:** queue snapshot restore and all feedback state live in
  existing tables/preferences.
- **Determinate linear progress is not a loading state** and keeps `LinearProgressIndicator`;
  scan/export progress remains accurate rather than swapping to an indeterminate glyph.
- **Only English strings added** (`removed_song_from_playlist`,
  `removed_x_songs_from_playlist`, `queue_empty_title`, `named_queue_none_summary`); other
  locales fall back to English until translated, per run rules.
- **Legacy View 48 dp:** existing Material buttons/toolbars already enforce the minimum; the
  audit focused on custom Compose clickables and shared rows. No new View clickable below
  48 dp was introduced.

## 8. Acceptance mapping

- No Toast left in UI-visible code paths except background/service and the invisible picker;
  DialogFragment windows use the same snackbar host in their own decor window.
- Consistent snackbar position: main activity host offsets by the live collapsed peek
  (mini player + pinned search + navigation) or the navigation height when the sheet is
  hidden; other activities use the navigation-bar inset.
- Every list/detail screen that can be empty now uses a shared empty state; every Compose
  circular loading surface uses `AuroraLoadingIndicator`.
- Audited Compose clickables are at least 48 dp in their hit area; every icon-only
  `IconButton`/`AuroraIconButton` has a content description.
- Sweep findings are listed in §6 with what was fixed and what was intentionally left.
