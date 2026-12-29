# DOCS_DELTA — nav-shell (run 6)

## Decisions

- The new bottom-search stack and all new motion are **Aurora-only**. Legacy appearance keeps the
  existing search-above-mini-player placement, 16 dp horizontal padding, 8 dp bottom padding and
  instant legacy margin behavior.
- `nav_ghost_search` is deliberately **not** in the bottom-search destination set: Ghost search
  renders its `QuickSearchBar` in the top app bar, not as a pinned bottom field. `nav_home` and
  `nav_search` are also excluded (no bottom field).
- Lyrics entries in the More row and the drawer's Sound & system group are preserved unchanged;
  brief `lyrics-inline` owns redirecting `nav_lyrics` into the inline fullscreen player. There is no
  standalone-route removal in this change.
- The Aurora quick-search hosts use **zero** horizontal padding, 0 bottom padding and a
  `navigationHeightWithInsets + 8 dp` layout margin; the shared `QuickSearchBar` owns the 12 dp
  horizontal screen margin, and the 8 dp gap below the pill comes from the margin plus the
  accessory height (64 dp = 8 + 48 + 8). The shared component styling itself is owned by brief
  `queue-search`.
- `LibraryViewModel.setLibraryMargins` now animates `margin` **and** (Aurora only)
  `navigationMargin` with the shared 260 ms FastOutSlowIn spec and cancels the previous animator.
  This is what makes list/FAB paddings follow the More row in lockstep; legacy keeps the instant
  navigation margin.
- `navigationHeightWithInsets` is a snapshot-state-backed synchronous target. It is refreshed on
  More toggles, window insets and destination visibility changes; it is never animated.
- No Room, preference-default or version changes.

## docs/FEATURES.md

In section 9, **replace** these exact fragments of the *Aurora appearance* bullet:

- `it expands the secondary row above the ribbon (search, artists, playlists, lyrics, library and settings)`
  → `it expands the secondary row above the ribbon (search, artists, playlists, lyrics and settings)`
- `with the app-mark header`
  → `with a directly drawn app-mark header (no box or caption)`
- `the mini player slides up with the expanded navigation height`
  → `the mini player slides up with the expanded navigation height using the shared 260 ms FastOutSlowIn shell motion, above any pinned bottom search field`

**Add** these two bullets immediately after the *Aurora appearance* bullet:

- **Aurora drawer order and header** — The default drawer order is Library (Songs, Albums, Artists, Album artists, Folders, Playlists, Genres, Years, Composers, Queue, Home last), Discover (Search, Most played, Recently added) and Sound & system (Equalizer, Lyrics, Settings); a user-customized order is preserved. The redundant More-row "Browse library" shortcut, the duplicate unavailable Composers row and the "Ad-free music player" caption are gone (the real Composers destination stays), and the header draws the app-mark vector directly at 40 dp, tinted `AuroraDesign.foreground`, with no black box or border.
- **Aurora shell motion and bottom search placement** — One 260 ms FastOutSlowIn spec drives the More secondary row (`AnimatedVisibility` expand/shrink + fade), the mini-player peek (a new peek animator cancels the previous one), the pinned search-field margins and the animated list/FAB paddings. The drawer slides in from the left while its scrim fades (platform dialog dim disabled), and navigation-item selection animates its indicator, background and tint. `AbsSlidingMusicPanelActivity` exposes `bottomSearchAccessoryHeight` (64 dp) and a synchronous snapshot-backed `navigationHeightWithInsets`; on search destinations the order from the bottom is navigation → 8 dp → 48 dp search pill → 8 dp → mini player. The collapsed sheet's invisible player container no longer blocks taps in that gap, and an activity-dispatch drag guard disables BottomSheetBehavior dragging unless the gesture starts on the mini player, so the blank/search area cannot capture vertical drags while a real mini-player drag still expands the player. When the queue is empty the search field still sits directly above the navigation bar. Legacy appearance keeps search above the mini player.

## docs/MISSING_FEATURES.md

No changes. This is polish of existing Aurora behavior, not a Musicolet gap being closed.

## docs/CODE_MAP.md

**Replace** the `extensions/resources/ViewExt.kt` responsibilities and notes:

- Responsibilities (add): `animateBottomMargin` shared 260 ms FastOutSlowIn quick-search margin animation (same-target calls do not restart it); `peekHeightAnimate` now uses that spec.
- Notes: replace `SSILENCCE_ANIM_TIME = 350L.` with `SSILENCCE_ANIM_TIME = 350L for legacy helpers; the Aurora navigation helpers use AURORA_NAVIGATION_ANIMATION_MS (260 ms) with a .4,0,.2,1 PathInterpolator.`

**Replace** the `ui/component/base/AbsSlidingMusicPanelActivity.kt` responsibilities/notes additions:

- Responsibilities (add): exposes `bottomSearchAccessoryHeight` (64 dp on Aurora bottom-search destinations) and a synchronous snapshot-backed `navigationHeightWithInsets`; adds the accessory to the collapsed mini-player peek and to `LibraryViewModel` margins; cancels the previous peek animator before starting a new one; hosts the always-composed animated drawer; clears the player container to `INVISIBLE` at zero peek alpha and applies a dispatch-level `BottomSheetBehavior.isDraggable` boundary guard (only a gesture starting on the mini player may drag the sheet) so the collapsed sheet cannot steal taps or vertical drags from the bottom-search field.
- Notes (add): peek and library margins follow the shared 260 ms FastOutSlowIn motion; destination changes resolve the accessory synchronously before the margin/peek update; `nav_ghost_search` is excluded because its field is a top-bar field.

**Replace** `ui/component/compose/aurora/AuroraNavigation.kt` entry:

- Description: `Six-destination ribbon, animated secondary row, sliding grouped library drawer and unavailable rows.`
- Responsibilities (replace the old row/drawer sentence): the More row is an `AnimatedVisibility` expand/shrink + fade using 260 ms FastOutSlowIn; it contains search, artists, playlists, lyrics and settings only (no library shortcut). The drawer slides in from the left with a fading scrim, keeps the user order/default order (Songs, Albums, Artists, Album artists, Folders, Playlists, Genres, Years, Composers, Queue, Home; Discover: Search, Most played, Recently added; Sound & system: Equalizer, Lyrics, Settings), draws the logo directly and has no subtitle or duplicate unavailable Composers row. Selection animates its indicator/background/tint.
- Inputs (replace `library callback`): drawer visibility instead of the removed library callback.
- Notes (replace the 46 dp black-box note): the drawer header draws `R.drawable.app_logo_mark` directly at 40 dp tinted `AuroraDesign.foreground`; the dialog scrim fades while the panel translates in from the left. Keep the ADR-037/AuroraInactiveTabColor notes.
- Add ADR-073 to the related-notes.

**Replace** `ui/component/base/AbsRecyclerViewFragment.kt` notes:

- Notes (add): in Aurora the quick-search host adds no horizontal or bottom padding (the shared `QuickSearchBar` owns the 12 dp horizontal margin) and uses an animated `navigationHeightWithInsets + 8 dp` bottom margin; list padding follows the mini-player margin (with the 64 dp search accessory), adding the 64 dp search stack only while the queue is empty; legacy keeps the previous margin/padding behavior.

**Replace** `ui/component/base/AbsRecyclerViewCustomGridSizeFragment.kt` responsibilities/notes:

- Responsibilities/Notes (add): Aurora grid/list padding uses the animated mini-player margin plus the 64 dp search stack when no mini player is shown; legacy keeps the quick-search extra padding.

**Replace** `ui/component/base/QuickSearchSupport.kt` responsibilities/inputs/notes:

- Responsibilities (replace the old max/margin sentence): hosts the bar with no horizontal or bottom padding in Aurora (the shared `QuickSearchBar` owns the 12 dp horizontal screen margin), pins it with an animated `navigationHeightWithInsets + 8 dp` bottom margin, updates list padding from the animated mini-player/FAB margins and adds the 56 dp search stack while the queue is empty; legacy retains the `max(FAB/navigation, mini-player, navigationHeight)` margin and 72 dp list padding.
- Inputs (add): snapshot-observed navigation height plus the existing LiveData margins.
- Notes (add): repeated margin emissions do not restart the bar tween; the bar margin is the synchronous target while the list padding follows the animated margins.

**Replace** `ui/screen/library/LibraryViewModel.kt` responsibilities/notes:

- Responsibilities (replace `margin animations`): 260 ms FastOutSlowIn library-margin animation that interpolates both the mini-player margin and (Aurora only) the navigation margin, cancels the previous animator on rapid changes and feeds FAB/list/search paddings.
- Notes (add): the legacy navigation margin remains instantaneous; the animator no longer uses the generic 350 ms helper.

**Add** a new `ui/theme/AuroraMotion.kt` entry after `AuroraDesign.kt`:

- `ui/theme/AuroraMotion.kt` — Shared Aurora navigation motion constants.
  - **Purpose:** One source of truth for the 260 ms FastOutSlowIn shell motion.
  - **Responsibilities:** `AURORA_NAVIGATION_ANIMATION_MS` (260), `AuroraNavigationEasing` (CubicBezier .4,0,.2,1) and `auroraNavigationTween(delayMillis)`.
  - **Inputs:** Optional delay.
  - **Outputs:** Compose `TweenSpec`.
  - **Dependencies:** Compose animation core.
  - **Consumed by:** `AuroraNavigation.kt`.
  - **Related files:** `extensions/resources/ViewExt.kt`, `ui/screen/library/LibraryViewModel.kt` (same constants/spec).
  - **Notes:** Do not change one call site without the others; the View animators use the equivalent `PathInterpolator`.

**Add** to the "2026-11 run6 additions and integration updates" section (create the heading after the run-5 additions):

- `ui/theme/AuroraMotion.kt`, `ui/component/compose/aurora/AuroraNavigation.kt`, `ui/component/base/AbsSlidingMusicPanelActivity.kt`, `extensions/resources/ViewExt.kt`, `ui/screen/library/LibraryViewModel.kt`, `ui/component/base/QuickSearchSupport.kt`, `ui/component/base/AbsRecyclerViewFragment.kt`, `ui/component/base/AbsRecyclerViewCustomGridSizeFragment.kt`, `core/model/navigation/NavigationCustomization.kt` — 260 ms FastOutSlowIn Aurora shell motion, animated More row and drawer, removable More library shortcut, new drawer defaults/header, and the 64 dp bottom-search accessory that raises the mini player above the pinned search field, including the dispatch-level sheet-drag boundary guard (ADR-073).
- `res/values/strings.xml` — removes `aurora_drawer_subtitle` only; no other locale files were changed.
- Verification: compile gate `:app:compileGithubDebugKotlin` passed; runtime visual verification remains pending (no device/emulator commands were run by this worker).

## AGENTS.md

- In `### ui/ — Components, adapters & theme`, replace the `ui/component/compose/aurora/` bullet fragment
  `grouped vector-mark drawer (Library/Discover/Sound & system, including lyrics), home actions`
  with
  `grouped vector-mark drawer in Songs → Albums → Artists → Album artists → Folders → Playlists → Genres → Years → Composers → Queue → Home order (Discover: Search → Most played → Recently added; Sound & system: Equalizer → Lyrics → Settings), no More drawer shortcut, a directly drawn 40 dp tinted app mark without box/subtitle, home actions`.
- In the same section, append to the `ui/component/base/` bullet:
  ` The Aurora shell owns the shared 260 ms navigation motion, the 64 dp bottom-search accessory height, the cancellable mini-player peek animator and the synchronous navigation-height state read by Compose.`
- In the same section, add `AuroraMotion.kt` to the `ui/theme/` bullet after `AuroraDesign`:
  `SsilencceTheme (custom accent), AuroraDesign, AuroraMotion (260 ms shell motion), static M3 palettes, typography, Monet dynamic schemes.`

## docs/agents/domain.md

- Replace `72 ADRs, ADR-001 through ADR-072` with `73 ADRs, ADR-001 through ADR-073`.
- Append to the ADR summary sentence: `ADR-073 defines the Aurora shell's shared 260 ms FastOutSlowIn motion, the animated More row/drawer and the bottom-search accessory that places the mini player above pinned search fields.`

## docs/architecture/ADR-073-aurora-shell-motion-and-bottom-search.md (new)

```markdown
# ADR-073: Aurora shell motion and bottom-search placement

- **Status:** Accepted
- **Date:** 2026-11-29
- **Context:** Run 6 (Musicolet-like polish) user request.

## Context

The Aurora shell mixed unrelated animation timings: the More secondary row appeared instantly while
the mini-player peek used a 350 ms default accelerator, list and search margins jumped, the library
drawer popped in without a transition, and rapid More toggles could start competing peek animators.
Separately, the mini player sat above bottom search fields, covering part of the list and the search
pill. The shared visual contract fixes the search pill at 48 dp with 8 dp gaps, and requires the
order navigation → search → mini player with one motion spec for the whole block.

## Decision

- One shared Aurora navigation motion spec: 260 ms, cubic-bezier(.4, 0, .2, 1) / FastOutSlowIn.
  Compose uses `AuroraMotion.kt` (`auroraNavigationTween`); View animators use the equivalent
  `PathInterpolator`.
- The More secondary row is an `AnimatedVisibility` expand/shrink + fade. A running mini-player peek
  animator is cancelled before a new one starts. `LibraryViewModel` margin animations use the same
  spec, interpolate the Aurora navigation margin and cancel the previous animator.
- The library drawer slides in from the left while its scrim fades; the platform dialog dim is
  disabled so the whole backdrop follows the animation. Drawer/More defaults are reordered and the
  redundant More library shortcut, drawer subtitle and duplicate unavailable Composers row are
  removed; the app mark is drawn directly.
- `AbsSlidingMusicPanelActivity` owns a synchronous `bottomSearchAccessoryHeight` (64 dp on Aurora
  destinations with a pinned bottom field) and a snapshot-backed `navigationHeightWithInsets`.
  The accessory is part of the mini-player peek and `LibraryViewModel` list margins. The collapsed
  player container is `INVISIBLE`, and a dispatch-level drag guard disables BottomSheetBehavior
  dragging unless the gesture starts on the mini player, so the blank/search area passes both taps
  and vertical drags to the search field while a real mini-player drag still expands the player.
- Legacy appearance keeps its existing search-above-mini-player placement, paddings and instant
  navigation margins.

## Consequences

- The More row, mini player, bottom search fields and list/FAB paddings move as one block, and
  rapid toggles settle on the latest target without fighting.
- Search destinations gain 64 dp of vertical stack; lists and the queue must use the library margin
  to stay clear. The queue search field follows the same synchronous target independently.
- The drawer transition uses a Compose dialog that stays mounted only for the 260 ms exit; no
  per-frame work remains after the animation.
- Runtime visual verification is still required on a device/emulator; compile verification is green.
```