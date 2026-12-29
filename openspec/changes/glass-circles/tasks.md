# Tasks — glass-circles

- [x] Inventory every floating Aurora circle and record current sizes in `DOCS_DELTA.md`.
- [x] Add `AuroraDesign.floatingCircleSize` (56 dp) and the `aurora_floating_circle_size` dimen mirror.
- [x] Apply the token to Compose circles: Now Playing transport circles, fullscreen-lyrics
      transport, inline-lyrics ghost controls, queue header close, folder play-all and the
      mini-player dialog.
- [x] Apply the token to View/XML circles: detail-header shuffle/search, the bottom mini player
      and the Aurora home-section “More” button (with its header guideline).
- [x] Update the legacy `AuroraHeaderScroll` bridge to size header action views from the token,
      paint the 56 dp circle and keep an 8 dp gap.
- [x] Keep glyphs proportional (24/28/32 dp) and every changed target >= 56 dp.
- [x] Run `.orchestra/build-gate.ps1` until green.
- [x] Self-review the diff for debug code, unused imports and unrelated edits.
- [x] Write `DOCS_DELTA.md` and `STATUS`.
