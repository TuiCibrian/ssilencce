# ime-chrome documentation delta

## docs/CODE_MAP.md

Add:

- `ui/component/base/ImeInsets.kt` — window-level IME helper. `ImeInsets.bottom(view)` reads the
  **root** window insets (bypassing per-child inset consumption) and falls back to the visible
  display frame when a platform version reports the IME source visible with a zero inset.
- `ui/component/base/QuickSearchScrollMemory.kt` — remembers the first visible list position when
  an inline quick search starts and re-applies it with `scrollToPositionWithOffset` once the
  unfiltered data set is back (used by the top-level lists and `QuickSearchHost`).

Update:

- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — observes window insets on the shell root
  (later children no longer see the IME after the app bar consumes the dispatch), publishes the
  real `imeBottomInset`, and keeps the Aurora mini-player peek above the keyboard
  (`IME + mini player + bottom-search accessory`) while the panel is collapsed and the sheet is
  meant to be visible; restores the navigation-row stack when the keyboard hides.
- `ui/component/base/AbsRecyclerViewFragment.kt` — routes the quick-search query through one entry
  point that captures/restores the list scroll origin; Back/clear restore the pre-search position.
- `ui/component/base/QuickSearchSupport.kt` — same scroll contract for the detail-screen
  `QuickSearchHost` lists.
- `ui/screen/queue/QueueScreen.kt` — the queue search Back/clear path restores the pre-search
  `LazyListState` position.

## docs/FEATURES.md

Add to section 7 (Search and library):

- **Quick search follows the keyboard** — the pinned bottom search pill and the mini player rise
  together above the IME (mini player above the pill), animate with the keyboard and return when
  it closes; the keyboard no longer covers the field on Songs, Albums, Folders, detail lists or
  the queue.
- **Quick-search scroll memory** — Back #2 (clear) or the field's clear action restores the list
  position the user had before typing the query, for top-level lists, detail lists and the queue.

## docs/MISSING_FEATURES.md

No change: these were defects, not missing Musicolet features.

## ADR-083 addendum (docs-sync)

- **IME source for the floating shell.** The app bar has `fitsSystemWindows`, so the framework
  can consume the dispatch before the later mini-player sheet/search field children receive it.
  The shell therefore reads `WindowInsetsCompat.Type.ime()` from `ViewCompat.getRootWindowInsets`
  (repo helper `ImeInsets`) instead of the dispatched copy, and its insets listener sits on the
  shell root.
- **Keyboard chrome stacking.** While the IME is visible the collapsed mini-player peek is
  `IME + mini player + bottom-search accessory` (no navigation-row height, since the keyboard
  covers it); with the keyboard hidden the peek is the previous navigation-row stack. Only Aurora
  raises the mini player this way; the legacy theme keeps its existing peek and only the pinned
  field lifts.
- **Search scroll restore.** Starting a query captures the list origin; clearing it restores the
  origin after the unfiltered rows are published, so filtering cannot permanently move the list.

## Decisions

- The mini-player keyboard lift is gated to the Aurora appearance. The legacy theme keeps the
  current peek (the legacy field lifts with the IME, and the two would overlap because the legacy
  layout has no bottom-search accessory reservation).
- The queue search restore ignores a selection bar that was cleared by entering search; this is an
  unreachable-in-practice edge (search clears the selection) and avoids coupling the scroll memory
  to the queue selection state.
