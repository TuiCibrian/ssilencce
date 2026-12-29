# Documentation delta — docs-playback-fw12e (applied)

This follow-up worker applied the reconciled `playback-interrupt-fw12e` documentation directly to
the maintained docs (brief assigns `docs/CODE_MAP.md`, `docs/FEATURES.md`, `AGENTS.md` and the
new ADR). It preserves all earlier fw12e docs-sync changes. No source, resource, configuration,
version, README, metadata, contributor, locale or test file was touched; Room stays v12.

## Decisions

- **ADR number:** the brief and the `playback-interrupt-fw12e` delta proposed ADR-088, but
  ADR-088 already exists for durable coalesced queue persistence (added by `docs-sync-fw12e`).
  The next free number is used:
  `docs/architecture/ADR-089-playback-interruption-diagnostics-and-resilience.md`. References
  to the new decision in docs are ADR-089; references to queue persistence stay ADR-088.
- **domain.md:** although the brief listed the four primary docs, `docs/agents/domain.md` is
  updated minimally (ADR count 88 -> 89 and an ADR-089 summary sentence) so its ADR index does
  not contradict the new ADR.
- **Source reconciliation:** entries follow the actual integrated source, not the worker delta
  verbatim where they differed in detail (e.g. viewer uses `AuroraModalDialogFragment` with
  loading/empty states and toasts; mute verification is 450 ms with one confirmation when
  interactive and two ~1.2 s apart screen-off; playback-wake grace is 300 ms / 900 ms Bluetooth
  with an 8 s just-left-external window; the battery prompt checks
  `PowerManagementGuide.isPlaybackBatteryRestricted` and `playback_death_battery_prompt_shown`).
- **Evidence limits:** `playback-interrupt-fw12e` had no device lease, so `QA_REPORT.md` records
  static-audit root causes and a reproduction checklist only; no runtime/device PASS is claimed.

## Applied changes

### `docs/FEATURES.md`

- Section 1 **Notification lifecycle**: visibility requires interactive app content; screen-off
  while playback is wanted posts the notification and promotes the service, hidden again when
  interactive app content returns.
- Section 1 new bullet **Playback diagnostics and interruption resilience** (after
  Background-start resilience): Settings > Advanced > Playback diagnostics ring (200 entries,
  `files/playback_diagnostics.log`, Copy/Share/Clear), logged events, local/network wake modes,
  verified active-output disconnect handling, verified mute/zero-volume policy, transient-focus
  resume preservation, playback-intent session recovery and the one-time battery-restriction
  prompt linking to Settings > Battery & background (ADR-042, ADR-052, ADR-072, ADR-089).

### `docs/CODE_MAP.md`

- New subsection `### 2026-12 run12 fw12e playback-interruption additions` with full new-file
  entries (`playback/PlaybackDiagnostics.kt`, `ui/screen/settings/PlaybackDiagnosticsDialog.kt`,
  `ui/screen/settings/PlaybackDeathBatteryDialog.kt`), an updated-existing-entries list covering
  PlaybackService, AudioFocusController, PersistentStorage, CrossfadeController/CrossfadePlayer,
  AudioOutputObserver, Preferences, PowerManagementGuide, App, MainActivity, SettingsFragment,
  PreferencesScreenFragment, advanced preferences XML and strings, and a verification note.
- In-place updates to stale/expanded entries: `PlaybackService` (interactive-screen notification
  gate, screen receiver, diagnostics, verified disconnect, wake mode, playback intent, mute
  verification), `AudioFocusController` (onPauseCause, transient resume preservation, focus
  diagnostics), `PersistentStorage` (`playbackIntentActive` provider), `CrossfadeController`
  (wake mode, `CROSSFADE_ABORT`), `CrossfadePlayer` (`WAKE_MODE_LOCAL`, `wakeModeFor`),
  `AudioOutputObserver` (volume only on actual broadcasts), `Preferences`, `PowerManagementGuide`,
  `App`, `MainActivity`, `SettingsFragment`, `PreferencesScreenFragment`, `res/xml` and
  `res/values/strings.xml`.

### `AGENTS.md`

- Condensed Repository Code Map updated for `playback/PlaybackService.kt`, `playback/`
  resilience (`PlaybackDiagnostics`, `PlaybackDiagnosticsDialog`, `PlaybackDeathBatteryDialog`,
  AudioFocusController transient resume/ducking/diagnostics), PersistentStorage playback intent,
  `playback/crossfade/`, `core/audio/` AudioOutputObserver, `ui/screen/settings/` diagnostics
  modal, `util/Preferences.kt` keys (`playback_death_battery_prompt_shown`,
  `PLAYBACK_DIAGNOSTICS`), `App.kt` process-start/memory records; ADR range updated to
  ADR-001..ADR-089.

### `docs/agents/domain.md`

- ADR count 88 -> 89 (ADR-001 through ADR-089) and appended ADR-089 summary (amends ADR-042,
  ADR-052 and ADR-072).

### New ADR

- `docs/architecture/ADR-089-playback-interruption-diagnostics-and-resilience.md` (Accepted,
  run 12 fw12e): bounded persisted diagnostics, gated/verified disconnect handling, broadcast-only
  volume snapshot + verified mute policy, local/network wake mode, playback-intent recovery,
  interactive-screen notification visibility and the one-time battery-restriction prompt.

### `docs/MISSING_FEATURES.md`

- No change (no previously listed gap is implemented or contradicted).

## Verification

- Compile gate: shared one-slot `.orchestra/build-gate.ps1` (the gate ran its own
  `gradlew --stop` under the slot; no second manual stop) -> **BUILD SUCCESSFUL, exit=0**
  (`:app:compileGithubDebugKotlin` from cache, 35 actionable tasks, 24 s), log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\docs-playback-fw12e.log`.
- Focused self-review: `git diff --stat` / `git diff --check` show only `AGENTS.md`,
  `docs/CODE_MAP.md`, `docs/FEATURES.md`, `docs/agents/domain.md`, new
  `docs/architecture/ADR-089-playback-interruption-diagnostics-and-resilience.md` and
  `openspec/changes/docs-playback-fw12e/`; no source, resource, configuration, version, test,
  README, metadata, contributor, non-English string or preserved fw12e docs change was touched.
