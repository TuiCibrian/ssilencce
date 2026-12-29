# Glass circles — one Aurora floating-circle size

## Why

Aurora floating circular controls currently use different diameters: the detail-header action
circles are 56 dp, the header action pills paint a 40 dp circle inside a 48 dp action, the
inline lyrics ghost controls are 40 dp, the queue close is 48 dp, the bottom mini-player
play/pause is 40 dp, and the player/fullscreen-lyrics play buttons are 64 dp. The user chose
option 10C: every floating circular glass button shares the largest existing glass size.

## What Changes

- Add one shared token, `AuroraDesign.floatingCircleSize = 56.dp`, plus the
  `@dimen/aurora_floating_circle_size` mirror for View/XML surfaces.
- Apply the token to the floating glass/overlay circle family: detail-header shuffle/search,
  the legacy floating header action pills, the Aurora home-section “More” button, the Now
  Playing transport circles, fullscreen-lyrics transport, inline-lyrics ghost controls, queue
  header close, folder play-all and the bottom mini-player controls.
- Size the legacy header action views from the token and keep the reference's 8 dp gap
  between adjacent circles.
- Scale the glyphs proportionally (24 dp for generic actions, 28 dp for play-all, 32 dp for
  the primary play/pause). Every changed target is at least 56 dp.
- Sizing only: colors, glass fill/stroke, ghost transparency, labels, behavior and
  preferences are unchanged. Pills and inline row actions are inventoried but not resized.
