# FIX_REPORT — fixer-review-r11

Scope: only review-r11 findings **H1**, **M1** and **M2** in the seeded run-11 integrated
tree. LOW findings were left untouched. No runtime validation (no device/emulator, adb,
mock server, real provider or API key) was performed or claimed.

## H1 — debug QA mock-server cleartext blocked by Android

**Changed files**
- `app/src/debug/AndroidManifest.xml` (new): debug buildType manifest merging
  `<application android:networkSecurityConfig="@xml/network_security_config_debug" />`.
- `app/src/debug/res/xml/network_security_config_debug.xml` (new):
  - `<base-config cleartextTrafficPermitted="false">` with explicit system trust anchors;
  - one `<domain-config cleartextTrafficPermitted="true">` with
    `<domain includeSubdomains="false">10.0.2.2</domain>`.

**Why this resolves H1:** debug builds merge this buildType-only manifest/resource, so
OkHttp's `NetworkSecurityPolicy` check now permits cleartext only to the exact host
`10.0.2.2` (all ports) on all three debug flavors; other hosts and all release variants
remain strict HTTPS. `AiUrlPolicy` (`BuildConfig.DEBUG` + exact host check), `AiHttpClient`
(no cache/log/redirects), key-host binding and client validation are unchanged.

**Verification (static/build only)**
- `:app:processGithubDebugResources`, `:app:processFdroidDebugResources`,
  `:app:processPlaystoreDebugResources` via the shared gate: all `BUILD SUCCESSFUL`.
- Merged debug manifests for `githubDebug`, `fdroidDebug` and `playstoreDebug` contain
  `android:networkSecurityConfig="@xml/network_security_config_debug"`.
- `merged_res`/`packaged_res` for all debug flavors contain
  `xml/network_security_config_debug.xml.flat` / `xml/network_security_config_debug.xml`.
- `app/src/main/AndroidManifest.xml` has no `usesCleartextTraffic` or
  `networkSecurityConfig`; `src/debug` is not merged into release.

## M1 — key-status lookup/decryption on Main

**Changed file:** `app/src/main/java/com/ssilencce/ui/screen/lyrics/ai/AiLyricsSettingsController.kt`

- `refreshKeyStatus(debounce: Boolean = false)` snapshots `settings`, increments
  `keyStatusGeneration` and cancels `keyStatusJob` (no stale result can publish), optionally
  waits `KEY_STATUS_DEBOUNCE_MS = 300L`, runs `loadKeyStatus(current)` — all
  `AiCredentialStore.hasKey` calls (and therefore `CryptoUtil.decrypt`/Keystore) — inside
  `withContext(Dispatchers.IO)`, then publishes `transcriptionKeySaved`,
  `transcriptionKeyOtherHost`, `correctionKeySaved`, `correctionKeyOtherHost` back on Main
  only if `generation == keyStatusGeneration`.
- All existing call sites go through this path: `init`, transcription/correction base URL
  changes (now `debounce = true`), preset/Claude preset changes via `applyCandidate`,
  correction-use-transcription-key switch, enable/disable, consent confirm/dismiss, key
  save/remove success paths.
- Save/remove operations themselves remain inside `withContext(Dispatchers.IO)`; key input
  masking, memory-only inputs, no prefill, autofill exclusion and `FLAG_SECURE` handling
  were not modified.

**Residual behavior note:** key-status booleans are now initially false until the first
off-Main refresh completes (as expected when moving init off Main).

## M2 — test connection response reads/parsing on Main

**Changed file:** `app/src/main/java/com/ssilencce/data/remote/ai/AiConnectionTester.kt`

- `test()` now wraps the entire check in `withContext(Dispatchers.IO)`: URL validation,
  origin-bound key lookup (`readKeyForOrigin`), connectivity check, `GET {base}/models`
  request, error-detail `readErrorDetail` (64 KiB bound, JSON parse, sanitization) and
  `mapHttpStatusError`/`mapThrowable`.
- The 2xx branch returns `AiResult.Success(Unit)` directly from the HTTP status without
  calling `readBoundedBytes`/copying up to 8 MiB; Ktor's `HttpStatement.execute` cleanup
  cancels the unread response body.
- `CancellationException` is rethrown; other throwables map to the same typed
  `AiLyricsError` values as before. `AiLyricsSettingsController.testTranscription()`/
  `testCorrection()` remain Main-scoped and only assign `AiConnectionTestState` on Main
  behind their existing generation guards.

## Verification run

| Step | Result |
| --- | --- |
| `scripts/ktlint.ps1 format` on both touched Kotlin files | success (no formatting findings) |
| shared gate `:app:compileGithubDebugKotlin` | `BUILD SUCCESSFUL` |
| shared gate `:app:compileFdroidDebugKotlin` | `BUILD SUCCESSFUL` |
| shared gate `:app:compilePlaystoreDebugKotlin` | `BUILD SUCCESSFUL` |
| shared gate `:app:processGithubDebugResources` | `BUILD SUCCESSFUL` |
| shared gate `:app:processFdroidDebugResources` | `BUILD SUCCESSFUL` |
| shared gate `:app:processPlaystoreDebugResources` | `BUILD SUCCESSFUL` |

No lint, assemble, emulator, adb, real provider call, API key or new test configuration was
used.

## Findings status

| Finding | Status |
| --- | --- |
| H1 | fixed (source/config/build-verified; runtime not run) |
| M1 | fixed (source/build-verified; runtime not run) |
| M2 | fixed (source/build-verified; runtime not run) |
| LOW (6 items in REVIEW.md) | unresolved by scope; recorded for later |

## Docs impact

No maintained docs, ADR, strings, version, readme, metadata, translations, Room schema or
tests were changed. Exact proposed wording for `docs/FEATURES.md`, `docs/CODE_MAP.md`,
`docs/architecture/ADR-090-cloud-ai-lyrics.md`, `AGENTS.md` and `docs/agents/domain.md` is
in `DOCS_DELTA.md`; no new ADR is required.
