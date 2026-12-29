# nav-shell: unified navigation motion, drawer cleanup, bottom-search placement

## Why

The Aurora shell currently mixes animation specs: the More secondary row appears
instantly while the mini-player peek animates for 350 ms with the default
interpolator; list and search-field margins jump; the library drawer pops in with
no transition; and the mini player sits above bottom search fields, leaving list
content partially covered. The More row also still contains a redundant button
that opens the hamburger drawer even though the drawer has dedicated entry points.

## What Changes

- One shared Aurora navigation motion spec (260 ms, FastOutSlowIn) for the More
  row, the mini-player peek, bottom search margins/paddings and the drawer.
- The More row expands/shrinks with `AnimatedVisibility`; a running peek animator
  is cancelled before a new one starts.
- The More row entry that opened the library drawer is removed; persisted
  preferences containing it are ignored.
- The library drawer slides in from the left with a scrim fade, uses the new
  Musicolet-like default group order, drops the "Ad-free music player" caption and
  draws the logo directly without the black box/border.
- `AbsSlidingMusicPanelActivity` exposes `bottomSearchAccessoryHeight` and keeps
  `navigationHeightWithInsets` as synchronous Compose state. The mini-player peek
  and library margins include the 64 dp search accessory on destinations with a
  bottom search field, and the collapsed sheet no longer intercepts taps in the
  gap below the mini player.
