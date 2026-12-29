# Tasks

- [x] Add `styleAuroraAppBar` helper (lift-on-scroll off, background/null elevation, scrims
      transparent, soft status-bar gradient).
- [x] Call the helper from `styleAuroraHierarchy` for every AppBarLayout.
- [x] Skip the solid status bar foreground in `TopAppBarLayout` under Aurora.
- [x] Verify Home, top-level lists, album/artist detail, playlist detail, detail lists and
      search share the treatment (they all inflate a Material AppBarLayout already handled
      by the hierarchy pass).
- [x] Compile gate.
- [x] Self-review diff.
