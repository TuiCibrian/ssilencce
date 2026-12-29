# ime-sync-fw2 documentation delta

## docs/CODE_MAP.md

Add:

- `ui/component/base/ImeChromeAnimation.kt` — frame-synchronised software-keyboard driver for the
  floating shell chrome. Registers ONE `WindowInsetsAnimationCompat.Callback` on the shell root
  (`DISPATCH_MODE_STOP`) and reports the interpolated IME height on every animation frame plus
  `onStart`/`onEnd`; `View.bindImeChromeFrames()` subscribes a pinned search field and removes
  itself on detach.
- `ui/component/compose/FloatingChrome.kt` — `Modifier.searchPillChromeOffset()` (added): lifts a
  pinned Compose search pill from the shell's frame-synchronised IME height, read in the layout
  phase (`Modifier.offset { }`) so the keyboard animation re-lays out only the pill; the
  navigation/More row part keeps the shared 260 ms shell tween.

Update:

- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — publishes `imeChromeBottomInset`
  (snapshot state) and `addImeChromeFrameListener`/`removeImeChromeFrameListener`; owns the
  `ImeChromeAnimation`; writes the collapsed mini-player peek per keyboard frame from
  `max(navigation row, IME) + mini player + bottom-search accessory` (never tweened for IME
  changes); defers the settled inset apply one animation frame so the pre-animation end-state
  dispatch cannot place the chrome at the final position for a frame; the navigation-row peek
  animation, the legacy peek and `imeBottomInset`/`searchFieldBottomInset` (settled values used
  by content padding and the Back contract) are unchanged.
- `ui/component/base/AbsRecyclerViewFragment.kt` — quick-search field margin follows the shared IME
  frame source (direct writes cancel a running navigation tween); the 260 ms glide remains only for
  keyboard-hidden navigation/More row changes.
- `ui/component/base/QuickSearchSupport.kt` — same frame-driven field margin for detail-list
  `QuickSearchHost` screens; the legacy stacked-above-mini-player base is preserved.
- `extensions/resources/ViewExt.kt` — `setBottomMarginNow()` (added) writes a bottom margin and
  cancels a running `animateBottomMargin()` tween.
- `ui/screen/queue/QueueScreen.kt` — the shell-destination search pill uses
  `Modifier.searchPillChromeOffset()` (frame-synchronised, layout-phase); a new
  `followShellChrome` flag keeps the dialog-hosted legacy queue on its own window inset tween
  (`QueueFragment` passes `false`).

## docs/FEATURES.md

Replace the **Standard search field** bullet's last sentences (currently "The queue search pill
and the library quick-search pill are bottom-pinned at `max(navigationHeightWithInsets, IME) + 8 dp`
and animate with the shared 260 ms FastOutSlowIn curve; in Aurora the collapsed mini player rises
together with the pill above the keyboard (mini player above the pill), while the legacy appearance
keeps its previous peek and only the field lifts. While the keyboard is visible, list padding clears
the IME and the pill, otherwise it clears the mini player and the bottom search accessory.") with:

- The queue search pill and the library quick-search pill are bottom-pinned at
  `max(navigationHeightWithInsets, IME) + 8 dp`. Keyboards move the pill and the collapsed mini
  player frame by frame from one shared IME animation value (mini player above the pill), so both
  travel as one block with the keyboard on open and close; the shared 260 ms FastOutSlowIn curve
  remains for navigation/More row changes. In Aurora the mini player rises with the pill above the
  keyboard; the legacy appearance keeps its previous peek and only the field lifts. While the
  keyboard is visible, list padding clears the IME and the pill, otherwise it clears the mini
  player and the bottom search accessory.

Replace the **Quick search follows the keyboard** bullet with:

- **Quick search follows the keyboard** — the pinned bottom search pill and the collapsed mini
  player rise and fall as one block, frame-synchronised with the system IME animation on open and
  close (no delayed jump and no second animation after the keyboard settles); the field sits above
  the keyboard and the mini player directly above the field. Covers Songs, Albums, Artists, Album
  artists, Composers, Genres, Years, Playlists, Folders, all entity detail lists, the generic detail
  list and the queue. Library Search, Ghost search and Settings search use a top/search-bar or
  dialog field instead of a pinned bottom pill; their shell mini player follows the same frame
  source.

## docs/MISSING_FEATURES.md

No change: this is a defect fix, not a missing Musicolet feature.

## ADR-083 addendum (docs-sync)

Replace the **Keyboard chrome stacking** bullet with:

- **Keyboard chrome stacking.** While the IME is visible the Aurora collapsed mini-player peek is
  `max(navigation row, IME) + mini player + bottom-search accessory` (the navigation row is
  covered, so the mini player sits directly above the pinned field on the same offset the field
  uses); with the keyboard hidden the peek is the previous navigation-row stack. Only Aurora raises
  the mini player this way; the legacy theme keeps its existing peek and only the pinned field
  lifts.

Add after it:

- **Frame-synchronised chrome motion.** The platform dispatches the IME end state once, before the
  keyboard animation starts, and reports intermediate values only to a
  `WindowInsetsAnimationCompat.Callback`. The shell registers ONE such callback on its root
  (`ImeChromeAnimation`) and publishes the animated IME height per frame; the mini-player peek and
  every pinned search field are positioned from that single value, and neither runs its own tween
  for an IME change (`animatePeekHeight`/`animateBottomMargin` stay for navigation/More row motion
  only). Because the end-state dispatch happens before the animation, the shell defers its settled
  apply by one animation frame and lets a running animation claim it. Compose hosts read the frame
  value in the layout phase (`Modifier.searchPillChromeOffset`) so the queue list is not recomposed
  per frame. Content padding and the Back contract keep using the settled `imeBottomInset`.

## Per-screen audit (fix-wave 2 acceptance list)

| Screen / host | Search field | Result |
|---|---|---|
| Queue (Aurora destination, `AuroraQueueFragment`) | pinned bottom pill (`QueueScreen`) | Fixed: pill reads the frame IME in the layout phase; mini-player peek is frame-driven; no `animateDpAsState` IME tween on this path. |
| Queue (legacy dialog, `QueueFragment`) | pinned bottom pill in its own sheet window | Unchanged by design (`followShellChrome = false`): the dialog window owns/resizes for the IME and the shell chrome is behind the scrim. |
| Songs, Albums, Artists, Album artists, Composers, Genres, Years, Playlists, Folders (top-level lists) | `AbsRecyclerViewFragment` quick search | Fixed: field margin written from the frame listener; a running navigation tween is cancelled; mini player frame-driven. |
| Album, Artist, Genre, Playlist, Year, Folder detail and the generic detail list | `QuickSearchHost` quick search | Fixed: same frame source and direct margins; legacy stacking preserved. |
| Library Search (`SearchFragment`) | top app-bar field | No pinned pill; the shell mini player follows the frame source. Content padding still reflows once from the settled inset. |
| Ghost search (`GhostSearchScreen`) | top-of-content field with `imePadding()` | No pinned pill; the shell mini player follows the frame source. |
| Settings search (`SettingsSearchDialog`) | input inside a sheet dialog | No pinned pill; its own dialog window handles the IME. The shell mini player behind the scrim follows the frame source. |
| Queues manager / Home | no search field | Nothing to sync; the shell mini player follows the frame source. |

## Decisions

- The mini-player peek formula is now `max(navigation row, IME) + mini player + bottom-search
  accessory` for both states, arithmetically identical to the previous two branches
  (`nav + insets + mini + accessory` hidden, `IME + mini + accessory` shown), which gives the field
  and the mini player one shared offset.
- The 260 ms shell motion is kept for navigation/More row changes (field tween and
  `animatePeekHeight`); only IME changes are frame-driven.
- The settled inset (`imeBottomInset`, `searchFieldBottomInset`) remains the end-state value used
  for content padding and Back handling. The new `imeChromeBottomInset` is the animated value and
  must not be used for list padding (it would relayout lists every frame).
- No Room/version/string/resource change.

## Verification

- `.orchestra/build-gate.ps1` green (`:app:compileGithubDebugKotlin`).
- `scripts/ktlint.ps1 check` clean on all touched Kotlin files.
- One focused diff review against `.orchestra/PATCH_BASE`: only the shell/chrome IME files above,
  the queue screen flag and this change record differ. No lint, emulator or device run.
