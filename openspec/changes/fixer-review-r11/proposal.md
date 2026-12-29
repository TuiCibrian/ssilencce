# fixer-review-r11 — focused review fixes (H1, M1, M2)

## Why

The run-11 review (`review-r11` `REVIEW.md`) found one HIGH blocker and two MEDIUM
main-thread deviations in the integrated AI lyrics feature:

- **H1:** `AiUrlPolicy` accepts the debug-only QA mock server `http://10.0.2.2`, but
  Android's default targetSdk 36 cleartext policy rejects the request before it reaches
  the mock server (`IOException` mapped to `Offline`). There was no debug-scoped
  network-security configuration.
- **M1:** `AiLyricsSettingsController.refreshKeyStatus()` ran `AiCredentialStore.hasKey`
  (Android Keystore decrypt) synchronously on `Dispatchers.Main.immediate` during init,
  preset/URL changes and on every base-URL keystroke.
- **M2:** `AiLyricsSettingsController` test-connection calls and `AiConnectionTester.test`
  read the success body (up to 8 MiB), read and parsed error bodies and mapped failures in
  the caller's Main context; only the key lookup was on `Dispatchers.IO`.

LOW findings are recorded for later and intentionally out of scope.

## What Changes

- **H1 (debug-only cleartext exception):** add `app/src/debug/AndroidManifest.xml` with
  `android:networkSecurityConfig="@xml/network_security_config_debug"` and
  `app/src/debug/res/xml/network_security_config_debug.xml` whose base config denies
  cleartext (system trust anchors) and whose single `<domain-config>` permits cleartext
  only for the exact host `10.0.2.2` (`includeSubdomains="false"`). Nothing is added to
  `src/main` or release; `AiUrlPolicy`, `BuildConfig.DEBUG` validation and client
  redirect/key-host restrictions are unchanged.
- **M1 (key-status work off Main):** `AiLyricsSettingsController.refreshKeyStatus()` now
  snapshots settings, increments a generation token and cancels the previous job, then
  runs the credential-store lookups/decrypts on `Dispatchers.IO` and publishes the four
  booleans on Main only when the generation still matches. Base-URL keystrokes use a
  300 ms debounce so typing does not trigger per-character Keystore work; init, preset,
  toggle, consent, save/remove and applyCandidate paths refresh immediately off Main.
  Save/remove, key secrecy, autofill exclusion and `FLAG_SECURE` behavior are untouched.
- **M2 (connection test off Main):** `AiConnectionTester.test()` wraps URL validation,
  origin-bound key lookup, connectivity check, the `GET {base}/models` request, bounded
  error-detail reading/parsing and error mapping in `withContext(Dispatchers.IO)`. A 2xx
  response is accepted from its status without reading the body (Ktor `execute` cancels
  the unread body); typed `AiLyricsError` mapping, cancellation propagation and 64 KiB
  error-body bound are preserved. The controller still updates test UI state on Main
  with its existing generation guards.
