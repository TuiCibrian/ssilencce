# Docs delta — header-float

## docs/CODE_MAP.md

Update the existing `ui/theme/AuroraHeaderScroll.kt` entry (replace its Responsibilities /
Dependencies / Notes text with the following; keep Purpose, Inputs, Outputs, Consumed by,
Related files):

- **Responsibilities:** Pin simple app bars, fade/translate/blur the title with progress
  `(scrollTop - 6dp) / 28dp`, switch the action icons to floating glass pills (rounded,
  `#C716161A` with a `#17FFFFFF` stroke plus ripple and a soft elevation), collapse the
  simple header space through the scrolling-view overlay, and snap states when system
  animations are disabled. Collapsing-header screens (`R.id.app_bar` with
  `CollapsingToolbarLayout`) keep their scroll flags and pinned toolbar and receive the same
  pill treatment. `styleAuroraAppBar` also removes every opaque app-bar layer: disables
  Material3 lift-on-scroll (and clears a lifted state), clears the AppBarLayout background,
  state-list elevation animator and elevation, makes `CollapsingToolbarLayout`
  `contentScrim`/`statusBarScrim` transparent, and replaces the solid `statusBarForeground`
  with a very soft top-down gradient that AppBarLayout bounds to the status-bar inset height.
- **Dependencies:** `TopAppBarLayout`, `AppBarLayout.ScrollingViewBehavior`,
  `CollapsingToolbarLayout`, `GradientDrawable`, Preferences, RenderEffect (API 31+).
- **Notes:** Reduced motion replaces interpolation with a binary snap (observed once and on
  change, not per scroll event); blur is skipped below API 31 and throttled to 0.5 px
  changes; styling is idempotent per scroll view through the `aurora_header_scroll_styled`
  tag; collapsing-header screens keep their own collapse behaviour and are covered by the
  pill-only path; the floating pill uses a static translucent fill because View content has
  no backdrop blur. Only the status-bar gradient (40 % black at the top fading to
  transparent at the bottom of the inset) is left behind the pills, and the app bar requests
  one layout pass so the fresh status-bar drawable receives its inset bounds. Target
  semantics and 48 dp touch targets are preserved.

Update the existing `ui/theme/AuroraLegacyStyling.kt` entry:

- **Responsibilities:** Transparent toolbars, glass cards/search field, row
  typography/image corners/menu targets, reusable glass drawable, delegation of the reference
  header scroll treatment to `AuroraHeaderScroll`, and delegation of app-bar flattening
  (lift-on-scroll, background/elevation and collapsing scrims) to
  `AuroraHeaderScroll.styleAuroraAppBar`.
- **Notes:** Returns immediately outside Aurora; per-row padding reserves 48 dp for menu
  controls; app bars keep no solid surface behind the floating actions.

Update the existing `ui/component/views/TopAppBarLayout.kt` entry:

- **Responsibilities:** Inflate Simple or Collapsing appbar bindings, expose toolbar/title,
  pinWhenScrolled; use the simple floating-header anatomy under Aurora without changing the
  saved app-bar preference. In Aurora it no longer installs the elevation-overlay
  `statusBarForeground`; the Aurora styling pass supplies the soft status-bar gradient.
- **Notes:** Landscape disables fitsSystemWindows in collapsing mode; the non-Aurora simple
  bar keeps the Material elevation-overlay status-bar foreground.

## docs/FEATURES.md

Replace the existing **Aurora motion** bullet with:

- **Aurora motion** - User switch; ribbon updates stop off-screen, outside the resumed
  lifecycle, with disabled system animations and in battery saver, where the ribbon paints
  the reference's un-waved shape. The pinned header actions fade their title and adopt
  floating glass pills as the page scrolls, snapping to the end state instead of
  interpolating when system animations are disabled. The app bar behind them has no solid
  lift-on-scroll surface, elevation or collapsing scrim on Home, the top-level lists,
  album/artist detail, playlist detail, the Top tracks / Recently added detail list and
  search, so only the circular icon pills remain over the scrolling content; at most a very
  soft gradient limited to the status-bar height stays for legibility. Saved player colors
  return when Aurora is off.

## docs/MISSING_FEATURES.md

No change (no previously missing feature is implemented by this brief).

## AGENTS.md

No change (the condensed code map already mentions the floating header treatment and lists
the three files).

## docs/agents/domain.md

No change (no new ADR; visual polish only).

## ADRs

No new ADR.

## Decisions

- Applied at runtime in the Aurora styling pass instead of editing the shared
  `res/layout` app-bar XML, so non-Aurora appearances keep their Material lift-on-scroll
  surface, elevation and collapsing scrims unchanged.
- The status-bar aid is a static `GradientDrawable` (40 % black at the top → transparent at
  the bottom) drawn by `AppBarLayout.statusBarForeground`, which already bounds the drawable
  to the status-bar inset; on the near-black Aurora background it is imperceptible, and it
  gently protects status icons over cover/title headers.
- `TopAppBarLayout` still creates the Material elevation-overlay foreground for non-Aurora
  so the legacy simple bar keeps its previous look.
- No new preference, string, Room schema or user-visible setting; the requested behavior is
  the Aurora default as specified by the run-6 brief.
