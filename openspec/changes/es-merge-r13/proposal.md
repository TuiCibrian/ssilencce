# es-merge-r13 — merge and polish neutral Spanish (`values-es`)

## Why

Run 13 adds one neutral Spanish layer in `app/src/main/res/values-es/` while leaving the
regional `values-es-rES` and `values-es-rUS` files byte-identical. Four workers
(es-1..es-4) produced part files (`strings_part1..4.xml`) with different translators.
They need to be merged into one `values-es/strings.xml` in base resource order, read and
edited as one native-Spanish text, checked for coverage and locale resolution, and audited
for hardcoded English visible in Kotlin/XML.

## What Changes

- Merge `strings_part1..4.xml` into `app/src/main/res/values-es/strings.xml` in the order of
  `values/strings.xml` (arrays from `values/arrays.xml` at the end) and delete the four part
  files.
- Unify terminology and fix wording, grammar, meaning and label length across the whole file
  (video, app, biblioteca, al azar, Tono, listas principales, tocar vs pulsar, seek wording,
  etc.).
- Add Spanish for the four new backup keys from `backup-big-videos-r13` and update the two
  changed backup strings; add `values-es` entries for the 11 new hardcoded-English fix strings
  (also added to `values/strings.xml`).
- Confirm locale configuration and Spanish locale resolution statically; run
  `:app:processGithubDebugResources` when the build hold is released.
- Audit hardcoded English in Kotlin/XML; fix clear UI-visible cases by adding resources to
  `values/strings.xml` (next to related strings) and `values-es/strings.xml` (11 new keys,
  11 Kotlin files); list remaining findings with file/line. Do not edit seek-control files
  owned by `np-video-seek-r13`.
- Leave versions, dependencies, Room schema, tests, other locales and maintained docs
  (`docs/*`, `AGENTS.md`, `docs/agents/domain.md`, ADRs) untouched; put deltas in
  `DOCS_DELTA.md`.
