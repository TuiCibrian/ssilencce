# Tasks

- [x] Read the matrix gate 1 log and lint report and confirm the five opt-in errors.
- [x] Replace the propagating `@UnstableApi` class marker with `@OptIn(UnstableApi::class)`.
- [x] Add a private opted-in helper for the top-level `FLIP_VERTICALLY_MATRIX` initializer.
- [x] Run compile through `.orchestra/build-gate.ps1`.
- [x] Run `:app:lintGithubDebug` through `.orchestra/build-gate.ps1`.
- [x] Self-review the diff against `.orchestra/PATCH_BASE`.
