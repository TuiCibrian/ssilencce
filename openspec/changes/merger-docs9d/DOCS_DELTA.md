# Docs delta — merger-docs9d

Status: applied. Documentation and QA-plan wording only, plus the docs-translation9d change
record. No app/source, device/emulator, evidence generation, integration write, export-helper or
final-export work.

## Applied

- **`AGENTS.md`** — Tech Stack `On-device translation` bullet and the `data/local/` map snippet:
  paired start/end opaque ids, strict ownership/ambiguity rules, adjacent-pair anchoring,
  rotated-frame subset repair and the 4000-character framed budget. No project rule changed.
- **`docs/FEATURES.md`** — section 3 automatic lyrics translation bullet: paired ids, a line owns
  only the text bounded by its own pair, adjacent-pair anchoring, at most two bounded grouped
  repairs, then plain per-line fallback; manual translation, the JSON cache and `fdroid` unchanged.
- **`docs/CODE_MAP.md`** — `WholeSongLyricsTranslator.kt` Responsibilities line and the
  `MlKitLyricsTranslationEngine.kt` change note now describe the paired-id behavior.
- **`runtime/verify/results/run9/fix-plan/QA_FIX_2.md`** — case 1 fixture is 40 lines /
  391 characters; PASS requires at most 3 ML Kit calls (normally 1) and strict 40/40 alignment;
  8 calls is FAIL even when aligned; the 3-call limit is fixture-specific, not a general cap.
- **`openspec/changes/docs-translation9d/`** — proposal/tasks/DOCS_DELTA/STATUS applied, with the
  saved-verdict section corrected to record the omitted hunk.

## Preserved

- **`runtime/verify/results/run9/fix-2/final-verdict.md` is untouched** (byte-identical to the
  worktree seed). It already records the `translation-final` run: 1 ML Kit call, 40 lines /
  391 characters,
  strict 40/40 identity/alignment. The patch's 8-call coordinator correction was stale; applying it
  would wrongly mark the current result FAIL.
- `runtime/verify/results/run9/fix-2/translation-final/` raw proof, the archived 8-call history
  and all other runtime evidence are untouched.
- `docs/MISSING_FEATURES.md` and `docs/agents/domain.md` unchanged; no ADR added or superseded.
- No version, test, README, metadata, contributor, `.orchestra/`, integration or git-history
  change; no APK/PNG churn and no final export.

## Verification

- `git apply --exclude=runtime/verify/results/run9/fix-2/final-verdict.md patches/docs-translation9d.patch`
  → clean; the four existing docs/QA target blobs matched the patch preimages.
- `.orchestra/build-gate.ps1` → `BUILD SUCCESSFUL in 10s`, exit 0 (compile only; 3 executed,
  23 from cache).
- Current `final-verdict.md` git blob hash after the merge:
  `9603cc32b348cb2866e641f47dbae24ece02436c` (unchanged from the worktree seed).
