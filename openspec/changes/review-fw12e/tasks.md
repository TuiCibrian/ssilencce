# review-fw12e tasks

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`, `AGENTS.md`, and the fw12e
      worker/fixer/merger/docs DELTAs and QA reports.
- [x] Confirm baseline and delta: 181 files versus tree
      `5e589e39bcf419a38132f15f02a5143969e9599b`; `.orchestra/PATCH_BASE` equals the current
      seeded worktree tree, so the brief baseline was used for the review delta.
- [x] Apply code-review (Standards + Spec), code-security, compose-performance-audit and
      android-accessibility skills to the delta without subagents.
- [x] Review queue persistence/order/restore barrier/process-death paths and QA evidence.
- [x] Review single-song list activation/source identity/no-merge/no-flash behavior across
      library lists and the shown saved-queue bridge.
- [x] Review queue drag anchoring, coordinate spaces, block drag pointer/drop and commit-once.
- [x] Review video backdrop gradients, compact lyrics timer/lifecycle, TalkBack semantics and
      reduce-motion behavior.
- [x] Review profile current-song artist aggregation and shared artist artwork pipeline.
- [x] Review the shared image crop editor URI grants, bounded memory/EXIF/off-main IO/output/
      cancel/saved state/accessibility, every static-image entry point, and the
      `SongVideoPickerActivity` animated video/GIF exception.
- [x] Review feedback bottom-chrome anchors, IME/dialog/sheet placement and Toast migration.
- [x] Verify flavor isolation, Koin graph changes, no schema/version/test changes, and reuse
      the existing five-task gate evidence (source trees identical to the built integration tree).
- [x] Write `REVIEW.md`, `DOCS_DELTA.md` and `STATUS`; no source or maintained-doc edits made.
