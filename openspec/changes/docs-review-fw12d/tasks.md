# Tasks — docs-review-fw12d

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`, `AGENTS.md` and
      `openspec/changes/review-fw12d/REVIEW.md`.
- [x] Read `DOCS_DELTA.md` for `fixer-queue-review-fw12d`, `fixer-art-cover-fw12d` and
      `fixer-video-review-fw12d`; verify the integrated source behavior for B1/B2/B3/F1–F6
      (PlayerViewModel settlement/shuffle cleanup, CoverArtworkRequests/CoverProvider ghost
      generation, CustomArtistImageManager suffix normalization, BackupHelper cancellation
      notification, GifPreflight budgets/callers, SongVideoStore config cap/snapshot/helpers,
      SongVideoCropActivity/Screen and SongVideoActions/Picker).
- [x] Update `docs/CODE_MAP.md`: in-place entries (CoverProvider, CustomArtistImageManager,
      BackupHelper, new GifPreflight, SongVideoStore, SongVideoView, SongVideoActions,
      SongVideoPickerActivity, PlayerViewModel) and the fw12d section entries plus a
      review-closure/verification note limited to source facts.
- [x] Update `docs/FEATURES.md`: Atomic queue presentation, Custom artist images, Song videos
      and GIFs, Sharp covers, Cover cache boundary and Backup/restore.
- [x] Update `AGENTS.md`: condensed Repository Code Map bullets for queue rebinding, cover
      ghost generation, artist normalization/restore cancellation, GIF preflight, config
      snapshot/cap/failure feedback, editor accessibility/Done persistence and strings.
- [x] Update existing `ADR-080`, `ADR-082`, `ADR-087` only where actual behavior changed; no new
      ADR.
- [x] Keep `review-fw12d` and all fixer artifacts unchanged; write this change's
      `DOCS_DELTA.md` with source closure and remaining final-QA limits.
- [x] Run the shared three-flavor compile gate (docs-only) and record the result
      (`BUILD SUCCESSFUL`, exit 0; log `docs-review-fw12d.log`).
- [x] Focused self-review of the worktree diff vs `.orchestra/PATCH_BASE`; write `STATUS`.
