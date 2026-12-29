# fixer-picker-scroll9b - tasks

- [x] Re-read the R9-F3-4 retest notes/finding and the saved screenshots/UI dumps.
- [x] Establish the viewport/scroll-range state (scrollbar range present; list clipped at the
      sheet footer; taps delivered) versus the touch cause (native list loses vertical drags
      to the Compose sheet gesture/nested dispatch).
- [x] Replace `CategoriesPreferenceDialog`'s embedded RecyclerView with the shared Compose
      `PreferenceReorderRow` checklist; keep max-5/at-least-one, reset, order, Done and state
      restore.
- [x] Replace `ExtraInfoPreferenceDialog`'s embedded RecyclerView with the same Compose
      checklist; keep the preference key, reset, labels, order, Done and state restore.
- [x] `ktlint check` both edited files.
- [x] Compile gate `:app:compileGithubDebugKotlin` PASS.
- [x] Self-review the diff against `.orchestra/PATCH_BASE` (only the two dialog files).
- [x] Write `DOCS_DELTA.md` for the docs-sync agent.
- [ ] Runtime retest of the failed case on a gated APK (QA-owned; no device access here).
