# Tasks — es-qa-fix-r13

- [x] Read archived final Spanish QA report, evidence and screenshots; separate [N] from [R].
- [x] F6 About accessibility labels localize via existing localized resources.
- [x] F7 Fix Playlists header/status-bar overlap (shared Aurora header re-anchor).
- [x] F8 Fix sleep-timer foreground-only label wrap/meaning and 15/45-minute chips.
- [x] F9 Fix Home card word splitting at 1.3.
- [x] F10 Fix theme selector clipping at 1.3.
- [x] F11 Fix repeat-option label clipping at 1.3.
- [x] F12 Fix lockscreen settings title clipping at 1.3.
- [x] F13 Fix settings profile card summary, profile stats and favorite card headers.
- [x] F14 Fix backup-content option title and summaries at 1.3.
- [x] F15 Fix edit editor header title and template labels at 1.3.
- [x] F21 Cover es-ES shared-layout findings via the same shared/neutral fixes.
- [x] Keep values-es-rES and values-es-rUS byte-identical.
- [x] Run `python -X utf8 openspec/changes/es-merge-r13/validate.py` (RESULT: OK).
- [x] ktlint format/check all touched Kotlin files (exit 0).
- [x] Run shared build gate for `:app:processGithubDebugResources` (BUILD SUCCESSFUL).
- [x] Focused self-review of diff (`git diff --check`, no unrelated edits).
- [x] Write FIX_REPORT.md, DOCS_DELTA.md, RETEST.md, PROGRESS.md and STATUS DONE.
