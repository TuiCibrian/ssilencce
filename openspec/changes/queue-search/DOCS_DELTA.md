# Docs delta — queue-search (run 6)

No ADR is needed: this is UI/behavior polish inside existing screens and the existing search
component; no stack, layering, data-flow, persistence, playback-engine, navigation, theming or
packaging decision changed.

## `docs/FEATURES.md`

**Section 7 — Now Playing Screen, Queue screen bullet.** Replace this sentence:

> When unlocked with an empty query, rows can be swiped right to remove with a Snackbar Undo; the
> overflow action remains available, and only one removal is pending until that Snackbar resolves.

with:

> When unlocked with an empty query, rows can be swiped in either direction to remove with a
> Snackbar Undo; a dismissal needs 40 % of the row width or a fast fling, only the row being removed
> is gated until its own Snackbar resolves (other rows swipe immediately), the row collapses through
> the item animation, and Undo restores it at its original index. Aurora rows show a 36 dp left drag
> handle (immediate drag, also the multi-select block handle) followed by cover, title/artist/album,
> duration and overflow; long-press enters selection again and the current-song lyrics glyph is gone.

**Section 6 — Search.** Add after the "Quick list search" bullet:

> - **Standard search field** — Every search input renders the same 48 dp fully rounded Aurora pill
>   (glass fill, 1 dp border, 20 dp muted search glyph, 14 sp text, trailing X only while the query is
>   non-empty, no elevation/shadow and no full-width strip, 12 dp screen margin): the shared Compose
>   `QuickSearchBar` on the seven top-level lists, detail/statistics song sections, Ghost search and
>   the queue search, plus the View-based main Search screen `search_view` through
>   `AuroraLegacyStyling`. The queue search pill is bottom-pinned at
>   `navigationHeightWithInsets + 8 dp`, animates with the shared 260 ms FastOutSlowIn curve, and list
>   padding clears the mini player and the bottom search accessory.

## `docs/MISSING_FEATURES.md`

**Part 2, section 13 — Queue screen.** Replace:

> swipe-right-to-remove with Undo, whole-row long-press drag reordering with no handle glyph, and
> key-based multi-select block drag

with:

> bidirectional swipe-to-remove with Undo (40 % positional or fling threshold, per-row pending gate),
> a 36 dp left drag handle for immediate reordering and key-based multi-select block drag, and
> long-press selection

**Part 2, section 22 — Search integration.** Replace:

> inline quick search on all seven top-level lists, the queue, the generic detail/statistics list

with:

> inline quick search on all seven top-level lists, the queue (standard bottom search pill), the
> generic detail/statistics list

## `docs/CODE_MAP.md`

Delete the whole `ui/screen/queue/QueueRowDragGesture.kt` entry (the file is removed; the whole-row
long-press drag is gone).

Add after the `QueueScreen.kt` entry:

```
- `ui/screen/queue/QueueSwipeRow.kt` - Bidirectional swipe-to-remove wrapper for a queue row.
  - **Purpose:** Let a queue row be dismissed from either side with a progress-revealed remove affordance.
  - **Responsibilities:** Anchored horizontal drag with a 40 % positional and 1200 dp/s velocity threshold, an error-tinted reveal strip sized to the drag with a fading remove icon, removal reported only after the settle animation, snap-back to settled so a recycled row is never stuck, and anchors updated when eligibility or row width changes.
  - **Inputs:** Row key, eligibility flag, corner radius, onRemove callback, row content.
  - **Outputs:** onRemove(direction) once per completed dismissal; settled state kept for reuse.
  - **Dependencies:** Compose foundation `AnchoredDraggableState`, Material3 colors/Icon, R.drawable ic_remove_from_queue_24dp.
  - **Consumed by:** `ui/screen/queue/QueueScreen.kt`.
  - **Related files:** QueueScreen.kt, QueueFragment.kt.
  - **Notes:** `confirmValueChange` also fires while dragging past half an anchor, so the removal is observed from `settledValue` instead. The caller gates lock/search/selection/active-drag and the per-key pending-removal set.
```

Update the `ui/screen/queue/QueueScreen.kt` entry:

- Header: replace `whole-row long-press reordering and key-based multi-select block drag` with
  `left drag-handle reordering, multi-select block drag, bidirectional swipe removal and the standard bottom search pill`.
- Responsibilities: replace `Reorderable drag list with a whole-row long-press drag modifier (no handle glyph)` with `Reorderable drag list with a 36 dp left handle (immediate individual drag and the multi-select block handle)`; replace `guarded right-swipe removal with Snackbar Undo` with `per-row-guarded bidirectional swipe removal with Snackbar Undo, item-animation collapse and a key-set pending gate`; replace `queue-local search filtering by title/artist/album` with `queue-local search filtering by title/artist/album through the shared QuickSearchBar pill pinned at navigationHeightWithInsets + 8 dp with a 260 ms FastOutSlowIn margin animation`.
- Dependencies: remove `LongPressRowDragDetector / detectLongPressRowDrag`; add `QueueSwipeRow, QuickSearchBar, AbsSlidingMusicPanelActivity`.
- Notes: replace the swipe and whole-row-drag sentences with: `Swipe is enabled only when unlocked, query blank, no selection and no drag; both directions are accepted, only the removed row's key is gated until its own Undo Snackbar resolves, and removal uses the row's live original index. Long-press enters selection again; the whole-row long-press drag and LongPressRowDragDetector were removed. Aurora rows use the left handle for immediate drag and the same handle for the multi-row block drag. The bottom search pill reads navigationHeightWithInsets (snapshot-state backed) and animates at 260 ms; the snackbar and locate pill sit above the mini player.` Keep the rest.

Update the `ui/component/compose/QuickSearchBar.kt` entry:

- Purpose: `Shared standard 48 dp search pill used by every Compose search input.`
- Responsibilities: `48 dp/24 dp-radius pill, optional placeholder, 20 dp leading search glyph, 14 sp query text, clear action only while non-empty, Aurora glass/border/muted/foreground tokens when Aurora is on and theme surface/outline colors otherwise, 12 dp horizontal screen margin, no elevation/shadow.`
- Inputs: `Query, onQueryChange, optional placeholder (defaults to quick_search_hint), modifier.`
- Dependencies: `Compose foundation BasicTextField, Material3, AuroraDesign, Preferences, R.drawable search/close.`
- Consumed by: add `GhostSearchScreen, QueueScreen`.
- Notes: `No filtering logic; callers own data (ADR-044). The bar owns the 12 dp screen margin, so host layouts do not add horizontal padding.`

Update the `ui/theme/AuroraLegacyStyling.kt` entry:

- Responsibilities: `Transparent toolbars, glass cards, the main Search screen search row (48 dp glass pill with a 20 dp leading search glyph, 14 sp text, muted hint and 20 dp mic/clear icons), row typography/image corners/menu targets, reusable glass drawable, and delegation of the reference header scroll treatment to AuroraHeaderScroll.`
- Notes: append `The search_view row is styled as one pill (the EditText plus its mic/clear siblings); the app bar/toolbar portion is owned by the header-float brief.`

## `AGENTS.md`

No change required: the condensed code map already lists `QuickSearchBar` as a reusable composable and
the queue screen features generically. Do not add the removed `QueueRowDragGesture.kt` file.

## `docs/agents/domain.md`

No change: no new ADR (count unchanged).

## Decisions

- **Aurora vs. legacy tokens in `QuickSearchBar`.** The run-6 contract is implemented exactly
  (48 dp, 24 dp radius, 1 dp border, 20 dp muted glyph, 14 sp text, 12 dp margin, no elevation)
  with the literal `AuroraDesign` glass/border/muted/foreground colors when Aurora is on. Because
  Aurora defaults to off (`Preferences.isAuroraAppearance` false), the same geometry uses Material
  theme surface/outline/text colors in the legacy appearance so default users do not get a black
  pill on a light theme.
- **Swipe implementation.** `SwipeToDismissBox` was replaced with an `AnchoredDraggableState`
  wrapper (`QueueSwipeRow.kt`) because Material's state only exposes a positional threshold and its
  fixed 125 dp/s velocity makes a short flick dismiss a row. The wrapper uses 40 % position and
  1200 dp/s velocity, reports removal only after settling, then snaps back to settled. It applies
  to both appearances.
- **Removal timing.** `confirmValueChange` fires while dragging past half an anchor distance, so
  using it would remove a song before the finger is released. `QueueSwipeRow` observes
  `settledValue` instead; the caller also gates the row by its own key in
  `swipeRemovalPendingKeys`, so other rows stay swipeable while the Undo Snackbar is pending.
- **Search field margins.** `QuickSearchBar` now owns the 12 dp horizontal screen margin and the
  five host layouts (`fragment_main_recycler`, `fragment_album_detail`, `fragment_artist_detail`,
  `fragment_detail_list`, `fragment_playlist_detail`) no longer add 16 dp horizontal padding.
  `GhostSearchScreen` keeps only its vertical padding.
- **Bottom placement ownership.** The queue pill is placed at
  `navigationHeightWithInsets + 8 dp` (read from the existing getter in this base worktree, animated
  with `tween(260, FastOutSlowInEasing)`); the activity/mini-player accessory contract and the list
  quick-search bar placement remain owned by brief `nav-shell`, so those call sites were not
  repositioned here.
- **View-based main Search field.** `fragment_search.xml` is unchanged structurally; the toolbar
  search row (`search_view` plus its mic/clear sibling buttons) is turned into one 48 dp glass pill
  from `AuroraLegacyStyling`, with a 20 dp leading glyph via compound drawables. Non-Aurora leaves
  it untouched.
- **Not unified (different lanes / not the same job).** `SettingsSearchDialog` (modal, auto-focused
  settings search owned by the settings lane), the MusicBrainz title/artist fields and the queue
  name dialogs are text-entry forms rather than list search and remain `OutlinedTextField`s. Other
  duplicated-but-different controls found: the search-mode chips
  (`MaterialButtonToggleGroup` in `fragment_search.xml`) versus the legacy queue header's
  `TonalToggleButton` group, the queue selection bar vs. `SmallHeader`, and the Aurora row overflow
  vs. the legacy `QueueItemMenu`; these are not search fields and are left for their owning lanes.
- **Removed file.** `ui/screen/queue/QueueRowDragGesture.kt` is deleted (no remaining references).
