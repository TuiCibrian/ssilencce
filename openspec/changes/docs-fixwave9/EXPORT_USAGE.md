# Run 9 fix-wave patch export — usage and semantics

`scripts/export-run9-fixwave.ps1` is a post-QA helper for the subdirector. **Do not run it
before the final QA/staging pass**; this docs worker only validated its baseline reconstruction.

```powershell
# Preflight only: reconstructs the baseline and prints the two trees; writes no patch.
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\export-run9-fixwave.ps1 -ValidateOnly

# After QA and after staging the intended final integration tree:
powershell -NoProfile -ExecutionPolicy Bypass -File scripts\export-run9-fixwave.ps1
```

## What it does

1. Reads `C:\Users\geode\Documents\Repos\ssilencce-orchestra\BASE` and reconstructs the already
   applied pre-risk04 baseline from
   `C:\Users\geode\Documents\Repos\ssilencce-orchestra\patches\run9-FINAL-pre-risk04.patch`
   inside a fresh temporary `GIT_INDEX_FILE`. It never checks out, commits, resets or writes the
   integration index/history.
2. Uses the **current staged integration index** at
   `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9` as the current tree. Stage the
   final intended tree (including the docs patch and post-risk QA evidence you want exported)
   before running. Untracked files are not in the patch; PNG evidence is excluded.
3. Writes both baseline-relative alternatives:
   - `...\ssilencce-orchestra\patches\run9-FINAL.patch`
   - `...\ssilencce-orchestra\patches\run9-fixwave.patch`
4. Validates both with `git apply --cached --check` against the reconstructed baseline in the
   isolated index and prints only `PATCH`, `BYTES`, `SHA256`, `BASELINE_TREE`, `CURRENT_TREE` and
   `VALIDATION`.

## Semantics

- **Incremental from pre-risk04, not cumulative.** Both patches are relative to
  `BASE + run9-FINAL-pre-risk04.patch`; they are alternatives, not two layers to apply one after
  the other. Applying both twice would fail or duplicate changes.
- **Identical baseline-relative artifacts are acceptable.** The two files may have the same bytes
  and SHA-256; they are two names for the same incremental artifact, per the latest user
  instruction.
- **Exclusions:** `.opencode/plugin/check.ts`, `opencode.json`, `.orchestra`, and every `*.png`
  case-insensitively. No other debug/script path is added by this docs change.
- **No main-repo access/write.** The script only reads the integration index and the orchestra
  `BASE`/patches; it does not edit either `.orchestra` directory, `PATCH_BASE`, the main repo or
  git history.
- **Environment safety:** the prior `GIT_INDEX_FILE` is restored and only the verified temporary
  index path under the OS temp directory is removed in `finally`.
