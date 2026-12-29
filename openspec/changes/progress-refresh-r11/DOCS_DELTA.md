# DOCS_DELTA — progress-refresh-r11

No maintained docs need changes: this is a small bug fix with no new feature, file, preference or
architecture decision.

## Decisions

- `PlayerViewModel.setMediaController` now always assigns
  `_progressFlow.value = mediaController.contentPosition` and
  `_durationFlow.value = mediaController.contentDuration` on controller connection. This preserves
  the existing `C.TIME_UNSET` semantics because `MediaController.contentDuration` returns
  `C.TIME_UNSET` for an empty timeline or unknown duration, and `contentPosition` returns the
  controller's snapshot (0 on an empty timeline). No timers/polling were added; the progress
  observer still runs only while playing.
- Callers checked:
  - `AbsSlidingMusicPanelActivity.onConnected` (main app) calls `PlayerViewModel.setMediaController`
    and is fixed by the change.
  - `LockScreenPlayerActivity` (lock-screen player) uses the same `PlayerViewModel.setMediaController`
    when its `MediaControllerOwner` connects, so it shares the same fix.
  - The `setMediaController(null)` disconnect calls do not publish progress and were left unchanged.

## FEATURES.md

No change.

## MISSING_FEATURES.md

No change.

## CODE_MAP.md

No change (no file responsibility changes; `PlayerViewModel` already owns progress/duration flows).

## AGENTS.md / docs/agents/domain.md

No change.

## ADR

No architectural decision made.
