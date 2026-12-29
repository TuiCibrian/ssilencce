# Tasks

- [x] Locate the 18 `UnsafeOptInUsageError` lines in `PlaybackStateWriter.kt` and confirm their source (`PersistentStorage` companion constants carry the class-level Media3 `@UnstableApi` opt-in requirement).
- [x] Add `androidx.annotation.OptIn` / `androidx.media3.common.util.UnstableApi` imports and `@OptIn(UnstableApi::class)` on the `PlaybackStateWriter` object (justified scope: the object writes the `PersistentStorage` preference keys; no behavior change).
- [x] Format the touched Kotlin file with project ktlint (no diff beyond the 3 added lines).
- [x] Run the shared compile gate (`.orchestra/build-gate.ps1`, one global slot, `:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin :app:compilePlaystoreDebugKotlin`) — exit 0.
- [x] Self-review the diff against `.orchestra/PATCH_BASE` (only the annotation/imports in `PlaybackStateWriter.kt`; inherited fixes preserved).
