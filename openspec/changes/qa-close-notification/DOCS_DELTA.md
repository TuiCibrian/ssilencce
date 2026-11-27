# Docs delta — qa-close-notification

## `docs/CODE_MAP.md`

- `playback/PlaybackService.kt` (Responsibilities): add "Close notification handling pauses
  immediately, persists the queue/position through `PersistentStorage.persistStateNow()`, removes
  the foreground notification and stops the started service even while an activity binding keeps
  the service alive; a notification gate suppresses Media3 repaints until the next play intent."
- `playback/notification/ClassicMediaNotificationProvider.kt` (Responsibilities): add "suspends
  asynchronous artwork/palette rebuilds while the service reports the notification closed."
- `playback/PersistentStorage.kt` (Responsibilities): add "`persistStateNow()` bypasses the
  debounce for close-from-notification so the paused queue and position survive an immediate
  service stop."

## `docs/FEATURES.md`

In the **Notification styles** bullet, after the Close sentence, add:

```
Close also removes the notification when the app activity is open and keeps the service bound;
the queue remains paused and is persisted, and the next explicit play restores the notification.
```

## `docs/agents/domain.md`

No change (no architectural decision or ADR).

## ADR

No new ADR. This is a bug fix to the existing Classic notification decision (ADR-066); the
architecture, defaults and notification providers are unchanged.

## Decisions

- **Bound service:** Android cannot destroy a service while an activity is bound to it. Close now
  stops foreground and started state, removes the notification, and leaves the paused queue in the
  bound service; a swipe-away still destroys it as before.
- **No playback stop:** the player stays in the ordinary paused state (`STATE_READY`,
  playWhenReady=false) rather than `STATE_IDLE`, so the activity continues to show its paused queue
  and MediaSession reports PAUSED as before.
- **Defaults:** no preference, notification style or pause behavior changes.
