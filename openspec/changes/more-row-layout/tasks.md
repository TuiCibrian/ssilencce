# Tasks

- [x] `NavigationRow`: one to six entries use `slots = itemCount` and an equal share of the full
      row width with centered icons.
- [x] Keep horizontal scrolling only for rows with more than six entries (six visible slots).
- [x] Guard the empty row before dividing by zero; preserve order/visibility, row animation and the
      ribbon layout.
- [x] Add original `res/drawable/ic_queue_24dp.xml` (24/24 viewport, 2.2 dp round stroke, three
      offset rounded cards with a front play triangle, `colorControlNormal` tint).
- [x] Use `ic_queue_24dp` in the Aurora ribbon/drawer queue entries and all listed queue surfaces,
      including the expressive/gradient/M3 player layouts in both orientations.
- [x] Audit menu meaning: play-next/add-to-queue use the queue glyph; add-to-playlist keeps the
      playlist glyph.
- [x] Leave playlist contexts (`icon_playlist`, add/import dialogs, add-to-playlist actions) on the
      existing music-list icon and do not globally replace `ic_queue_music_24dp`.
- [x] Preserve the integrated queue-edge correction in `QueueScreen` (only icon references edited).
- [x] Focused self-review: scoped diff, XML well-formedness and remaining
      `ic_queue_music_24dp` audit (only playlist contexts remain).
- [x] Parent shared compile PASS on the final vector/layout/icon references plus the folder and
      queue fixes — log `orchestra/logs/run7-shared-addenda-compile-green.log` (26 s). This was a
      compile gate only; the parent's full `:app:assembleGithubDebug :app:lintGithubDebug` follows
      docs-sync-2, so lint is not claimed here.
- [x] Documentation delta and READY marker.
