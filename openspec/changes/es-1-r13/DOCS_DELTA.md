# DOCS_DELTA — es-1-r13

No user-facing feature or architecture decision: this adds neutral Spanish translations in the
new `values-es` overlay only.

## docs/FEATURES.md
No change required.

## docs/MISSING_FEATURES.md
No change required.

## docs/CODE_MAP.md
No change required (translation resource file).

## AGENTS.md
Optional note: neutral Spanish translations live in `app/src/main/res/values-es/` (part files
`strings_part1.xml`, etc.) alongside the untouched regional `values-es-rES` and `values-es-rUS`.

## docs/agents/domain.md
No change required.

## ADR
No architectural decision.

## Decisions
- Followed the run-13 neutral Spanish style contract over regional wording where both differ:
  "Now Playing" → "Reproducción en curso" (es-rES uses "Ahora suena", es-rUS uses
  "Reproduciendo ahora"), "Settings" → "Ajustes", "Ghost mode" → "Modo fantasma".
- Skipped strings identical in both languages (technical format names and placeholder-only
  format strings), all `*_values` arrays, `@string`-reference-only arrays, and `pref_language_codes`.
- `pref_language_names` is translated as an array while preserving its `@string/system_default`
  reference; Filipino, Hindi and Tamil are identical in Spanish.
