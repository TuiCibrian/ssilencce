# DOCS_DELTA — docs-fixwave9 (applied)

Status: applied and compile-gate green. This is the run-9 fix-wave docs-sync record, not a request
for a later docs pass.

## Applied sources

`fixer-translate9`, `queue-musicolet`, `lyrics-controls-corner`, `folders-title-fixed`,
`ime-chrome`, `merger-ime9`, `player-repeat-width` and `sheets-swipe-dismiss`. The seeded
`queue-musicolet`/`merger-ime9` behavior wins where an older queue-browse/IME record is superseded.

## Files changed

- `docs/FEATURES.md` — marker-based automatic translation; in-screen shown saved-queue selector,
  Resume, shown-queue edits and queue padding; screen-corner lyrics controls; fixed folder header;
  IME mini-player/pill stacking and Back-x2 scroll memory; responsive player action row; bottom
  sheet drag/scrim/Back gesture contract; live queue search restore.
- `docs/MISSING_FEATURES.md` — the read-only saved-queue browser is replaced by the in-screen
  selector, shown-queue edits and Resume.
- `docs/CODE_MAP.md` — removed `QueueBrowseFragment`/`QueueBrowseScreen`; updated queue,
  translation, lyrics, folder, player, IME/search, sheet-host and navigation entries; added
  `LyricsTopControls.kt`, `ImeInsets.kt`, `QuickSearchScrollMemory.kt` and
  `SheetSwipeToDismiss.kt`; added the shown-queue queue-screen and repository item-operation
  responsibilities.
- `docs/agents/domain.md` — ADR-082 summary now describes the in-screen selector and shown-queue
  edits; no ADR count change.
- `AGENTS.md` — condensed code map for the marker translator, shown queue, pinned folder title,
  screen-corner lyrics controls, IME/scroll helpers, responsive action row and sheet wrapper.
- `docs/architecture/ADR-082-queue-manual-order-and-browse.md` — title/context/decision/
  consequences/related updated to the shown-queue-inside-the-screen decision.
- `docs/architecture/ADR-083-modal-sheet-and-ime-standard.md` — run-9 fix-wave addendum for the
  root-window IME source, keyboard chrome stacking, scroll restore and shared sheet dismissal.
- `openspec/changes/docs-sync9/USER_CHECKS_ON_POCO.md` — three FIX-3 screenshot handoff items.
- `runtime/verify/results/run9/fix-plan/` — `QA_COMMON.md`, `QA_FIX_1.md`, `QA_FIX_2.md`,
  `QA_FIX_3.md`.
- `scripts/export-run9-fixwave.ps1` and `openspec/changes/docs-fixwave9/EXPORT_USAGE.md`.

## Reconciliation decisions

- **Marker-first translation.** ML Kit 17.0.3 collapses batched newlines, so the translator sends
  every non-blank line as `[n] text`, parses the response by marker number (lenient brackets,
  whitespace/NBSP, Unicode digits and prefix/suffix placement) and falls back to plain per-line
  translation only for a chunk whose markers are lost. The old per-line neighbour-context round
  trip is gone; a normal 40-line song is one request. `fdroid` remains the no-op provider.
- **Shown queue, no browse destination.** The queue-screen title selector and the Queues category
  row open the same queue screen with an optional shown-queue id. Playback stays on the active
  queue; a "Not playing" header shows the shown queue's count/duration and a Resume selected queue
  action. Selecting the active queue returns to the live view.
- **Shown-queue edits are repository writes.** Search, single-row drag, swipe/Undo, row removal and
  the header add-to-playlist/clear/rename actions use `NamedQueueRepository.moveItem/removeItem/
  insertItem/clearItems`; each rewrites the stored order/resume item in one Room transaction and
  updates `updatedAt`. Multi-select block drag stays an active-playback-queue feature.
- **Queue padding.** The Aurora queue list keeps the shared chrome padding minus 8 dp (about 8 dp
  above the mini player/search pill/navigation row) instead of adding a second 16 dp list margin;
  the locate-pill lift remains separate.
- **Fixed folder header.** The Aurora header title is the current folder level exactly once; the
  breadcrumb keeps only ancestors, the app bar is pinned (`SCROLL_FLAG_NO_SCROLL`) and any saved
  offset is cleared. The flat folder detail removes the large collapsing title in Aurora; legacy
  keeps the previous collapsing header. `AuroraHeaderScroll` re-reads
  `aurora_keep_title_visible` on every pass.
- **Screen-corner lyrics controls.** `LyricsTopControls.kt` owns the overflow/expand/close row and
  its source/translation dialogs. The player root hosts the inline row; the fullscreen surface
  hosts its own copy. Both use the 1 dp top / 4 dp end floating-header inset, 24 dp icons at 60 %
  alpha inside 56 dp targets and 12 dp gaps; 72 dp content top padding keeps the first lyric line
  clear. Legacy M3/Expressive toolbar or top quick-access row pushes the row down.
- **IME source and chrome stacking.** `ImeInsets.bottom` reads the root-window IME so a consuming
  app bar cannot hide it; the Aurora collapsed mini-player peek is
  `IME + mini player + bottom-search accessory` and returns to the navigation stack when the IME
  hides. The legacy appearance keeps its old peek and only the field lifts.
- **Scroll restore.** Starting a quick search captures the first visible list position; Back #2 or
  the clear action restores it after the unfiltered rows are published. The queue uses the same
  contract with `displayQueue` Back enablement; a shown-queue switch drops the saved origin.
- **Responsive player row.** Aurora uses a width-aware `FlowRow` of 48 dp actions (wrap 4 + 3 on
  narrow panels); legacy spread chains keep repeat/queue-end/previous/next/shuffle at 48 dp around
  the fixed play button; Expressive uses wrap mode. Icon padding keeps 20/32 dp icons centred.
- **Sheet dismissal.** `AuroraSheetDialogFragment` wraps its content in `SheetSwipeToDismiss`
  (one nested-scroll bridge + Compose drag fallback); platform sheets now drag from headers,
  clickable rows and non-scrollable content while lists scroll first. The library play-all
  special-mode step is the shared `AuroraSheet`. `PreferenceSheetScaffold` and the individual
  sheet contents no longer install their own bridges.
- **Historical QA preserved.** `R9-R4-2`, `R9-R5-1` and the risk-04/risk-05 evidence remain
  untouched history; FIX-2 retests them under new `R9-F2-*` IDs. RISK-01…03 PASS records are
  retained; the old 26-chunk sweep stays cancelled.
- **No new ADR or schema.** Room stays v11; no preference key, string or dependency was added by
  this docs change. ADR-082/083 are amended, not superseded.

## Sheet inventory (before → after, from `sheets-swipe-dismiss`)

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

Before: the sheet was draggable only from a dead area (the Material behavior captured the drag) or
by overscrolling a list in the seven contents that installed the nested-scroll bridge. Rows and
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

## QA plans (plans only; QA not run)

- `runtime/verify/results/run9/fix-plan/QA_COMMON.md` — exact integration launcher/adb/APK/evidence
  paths, fresh-session rule, silent `ssilencce-mcp`/NO SOUND rules, mute commands after every
  relaunch, verdict/finding format and final shutdown.
- `QA_FIX_1.md` — five queue cases: A plays while B is shown, B row tap switch, Resume, shown-queue
  edits while A plays, entry points/no browse screen/last row clears chrome.
- `QA_FIX_2.md` — five cases: R9-R4-2 40-line translation retest with fresh cache/language and
  debug call logs; Songs/Albums/Folders/queue IME + Back-x2 scroll.
- `QA_FIX_3.md` — five cases: Folders play-all More modes sheet; queue selector, lyrics selection
  and settings preference sheet hosts; 360 dp Advanced repeat row plus the three USER CHECKS
  screenshots; final `stop -KillEmulator`.
- Plans are not executed by this worker. Evidence roots are `_integration9/runtime/verify/
  results/run9/fix-1`, `fix-2` and `fix-3`. The final QA owner shuts down the AVD after FIX-3.

## Export helper (not invoked for final output here)

`scripts/export-run9-fixwave.ps1` reconstructs `BASE + run9-FINAL-pre-risk04.patch` in an isolated
`GIT_INDEX_FILE`, uses the current staged integration tree, and writes both
`patches/run9-FINAL.patch` and `patches/run9-fixwave.patch` as **baseline-relative alternatives**
(identical artifacts are acceptable; not cumulative). It uses the standard exclusions and prints
only path/bytes/SHA-256/baseline/current/validation. `-ValidateOnly` was used to verify the
baseline reconstruction; no final patch was created by this worker. See `EXPORT_USAGE.md`.

## Verification

- `.orchestra/build-gate.ps1` → `BUILD SUCCESSFUL`, exit 0 (`:app:compileGithubDebugKotlin`,
  compile only; no lint/assemble/emulator/device run).
- Focused self-review against `.orchestra/PATCH_BASE`: changes are limited to docs, AGENTS.md,
  the QA plan folder, the export helper, the USER_CHECKS handoff and this change record. No
  main-repo/other-worktree/config/version/test/README/metadata/contributor change.
