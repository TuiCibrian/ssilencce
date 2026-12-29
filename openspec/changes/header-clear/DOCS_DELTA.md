# Docs delta — header-clear

## docs/CODE_MAP.md

Update the existing `ui/theme/AuroraHeaderScroll.kt` entry:

- **Responsibilities:** Pin simple app bars, fade/translate/blur the title with progress
  `(scrollTop - 6dp) / 28dp`, switch the action icons to floating glass pills (rounded,
  `#C716161A` with a `#17FFFFFF` stroke plus ripple and a soft elevation), and snap states
  when system animations are disabled. Simple pinned headers drop the zero-ratio
  `AppBarLayout.ScrollingViewBehavior`, fill the screen, reserve the measured app-bar height
  as scrolling-view top padding (kept in sync on layout/padding changes) and keep the bar on
  top with `translationZ = 1f`, so at rest the title is visible and while scrolling rows,
  circles and covers pass under the pills. Collapsing-header screens (`R.id.app_bar` with
  `CollapsingToolbarLayout`) keep their scroll flags and pinned toolbar. `styleAuroraAppBar`
  clears the AppBarLayout background, status-bar foreground, state-list elevation animator
  and elevation, and makes the `CollapsingToolbarLayout` background plus
  `contentScrim`/`statusBarScrim` transparent — Option H1, no band or strip.
- **Inputs:** Fragment root view containing `R.id.appBarLayout` and `R.id.recyclerView`,
  `R.id.recycler_view`, `R.id.container` or `R.id.scrollView`.
- **Dependencies:** `TopAppBarLayout`, `AppBarLayout.ScrollingViewBehavior` (detected and
  removed for pinned overlay), `CollapsingToolbarLayout`, Preferences, RenderEffect (API 31+).
- **Notes:** Reduced motion snaps instead of interpolating; blur is API 31+ and throttled;
  styling is idempotent per scroll view through the `aurora_header_scroll_styled` tag.
  No status-bar gradient or scrim is drawn. The pinned top padding is reapplied after
  fragment grid/list padding resets or app-bar height changes, and the light status-bar icons
  stay correct because Aurora forces the night appearance. Play-info is covered through
  `R.id.scrollView`.

Update the existing `ui/theme/AuroraLegacyStyling.kt` entry Notes: app bars keep no solid
surface, elevation, collapsing scrim or status-bar scrim behind the floating actions.

Update the existing `ui/component/views/TopAppBarLayout.kt` entry Responsibilities: under
Aurora it no longer installs the elevation-overlay `statusBarForeground`; the styling pass
keeps the status-bar area fully transparent with no gradient.

Update the existing `extensions/resources/ViewExt.kt` entry Notes: `setupStatusBarForeground`
installs the Material elevation-overlay foreground only outside Aurora; under Aurora it keeps
`statusBarForeground` null (Option H1).

Replace the 2026-11 run6 additions bullet (around line 8530) with:

- `ui/theme/AuroraHeaderScroll.kt`, `ui/theme/AuroraLegacyStyling.kt`,
  `ui/component/views/TopAppBarLayout.kt`, `extensions/resources/ViewExt.kt` - floating
  transparent headers: Material lift-on-scroll, app-bar background/elevation, status-bar
  foreground and collapsing scrims are removed in Aurora; pinned lists reserve the header
  height as top padding so rows pass under the pills, with fully transparent app-bar and
  status-bar areas (Option H1, no gradient or band); non-Aurora keeps its Material
  elevation-overlay foreground.

## docs/FEATURES.md

Replace the ending of the **Aurora motion** bullet:

> ... so only the circular icon pills remain over the scrolling content; at most a very soft
> gradient limited to the status-bar height stays for legibility.

with:

> ... so only the circular icon pills remain over the scrolling content. Pinned lists reserve
> the header height as top padding so rows, artist circles and covers scroll underneath the
> pills, over a fully transparent app bar, toolbar and status-bar area with no surface band,
> gradient or scrim (Option H1); the light status-bar icons stay correct because Aurora forces
> the night appearance.

## docs/MISSING_FEATURES.md, AGENTS.md, docs/agents/domain.md

No change.

## ADR amendment (no new ADR)

Add to `docs/architecture/ADR-037-aurora-drawer-floating-header.md` Consequences:

- On 2026-11-30 the collaborator chose Option H1 (run 7): the app bar, toolbar and status-bar
  area are fully transparent, with no status-bar gradient or scrim; pinned lists reserve the
  header height as top padding so content passes underneath. This replaces the run-6 soft
  status-bar gradient.

## Decisions

- Fully transparent means no `statusBarForeground` at all. Status-bar icons remain light over
  the near-black Aurora chrome (night mode forced), so contrast is not regressed.
- `ScrollingViewBehavior.overlayTop` is unusable for pinned bars (overlap ratio derives from a
  zero app-bar scroll range); the list instead drops that behavior, fills the screen and uses
  the measured header height as top padding. Padding is reapplied on layout/padding changes;
  `translationZ = 1f` keeps the bar above a list declared after it.
- Queue screen (`AuroraQueueFragment`/`QueueScreen`) and the shared Compose top bar
  (`CollapsibleAppBarScaffold`) were checked: both already paint no header strip under Aurora;
  no code change there.
- No new preference, string, Room schema or non-Aurora behaviour.
