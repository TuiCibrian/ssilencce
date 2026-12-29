# DOCS_DELTA — fixer-review-r11

## Decisions

- **H1 scope:** the debug-only cleartext allowance is implemented as a buildType `debug`
  manifest attribute (`android:networkSecurityConfig`) plus a debug-source-set XML resource.
  It is not added to `src/main`, any flavor manifest, or release. The XML keeps the system
  default trust anchors explicitly and permits cleartext only for the exact domain
  `10.0.2.2` with `includeSubdomains="false"`; all other hosts stay HTTPS-only. `AiUrlPolicy`
  and `AiHttpClient` were left unchanged (including the `BuildConfig.DEBUG` check and
  redirect/key-host restrictions). OkHttp's cleartext exception mapping was not changed.
- **M1 scope:** `refreshKeyStatus()` snapshots the settings it was requested for, bumps a
  generation counter and cancels any previous status job, then runs all `hasKey` lookups
  (including Keystore decryption) on `Dispatchers.IO` and assigns the four boolean Compose
  states only on Main when the generation still matches. Base-URL edits debounce 300 ms to
  avoid per-character Keystore work; every other caller (init, preset, toggles, consent,
  save/remove, `applyCandidate`) refreshes immediately off Main. No API/signature change to
  `AiCredentialStore`, the fragment, save/remove flows, autofill exclusion or FLAG_SECURE.
  The key-status state is now initially published asynchronously (previously set
  synchronously in the constructor).
- **M2 scope:** `AiConnectionTester.test()` owns `withContext(Dispatchers.IO)` for the whole
  check (validation, origin-bound key lookup, connectivity check, request, bounded error
  detail read/parse, typed error mapping). 2xx responses succeed from the status code
  without reading/copying the body (Ktor's `HttpStatement.execute` cancels the unread body
  on cleanup); errors still read at most 64 KiB and parse off Main. Cancellation is
  rethrown. `AiLyricsSettingsController` remains Main-scoped for UI state with its existing
  test generation guards.
- **Unresolved findings from REVIEW.md:** H1/M1/M2 resolved in source; LOW findings
  (consent defense-in-depth, formatter final-centisecond bound, IPv6 origin lookup, same-song
  request collision, API 26-29 file-embed permission, preset overwriting correction config)
  remain recorded and unchanged (out of fixer scope). No runtime validation was performed
  (no device/emulator, mock server, real provider or API key).
- **Architecture docs:** no new ADR and no maintained docs edited by this fixer; the debug
  network-security config and off-Main test/key-status behavior fit the existing ADR-090
  decisions. Suggested wording updates for the docs agent follow.

## docs/architecture/ADR-090-cloud-ai-lyrics.md — exact edits

- In **URL policy** bullet after "`AiUrlPolicy` accepts HTTPS only; the sole exception is
  debug builds (`BuildConfig.DEBUG`) for `http://10.0.2.2` (QA mock server)." add:
  "Debug builds also merge `app/src/debug/AndroidManifest.xml` +
  `res/xml/network_security_config_debug.xml`, which denies cleartext globally and allows
  it for the exact domain `10.0.2.2` only (`includeSubdomains="false"`, system trust
  anchors); main and release manifests have no cleartext allowance."
- In **Settings UI, consent and key handling** bullet replace:
  "Save/remove and key-status refresh run off the main thread."
  with:
  "Save/remove run on `Dispatchers.IO`; key-status refresh (`refreshKeyStatus`) runs its
  credential lookup/Keystore decryption on `Dispatchers.IO` with a generation token and
  job cancellation, debounces base-URL keystrokes by 300 ms and publishes the booleans on
  Main."
- In the same bullet replace:
  "\"Test connection\" calls `AiConnectionTester`, a free `GET {base}/models` with the
  origin-bound key on `AiHttpClient`, bounded body, no audio/lyrics upload, typed errors
  mapped to distinct localized messages;"
  with:
  "\"Test connection\" calls `AiConnectionTester`, a free `GET {base}/models` with the
  origin-bound key on `AiHttpClient`; the tester owns `Dispatchers.IO` for validation, key
  lookup, request, bounded error-detail reading/parsing and error mapping, accepts a 2xx
  response from its status without reading the body (unread body cancelled by `execute`),
  uploads no audio/lyrics and maps typed errors to distinct localized messages;"

## docs/CODE_MAP.md — exact edits

- New entry under run-11 new files (near `AiUrlPolicy.kt` / manifest notes):
  - `app/src/debug/AndroidManifest.xml` + `app/src/debug/res/xml/network_security_config_debug.xml`
    — **Responsibilities:** debug-buildType only sets `android:networkSecurityConfig` and
    denies cleartext globally (`base-config cleartextTrafficPermitted="false"`, system trust
    anchors) with a single `<domain-config cleartextTrafficPermitted="true">` for exact
    domain `10.0.2.2` (`includeSubdomains="false"`), enabling the QA mock server over HTTP
    in debug builds only; `src/main` and release have no cleartext allowance.
- In `data/remote/ai/AiConnectionTester.kt` entry replace "bounded response" wording with:
  "runs validation, origin-bound key lookup, connectivity check, request, bounded
  error-detail read/parse and error mapping on `Dispatchers.IO`; accepts 2xx from status
  without reading the body (unread body cancelled by `execute`); error bodies capped at
  64 KiB; typed `AiLyricsError` mapping (`NotConfigured`/`Offline` checked before request)".
- In `ui/screen/lyrics/ai/AiLyricsSettingsController.kt` entry clarify:
  "save/remove keys on `Dispatchers.IO`; key-status refresh runs `hasKey`/Keystore lookups
  on `Dispatchers.IO` with generation + job cancellation, 300 ms debounce for base-URL
  keystrokes and Main-thread state publication; Test connection states with generation
  guards, tester runs off Main; close() cleanup."

## docs/FEATURES.md — exact edits

- In the **Cloud AI lyrics foundation** bullet, after "`AiUrlPolicy` allows HTTPS only
  (debug builds also accept `http://10.0.2.2` for the QA mock server)" add:
  "and debug builds merge a debug-only network security config that permits cleartext only
  for the exact host `10.0.2.2` (release remains HTTPS-only)".
- In the **AI lyrics settings** bullet, after "\"Test connection\" performs a free
  `GET {base}/models` on the dedicated AI client" add:
  " (request/error parsing off the main thread; a 2xx response is accepted from its status
  without reading the body)" and after "key saved for another host asks for re-entry." add:
  "Key-status checks decrypt off the main thread with generation guards and a short
  base-URL typing debounce."

## docs/MISSING_FEATURES.md — no change

## AGENTS.md — exact edits

- Under `data/remote/ai/` bullet, replace "`AiConnectionTester` (free `GET {base}/models`
  connectivity check with origin-bound key, typed `AiLyricsError`, no upload)" with
  "`AiConnectionTester` (free `GET {base}/models` connectivity check on `Dispatchers.IO`
  with origin-bound key, status-only 2xx, typed `AiLyricsError`, no upload)".
- Under `ui/screen/lyrics/` ai/ bullet, replace "save/remove/test off-main with generation
  guards" with "save/remove and key-status refresh off-main with generation guards (key
  status debounced for URL typing), test connection off-main via the tester".
- In the manifest bullet (or under `app/src/debug`), note: "`app/src/debug/` carries the
  debug-only manifest override + `network_security_config_debug.xml` allowing cleartext
  solely for exact domain `10.0.2.2`; main/release stay HTTPS-only."

## docs/agents/domain.md — exact edits

- In the ADR-090 summary, after "HTTPS only, debug-only `http://10.0.2.2` QA mock host"
  optionally add "(debug-source-set network security config allows cleartext only for that
  exact host)" and after "a free `GET {base}/models` connection test with typed errors" add
  "(off-main key-status refresh and tester I/O)". ADR count stays 90.
