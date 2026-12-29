# Tasks — es-merge-r13

- [x] Check `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`, run-13 overrides and
      BUILD_HELD note.
- [x] Read es-1..es-4 reports, DOCS_DELTA files, skipped lists and the regional Spanish files.
- [x] Merge `strings_part1..4.xml` into `app/src/main/res/values-es/strings.xml` in
      `values/strings.xml` order (arrays at the end) and delete the four part files.
- [x] Read the whole merged file and fix meaning, stiff wording, mixed terms, register and
      overlong labels; unify terms (`video`, `app`, `biblioteca`, `al azar`, `Tono`,
      `listas principales`, `tocar`, seek wording, etc.).
- [x] Add the four new backup strings from `backup-big-videos-r13` and update the two changed
      backup strings; skip three strings now identical to English (`edit_export_video`,
      `downloads_video_tag`, `edit_export_instagram`).
- [x] Coverage check: 3212 base resources; 3065 covered; 147 justified skips (8
      `translatable="false"`, 73 identical/format/product strings, 66 arrays).
- [x] Check locale config / picker names / es-MX, es-ES, es-US resolution: generated locale
      config confirmed `es`, `es-ES`, `es-US`; picker exposes three Spanish entries
      “Español” (`es`), “Español (Latinoamérica)” (`es-419`), “Español (España)” (`es-ES`).
- [x] Audit hardcoded English in Kotlin/XML; fix clear cases (11 new strings in
      `values` + `values-es`, 11 Kotlin files) and record remaining findings with file/line in
      `REPORT.md`.
- [x] Run `.orchestra/build-gate.ps1` with `:app:processGithubDebugResources` after
      `BUILD_RELEASED` (two passes: `BUILD SUCCESSFUL` 31s, then 22s after the picker entry
      addition) and inspect the generated locale config; rerun `validate.py` (`RESULT: OK`).
- [x] Self-review final diff; write `STATUS` = `DONE`.
