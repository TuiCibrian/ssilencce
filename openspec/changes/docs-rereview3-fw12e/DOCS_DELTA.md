# DOCS_DELTA - docs-rereview3-fw12e

Docs-only sync after `fixer-rereview3-fw12e`. The brief carries the explicit
maintained-doc exception for this docs role, so the material bullets were applied
directly to `docs/CODE_MAP.md` and `AGENTS.md` instead of being queued. No ADR,
`docs/FEATURES.md`, README, metadata, contributor, version, test/config, app source,
resource, locale or git-history change was made; no device/emulator was used.

## Sources reconciled

- `openspec/changes/fixer-rereview3-fw12e/DOCS_DELTA.md`, `proposal.md`, `tasks.md`.
- Current inherited source:
  - `playback/AudioFocusController.kt`: optional constructor callback
    `onPlaybackIntentRevoked`, `isResumeArmedAfterTransientLoss` (`transientLoss &&
    resumeOnGain`), `onUserPause(cause)` no-op notification when `!player.playWhenReady`,
    permanent `AUDIOFOCUS_LOSS` notification when `playWhenReady` was already false,
    unchanged genuine transient pause/`AUDIOFOCUS_GAIN` auto-resume and repeated-loss
    `resumeOnGain` preservation.
  - `playback/PlaybackService.kt`: `isPlaybackForegroundExpected()` (non-empty
    `mediaItemCount`; engaged READY/BUFFERING with `playWhenReady`; or
    `playbackIntentActive` with `playWhenReady` or `isTransientFocusResumePending`; or
    `timelineSwitchForegroundHold`), `isPlaybackActive()` (same non-empty +
    `playWhenReady`/armed-resume condition), `revokePlaybackIntentWhilePaused(cause)`
    wired from `AudioFocusController.onPlaybackIntentRevoked` (clears hold +
    `playbackIntentActive`, records `PAUSE` with
    `reason=noop_pause transient_focus=false intent_revoked=true`, sets session inactive,
    persists `markNotPlaying()` + `saveState()`, refreshes notification actions),
    `beginTimelineSwitchForegroundHold`/`endTimelineSwitchForegroundHold` with the 15 s
    `TIMELINE_SWITCH_FOREGROUND_HOLD_TIMEOUT_MS` safety runnable, and the direct hold
    clears (`onPlayWhenReadyChanged(false)`, wrapper `onPlaybackIntent` false seam,
    `pausePlayback`, `pausePlaybackForClose`, `closePlaybackFromNotification`,
    `stopPlaybackServiceAndNotification`, sleep-timer background quit, terminal empty
    timeline in `onTimelineChanged`/`onEvents`/`clearMediaItems()` branch, Cast start
    local->remote in `onEvents`, plus existing READY/IDLE/ENDED/playing/error/switch
    failure/cancellation and `onDestroy`). NextQueue (`maybeJumpToNextNamedQueue`),
    saved-queue `switchNamedQueue` and Cast handback (`onEvents` local after remote)
    still begin the hold.

## Applied changes

### `docs/CODE_MAP.md`

- `playback/PlaybackService.kt`
  - **Responsibilities:** appended the foreground-expectation summary (non-empty
    timeline; engaged `playWhenReady`, `playbackIntentActive` with `playWhenReady`/armed
    transient focus resume, or bounded timeline-switch hold), no-op pause/permanent
    focus-loss stale-intent revocation and direct hold clears.
  - **Notes:** updated the `playbackIntentActive` clear list to include no-op
    pause/permanent-loss revocation; appended the exact `isPlaybackForegroundExpected()` /
    `isPlaybackActive()` rules, `AudioFocusController.onPlaybackIntentRevoked` ->
    `revokePlaybackIntentWhilePaused` behavior and immediate normal paused demotion
    refresh, and the timeline-switch hold clear sites (including `onDestroy`) while
    preserving NextQueue/queue-switch/Cast-handback bridging and stating the 15 s
    runnable is a safety net only.
- `playback/AudioFocusController.kt`
  - **Responsibilities:** added `isResumeArmedAfterTransientLoss` (`transientLoss &&
    resumeOnGain`) and the optional `onPlaybackIntentRevoked(cause)` notification for
    explicit no-op pause while already paused and permanent loss with
    `playWhenReady=false`.
  - **Inputs:** added optional `onPlaybackIntentRevoked(cause)` callback.
  - **Outputs:** added no-op pause/permanent-loss revocation signals.
  - **Notes:** added the no-op pause/permanent-loss notification rationale (ExoPlayer
    emits no second `onPlayWhenReadyChanged`), unchanged genuine transient
    pause/auto-resume on `AUDIOFOCUS_GAIN`, and that `isResumeArmedAfterTransientLoss`
    is true only for that armed resume.

### `AGENTS.md`

- `playback/PlaybackService.kt` summary: appended foreground expectation (non-empty
  timeline, active engaged `playWhenReady`/armed transient focus resume; bare paused
  intent or transient loss no longer keeps the FGS), no-op pause/permanent-loss
  revocation of `playbackIntentActive`/diagnostics session/persisted `wasPlaying` with
  normal paused demotion, and direct timeline-switch hold clears on
  pause/close/stop/no-op revoke/empty timeline/Cast start while keeping
  NextQueue/queue-switch/Cast-handback bridging and the 15 s safety net.
- `playback/` resilience `AudioFocusController` summary: added
  `isResumeArmedAfterTransientLoss` and optional `onPlaybackIntentRevoked(cause)` no-op
  pause/permanent-loss notification seam.

## Decisions

- **`docs/FEATURES.md` unchanged.** The fixer delta asked to update an existing Section 1
  bullet "Foreground continuity across background queue switches", but that bullet is not
  present in the inherited `docs/FEATURES.md` (the earlier `fixer-fgs-queueswitch-fw12e`
  delta was never applied to FEATURES in this tree). Per this brief, FEATURES was to be
  touched only if an existing behavior claim needed correction. The existing
  **Notification lifecycle**, **Background-start resilience**, **Audio focus** and
  **Playback diagnostics and interruption resilience** claims remain accurate for the
  re-review fix (e.g. transient loss still resumes on gain, ducking only lowers volume,
  real permanent loss pauses, deliberate pauses never auto-resume), so no FEATURES edit
  was made and no new bullet was invented. If the parent wants that FEATURES bullet added
  in rereview4, the fixer's proposed text is in
  `openspec/changes/fixer-rereview3-fw12e/DOCS_DELTA.md`.
- **No new ADR, `docs/MISSING_FEATURES.md`, or `docs/agents/domain.md` change.**
  The fix is a bug fix consistent with ADR-072 (notification lifecycle) and ADR-089
  (playback interruption resilience); no architectural decision changed.
- **No runtime claims invented.** The docs describe the integrated source only. Cast-start
  and empty-timeline hold clears remain source-verified (not reproducible on the fixer's
  AVD without a Cast receiver/clear-queue UI action); the fixer's device measurements
  (Cases A-E) are recorded in its `QA_REPORT.md`; this docs pass ran no device.

## Verification

- Default shared one-slot gate: `powershell -NoProfile -ExecutionPolicy Bypass -File
  .orchestra\build-gate.ps1` -> **BUILD SUCCESSFUL in 30s, exit=0** (35 actionable tasks,
  4 executed / 31 from cache; log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\docs-rereview3-fw12e.log`).
  The gate ran its internal `gradlew --stop` under its slot; no manual stop was run.
  Docs-only pass: no Kotlin/KTS files touched, no lint/assemble/device run.
- Focused self-review vs `.orchestra/PATCH_BASE` (`16ffff7ab3101be...`): only
  `AGENTS.md` and `docs/CODE_MAP.md` are modified, plus the new
  `openspec/changes/docs-rereview3-fw12e/` record; `docs/FEATURES.md` is untouched;
  `git diff --check` is clean; maintained files keep their existing CRLF line endings and
  UTF-8 without BOM.
