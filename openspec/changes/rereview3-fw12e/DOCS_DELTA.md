# DOCS_DELTA — rereview3-fw12e

Review-only worker: no source, resource, maintained-docs, build, schema, version or test
files were modified. This record adds no doc edits of its own.

## Maintained docs

- No change from this re-review. `fixer-fgs-queueswitch-fw12e/DOCS_DELTA.md` is the
  pending docs input for that fixer; its claims should be corrected/qualified when the
  review findings are fixed:
  - The "keeps foreground while passive playback intent is active" wording must not
    include a stale `playbackIntentActive` while `playWhenReady == false`; foreground
    expectation should require `playWhenReady` for the intent branch (or clear the
    intent on pause/permanent focus loss).
  - The "cleared on … pause/stop/queue empty/Cast handoff" statement is currently not
    true by direct call (only READY/playing/IDLE/ENDED/error/timeout/destroy); add
    explicit clears in those paths before documenting the full list.
- No change to `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, `docs/CODE_MAP.md`,
  `AGENTS.md`, `docs/agents/domain.md` from this review worker; no ADR required.

## Decisions

- Read-only review role: reported VERDICT **FAIL** in `REVIEW.md` with one blocking
  finding (B1: paused playback retains foreground indefinitely via stale
  `playbackIntentActive` after transient-focus pause + explicit pause/permanent focus
  loss, violating battery rule 6) and one secondary finding (B2: switching hold lacks
  direct clears on pause/stop/queue-empty/Cast-start; bounded 15 s timeout).
- `STATUS` is `DONE rereview3-fw12e` per the re-review brief; the review itself
  concluded FAIL.
