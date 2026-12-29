# Run6 emulator QA fixes

# FIX_QA_F1_DELTA — top-level list quick-search placement (F-1 / N4-Q4)

## Changed files
- `app/src/main/java/com/ssilencce/ui/component/base/AbsRecyclerViewFragment.kt` (only source file).

No other source, layout, config, version, translation, map/doc, or staged file was changed.

## Root cause
The Aurora branch pinned the bar with `mainActivity.navigationHeightWithInsets + 8.dp`
against the fragment root. `navigationHeightWithInsets` is measured from the window
bottom and already contains the system-bar bottom inset, while this host's parent has
already consumed that inset (padding/reduced content height). The top-level list path
therefore added the inset twice: observed at the QA state (540x1200, nav top 1074,
content bottom 1168) the pill wrapper landed at y 967..1030 instead of ~1000..1063,
overlapping the mini player and leaving the large band above the navigation bar.
Queue/QuickSearchHost/detail paths were already correct and were not touched.

## Fix
Added `quickSearchBarBottomMargin(bar, navigationHeight)` in `AbsRecyclerViewFragment`:
- With real host bounds: takes the host's actual content bottom
  (`getLocationInWindow` + height - paddingBottom) and the navigation surface top
  (`rootView.height - navigationHeightWithInsets`), then returns the margin that keeps
  the bar bottom exactly 8 dp above that surface. This works whether the parent consumed
  the inset as padding or as a reduced height, with no fixed 32 px/density assumption.
- Before the first layout: subtracts only the consumed inset
  (`navigationHeightWithInsets - navigationHeight`) from the supplied target, then adds the
  8 dp gap. At the QA state this is `126 - 32 + 11 = 105 px` (`navigation-only 94 + 11`),
  identical to the real-bounds branch; the pre-layout, first-layout (`doOnLayout`) and
  late-inset re-reads therefore apply the same 105 px target instead of jumping 62 px.
  With More expanded both paths resolve to 189 px (`94 + 84 + 11`).
- Initial margin assignment, the first-layout re-read (`doOnLayout`) and a bar
  `OnApplyWindowInsetsListener` all use this same helper, so a late inset dispatch cannot
  restore the double-counted margin or produce a two-step visible jump.
- The existing `snapshotFlow { navigationHeightWithInsets }` collector now passes the
  emitted height through the same helper, preserving the 260 ms FastOutSlowIn More/nav
  animation and rapid-toggle stability (repeated same-target calls are still coalesced by
  `animateBottomMargin`).

Expected at the QA state: with nav top 1074 and host content bottom 1168, margin = 105 px,
so the 63 px wrapper lands at ~1000..1063 (same nav gap as queue/detail), mini player no
longer overlaps, and the empty band above the navigation bar is gone.

## Preserved behavior
- `QuickSearchHost.kt`, queue search, and all album/detail/artist/genre/year/playlist/folder
  detail placements are untouched.
- Shared `QuickSearchBar` 48 dp geometry and 12 dp horizontal margin are untouched.
- List bottom padding/mini-player margin and the no-queue 64 dp search stack are untouched.
- Legacy appearance continues to use the previous mini-player/navigation margin.
- Search taps, query restore/filter, and mini-player drag behavior are unaffected.

## Verification / compile
- Static self-review only by this owner; no device/emulator/audio commands used.
- Per the shared-gate update, this owner ran no Gradle/compile/lint/assemble. The only
  automatic hook activity was the normal ktlint format-on-save, which made no changes.
- Compile/lint result is intentionally left to the parent's shared full gate after both
  fix owners are READY.

## Parent shared full gate (result)
- PASS: `assembleGithubDebug` + `lintGithubDebug` in 4m14s on frozen
  `0ec0ba6a0071e45abb365293c10b047c526881be`.
- Log: `orchestra/logs/run6-full-gate-2-green.log`.


# RUN6 fixer-nav delta — F-2 / F-3

Base: `54465e09edff80b89bf74bf72379e63cb5479510`. Only this integration worktree was edited.
No build, lint, staging, device or Gradle command was run by this worker; the parent owns the
shared gate.

## Files changed

- `app/src/main/java/com/ssilencce/ui/component/preferences/dialog/NavigationCustomizationDialog.kt` (F-2)
- `app/src/main/java/com/ssilencce/ui/component/base/AbsSlidingMusicPanelActivity.kt` (F-3)

No other source files were touched.

## F-2 — Aurora navigation editor crash

**Cause:** Every library-category row resolves `NavigationCustomizationItem.iconRes` to an XML
`<selector>` (`icon_home`, `icon_music`, `icon_album`, `icon_artist`, `icon_playlist`, `icon_genre`,
`icon_year`, `icon_folder`). Compose `painterResource` only loads vectors/rasters and throws
`IllegalArgumentException` for those state lists, so the editor crashed on whichever group rendered
a category row first. This affected the Ribbon, More, Drawer Library and Legacy tab pages, not just
the first row.

**Fix:** The row now obtains its painter from a small composable helper in the same file:
`ContextCompat` resolves the catalog drawable (selector, vector, layer list or raster), the
enabled state is applied so a selector chooses its default (unchecked/outline) item, and the
drawable is rasterized once at the 20 dp icon size into a remembered `BitmapPainter`. The
up/down arrow icons still use `painterResource`.

**Preserved:** `NavigationCustomization.kt` was not edited. Saved keys/order/hidden state,
`isAvailable` filtering (Composers on pre-R), the removed `library` token handling, More/ribbon
defaults and drawer defaults are untouched. The row still uses the catalog's original icon ids and
correct category vectors.

**Coverage check:** All available groups were audited: Ribbon (`home`, `queue`, `player`,
`folders`, `albums`, `more`), More (`search`, `artists`, `playlists`, `lyrics`, `settings`),
Drawer Library (all categories + `drawer_queue`), Drawer Discover, Drawer System, and Legacy tabs
(including `Queues`). Only the eight `icon_*` selectors were unsupported; the rest are vectors.
The generic drawable path also protects any future selector icon.

## F-3 — Dragging the mini player does not expand

**Cause:** `BottomSheetBehavior` (Material 1.14) drives direct drags with `ViewDragHelper`, whose
`findTopChildUnder()` returns only the topmost direct `CoordinatorLayout` child at the touch point
and ignores visibility. In Aurora, the full-screen `auroraMoreOverlay` ComposeView is above
`sheet_view`, so `tryCaptureView` always received the overlay and never the sheet. The behavior's
fallback for a non-topmost sheet is gated on `hasScrollingChild()`, which is false for the collapsed
sheet (the player container is INVISIBLE and the mini player is not a nested-scrolling child).
The drag guard was not rejecting mini touches: `isDraggable` was already true for them. Taps worked
because they use the mini player's own click listener rather than sheet drag capture.

**Fix:** On `ACTION_DOWN` that lies inside the mini player's actual `getGlobalVisibleRect()` — with
no Aurora overlay open — the sheet is temporarily brought to front, making it the topmost
`CoordinatorLayout` child for the following MOVE so `ViewDragHelper` captures and tracks the real
sheet. The previous z-order (More overlay below Aurora navigation) is restored on
`ACTION_UP`/`ACTION_CANCEL` and defensively on panel expanded/collapsed. The overlay check prevents
More/drawer gestures from entering the sheet.

**Preserved:** The sheet remains `isClickable = false`; the full player container remains INVISIBLE
while collapsed; the guard still permits drags only on the mini when a bottom search accessory is
pinned; blank-band and search-field drags still pass through and do not enter the sheet; taps on
the mini, search field and navigation keep their targets. No fixed coordinates or density
assumptions were introduced.

## Coverage caveats

- This worker could not install or exercise the app (no device, build, staging or Gradle per the
  integration protocol). Both fixes are source-reviewed only.
- F-2 needs QA to open all three editor pages (Aurora bar, drawer, legacy), toggle/reorder, and
  reopen settings to confirm persistence, plus a visual check that all row icons render.
- F-3 needs QA on N4: slow and fast upward drags started inside the mini should expand the player;
  a mini tap must still expand; drags starting in the blank/search band must still scroll or focus
  the field and must not move the sheet; navigation/More taps and the More overlay must retain
  their z-order and hit targets afterwards.
- Material 1.14 `BottomSheetBehavior`/`ViewDragHelper` behavior was verified against the upstream
  source during investigation; the app-side fix depends on that documented topmost-child capture.

## Decisions

- F-2 uses asset-generic drawable rendering instead of duplicating the private selector→vector
  mapping from `AuroraNavigation.kt` (no cross-owner edit and future selector icons stay safe).
- F-3 raises the sheet only for gestures that start on the real mini and restores z-order at the
  end of the gesture rather than leaving the sheet permanently above the overlay/navigation.

## Parent shared gate

- **PASS:** collective `assembleGithubDebug` + `lintGithubDebug` in 4m14s on frozen tree
  `0ec0ba6a0071e45abb365293c10b047c526881be`; log
  `orchestra/logs/run6-full-gate-2-green.log`.
- Fixer-nav made no source, staging or build changes after the READY freeze.
