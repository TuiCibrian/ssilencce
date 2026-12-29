# docs-fw3: document the shown-queue switch overscroll fix

## Why

`queue-switch-artifact-fw3` fixed the platform stretch/glow arc drawn when the
shown queue changes. Its `DOCS_DELTA.md` specified the exact `CODE_MAP.md` and
`FEATURES.md` QueueScreen updates; this tiny sync applies only those two notes.

## What Changes

- `docs/CODE_MAP.md`: extend the `QueueScreen.kt` Responsibilities note with the
  pre-layout top reset and the overscroll-visual suppression during the fade.
- `docs/FEATURES.md`: note in visible-behavior terms that switching queues
  never shows the platform stretch/glow arc, while normal overscroll outside a
  switch still works.

No app/source, `AGENTS.md`, ADR, `MISSING_FEATURES.md` or other doc changes.
Detailed root-cause history stays in `queue-switch-artifact-fw3`.
