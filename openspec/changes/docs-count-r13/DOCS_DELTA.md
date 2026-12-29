# DOCS_DELTA — docs-count-r13

## Applied directly (authorized)

- `AGENTS.md` — in the `res/` `values-es/strings.xml` sentence, the stale parenthetical `(2150 resources: 2130 strings, 11 plurals, 9 string-arrays; ...)` now reads `(2151 resources = 2131 strings + 11 plurals + 9 arrays, or 2142 strings/plurals counted together; ...)`. The rest of the sentence (including the `pref_language_names` and OEM `battery_guide_steps_*` arrays note and `generateLocaleConfig` clause) is unchanged.

## For docs agents

- None. No `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, `docs/CODE_MAP.md`, `docs/agents/domain.md` or ADR changes.
- `docs/agents/domain.md` and other docs contain no copy of this resource count.

## Decisions

- Kept the existing sentence structure and only replaced the count clause with the coordinator-validated total (2151 = 2131 + 11 + 9; 2142 strings/plurals together).
- Did not run validator, Gradle or touch anything outside `AGENTS.md` and `openspec/changes/docs-count-r13/`, per brief.
