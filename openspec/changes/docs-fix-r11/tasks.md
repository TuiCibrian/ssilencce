# docs-fix-r11 tasks

- [x] Read `.orchestra/AGENT_PROTOCOL.md`, `.orchestra/BRIEF.md`,
      `openspec/changes/fixer-review-r11/DOCS_DELTA.md` and `FIX_REPORT.md`.
- [x] Verify H1/M1/M2 claims against current source: `app/src/debug/AndroidManifest.xml`,
      `app/src/debug/res/xml/network_security_config_debug.xml`,
      `AiConnectionTester.kt`, `AiLyricsSettingsController.kt`, `AiUrlPolicy.kt`,
      `AiHttpClient.kt` (64 KiB error-body cap, no main/release cleartext config).
- [x] Apply justified deltas to `docs/architecture/ADR-090-cloud-ai-lyrics.md` (URL policy debug
      network security config; off-Main `refreshKeyStatus` with generation/job cancellation and
      300 ms base-URL debounce; `AiConnectionTester` IO ownership and status-only 2xx).
- [x] Apply justified deltas to `docs/CODE_MAP.md` (new debug manifest/config entry;
      `AiConnectionTester` IO/status-only/64 KiB wording; `AiLyricsSettingsController` save/remove
      and key-status refresh wording).
- [x] Apply justified deltas to `docs/FEATURES.md` (cloud AI lyrics foundation debug network
      security config; AI lyrics settings off-main key-status debounce and Test connection
      off-main/status-only 2xx).
- [x] Apply justified deltas to `AGENTS.md` (`AiConnectionTester`, `AiLyricsSettingsController`,
      debug manifest/network-security-config note).
- [x] Apply justified deltas to `docs/agents/domain.md` (ADR-090 summary only; ADR count stays 90).
- [x] Confirm `docs/MISSING_FEATURES.md` needs no change.
- [x] Self-review the docs diff: only the five maintained docs plus this openspec folder changed;
      no source, resource, build, config, version, test, README, metadata or locale edits; no
      Gradle, devices or provider calls.
