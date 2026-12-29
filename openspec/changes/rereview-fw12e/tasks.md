# Tasks — rereview-fw12e

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`,
      `review-fw12e/REVIEW.md` and `fixer-review-fw12e/{proposal,tasks,DOCS_DELTA,STATUS}`.
- [x] Compute the fixer delta (`15d41fab...` → `880ff218...`): 17 app source files plus
      the 4 fixer openspec records (docs-playback-fw12e changes are inherited separately).
- [x] Verify H1 in `AuroraSongVideoScrim`/`AuroraPlayerScreen` for Peek, Plain/portrait
      with extra info/quick access, landscape and all Aurora styles.
- [x] Verify H1 in legacy `SongVideoBackgroundHost`/`CoverPagerFragment` for every legacy
      style and both orientations (found one residual blocker: legacy FullCover landscape).
- [x] Verify M1: `PlaybackDiagnostics` marker/ring reads off main, memory-only
      `record`/`clear`, merge order, async one-shot death flag and `MainActivity` listener
      interleavings.
- [x] Verify L1: `PlaybackDiagnosticsDialog` uses `AuroraFeedback.show` inside the modal
      feedback host; no raw `Toast` remains.
- [x] Verify L2: `ImageCropResult`/`ImageCropContract`/activity result extra and all 11
      routed entry points report load failure in their own feedback host; save failure
      path unchanged.
- [x] Check the fixer delta for regressions, missed call sites and scope creep; confirm
      the fixer gate log (`fixer-review-fw12e.log`) is BUILD SUCCESSFUL with lint.
- [x] Write `REVIEW.md` (VERDICT: FAIL, one concrete H1 blocker), `DOCS_DELTA.md`,
      `proposal.md` and `STATUS`.
