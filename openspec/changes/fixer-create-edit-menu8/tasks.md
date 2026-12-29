# Tasks

- [x] Read SV2.4 and the two overflow dumps; confirm `aurora_appearance=true` and the Aurora row
  order/queue-name evidence.
- [x] Verify `action_create_edit` is present in the installed APK resource and handled by
  `AbsPlayerFragment`; confirm no `MenuCustomizationGroup` applies to `menu_now_playing`.
- [x] Move `action_create_edit` to the cover-editing group in `menu_now_playing.xml`.
- [x] Move the Aurora overflow entry to the same position in `AuroraPlayerScreen.kt`.
- [x] Run compile + `:app:lintGithubDebug` through `.orchestra/build-gate.ps1`.
- [x] Self-review the diff against `.orchestra/PATCH_BASE`.
