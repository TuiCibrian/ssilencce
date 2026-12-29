# docs-playback-fw12e - Playback interruption docs follow-up

## Why

`playback-interrupt-fw12e` added bounded persisted playback diagnostics, verified
output-disconnect handling, wake modes, mute-policy verification, playback-intent session
recovery and a one-time battery-restriction prompt after its worker delta. That delta was not
part of the earlier fw12e docs-sync pass, so the maintained docs still describe the old
notification visibility, crossfade wake mode (`WAKE_MODE_NONE`), route-change volume snapshots
and `isPlaying`-based session recovery. The earlier delta proposed ADR-088, but ADR-088 is
already owned by durable coalesced queue persistence.

## What Changes

- Apply the reconciled `playback-interrupt-fw12e` facts to `docs/FEATURES.md` (Playback
  diagnostics and interruption resilience; interactive-screen Notification lifecycle).
- Update `docs/CODE_MAP.md` with new per-file entries for `PlaybackDiagnostics`,
  `PlaybackDiagnosticsDialog` and `PlaybackDeathBatteryDialog` plus in-place and summary updates
  for the changed playback/service/settings/preferences/resources entries.
- Add `docs/architecture/ADR-089-playback-interruption-diagnostics-and-resilience.md` (next free
  number after ADR-088) and update `docs/agents/domain.md` ADR count/summary.
- Update the condensed Repository Code Map in `AGENTS.md` for playback, settings, App,
  AudioOutputObserver and Preferences additions.
- Record the applied changes, decisions and verification in
  `openspec/changes/docs-playback-fw12e/DOCS_DELTA.md`.
- Documentation only: no source, resource, configuration, version, README, metadata, contributor,
  locale or test edits; Room stays v12.
