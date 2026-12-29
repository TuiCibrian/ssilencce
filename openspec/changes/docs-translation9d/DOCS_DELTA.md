# Docs delta — docs-translation9d (paired-id translation, explicit fixture call budget)

Status: applied via merger-docs9d. Documentation and QA-plan wording only. The patch's
saved-verdict hunk was omitted because this worktree already carries a newer final verdict;
no app/source, device/emulator, evidence generation, export-helper or final-export work.

## Applied fixer-translate9d delta

- **`docs/FEATURES.md` — section 3, automatic lyrics translation bullet.** Replaced the
  single-marker wording with three readable sentences: paired start/end opaque numeric ids (end
  ids above the start range) plus a sentence terminator; ownership of only the text bounded by a
  line's own pair, with adjacent-pair anchoring when ML Kit moved the leading id after the
  translated sentence; strict ambiguity for text on both sides, missing/duplicated/out-of-range/
  empty ids, an unresolved before-side predecessor and an adjacent identical translation; only
  the affected originals plus two neighbours are re-requested with a rotated frame, at most two
  bounded grouped repairs, then plain per-line
  fallback for the still-ambiguous remainder; line-boundary chunking under the 4000-character
  budget including both ids and terminator overhead. Manual translation, the editable JSON cache
  and the `fdroid` no-op provider are unchanged.
- **`docs/CODE_MAP.md` — `WholeSongLyricsTranslator.kt` entry.** Replaced the Responsibilities line
  with the concise paired-id/strict-ownership/adjacent-anchor/bounded-repair description, and
  updated the engine change note to "paired opaque-id" with adjacent-pair anchoring. Blank-line
  preservation, the one-result-per-input-line contract and `src/mlkit`/`src/nomlkit` boundary are
  unchanged.
- **`AGENTS.md`.** Updated only the Tech Stack `On-device translation` bullet and the
  `data/local/` code-map snippet to paired start/end ids, strict id/ambiguity rules, adjacent-pair
  anchoring, rotated-frame subset repair and the 4000-character budget. No project rule changed.

## QA acceptance correction

- **`runtime/verify/results/run9/fix-plan/QA_FIX_2.md`, case 1.** The fixture is now stated as
  40 lines / 391 characters (not "about 439"). PASS requires **at most 3 ML Kit calls (normally
  1)** **and** strict **40/40 alignment**; **8 calls is FAIL even when the saved alignment is
  exact**. The 3-call limit is fixture-specific acceptance for this fixture, not a per-song cap
  for arbitrary long songs. Step 4 now requires strict 40/40 with no dropped/shifted/duplicated/
  merged lines, and the finding/retry wording uses "above 3 calls (including 8 or 41/81)".
- No new cases, sweeps or runtime work were added. Historical raw reports are unchanged.

## Saved verdict preserved (stale hunk omitted)

- **`runtime/verify/results/run9/fix-2/final-verdict.md` is not modified.** The patch's coordinator
  correction was written against the older 8-call verdict, but this worktree's current verdict
  already records the fresh `translation-final` run: **1 ML Kit call**, 40 lines / 391 characters,
  strict **40/40** identity/alignment. Applying the stale hunk would add an incorrect "FIX-2
  incomplete / FAIL on performance" correction over that current PASS, so it was excluded with
  `git apply --exclude=runtime/verify/results/run9/fix-2/final-verdict.md`. The current verdict,
  raw proof and archived 8-call history are untouched, and no new FAIL is introduced.

## Preserved / not changed

- `docs/MISSING_FEATURES.md` and `docs/agents/domain.md`: no change (translation call count is not
  a Musicolet gap; no ADR added or superseded).
- Manual translation, the `fdroid` no-op path, named queues/current queue docs and all other
  documentation are preserved.
- The current 1-call / 40-identity final verdict, its raw `translation-final` proof and the
  archived 8-call history are preserved exactly.
- `USER_CHECKS_ON_POCO.md` screenshot items remain unchecked/pending; it was not edited.
- The export helper is already correct (no APK/PNG churn); it was not modified and no final patch
  was produced.
- No version, test, README, metadata, contributor, `.orchestra/`, integration or git-history
  change.

## Decisions

- **The pair is the unit of ownership.** A line is exactly the text between its own start and end
  id; text on both sides, missing/duplicate/out-of-range/empty ids, an unresolved before-side
  predecessor and an adjacent identical translation are ambiguity, never order or a neighbour
  copy.
- **Adjacent-pair anchoring is explicit.** When ML Kit moves the leading id after the translated
  sentence, the text before the adjacent pair (bounded by the previous marker) is that line.
- **The call budget is fixture-specific.** Max 3 ML Kit calls applies to the 40-line,
  391-character retest fixture; arbitrary long songs may still chunk on line boundaries under the
  4000-character budget.
- **Runtime evidence is owned by QA.** This docs merge performs no runtime work. The current
  worktree already carries QA's fresh 1-call / 40-identity PASS verdict; it is preserved, not
  re-judged.

## Verification

- `.orchestra/build-gate.ps1` in merger-docs9d → `BUILD SUCCESSFUL in 10s`, exit 0 (compile only;
  3 executed, 23 from cache).
- Focused diff review against `.orchestra/PATCH_BASE`: only `AGENTS.md`, `docs/FEATURES.md`,
  `docs/CODE_MAP.md`, `runtime/verify/results/run9/fix-plan/QA_FIX_2.md` and this change record.
  `runtime/verify/results/run9/fix-2/final-verdict.md` is byte-identical to the worktree seed
  (staged index). No version, test, README, metadata, contributor, `.orchestra/`, integration or
  git-history change; no APK/PNG or export-helper change and no final export.
