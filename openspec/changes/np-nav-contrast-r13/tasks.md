# np-nav-contrast-r13 tasks

- [x] Read `.orchestra/AGENT_PROTOCOL.md` and `.orchestra/BRIEF.md`; grep existing over-video Navigation styling
- [x] Raise adjacent/farther synced Navigation alphas (.60 -> .86, .40 -> .70)
- [x] Add dedicated full-strength secondary Navigation shadow (.95/.82) with `VideoLyricLine.shadowAlpha`
- [x] Keep current line, one-line, plain lyrics, in-cover and non-video lyrics unchanged
- [x] Model contrast before/after over pure white and light grey (`contrast_report.py`, `REPORT.md`)
- [x] Format touched Kotlin with `scripts/ktlint.ps1`
- [x] Run serial one-slot build gate for Github, Fdroid and Playstore debug Kotlin
- [x] Self-review `git diff` (no debug code, unused imports or unrelated edits)
