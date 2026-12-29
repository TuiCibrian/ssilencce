# DOCS_DELTA — docs-offline-fw12c

Applied the `fixer-offline-fw12c` documentation follow-up directly to the
maintained docs (this brief assigns the existing `CODE_MAP`/`FEATURES`/
`AGENTS`/`domain` wording pass, overriding the usual delta-only rule). The
root causes are recorded in `openspec/changes/fixer-offline-fw12c/DOCS_DELTA.md`.

## Why a delta was needed

The maintained docs still described the pre-fix behavior: the downloads
pipeline's Wi-Fi-only gate without the CONNECTED/Wi-Fi-only `GateSnapshot`,
no authoritative Room-row backoff wake, no live `DownloadWaitReason`, and
queue/home rows that only mapped persisted stages (stale `Downloading` during
offline/backoff/paused waits). `fixer-offline-fw12c` source was already in the
integrated tree, so those wording gaps were stale behavior docs.

## Applied

- `docs/CODE_MAP.md`
  - `core/model/download/DownloadJob.kt`: `DownloadWaitReason {Network, Wifi,
    Retry, Paused}` and defaulted non-persisted `DownloadJob.waitingReason`
    (live-derived, ignored by `DownloadJobEntity.fromDomain`; Room v12
    unchanged).
  - `data/download/DownloadManager.kt`: `jobs` rows carry live
    `DownloadJob.waitingReason`.
  - `data/local/room/DownloadJobEntity.kt`: `waitingReason` is live-derived and
    never stored; persisted fields wording updated.
  - `WorkDownloadManager.kt` per-file entry and run-12 fw2/fw3 entry:
    `GateSnapshot` pause/network policy gate matching the WorkManager
    CONNECTED (`NET_CAPABILITY_INTERNET`) / Wi-Fi-only (WIFI/ETHERNET
    transport) constraints, claims/idle/reconcile never claim or fail blocked
    jobs, resumable cancels preserving stages/files/attempts, event-driven
    connectivity callbacks (`onAvailable`/`onCapabilitiesChanged(restoreHost =
    true)`/`onLost`) and preference changes that kick/re-host with no polling,
    authoritative `jobDao.all()` backoff wake in `nextWakeDelayMs()` instead of
    the async `entitiesState` cache, `combine(jobDao.observeAll(), gateState)`
    + `toUiDomain(gate)` live `DownloadWaitReason` mapping, and reconcile
    treating network-blocked as not runnable while preserving attempts.
  - `DownloadsScreen.kt`: home strip prefers an active job without wait reason,
    otherwise a waiting job showing the wait-reason label with static persisted
    progress (never animating while waiting).
  - `DownloadsQueue.kt`: waiting rows (`waitingReason != null`) leave In
    progress and join the Queued section with `downloadsJobStatusLabel` and the
    localized short reason for non-paused waits with an error, Cancel still
    available, Failed rows still in Needs attention with Retry/Copy details.
  - `DownloadsComponents.kt`: `downloadsWaitingReasonLabel` and
    `downloadsJobStatusLabel` (wait reason over stage).
  - `res/values/strings.xml` downloads bullet: notes the four new stage-adjacent
    strings `downloads_stage_waiting_retry`, `downloads_stage_waiting_network`,
    `downloads_stage_waiting_wifi`, `downloads_stage_paused`.
- `docs/FEATURES.md`
  - Section 12 **Background queue** bullet rewritten for the constraint/wait
    policy: offline/constrained jobs wait truthfully instead of stale
    Downloading, report Waiting for network / Waiting for Wi-Fi / Waiting to
    retry (with localized failure reason) / Paused, sit in Queued with Cancel,
    keep static persisted progress in the home strip, do not burn attempts
    offline, resume event-driven on connectivity restore, and wake retry
    backoff reliably from persisted rows in the same process; existing queue,
    retry, deadline, rescan and lyrics behaviors preserved.
- `AGENTS.md`
  - `core/model/` download summary: added `DownloadWaitReason`/live
    `waitingReason`.
  - `data/download/` summary: added `WorkDownloadManager` `GateSnapshot`
    constraint gate, resumable cancels/attempts untouched, event-driven
    callbacks/re-host, authoritative Room backoff wake, live
    `DownloadWaitReason`/`waitingReason`, Room stays v12.
  - `download/` UI summary: added queue/home live wait-state labels,
    Queued-section/static-progress behavior and Cancel availability.
- `docs/agents/domain.md`
  - ADR-085 summary extended with the run-12 fw12c offline-wait amendment;
    ADR count unchanged (still 86, ADR-001..ADR-086).
- `docs/architecture/ADR-085-in-app-downloads.md`
  - Added the short "Run-12 fw12c offline wait fix (amends the sections
    above)" bullet matching the fixer delta (existing ADR amended; no new ADR)
    and added `fixer-offline-fw12c/`, `docs-offline-fw12c/` to Related.

## Not changed

- `docs/MISSING_FEATURES.md` — no user-facing Musicolet gap changed.
- No feature source, Kotlin/KTS, schema (Room stays v12), version, metadata,
  README, contributor, locale or test edits; no new ADR; no device/emulator
  use. All ten prior fw12c features and the run-12 fw3 lazy Koin DI docs are
  preserved.

## Decisions

- Updated maintained docs directly (consistent with the prior docs workers
  `docs-sync-fw12c`, `docs-review-fw12c`, `docs-di-fw12c`) rather than leaving
  bullets for a later docs agent.
- Amended existing ADR-085 instead of creating an ADR: the offline-wait fix
  refines the settled download pipeline decision without a new architectural
  choice.
- Kept the wording of existing review/DI/fw12c feature entries intact; only
  download offline-wait behavior and the ADR-085 summary/amendment changed.

## Verification

- Focused diff self-review: only `AGENTS.md`, `docs/CODE_MAP.md`,
  `docs/FEATURES.md`, `docs/agents/domain.md`,
  `docs/architecture/ADR-085-in-app-downloads.md` and
  `openspec/changes/docs-offline-fw12c/` changed.
- Docs-only change (no Kotlin/KTS touched, formatter not needed); compile gate
  `.orchestra/build-gate.ps1` with `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin`:
  **BUILD SUCCESSFUL, exit 0** (log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\docs-offline-fw12c.log`).
  No lint, assemble, emulator or device run.
