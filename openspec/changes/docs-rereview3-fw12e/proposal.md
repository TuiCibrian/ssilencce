# docs-rereview3-fw12e - FW12e re-review 3 docs sync

## Why

`fixer-rereview3-fw12e` tightened the foreground-playback expectation, added explicit
no-op-pause/permanent-focus-loss intent revocation and cleared the timeline-switch
foreground hold on real pause/close/stop/empty/Cast-start paths. Its `DOCS_DELTA.md` asks
for small updates to the `PlaybackService` and `AudioFocusController` entries in
`docs/CODE_MAP.md` and the `playback/` summaries in `AGENTS.md`. The inherited docs still
describe foreground eligibility without those rules.

## What Changes

- Apply only the material re-review-3 bullets to the existing `playback/PlaybackService.kt`
  entry (Responsibilities and Notes) and `playback/AudioFocusController.kt` entry in
  `docs/CODE_MAP.md`: foreground eligibility requires a non-empty timeline plus engaged
  `playWhenReady`, `playbackIntentActive` with `playWhenReady` or armed transient focus
  resume, or the timeline-switch hold; document `onPlaybackIntentRevoked(cause)` and
  `revokePlaybackIntentWhilePaused` (stale intent, diagnostics session, persisted
  `wasPlaying`, normal paused demotion); list the direct hold clears while preserving
  NextQueue/queue-switch/Cast-handback bridging and the 15 s safety timeout.
- Append the same material to the `PlaybackService` summary and the `AudioFocusController`
  summary under `playback/` resilience in `AGENTS.md`.
- Leave `docs/FEATURES.md` unchanged: the referenced "Foreground continuity across
  background queue switches" bullet does not exist in the inherited file, and no existing
  behavior claim needs correction.
- Documentation only: no ADR, README, metadata, contributor, version, test/config, app
  source, resource or non-English string changes; no device use.
