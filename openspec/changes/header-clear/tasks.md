# Tasks

- [x] Remove the status-bar gradient from `styleAuroraAppBar` and set
      `AppBarLayout.statusBarForeground` to null (Option H1, fully transparent).
- [x] Delete the now-unused `auroraStatusBarScrim()` helper and `GradientDrawable` import.
- [x] Clear `CollapsingToolbarLayout.background` in addition to its transparent
      content/status scrims.
- [x] Make pinned lists actually pass under the bar: remove the zero-ratio
      `ScrollingViewBehavior` for simple headers, keep the list full-screen with the measured
      app-bar height as top padding, reapply that padding on layout/padding changes and keep
      the bar above the list with `translationZ`.
- [x] Accept `R.id.scrollView` as the scrolling view so the play-info detail header is styled.
- [x] Make `AppBarLayout.setupStatusBarForeground()` keep the foreground null under Aurora so
      no surface-coloured status strip is installed before the style pass (non-Aurora keeps
      the Material elevation-overlay foreground).
- [x] Update `TopAppBarLayout`'s Aurora comment (the area stays fully transparent, no
      gradient).
- [x] Check the queue screen (`AuroraQueueFragment`/`QueueScreen`: no header background,
      only `statusBarsPadding`) and the shared Compose top bar
      (`CollapsibleAppBarScaffold`: already transparent container and scrolled colours under
      Aurora); no strip found, no code change needed.
- [x] Verify no new preference, string, Room schema, ADR or non-Aurora behaviour change.
- [x] Compile gate green.
- [x] Self-review diff.
