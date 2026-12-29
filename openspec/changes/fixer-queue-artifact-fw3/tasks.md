# Tasks — fixer-queue-artifact-fw3

- [x] Prove the drawing source from exact code + QA-1 frame geometry (loading
      indicator canvas width coerced by `fillMaxWidth` min-constraints; M3 arc
      diameter derived from width, unclipped) and retract the disproven fw3
      overscroll CONFIRMED claim
- [x] Minimal fix in `QueueScreen.kt`: centre the Aurora loading indicator in a
      bounded `Box`, no sizing modifier passed to it
- [x] Update `queue-switch-artifact-fw3/DOCS_DELTA.md` retraction (history kept)
- [x] Compile gate green (`build-gate.ps1`, BUILD SUCCESSFUL) + touched-file ktlint check clean
- [x] Self-review diff against `.orchestra/PATCH_BASE` (QueueScreen.kt +11/−2 net, DOCS_DELTA retraction only)
- [x] DOCS_DELTA.md (incl. SW4 observation retained, fw3-code retention rationale)
