# REVIEW — rereview4-fw12e (report-only re-review of fixer-rereview3-fw12e)

- **Reviewer:** `rereview4-fw12e` (report-only; no source or maintained-doc edits, no
  build/lint run, no device/emulator use, no subagents).
- **Model:** DeepSeek V4.1 Flash MAX (`opencode-go/deepseek-v4.1-flash`, effort MAX).
- **Scope:** ONLY the `fixer-rereview3-fw12e` fix delta for original `rereview3-fw12e`
  B1/B2, plus preservation of the internal queue-switch bridging and accepted
  background NextQueue Case 1. No broad re-audit.
- **Delta inspected:** original PATCH_BASE `f31adbb9d5428057ac0b07f4714d8a2fc00e7947`
  -> final fix tree `16ffff7ab3101be` (source also identical in this inherited tree
  `3668980a`): `AudioFocusController.kt` (+20/-5) and `PlaybackService.kt` (+83/-16)
  only for app source; the remaining delta is the fixer's `openspec` records.
  `docs-rereview3-fw12e` later touched only `AGENTS.md`/`docs/CODE_MAP.md` (+ docs
  records), no source.
- **Build evidence:** parent full5gate5 PASS, gate receipt
  `qa-artifacts/fw12e/gate5.json` ExitCode 0, CompletedAt 2026-12-20T22:05:10-08:00
  (assembleGithubDebug, lintGithubDebug, assembleFdroidDebug, assemblePlaystoreDebug,
  assembleGithubRelease -PallowDebugSigning=true). I ran no build.
- **Prior records read:** `rereview3-fw12e/REVIEW.md` (B1/B2 and original Case 1
  verdict), `fixer-rereview3-fw12e/{proposal,tasks,DOCS_DELTA,QA_REPORT,PROGRESS,STATUS}`,
  `qa-artifacts/fw12e/qa-playback-fw12e.md` Case 1, and the fixer's retained evidence
  under `runtime/verify/results/run12-fw12e/fixer-rereview3-fw12e/evidence/` (read-only).

## VERDICT: PASS

B1 and B2 are fixed in the reviewed source delta, genuine transient-focus resume and
Case 1 background NextQueue preservation remain intact, and the fixer's measured proof
matches the source and honestly states its injection/static limits. No blocking finding.

---

## Original rereview3 findings — closure

### B1 (blocking) — stale `playbackIntentActive` after transient focus -> already paused: **FIXED**

Source: `PlaybackService.kt:1482-1495` (`isPlaybackForegroundExpected()`), `:530-533`
(`isTransientFocusResumePending`), `:1532-1554`
(`revokePlaybackIntentWhilePaused`), `:1585-1588` (`isPlaybackActive()`), `:1299`
(`onPlaybackIntentRevoked` wiring); `AudioFocusController.kt:74-76`
(`isResumeArmedAfterTransientLoss`), `:99-109` (`onUserPause(cause)`), `:240-258`
(permanent `AUDIOFOCUS_LOSS` branch).

- **Foreground predicate can no longer retain FGS from a bare stale intent:**
  `isPlaybackForegroundExpected()` requires `activePlayer.mediaItemCount > 0`, then
  returns true only for engaged playback (`playWhenReady` + READY/BUFFERING), for
  `playbackIntentActive && (playWhenReady || isTransientFocusResumePending)`, or for
  `timelineSwitchForegroundHold`. `isTransientFocusResumePending` is
  `transientLoss && resumeOnGain`. With `playWhenReady=false`, no armed transient
  resume, and no hold, a stale `playbackIntentActive=true` is not foreground-eligible.
  `onUpdateNotification()`/`shouldKeepForegroundForNotificationRefresh()` therefore pass
  `false` to Media3, so its normal paused demotion is not undone.
- **No-op explicit pause revokes the intent:** `AdvancedForwardingPlayer.setPlayWhenReady/
  pause/pauseWithoutFade` call `onPlaybackIntent` BEFORE applying the pause (verified in
  `AdvancedForwardingPlayer.kt:84-123`), so a real pause from playing sees
  `player.playWhenReady == true` and does not take the no-op branch. A pause landing
  while already paused (e.g., during transient focus) makes `onPlaybackIntent(false)` ->
  `AudioFocusController.onUserPause()` -> `!player.playWhenReady` -> `abandonFocus()`
  (clears `transientLoss`/`resumeOnGain`, restores volume) + `onPlaybackIntentRevoked(cause)`;
  `pausePlayback(cause)` also reaches `onUserPause(cause)` while the player is paused.
  `revokePlaybackIntentWhilePaused` clears hold + `playbackIntentActive`, records
  `PAUSE ... reason=noop_pause transient_focus=false intent_revoked=true`,
  `PlaybackDiagnostics.setSessionActive(false)`, `persistentStorage.markNotPlaying()` +
  `saveState()`, and calls `refreshNotificationActions()` once (demotion; predicate false).
  For a wrapper no-op pause the controller passes default `user_request`, and the revoke
  helper consumes the pending pause cause (`media_button(...)`), matching the measured
  Case A diagnostic.
- **No-op permanent focus loss revokes too:** on `AUDIOFOCUS_LOSS`, `wasPlayWhenReady` is
  captured before `player.pause()`; if already paused, `player.pause()` is a no-op and
  `onPlaybackIntentRevoked("audio_focus_loss")` is called directly with cleared
  `transientLoss`/`resumeOnGain`. If it was playing, the normal callback path clears
  intent. This prevents both stale foreground retention and a stale `wasPlaying`/session
  marker for the paused permanent-loss case.
- **Genuine transient focus pause/resume still works:** transient loss sets
  `transientLoss=true, resumeOnGain=true` from playing, pauses via raw `exoPlayer`, and
  the service callback computes `transientFocus=true` (`!isCasting` + controller
  `isInTransientLoss`), keeps `playbackIntentActive=true`, and clears the hold.
  `isPlaybackForegroundExpected()` then returns true through
  `playbackIntentActive && isTransientFocusResumePending`. On `AUDIOFOCUS_GAIN` with
  `resumeOnGain`, the controller calls `player.play()`, which sets `playWhenReady=true`
  (`playbackIntentActive=true`) and clears the transient flags. Measured Case C confirms
  FGS kept during pause and position advance after gain.
- **Other transient-loss while paused (no armed resume):** `shouldResume` is false when
  `wasPlayWhenReady=false`, so `isTransientFocusResumePending=false`; predicate false.
  If an already-armed pause receives a repeated transient loss, `resumeOnGain` is
  preserved (pre-existing behavior).

### B2 (secondary) — timeline-switch hold not directly cleared: **FIXED**

Source: `PlaybackService.kt` `endTimelineSwitchForegroundHold()` calls at
`:543` (`pausePlayback`), `:565` (`closePlaybackFromNotification`), `:592`
(`pausePlaybackForClose`), `:939` (sleep-timer background quit), `:1306`
(`player.onPlaybackIntent(false)` wrapper seam), `:1534`
(`revokePlaybackIntentWhilePaused`), `:1591`
(`stopPlaybackServiceAndNotification`), `:2910` (`clearMediaItems()` completion
branch), `:2931` (`onTimelineChanged` empty), `:2971`
(`onPlayWhenReadyChanged(false)`), `:3569-3571` (`onEvents` media item count 0),
`:3573-3583` (Cast transition), plus preserved `:2863`
(READY/IDLE/ENDED), `:3065` (`isPlaying` true), `:3546` (`onPlayerError`), `:1624`
(`onDestroy`), and NextQueue/switch failure/cancellation call sites.

| Required clear | Source path verified |
|---|---|
| Real pause | `pausePlayback` entry; wrapper `onPlaybackIntent(false)` seam; `onPlayWhenReadyChanged(false)` |
| No-op pause with **no** PWR callback | `pausePlayback` clears hold at entry; wrapper `pause()`/`setPlayWhenReady(false)` calls `onPlaybackIntent(false)` which clears hold; `revokePlaybackIntentWhilePaused` also ends hold before any early return |
| Stop | `stopPlaybackServiceAndNotification` entry; `onPlaybackStateChanged(IDLE)` also clears; sleep-timer background quit clears before posted `pauseAllPlayersAndStopSelf` |
| Close | `closePlaybackFromNotification` and `pausePlaybackForClose` entries (`pausePlaybackForClose` calls `pauseWithoutFade` -> wrapper seam too) |
| Terminal empty timeline | `onTimelineChanged` when `timeline.isEmpty`; `onEvents` when `player.mediaItemCount == 0`; explicit `clearMediaItems()` completion branch (plus READY/IDLE/ENDED clear) |
| Cast departure | `onEvents` when `castingNow != lastObservedCasting`: local->remote hits `else` -> `endTimelineSwitchForegroundHold()`; remote->local handback still begins hold when local playback/intent active |
| Error | `onPlayerError` unchanged clear at top |
| Destroy | `onDestroy` clear still present; `endTimelineSwitchForegroundHold` removes the one-shot timeout from `uiHandler` |
| Revoke/no-op | `revokePlaybackIntentWhilePaused` ends hold before checking casting/intent; if casting/short-circuit with `hadHold`, it still refreshes notification actions |

`onPlayWhenReadyChanged(false)` clears the hold even on a transient focus pause; this
is safe because the armed-resume intent branch (`playbackIntentActive &&
isTransientFocusResumePending`) keeps foreground eligibility, and the hold is only a
bridge for timeline replacements. The 15 s runnable remains a bounded safety net, and
its callback reference is removed on every end/destroy.

---

## Brief checklist

| Check | Result | Evidence / notes |
|---|---|---|
| Stale `playbackIntentActive` after transient focus -> already paused explicit pause/permanent loss cannot retain FGS indefinitely | **PASS** | Source predicate + revocation seam above; measured Case A (keyevent 127 no-op) and Case B (injected permanent loss while paused) show immediate notification FGS drop/demotion, stable position, no auto-resume. |
| Genuine transient focus resume still works | **PASS** | Source preserves `resumeOnGain`/armed predicate; measured Case C shows FGS kept, `AUDIO_FOCUS_GAIN resume=true` + `PLAY`, position +3071 ms/2 s. |
| Timeline hold clears on real pause/stop/close/terminal empty/Cast departure/error/destroy, including no-op pause with no PWR callback | **PASS** | Full clear-site table above; no-op pause covered by entry clears/seams even without a player callback. Terminal empty/Cast departure/error/destroy are source-verified; pause/stop also measured Case D. |
| Internal queue-switch bridging and accepted background NextQueue Case 1 remain fixed | **PASS** | `maybeJumpToNextNamedQueue` (`:4021`), `switchNamedQueue` (`:4323`), Cast handback (`:3577`) begin hold; failure/cancel paths clear it (`:4103-4112`, `:4367-4412`); `onEvents` cast logic only acts on casting transition and removes the old "only handback" condition with departure clear; `refreshNotificationActions` still passes the computed foreground requirement and `onUpdateNotification` upgrades Media3's transient non-engaged snapshot using `isPlaybackForegroundExpected()`. Hold begins before the async NextQueue lookup and is not ended by the new empty/cast clears during a non-empty target switch. Measured Case E supports it (see evidence note below). |
| No new polls/wakelocks/timer leaks/background-start retries | **PASS** | Delta adds no polling, wakelock, handler post or retry; only the existing one-shot 15 s hold timeout (ended more often, removed on destroy); `revokePlaybackIntentWhilePaused` calls the existing manual `refreshNotificationActions()` with foreground expectation false (demotion update, not a start retry); `foregroundPromotionBlocked` path unchanged. |
| Main-looper-confined state | **PASS** | New `isTransientFocusResumePending` reads controller state only from main-looper player/session/audio-focus callbacks; `revokePlaybackIntentWhilePaused` and hold clears run on the main looper (`AudioFocusRequest` listener/wrapper/player callbacks, service main scope); no new cross-thread field or volatile needed. |
| Measured proof vs static/injection limits honest | **PASS** | Cases A–E evidence files exist and match the report's logs/positions/FGS states; baseline tar SHA256/tree/logical counts/ordered rows/full dump/prefs/MediaStore restore match. Limits are disclosed: Case B uses a second helper GAIN request rather than real call/navigation; Cases A–D screen-on/background; Case E uses Favorites -> Search: Rock rather than the exact earlier Rock -> Music pair; ordinary paused/stopped Media3 timeout not waited in Case D; Cast/empty-timeline/session-marker/`wasPlaying` changes source-verified only; one Android 16 AVD, no POCO/physical. Minor wording note: Case E 2 s samples run to +31 s, with a +84 s snapshot at 21:35:59 that still shows PLAYING/FGS/uid 4 (see DOCS_DELTA). |
| No source/maintained docs/build/device edits by this worker | **PASS** | Only `openspec/changes/rereview4-fw12e/*` written by this report-only worker; no Gradle/device/adb/subagent used. |

---

## Non-blocking observations (no action required)

- `AudioFocusController.onPlaybackIntent(false)` invokes `onUserPause()` with default
  cause `user_request`; the service's revoke helper resolves the pending cause
  (`media_button(...)`) when applicable. This matches measured Case A. Other direct
  `pausePlayback`/`pausePlaybackForClose` callers pass explicit causes.
- `revokePlaybackIntentWhilePaused` short-circuits when `isCasting` is true; this
  preserves pre-existing Cast/local separation and cannot keep a stale local paused
  intent foreground-eligible because the tightened predicate still requires
  `playWhenReady`, armed transient resume, engaged playback or a hold. Cast start is
  source-audited only.
- If a no-op pause clears a hold through `pausePlayback` when intent is already false,
  no explicit refresh is issued there; this is not reachable as a new foreground
  retention (predicate false; Media3 normal paused timeout applies), and the measured
  stale-intent no-op pause path does refresh and demote.
- Evidence wording nuance in fixer `QA_REPORT.md` Case E noted above; retained files
  (`caseE-samples.txt`, `caseE-post-switch-30s.txt`) substantiate the +84 s result.
