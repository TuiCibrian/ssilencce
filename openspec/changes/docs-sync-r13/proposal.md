# docs-sync-r13

## Why

Run 13 delivered neutral Spanish (`values-es`), large song videos in backups, a stable
multi-select queue block drag, higher-contrast over-video lyrics Navigation and a seekable
thin over-video progress bar. The maintained documentation must reflect these changes and
correct the old universal 20 MiB clip cap in ADR-080 / ADR-087.

## What Changes

- Apply the DOCS_DELTA reports of `es-1-r13`, `es-2-r13`, `es-3-r13`, `es-4-r13`,
  `es-merge-r13`, `merger-es-r13` (merge notes), `backup-big-videos-r13`,
  `queue-block-drag-r13`, `np-nav-contrast-r13` and `np-video-seek-r13`.
- Update `docs/CODE_MAP.md`, `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, `AGENTS.md`
  and `docs/agents/domain.md`.
- Amend `docs/architecture/ADR-080` and `docs/architecture/ADR-087` where they state the
  old universal 20 MiB clip cap; add the optional ADR-087 notes for Navigation contrast and
  the seekable thin progress bar.
- Add to `AGENTS.md` rule 3 the sentence that `values-es` is maintained in the repo by user
  decision.

Docs only: no source, resource, Gradle, device or version changes.
