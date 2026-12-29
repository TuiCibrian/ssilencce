# docs-offline-fw12c — Run 12 fw12c docs follow-up after fixer-offline-fw12c

## Why

`fixer-offline-fw12c` changed the downloads pipeline and queue/home UI to
report live offline/backoff/pause waits truthfully instead of stale
`Downloading`, gate claims on the same network policy as the WorkManager
constraint, and wake retry backoff from authoritative Room rows. The
maintained docs still describe only the older Wi-Fi-only gate and stage-only
labels, leaving `docs/FEATURES.md`, `docs/CODE_MAP.md`, `AGENTS.md` and the
ADR-085 summary inaccurate for this behavior.

## What Changes

- Update `docs/CODE_MAP.md` entries for `DownloadJob.kt`/`DownloadJobEntity.kt`,
  `WorkDownloadManager.kt`, `DownloadsQueue.kt`, `DownloadsScreen.kt`,
  `DownloadsComponents.kt` and the run-12 hardening notes to describe
  `GateSnapshot`, authoritative Room backoff wake, event-driven connectivity
  callbacks/resumable cancels, live `DownloadWaitReason`/`waitingReason` and
  waiting-row UI/static progress.
- Update the `docs/FEATURES.md` Background queue bullet with truthful wait
  labels, policy gating and event-driven resume.
- Update condensed `AGENTS.md` code-map wording and the ADR-085 summary in
  `docs/agents/domain.md`; add the short fw12c offline-wait amendment to
  existing ADR-085 (no new ADR, Room stays v12, ADR count unchanged).
- No feature source, schema, version, metadata, README, contributor, locale,
  test or `docs/MISSING_FEATURES.md` changes; no device/emulator use.
