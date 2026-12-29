# Tasks — fixer-residual-fw2

- [x] Read the review reports and the current QueueScreen/QueueReorderDrag/PlaylistDetail code.
- [x] DR-1: hold the visual preview in an identity-equal list wrapper so the visible list
  invalidates on actual row-key revisions; audit the other derived maps.
- [x] DR-2: gate row taps, index menu actions and new incompatible gesture starts while the
  committed preview is ahead of the published order; acknowledge by song sequence and release
  the preview; keep the bounded fallback.
- [x] DR-3: scope the preview to the shown-queue identity and clear it on identity change.
- [x] QS-2: epoch-checked auto-locate guard reset.
- [x] PH-2: keep the unfiltered `allSongs` instance for the playlist adapter when no song is
  hidden; keep reorder locked when songs are hidden.
- [x] Compile gate green (`.orchestra/build-gate.ps1`).
- [x] Touched-file ktlint.
- [x] Focused self-review of the delta against `.orchestra/PATCH_BASE`.
- [x] DOCS_DELTA written; STATUS written.
