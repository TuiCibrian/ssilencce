# Fully transparent floating Aurora header (Option H1)

## Why

Run 6 removed the opaque app-bar surfaces but deliberately kept a 40% black status-bar-height
gradient for status-icon legibility. The run-7 decision board chose Option H1 instead: when a
library list is scrolled and only the floating glass icon pills remain, there must be no band
or strip of background colour at all. The app bar, toolbar and status-bar area are fully
transparent so rows, artist circles and covers stay visible while scrolling underneath; each
icon keeps its circular glass pill.

## What Changes

- `styleAuroraAppBar` no longer installs `AppBarLayout.statusBarForeground`: the status-bar
  area is fully transparent (the soft gradient and its `GradientDrawable` helper are removed).
- The same pass also clears a `CollapsingToolbarLayout` background (in addition to its
  transparent `contentScrim`/`statusBarScrim`) and keeps the app-bar background/elevation
  cleared, so no Material layer paints behind the pills.
- Simple pinned headers now really let the content scroll underneath: the list drops the
  `AppBarLayout.ScrollingViewBehavior` (whose overlap ratio is zero for a non-scrolling bar),
  fills the screen, gets the measured app-bar height as top padding and keeps that padding in
  sync on layout/padding changes. At rest the title is visible; while scrolling the padding
  moves away and rows, circles and covers pass under the pills and the transparent status-bar
  area. The app bar gets `translationZ = 1f` so it stays above a list declared after it.
- The scroll-view lookup also accepts `R.id.scrollView`, so the play-info detail screen gets
  the same pinned/floating header treatment as the other detail screens.
- `TopAppBarLayout` keeps skipping its non-Aurora elevation-overlay status-bar foreground
  under Aurora; `AppBarLayout.setupStatusBarForeground()` likewise keeps the foreground null
  under Aurora, so no surface-coloured strip is installed before the style pass.
- No layout XML, preference, string, Room schema or non-Aurora change: the legacy appearances
  keep their Material app bars and status-bar foreground.
