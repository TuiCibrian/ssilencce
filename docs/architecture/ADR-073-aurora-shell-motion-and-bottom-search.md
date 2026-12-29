# ADR-073: Aurora shell motion and bottom-search placement

- **Status:** Accepted
- **Date:** 2026-11-29
- **Context:** Run 6 (Musicolet-like polish) user request.

## Context

The Aurora shell mixed unrelated animation timings: the More secondary row appeared instantly while
the mini-player peek used a 350 ms default accelerator, list and search margins jumped, the library
drawer popped in without a transition, and rapid More toggles could start competing peek animators.
Separately, bottom search fields sat above the mini player, so the combined stack covered part of the
list. The shared visual contract fixes the search pill at 48 dp with 8 dp gaps, and requires the
order navigation → search → mini player from bottom to top with one motion spec for the whole block.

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
  The accessory is part of the mini-player peek and `LibraryViewModel` list margins, which raises
  the mini player above the pinned search field. The collapsed player container is `INVISIBLE`, and
  a dispatch-level drag guard disables BottomSheetBehavior dragging unless the gesture starts on the
  mini player, so the blank/search area passes both taps and vertical drags to the search field while
  a real mini-player drag still expands the player.
- Legacy appearance keeps its existing search-above-mini-player placement and instant navigation
  margins. The shared search pill geometry, including its 12 dp horizontal margin, applies in both
  appearances.

## Consequences

- The More row, mini player, bottom search fields and list/FAB paddings move as one block, and
  rapid toggles settle on the latest target without fighting.
- Search destinations gain 64 dp of vertical stack; lists and the queue must use the library margin
  to stay clear. The queue search field follows the same synchronous target independently.
- The drawer transition uses a Compose dialog that stays mounted only for the 260 ms exit; no
  per-frame work remains after the animation.
- Runtime visual verification is still required on a device/emulator; compile verification is green.
