# Aurora floating header without the opaque bar

## Why

In Aurora, scrolling a screen turns the hamburger/search/overflow actions into floating
glass pills, but Material keeps painting an opaque bar behind them: the AppBarLayout
lift-on-scroll container color + elevation on Home, the top-level lists and album/artist
detail, and the CollapsingToolbarLayout content/status scrims (default
`colorSurfaceContainer`, near-black) on playlist detail, the Top tracks / Recently added
detail list and search. The result is a solid dark strip over the scrolling content.

## What Changes

- Add `styleAuroraAppBar` (AuroraHeaderScroll.kt) that, for Aurora only:
  - disables AppBarLayout lift-on-scroll and clears any current lifted state;
  - removes the app bar background and its state-list elevation animator;
  - replaces the solid status-bar foreground with a very soft vertical gradient that the
    AppBarLayout bounds to the status-bar inset height (up to 40% black at the very top,
    transparent at the bottom);
  - makes CollapsingToolbarLayout `contentScrim` and `statusBarScrim` transparent.
- Apply it from `styleAuroraHierarchy` for every AppBarLayout (all screen types) and stop
  installing the solid `statusBarForeground` in `TopAppBarLayout` when Aurora is active.
- No layout XML changes: non-Aurora keeps the Material surface bars.
- The existing floating glass pills, title fade/blur and reduced-motion behavior are kept.
