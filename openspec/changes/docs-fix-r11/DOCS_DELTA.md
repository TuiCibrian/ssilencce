# DOCS_DELTA — docs-fix-r11

## Decisions

- **Source verification (no runtime validation, no Gradle):**
  - **H1:** `app/src/debug/AndroidManifest.xml` only sets
    `android:networkSecurityConfig="@xml/network_security_config_debug"`;
    `app/src/debug/res/xml/network_security_config_debug.xml` has a
    `base-config cleartextTrafficPermitted="false"` with system trust anchors and one
    `domain-config cleartextTrafficPermitted="true"` for exact domain `10.0.2.2`
    (`includeSubdomains="false"`). `src/main` has no `networkSecurityConfig` or
    `usesCleartextTraffic`; `AiUrlPolicy.QA_MOCK_HOST = "10.0.2.2"` with `BuildConfig.DEBUG`.
  - **M1:** `AiLyricsSettingsController.refreshKeyStatus(debounce)` snapshots settings, increments
    `keyStatusGeneration`, cancels `keyStatusJob`, runs `loadKeyStatus` (`hasKey`/Keystore) on
    `Dispatchers.IO`, checks the generation, and publishes the four booleans on Main. Base-URL
    change handlers pass `debounce = true` (`KEY_STATUS_DEBOUNCE_MS = 300L`); init, preset,
    toggles, consent, save/remove and `applyCandidate` refresh immediately. Save/remove stay on
    `Dispatchers.IO`. Initial booleans are `false` until the async refresh completes.
  - **M2:** `AiConnectionTester.test()` wraps validation, origin-bound key lookup, connectivity
    check, request, error-detail read/parse (`MAX_ERROR_BODY_BYTES = 64 * 1024` in `AiHttpClient`)
    and error mapping in `withContext(Dispatchers.IO)`; 2xx returns `Success(Unit)` from status
    without reading the body (`execute` cancels the unread body); `CancellationException` is
    rethrown. Controller test methods stay Main-scoped with generation guards.
- **Wording adaptation:** only small grammar/flow adjustments were made to the proposed wording
  (for example keeping the `AiUrlPolicy` sentence readable in `FEATURES.md` and spelling full
  `app/src/debug/...` paths in ADR-090/CODE_MAP); no scope was added and no proposed behavior
  claim changed.
- **Not changed:** `docs/MISSING_FEATURES.md` (no gap change), `docs/FEATURES.md`/run-11 AI
  sections other than the two touched sentences, progress-refresh docs, and all app source,
  resources, build/config, versions, tests, README, metadata and locale files. No new ADR
  (ADR count stays 90). No Gradle, device, emulator or provider call was performed.

## Applied maintained docs edits

- `docs/architecture/ADR-090-cloud-ai-lyrics.md` — URL policy bullet notes the debug-only
  merged manifest + `network_security_config_debug.xml` (global cleartext denial, exact `10.0.2.2`
  only, system trust anchors, no main/release allowance). Settings UI/key handling bullet now
  describes `Dispatchers.IO` save/remove, `refreshKeyStatus` with generation token + job
  cancellation + 300 ms base-URL debounce + Main publication, and the tester owning
  `Dispatchers.IO`, accepting 2xx from status without body read (unread body cancelled by
  `execute`), bounded error-detail reads/parsing and typed localized errors.
- `docs/CODE_MAP.md` — new run-11 entry for `app/src/debug/AndroidManifest.xml` +
  `app/src/debug/res/xml/network_security_config_debug.xml`; updated
  `data/remote/ai/AiConnectionTester.kt` entry (IO ownership, status-only 2xx, 64 KiB error bodies)
  and `ui/screen/lyrics/ai/AiLyricsSettingsController.kt` entry (IO save/remove and key-status
  lookup, generation + job cancellation, 300 ms base-URL debounce, Main publication, tester off
  Main).
- `docs/FEATURES.md` — Cloud AI lyrics foundation bullet adds the debug-only network security
  config exact-host cleartext note; AI lyrics settings bullet adds off-main key-status checks with
  generation guards and base-URL typing debounce plus Test connection off-main request/error
  parsing and status-only 2xx.
- `AGENTS.md` — `data/remote/ai/` `AiConnectionTester` summary (off-Main, status-only 2xx);
  `ui/screen/lyrics/` ai/ `AiLyricsSettingsController` summary (off-main save/remove and key-status
  refresh with generation guards and URL-typing debounce, tester off Main); manifest bullet notes
  `app/src/debug/` debug-only manifest override + config.
- `docs/agents/domain.md` — ADR-090 summary notes the debug-source-set network security config
  exact-host cleartext allowance and off-main key-status refresh/tester I/O; ADR count stays 90.
