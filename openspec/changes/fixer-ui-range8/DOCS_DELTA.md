# DOCS_DELTA

No documentation changes required: this is a lint-correctness fix to an existing API value with no user-facing behavior or architecture change.

## Decisions

- `RelativeCornerSize` fraction is relative to the smaller dimension (`0.0..1.0`); a circle therefore uses `0.5f`, not `50f`.
- `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, `docs/CODE_MAP.md`, `AGENTS.md`, `docs/agents/domain.md` and ADRs need no edits.
