# DOCS_DELTA - review-fw12e

This is a review-only change. No maintained docs (`docs/FEATURES.md`,
`docs/MISSING_FEATURES.md`, `docs/CODE_MAP.md`, `AGENTS.md`, `docs/agents/domain.md` or ADRs)
and no source/resources/build files were edited.

No documentation delta is requested by this review. The findings in `REVIEW.md` are source
fixes intended to restore behavior the existing fw12e documentation already describes:

- `docs/FEATURES.md` / ADR-087: "Gradient alpha values keep controls at WCAG AA on a
  worst-case white frame" (H1) and compact Peek/portrait extras/landscape controls must stay
  readable.
- `docs/CODE_MAP.md` / ADR for playback diagnostics: "the main thread never touches the log
  file" (M1); startup marker/log loading currently reads files on the main thread.
- `docs/CODE_MAP.md` feedback contract: "Toasts remain only for service/background callers and
  the invisible video-picker host" (L1), and `ImageCropActivity` load failure should report
  its error rather than dropping the queued snackbar with the finishing activity (L2).

Decisions: none beyond using the brief's baseline tree `5e589e39` because
`.orchestra/PATCH_BASE` in this seeded review worktree points at the current tree rather than
the pre-wave baseline.
