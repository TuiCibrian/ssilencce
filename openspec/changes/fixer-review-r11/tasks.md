# Tasks — fixer-review-r11

- [x] H1: add debug-source-set `AndroidManifest.xml` setting `android:networkSecurityConfig`.
- [x] H1: add debug-source-set network security config allowing cleartext only for exact domain `10.0.2.2` (`includeSubdomains="false"`), base-config cleartext denied, system trust anchors.
- [x] H1: verify no cleartext/network-security change in `src/main` or release; `AiUrlPolicy` and client restrictions unchanged.
- [x] M1: make `AiLyricsSettingsController.refreshKeyStatus()` run credential lookups/decryption on `Dispatchers.IO` with generation + job cancellation, publishing booleans on Main; debounce URL keystrokes (300 ms).
- [x] M1: keep init, preset/toggle/consent/save/remove call sites refreshing off Main; keep save/remove, key secrecy, autofill and `FLAG_SECURE` behavior unchanged.
- [x] M2: wrap `AiConnectionTester.test()` in `withContext(Dispatchers.IO)` (validation, key lookup, network check, request, bounded error read/parse, error mapping); accept 2xx from status without reading the body.
- [x] Preserve typed errors, cancellation and bounds; controller only updates UI state on Main.
- [x] Format touched Kotlin files with `scripts/ktlint.ps1`.
- [x] Run shared one-slot build gate serially for `:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin`.
- [x] Verify debug manifest/resource processing (`processGithubDebugResources`, `processFdroidDebugResources`, `processPlaystoreDebugResources`) and merged debug manifests.
- [x] Focused self-review of only these three fixes; write proposal/tasks/DOCS_DELTA/FIX_REPORT/STATUS.
