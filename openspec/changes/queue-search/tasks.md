# Tasks

- [x] `QuickSearchBar`: 48 dp / 24 dp pill, glass fill, 1 dp border, 20 dp muted icon, 14 sp
      text, optional `placeholder`, trailing clear only when non-empty, no elevation/shadow,
      12 dp horizontal margin.
- [x] Queue Aurora row: 36 dp left drag-handle slot with immediate drag; block drag from the
      handle in multi-select; remove lyrics glyph; long-press enters selection; remove
      whole-row drag; TalkBack "Reorder" label.
- [x] Delete `ui/screen/queue/QueueRowDragGesture.kt` once unused.
- [x] Robust swipe: both directions, 40 % positional + velocity threshold, progress-faded error
      background and revealed-side remove icon, per-key pending gate, undo restore, animateItem
      collapse, disabled in lock/search/selection/drag, never stuck dismissed.
- [x] Queue search: shared pill with "Search in queue" placeholder, animated
      `navigationHeightWithInsets + 8 dp` bottom margin, list padding clears mini player +
      accessory, snackbar and locate pill above the mini player.
- [x] Standardize Ghost search field margins and the `search_view` EditText (Aurora styling).
- [x] Remove duplicated horizontal padding from quick-search host layouts (pill owns 12 dp).
- [x] Compile gate green; DOCS_DELTA + STATUS written.
