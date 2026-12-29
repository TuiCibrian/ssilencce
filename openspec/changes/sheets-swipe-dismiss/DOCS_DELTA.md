# DOCS_DELTA — sheets-swipe-dismiss (run 9)

## Decisions

- Every bottom sheet now has one dismissal contract: a downward drag closes it, an inner list
  scrolls first and only hands the gesture to the sheet at its edge, and the scrim/Back close it
  where the scrim is visible. This applies to the Compose ModalBottomSheet sheets (already
  compliant through Material's anchored drag) and to all platform `BottomSheetDialogFragment`
  sheets (new shared wrapper).
- The platform `BottomSheetDialogFragment` host keeps its existing window, surface and insets (no
  layout regression, no duplicate surface). `SheetSwipeToDismiss` installs the Compose/View
  nested-scroll bridge once for every sheet and adds a Compose drag fallback for gestures that
  start on the header or on clickable rows. The platform `BottomSheetBehavior` stops capturing
  drags from Compose content once the bridge makes the ComposeView a nested-scrolling child, so
  without the fallback only list overscroll could close a sheet; with it, every part of the sheet
  drags it.
- The library play-all special-mode chooser no longer draws a fake sheet inside a plain `Dialog`;
  it uses the shared `AuroraSheet` (the same Material 3 modal bottom sheet as Now Playing), which
  also restores the "More shuffle modes" title on that surface.
- Centered modals (confirmations, short pickers, inputs) are unchanged; only bottom sheets were in
  scope.
- No Room schema change, no new preference key, no new string, no dependency, no version change.

## Sheet inventory (before → after)

### A. Compose `AuroraSheet` (Material 3 `ModalBottomSheet`)

Material already owns drag-to-dismiss, scrim tap, Back and nested scrolling for these; they were
audited and are compliant. No behaviour change.

| Surface | Before | After |
| --- | --- | --- |
| `AboutScreen` translators | drag/scrim OK | unchanged |
| `AboutScreen` licenses | drag/scrim OK | unchanged |
| `BatchTagEditorScreen` per-file values | drag/scrim OK | unchanged |
| `EqualizerScreen` profile chooser | drag/scrim OK | unchanged |
| `ImageEditorExportSheet` | drag/scrim OK | unchanged |
| `LyricCardSheet` | drag/scrim OK | unchanged |
| `LyricsSelectionSheet` (actions + Repeat… page) | drag/scrim OK | unchanged |
| `LyricsTranslationEditorDialog` language sheet | drag/scrim OK | unchanged |
| `ProfileEditSheet` | drag/scrim OK | unchanged |
| `ProfileShareCardSheet` | drag/scrim OK | unchanged |
| `QueueScreen` queues manager | drag/scrim OK | unchanged |
| `SetupFolderPicker` | drag/scrim OK | unchanged |
| `BackgroundColorSheet` (via `BackgroundColorDialogFragment`) | drag/scrim OK | unchanged |
| `PlayAllSpecialModeSheet` (library play-all "More shuffle modes") | fake surface in a plain `Dialog`: scrim tap worked, **drag did not** (the reported Folders failure) | shared `AuroraSheet`: drag, scrim tap, Back and list-first scrolling work |

### B. Platform `AuroraSheetDialogFragment` (`BottomSheetDialogFragment` + ComposeView)

Before: the sheet was draggable only from a dead area (the Material behavior captured the drag)
or by overscrolling a list in the seven contents that installed the nested-scroll bridge. Rows and
non-scrollable content could not drag the sheet, and lists in the other contents could not scroll
because the behavior captured their drags. After: the shared wrapper gives every sheet drag from
anywhere, list-first scrolling and scrim/Back dismissal.

| Sheet | Before | After |
| --- | --- | --- |
| `MultiCheckDialog` | the sheet captured the drag, so the list could not scroll; rows could not drag | list scrolls; drag from anywhere closes |
| `SongListInfoDialog` | the sheet captured the drag, so the list could not scroll; rows could not drag | list scrolls; drag from anywhere closes |
| `FolderChooserDialog` | the sheet captured the drag, so the list could not scroll | list scrolls; drag from anywhere closes |
| `BlacklistWhitelistDialog` | the sheet captured the drag, so the list could not scroll | list scrolls; drag from anywhere closes |
| `AddToPlaylistDialog` | list scrolled through its bridge; only handle/overscroll dragged | list scrolls; drag from anywhere closes |
| `AlbumCoverPickerDialog` | the sheet captured the drag, so the grid could not scroll | grid scrolls; drag from anywhere closes |
| `ImportPlaylistDialog` | the sheet captured the drag, so the list could not scroll | list scrolls; drag from anywhere closes |
| `SongDetailFragment` (`nav_song_details` sheet) | list scrolled through its bridge; only handle/overscroll dragged | list scrolls; drag from anywhere closes |
| `ShuffleModeFragment` (Now Playing "More shuffle modes") | list scrolled through its bridge; only handle/overscroll dragged | list scrolls; drag from anywhere closes |
| `QueueFragment` (Now Playing queue) | list scrolled through its bridge; only handle/overscroll dragged | list scrolls; drag from anywhere closes |
| `SleepTimerFragment` | the sheet captured the drag, so the scrolling form could not scroll | form scrolls; drag from anywhere closes |
| `SoundSettingsFragment` | list scrolled through its bridge; only handle/overscroll dragged | list scrolls; drag from anywhere closes |
| `SettingsSearchDialog` (IME) | the sheet captured the drag, so the result list could not scroll | list scrolls; drag from anywhere closes |
| `ScrobblingServiceLoginFragment` (IME) | form scrolled through its bridge; only handle/overscroll dragged | form scrolls; drag from anywhere closes |
| `StatisticsCsvDialogFragment` | the sheet captured the drag, so the list could not scroll | list scrolls; drag from anywhere closes |
| `ScheduledBackupDialogFragment` | the sheet captured the drag, so the list could not scroll | list scrolls; drag from anywhere closes |
| `BackupShareDialogFragment` | the sheet captured the drag, so the list could not scroll | list scrolls; drag from anywhere closes |
| `NotificationBackgroundColorDialog` | the sheet captured the drag, so the form could not scroll | form scrolls; drag from anywhere closes |
| `ThemeColorPickerDialog` / `AccentColorDialog` (`ColorPickerSheetContent`) | the sheet captured the drag, so the form could not scroll | form scrolls; drag from anywhere closes |
| `MultiCheckDialog`-style settings editors via `PreferenceSheetScaffold`: `QuickAccessPreferenceDialog`, `MenuCustomizationDialog`, `IgnoreKeywordsPreferenceDialog`, `NowPlayingScreenPreferenceDialog`, `HeadsetDeviceFilterDialog`, `NotificationButtonLayoutDialog`, `HeadsetButtonMappingDialog`, `ExtraInfoPreferenceDialog`, `CategoriesPreferenceDialog`, `NaturalSortFieldsDialog`, `NavigationCustomizationDialog` | scrollable editors; only handle/overscroll dragged | scrollable editors; drag from anywhere closes |

Scrim tap and Back were already handled by `BottomSheetDialog` for these sheets and stay
unchanged. Where the sheet covers the whole window there is no visible scrim area, so drag and
Back are the dismissal paths (same as before; the drag now works).

### C. DialogFragment-hosted sheets (non-`AuroraSheet`)

| Surface | Before | After |
| --- | --- | --- |
| `BackgroundColorDialogFragment` | transparent full-screen host for the Compose `AuroraSheet`; drag/scrim owned by Material | unchanged |
| Library play-all special-mode chooser (plain `Dialog` in `PlayAllModePicker.kt`) | no drag | migrated to `AuroraSheet` (see A) |

No other hand-drawn bottom-sheet surface remains (`rg BottomSheetDefaults.DragHandle` shows only
content handles inside the shared hosts).

### D. Audited but intentionally unchanged (centered modals, not sheets)

`PlayAllModeDialog` step 1, `RepeatOptionsModal` (`RepeatOptionsSheet.kt`, `RepeatOptionsDialog`),
`ShuffleModeDialogFragment`, `NamedQueueMergeDialog`, `AuroraChoiceDialogFragment`,
`ComposeChoiceDialogFragment`/`ComposeConfirmDialogFragment`, `SimpleConfirmDialogFragment`,
`SettingsConfirmDialog`, `RemoveMissingSongsDialog`, `UpdateDialog`, `WebSearchDialog`,
`NotPlayedDaysDialog`, `AudioFocusAskDialog`, `SAFDialog`, the playlist create/edit/delete/
remove/import-conflict dialogs, the folder create/rename/info/transfer/exclude/hide dialogs and
`SeekToDialogFragment` are centered 18 dp modals under the shared policy, not bottom sheets. They
keep their centered container and their scrim/Back dismissal; no drag gesture was added to them.

## docs/FEATURES.md

Add to the **Shared modal and sheet standard** bullet (Appearance / UI):

- Every Aurora bottom sheet closes with a downward drag, a scrim tap (where a scrim area is
  visible) or Back, while an inner scrolling list keeps scrolling first and only drags the sheet
  at its edge. This covers the Compose Material 3 sheets (shuffle-mode extras, queue manager,
  lyric selection, lyric/photo cards, share card, export, color picker, language picker, licenses,
  translators, setup folder picker, per-file batch editor) and all platform sheet dialogs (queue,
  sleep timer, sound, song details, settings editors, settings search, backup/statistics,
  scrobbling login, multi/single-choice lists and folder pickers). The library play-all "More
  shuffle modes" sheet is the same shared sheet as Now Playing, with the same title, icons and
  drag behaviour.

## docs/CODE_MAP.md

Add under `ui/component/compose/container/`:

- `SheetSwipeToDismiss.kt` — shared drag-to-dismiss wrapper for platform bottom sheets.
  - **Purpose:** Make every `AuroraSheetDialogFragment` sheet draggable from any part of its
    content while keeping inner lists scrollable.
  - **Responsibilities:** Install the Compose/View nested-scroll bridge once (list first, then the
    platform behavior); add a Compose vertical drag fallback that translates the platform
    `design_bottom_sheet` container (header, clickable rows, non-scrollable content); dismiss past
    30 % of the sheet height or a 1000 dp/s downward flick, snap back otherwise; reset the
    translation when the host is disposed.
  - **Inputs:** dismiss callback, modifier, content.
  - **Outputs:** sheet content wrapper with vertical drag-to-dismiss.
  - **Dependencies:** Compose gestures/nested scroll, `CoordinatorLayout`, `BottomSheetBehavior`.
  - **Consumed by:** `AuroraDialogFragment.kt` (`AuroraSheetDialogFragment`).
  - **Related files:** `AuroraSheet.kt`, `Legacy.kt`, `ui/component/compose/library/PlayAllModePicker.kt`.
  - **Notes:** The bridge marks the ComposeView as a nested-scrolling child, which stops the
    platform `ViewDragHelper` from capturing drags over Compose content; the fallback covers those
    gestures and the bridge covers list overscroll.

Update entries:

- `ui/component/compose/container/AuroraDialogFragment.kt` — `AuroraSheetDialogFragment` keeps the
  behavior expanded, hideable and draggable and wraps `SheetContent()` in `SheetSwipeToDismiss`, so
  every platform sheet is drag-dismissable while lists scroll first.
- `ui/component/compose/library/PlayAllModePicker.kt` — step 2 is now the shared `AuroraSheet`
  (Material 3 modal bottom sheet) with the "More shuffle modes" title; the fake Dialog sheet and its
  private window helper remain only for step 1 (the centered direct-mode modal).
- `ui/component/preferences/dialog/PreferenceDialogComponents.kt` — `PreferenceSheetScaffold` no
  longer installs its own nested-scroll bridge (the host owns it).
- `ui/screen/queue/QueueScreen.kt`, `ui/screen/sound/SoundSettingsScreen.kt`,
  `ui/screen/info/SongDetailFragment.kt`, `ui/dialogs/playlists/AddToPlaylistDialog.kt`,
  `ui/screen/scrobbling/ScrobblingServiceLoginFragment.kt`,
  `ui/screen/other/ShuffleModeBottomSheet.kt` — removed the per-content nested-scroll bridge; the
  shared sheet host installs it once.

Run-9 change bullet (add to the run-9 section):

- `ui/component/compose/container/SheetSwipeToDismiss.kt`,
  `ui/component/compose/container/AuroraDialogFragment.kt`,
  `ui/component/compose/library/PlayAllModePicker.kt`, the platform sheet contents listed above —
  every bottom sheet closes by dragging it down (nested scroll first), the library special-mode
  chooser now uses the shared `AuroraSheet`, and the duplicated nested-scroll bridges moved into
  the shared host.

## AGENTS.md

- In the `ui/component/compose/` bullet, add `SheetSwipeToDismiss` next to the container pair:
  shared drag-to-dismiss/nested-scroll wrapper for platform sheets; `AuroraSheetDialogFragment`
  installs it for every sheet.
- In the `ui/component/compose/` bullet, update the `library/PlayAllModePicker.kt` mention (or the
  PlayAll header sentence) to say the special-mode step uses the shared `AuroraSheet` sheet, not a
  custom Dialog surface.

## docs/MISSING_FEATURES.md

No entry was listed as missing; no removal required.

## ADRs / domain docs

No new ADR. This brief completes ADR-083 (shared modal/sheet standard and IME handling) by making
the shared sheet hosts own the dismissal gesture; it adds no architecture decision, schema,
preference or dependency. `docs/agents/domain.md` needs no ADR-count change.

## Verification

- Compile gate `:app:compileGithubDebugKotlin` green.
- Only English `values/strings.xml`; no new strings were needed.
- No Room schema, preference, version, test, README, metadata or contributor changes.
- No other worker's area changed: queue row reorder/swipe, queue selector contents, mini-player/
  search-pill IME motion and bottom padding were left untouched; this diff only wraps the sheet
  hosts and removes duplicated nested-scroll modifiers.
