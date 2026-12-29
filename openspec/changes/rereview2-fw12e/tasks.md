# Tasks — rereview2-fw12e

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`,
      `rereview-fw12e/REVIEW.md` "Remaining blocker" and
      `fixer-h1-legacy-fw12e/{proposal,tasks,DOCS_DELTA,STATUS}`.
- [x] Compute the fixer delta vs the `rereview-fw12e` tree: only
      `app/src/main/java/com/ssilencce/ui/screen/player/video/SongVideoBackgroundHost.kt`
      in app source (harvest log lists the single source file + four openspec records);
      Aurora files unchanged.
- [x] Verify the anchor measurement against every legacy style's portrait and landscape
      layouts (ids, visible/measured top, FullCover landscape included, Peek compact
      unchanged, side-column landscape styles and 3A).
- [x] Verify WCAG AA math for the anchored band (0.88 at control top, 0.94 at bottom,
      40 dp fade above), top strip and side band on a white frame.
- [x] Verify listener lifecycle: layout-only work, idempotent attach, full detach on
      `releaseAndHide`, tolerance guard, no per-frame shader rebuild, Aurora/Peek skip.
- [x] Confirm fixer gate log `fixer-h1-legacy-fw12e.log` is BUILD SUCCESSFUL with
      `lintGithubDebug` and all three flavor compile tasks accounted for.
- [x] Write `REVIEW.md` (VERDICT: PASS), `DOCS_DELTA.md`, `proposal.md` and `STATUS`.
