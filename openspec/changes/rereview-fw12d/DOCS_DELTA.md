# DOCS_DELTA — rereview-fw12d

Review-only worker: no source, resource, maintained-docs, build, schema, version or test files
were modified. This record adds no doc edits of its own.

## Maintained docs

- No change from rereview. The existing maintained docs were already updated by
  `docs-review-fw12d`. Once the remaining B2 budget finding in `REVIEW.md` is fixed,
  docs-sync should correct the GIF budget wording in `docs/FEATURES.md`, `docs/CODE_MAP.md`,
  `AGENTS.md`, ADR-080 and ADR-087 so it states the real decoder retention/peak memory instead
  of "512 MiB cumulative ARGB_8888 frame allocation" (see `REVIEW.md` B2).

## docs/FEATURES.md / docs/CODE_MAP.md / docs/MISSING_FEATURES.md / docs/agents/domain.md / AGENTS.md

- No change from this review worker.

## Architecture Decision Records

- No new ADR (review only; no architectural decision made).

## Decisions

- Read-only review role: reported the remaining B2 blocker and one non-blocking F6 cold-start
  consumer gap in `REVIEW.md` instead of editing source or docs.
- Per protocol, the `code-review` skill's parallel subagents were not launched; both Standards
  and Spec axes were reviewed directly in this worker.
- Final verdict is **FAIL** (B2 not fully closed); `STATUS` is `DONE` per the read-only review
  brief (fixes belong to a separate fixer worker).
