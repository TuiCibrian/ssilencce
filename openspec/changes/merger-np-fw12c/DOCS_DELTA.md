# Docs delta — merger-np-fw12c

Worker: `merger-np-fw12c`. No docs files were edited in this worktree (per protocol).

## Original np docs

This accepted merger carries every original `np-cover-seek-fw12c` change and its docs in
`openspec/changes/np-cover-seek-fw12c/` (proposal, tasks, DOCS_DELTA, STATUS). Apply
`openspec/changes/np-cover-seek-fw12c/DOCS_DELTA.md` for `docs/CODE_MAP.md`, `docs/FEATURES.md`
and `AGENTS.md` code-map notes (no ADR, no MISSING_FEATURES or domain.md change). Do not reapply
the original np patch separately; it is already integrated here.

## Decisions

- `AuroraPlayerScreen.kt` three-way conflict was only adjacent import lines: kept inherited
  `ScheduledRepeatStepperModal` and `ScheduledRepeatTarget` alongside the patch's
  `rememberSeekCancelState`, so Play-again long-press/count-modal/chip behavior and the seek-cancel
  row both remain. All other inherited FGS/menu/repeat changes in the tree are untouched.
- `strings.xml` applied cleanly, preserving both inherited strings and adding
  `seek_release_to_cancel` and `seek_cancelled` next to `cancel_seek_target`.
- Build gate: the first three-task run had github and fdroid compile green but the parallel
  playstore compiler OOM'd; rerunning the same three tasks reusing configuration cache passed
  green (`1 executed, 68 up-to-date`).
- No additional doc deltas from this merger beyond the original np docs.
