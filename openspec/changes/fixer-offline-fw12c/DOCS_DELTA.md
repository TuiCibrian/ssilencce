# fixer-offline-fw12c — DOCS_DELTA (run 12 fw12c QA follow-up)

Scope: downloads offline/backoff state fix from QA Case 4 separate observation.
Keep diffs local; Room stays v12; flavor boundaries unchanged; no device/emulator
used (source-only verification with the three-flavor compile gate).

## Root cause

1. **Missed backoff wake in the same process (stale `Downloading` indefinitely).**
   `failAttempt` persisted the failed active stage with `error`, `attempts + 1`
   and `nextAttemptAt = now + backoff`, then immediately sent the pump `kick`.
   The pump woke, called `tryClaim()` (fresh Room query, correctly skipped the
   future retry), and then computed its next sleep via `nextWakeDelayMs()` from
   `entitiesState` — the in-memory list updated asynchronously by the Room
   `observeAll` collector. When the pump consumed the kick before that collector
   re-emitted, `entitiesState` still held the pre-failure row (`nextAttemptAt`
   0), so `nextWakeDelayMs()` returned null and the pump suspended forever on
   `kick.receive()`. The later Room emission did not kick the pump, so the row
   stayed at `Downloading` / `attempts=1` / frozen `next_updated_at` for >2 min
   until process restart or the next screen-open reconcile kicked it.
2. **Pipeline ignored the WorkManager network constraint offline.** With
   Wi-Fi-only off and connectivity off, WorkManager left the unique
   `CONNECTED` worker request enqueued/unmet, but the manager-scope pump only
   gated on the Wi-Fi-only preference. It claimed the new job offline, failed
   extraction (`no_audio_stream`) and consumed retry attempts instead of
   waiting/queuing; with Wi-Fi-only on, mid-transfer network loss only
   checked transport for claims and left cancelled active stages looking
   active.
3. **UI mapped persisted active stages blindly to "Downloading…".** A job in
   retry backoff persists its real ladder stage plus `error`/`next_attempt_at`
   (so it can resume in place). The queue/home strip ignored that wait state,
   showing `Downloading…`, indeterminate progress and only Cancel, with no
   reason/disabled-wait indication; network/pause waits had the same issue.

## Code changes

- `app/src/main/java/com/ssilencce/core/model/download/DownloadJob.kt`
  - New `DownloadWaitReason { Network, Wifi, Retry, Paused }` enum.
  - New defaulted non-persisted `DownloadJob.waitingReason: DownloadWaitReason? = null`
    (derived live, ignored by `DownloadJobEntity.fromDomain`; Room v12 untouched).
- `app/src/downloads/java/com/ssilencce/data/download/WorkDownloadManager.kt`
  - `nextWakeDelayMs()` now reads authoritative `jobDao.all()` rows (not the
    async `entitiesState` cache), returning the earliest persisted
    `nextAttemptAt > now` delay; the event-driven pump still wakes on `kick`
    or that single delay timeout (no polling).
  - Added cached `GateSnapshot(paused, wifiOnly, online, wifi)` derived from
    `ConnectivityManager` (`NET_CAPABILITY_INTERNET` for CONNECTED +
    WIFI/ETHERNET transport for Wi-Fi-only), pause preference and Wi-Fi-only
    preference. `tryClaim()`/`reconcileActiveStages()`/`refreshIdle()` use this
    gate: offline/network-blocked jobs are never claimed or failed; if paused or
    network/Wi-Fi-blocked, running jobs are cancelled resumably (stages/files
    kept, attempts untouched) and network callbacks (`onAvailable`,
    `onCapabilitiesChanged(restoreHost = true)`, `onLost`) update the gate,
    kick the pump and re-host when allowed. `pauseAll`/`resumeAll` update the
    gate immediately; `DOWNLOADS_PAUSED` listener re-evaluates the gate.
  - Live job feed is now `combine(jobDao.observeAll(), gateState)` mapping each
    entity with `toUiDomain(gate)`: terminal stages and `NeedsChoice` stay
    `waitingReason = null`; otherwise paused → `Paused`, network blocked →
    `Wifi`/`Network`, `Queued` → null (waits only via gate), active persisted
    stage with non-blank `error` (retry backoff) → `Retry`.
  - Reconcile `canRunNow` now includes the network gate block (offline orphans
    reset to `Queued` with `nextAttemptAt = 0`, attempts preserved).
- `app/src/main/java/com/ssilencce/ui/screen/download/DownloadsComponents.kt`
  - `downloadsWaitingReasonLabel(reason)` and `downloadsJobStatusLabel(job)`
    using new English strings; `downloadsStageLabel(stage)` unchanged.
- `app/src/main/java/com/ssilencce/ui/screen/download/DownloadsQueue.kt`
  - Waiting jobs leave `In progress` and join the `Queued` section (no
    progress animation) with truthful label (`Waiting for network`,
    `Waiting for Wi-Fi`, `Waiting to retry`, `Paused`); retry/network rows with
    a stored error also show the localized short error reason (e.g.
    `Waiting to retry` + `Couldn't extract audio from YouTube.`); Cancel stays
    available, Failed still needs attention with Retry/Copy details.
- `app/src/main/java/com/ssilencce/ui/screen/download/DownloadsScreen.kt`
  - Home progress strip prefers a running job, otherwise shows the waiting
    reason label and keeps the persisted progress determinate/static (never
    animates while waiting).
- `app/src/main/res/values/strings.xml` (English only, next to stage keys):
  `downloads_stage_waiting_retry`, `downloads_stage_waiting_network`,
  `downloads_stage_waiting_wifi`, `downloads_stage_paused`.
- `app/src/main/java/com/ssilencce/data/local/room/DownloadJobEntity.kt`:
  KDoc only (note `waitingReason` is live-derived, not stored).

## Contract amendment (for DOCS_DELTA consumers)

- Shared contract model `DownloadJob` gains the defaulted optional
  `waitingReason: DownloadWaitReason? = null` and the new
  `DownloadWaitReason` enum (live, non-persisted; no Room schema change).
  `DownloadManager` signatures are unchanged.

## Expected event-driven transitions

1. **Offline enqueue** (`downloadsWifiOnly = false`, `CONNECTED` unmet, or
   Wi-Fi-only with cellular/no network): job persists `Queued`, attempts = 0;
   live feed `waitingReason = Network` (or `Wifi`); queue shows it under
   `Queued` as `Waiting for network` (or `Waiting for Wi-Fi`) with Cancel; the
   pump does not claim it and no offline retry loop occurs. On connectivity
   restore `onAvailable`/`onCapabilitiesChanged` updates the gate, clears the
   wait reason, kicks the pump and schedules/reuses the WorkManager host; the
   pump claims it into `Matching`/`Downloading`.
2. **Online attempt failure with backoff**: `failAttempt` keeps the persisted
   ladder stage/progress reset, writes `error`, `attempts + 1`,
   `nextAttemptAt = now + backoff` (10 s, 20 s), sends `kick`. Live feed maps
   active stage + error → `Retry`: queue row moves to `Queued` with
   `Waiting to retry` + localized reason and Cancel. Pump `tryClaim` skips the
   future row, `nextWakeDelayMs` reads the Room row and waits the remaining
   backoff via `withTimeoutOrNull` on `kick`; at due time it claims, the next
   `transition` clears `error` (row returns to `In progress` with the real
   stage), attempts 1→2→3, then terminal `Failed` → `Needs attention` with
   Retry + Copy details (same process, no force-stop needed).
3. **Mid-transfer connectivity loss**: connectivity callback sets the gate
   blocked and cancels running jobs resumably (persisted stage/progress kept,
   attempts not consumed; `handleInterrupted` leaves stage resumable);
   live feed shows `Waiting for network`/`Waiting for Wi-Fi`. Worker constraint
   loss uses existing `onHostLost` successor; restore callback kicks/schedules
   the host, `resumePending` clears `hostLost` and the pump resumes the
   persisted stage (Range/transcode ladder). No failure is recorded merely for
   the unmet constraint.
4. **Pause/resume**: `pauseAll` marks rows `Paused` (Cancel still available);
   `resumeAll` clears the reason, kicks and schedules the host; network policy
   still gates if offline.
5. **Cancel during retry/network wait / Retry failed**: unchanged under
   `claimMutex` (not-running cancel persists terminal `Cancelled` with
   `error=null`, running cancel uses `explicitStops`; Retry on Failed resets
   `Queued`, `attempts=0`, `error=null`, `nextAttemptAt=0`, then waits on the
   network gate if offline). Terminal `Done`/`Skipped`/`Failed`/`Cancelled`
   and `NeedsChoice` always have `waitingReason = null`.

## Suggested doc bullets

### `docs/CODE_MAP.md`

- Update `WorkDownloadManager.kt`: authoritative Room-row backoff wake in
  `nextWakeDelayMs()` (no async-flow cache), `GateSnapshot` pause/network
  policy gate matching WorkManager CONNECTED/Wi-Fi-only constraints, event
  driven connectivity callbacks cancelling resumably and re-hosting, live
  `DownloadWaitReason` mapping in the jobs flow (`toUiDomain`), reconcile
  covers network-blocked orphans.
- Update `DownloadJob.kt` (and contract note): new live non-persisted
  `DownloadWaitReason` enum and defaulted `DownloadJob.waitingReason`.
- Update `DownloadsComponents.kt` (`downloadsWaitingReasonLabel`,
  `downloadsJobStatusLabel`), `DownloadsQueue.kt` (waiting rows in Queued
  section with reason + static progress), `DownloadsScreen.kt` (strip wait
  label/static progress). Note strings added next to stage keys.

### `docs/FEATURES.md` (downloads section)

- Add: "Offline or constrained downloads wait truthfully instead of showing
  stale Downloading: rows report Waiting for network / Waiting for Wi-Fi /
  Waiting to retry (with the localized failure reason) / Paused, keep Cancel
  and Retry actions, honour the CONNECTED/Wi-Fi-only network policy without
  failing jobs or retry-looping offline, and resume event-driven when the
  network returns; retry backoff wakes from persisted rows reliably in the same
  process."

### `docs/MISSING_FEATURES.md`

- No change (no previously listed missing feature completed).

### `docs/agents/domain.md`

- No new ADR (ADR count unchanged); record the amendment under ADR-085.

### `AGENTS.md` (Repository Code Map)

- In the `data/download/` sentence mention the `GateSnapshot`
  network/pause gate (CONNECTED/Wi-Fi-only, event-driven connectivity
  callbacks, resumable cancels, authoritative Room backoff wake) and the live
  `DownloadWaitReason`/`waitingReason` field on `DownloadJob`; update the
  `ui/` downloads queue/home bullet for waiting labels/reason/static progress.

### ADR-085 amendment (docs-sync)

- Add: "Run-12 fw12c offline wait fix: the download pump gates claims, backoff
  wakes and idle state on the pause gate and the same network policy as the
  WorkManager constraint (NET_CAPABILITY_INTERNET for CONNECTED, Wi-Fi/Ethernet
  transport for Wi-Fi-only); connectivity callbacks wake/re-host event-driven
  and cancel in-flight jobs resumably without consuming attempts; backoff delay
  is read from authoritative Room rows; the live jobs flow carries a
  non-persisted `DownloadWaitReason` (`waitingReason`) so queue/home rows show
  Waiting for network/Wi-Fi, Waiting to retry (+ localized reason) or Paused
  instead of stale Downloading. Room stays v12."

## Decisions

- Extended the shared `DownloadJob` contract model with an optional defaulted
  `waitingReason` (and `DownloadWaitReason` enum) rather than resetting the
  persisted stage or adding a Room column: the ladder must resume in place
  (Range/transcode/tag steps) and Room must stay v12; the field is derived in
  `WorkDownloadManager` from persisted stage/error + live gate and ignored by
  persistence.
- Gate connectivity with `NET_CAPABILITY_INTERNET` for CONNECTED (matching
  WorkManager's connected constraint) and WIFI/ETHERNET transport when
  Wi-Fi-only is on (preserving the existing Wi-Fi-only policy); defaults keep
  Wi-Fi-only on and current behavior when online.
- Waiting retry/network/paused rows are grouped under the existing `Queued`
  queue section (not a new section/string), keeping Cancel available while
  Failed rows remain in `Needs attention` with Retry/Copy details.
- No UI countdown timer: wait reasons are static event-driven labels updated by
  persisted stage/error and connectivity/preference callbacks; backoff timing
  stays in the pump's single existing wake delay.

## Verification

- `scripts/ktlint.ps1 format` on every touched Kotlin file; `ktlint check`
  exit 0.
- `.orchestra/build-gate.ps1` with `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` exit 0
  (one initial parallel-worker daemon OOM retry, then all three compiled
  green).
- No emulator/device used (no device lease for this fixer).
