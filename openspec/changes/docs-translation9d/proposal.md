# Proposal — docs-translation9d

## Why

fixer-translate9d replaced the single leading marker with a paired start/end opaque id frame and
added adjacent-pair anchoring, strict ownership/ambiguity rules, bounded source-subset repair and a
safe fallback under the 4000-character framed budget, but the maintained docs still describe the
older single-id behavior. The QA retest acceptance also still allows "a few" calls without an
explicit fixture limit, so the saved 8-call / 40-of-40-aligned result could be read as a pass.
In this merger worktree the newer `translation-final` verdict already supersedes that run with a
fresh 1-call / strict-40/40 PASS, so only the docs and QA wording are merged here.

## What changes

- Apply the fixer-translate9d DOCS_DELTA concisely: `docs/FEATURES.md` (2–3 readable sentences),
  the `docs/CODE_MAP.md` translator entry and the `AGENTS.md` tech-stack/`data/local/` map
  snippets. Preserve manual translation, the `fdroid` no-op provider, named queues and every other
  doc.
- Make `QA_FIX_2.md` case 1 explicitly fixture-specific: for the 40-line, 391-character fixture,
  PASS requires at most 3 ML Kit calls (normally 1) and strict 40/40 alignment; 8 calls is FAIL
  even when aligned. This is not a call cap for arbitrary long songs.
- Do not overwrite the current saved verdict: the source patch's coordinator correction was
  written against the older 8-call result and is omitted on merge because this worktree already
  carries the fresh 1-call / strict-40/40 `translation-final` PASS. Raw reports, current proof and
  archived history stay untouched.
- No app/device/other-agent work, no new QA cases or sweeps, no export-helper change and no final
  export. The `USER_CHECKS_ON_POCO.md` screenshot items remain pending/unchecked.
