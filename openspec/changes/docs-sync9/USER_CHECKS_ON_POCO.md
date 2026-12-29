# User checks on Poco — run 9 visual-only items

> **Run-9 scope (decision A, 2026-12-04).** Emulator QA is limited to five behavioral risk chunks
> (queues/playback, named-queue backup/restore, folder/library play-all, lyrics A-B/translation and
> search Back/IME); see `RISK_QA_PLAN.md`. Old QA chunks 03-26 are not run. This checklist is the
> visual-only replacement for the deferred sweep. It is **not** evidence that a behavioral case
> passed and does **not** claim every screen was exercised. Record "not checked" instead of
> assuming coverage.

These are **not** emulator QA and must not be used to fail a behavioral chunk. They are checked
by the user on the Poco phone with the release build, after the emulator chunks pass.

- [ ] Home header profile avatar/name row and the profile Back/Edit/More glass circles: same
      56 dp geometry as the Home header, centred overflow glyph, 8 dp gaps, hairline border.
- [ ] Profile header, stats row and section spacing; floating circles sit on the scroll content
      and the first card starts below the row.
- [ ] Queue Play again badge: 26 dp ring, 3 dp white stroke on 72 % black, digits centred, `9+`
      above nine, overlapping the cover's top-end corner; no clipping in Aurora or classic rows.
- [ ] Lyrics selection sheet: dark glass surface, 24 dp top radius, 4×2 round actions, Repeat…
      chevron, selected-line accent highlight; plain-lyrics hint page.
- [ ] Lyrics sheet/current-line look: selected-line fill/border alpha, active-line weight,
      first-line clearance below the 56 dp ghost row.
- [ ] Header/player blur: play-all row fade/blur under the fixed header, album/artist detail
      header blur, Aurora player backdrop blur; no band or scrim.
- [ ] Accent: checked switches/radios, selected navigation indicator/icon, active repeat/shuffle,
      seek/progress, chips, mini-player progress and Customize UI preview follow the saved accent;
      "Default" returns monochrome white. Repeat with a bright and a dark accent.
- [ ] Dialog/sheet looks: centered confirm/choice/input modals vs long sheets, one title/row/button
      style, scrim, 18/24 dp radii; repeat dialog entry and queue-manager sheet included.
- [ ] Icon semantics: play-in-order vs shuffle vs randomize vs pure random vs smart mix vs more
      modes; album artist vs artist; play again vs repeat; seek-to vs history; decoder vs EQ/tempo;
      overflow vertical dots everywhere.
- [ ] Empty/loading look: tonal icon empty states on Home/library/search/queue/notes, loading
      glyph sizes, wavy View indicator retained.
- [ ] Image-edit export sharpness and dimensions on a high-resolution cover (PNG/MP4/GIF/Story)
      and lyric-card PNG; confirm no soft upscale from the 512 px preview. Record the file
      dimensions and any visible softness.
- [ ] Folder header: current folder name and ancestor breadcrumbs readable while scrolling;
      "Includes subfolders" card without duplicate source name.
- [ ] Mini-player and bottom search at the very bottom of long lists (last row fully tappable),
      with keyboard open and closed.
- [ ] General list-bottom and touch-target look outside the five risk areas: last row reachable
      above the floating chrome, >=48 dp targets and no clipped labels. This is a visual sanity
      check only, not a screen-by-screen sweep.
- [ ] Song video/GIF cover overlay shape, widgets and notification artwork (visual regression only).

Record results as a simple PASS/notes list with build/date and "not checked" where applicable.
Visual findings go back to a fixer as normal findings; do not mark a chunk failed for these unless
the same item is also a behavioral case in that chunk. This file adds no emulator cases and does not
promise coverage of the cancelled old chunks 03-26.

## Run 9 fix-wave screenshot handoff (FIX-3)

FIX-3 (`runtime/verify/results/run9/fix-plan/QA_FIX_3.md`) is assigned to capture three
screenshots for the user's Poco check at these expected paths; they remain pending until produced:
`C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\runtime\verify\results\run9\fix-3\user-checks\`

- [ ] `inline-lyrics-corner.png` - inline lyrics ghost controls at the screen top-right corner.
- [ ] `fullscreen-lyrics-corner.png` - fullscreen lyrics controls at the same screen corner.
- [ ] `folder-title-scrolled.png` - fixed folder title and ancestor breadcrumb after scrolling.

These are visual judgments only. The FIX-3 behavioral PASS/FAIL covers the sheet gestures and the
360 dp repeat/shuffle row, not the look of these three screenshots.
