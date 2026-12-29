# TRIAGE - cold SystemUI media-key FGS ANR (R9-F2-2 stability observation)

## Verdict

**Concrete cause established; minimal fix implemented.** This is not claimed as a runtime PASS.
QA-only reproduction remains pending.

## Evidence

- `run9/fix-2/ime-a/15c-logcat.txt`:
  - `12:38:55.790 ActivityManager: Background started FGS: Allowed ... intent: Intent { act=android.intent.action.MEDIA_BUTTON ... cmp=com.ssilencce.debug/com.ssilencce.playback.PlaybackService ... }; uidState: TOP ... startForegroundCount:0`.
  - No `startForeground`/`setServiceForeground` for the app appears between that start and the ANR.
  - `12:39:20.079 NotificationMediaManager: Not dismissing com.ssilencce.debug because it was removed by the system` confirms the app-visible gate had removed the media card.
  - `12:39:37.624 ActivityManager: ANR ... Reason: Context.startForegroundService() did not then call Service.startForeground(): ServiceRecord{... com.ssilencce.playback.PlaybackService c:com.android.systemui}`.
- `14a`/`15b`: the ANR dialog was raised over the visible app; the app process was alive, playback was running and the UI remained interactive, so the missing promotion is not explained by process start or a blocked main thread. The ANR was raised 42 s after the recorded FGS start in this boot-loaded trace; the platform message explicitly identifies the unfulfilled start, and no `startForeground` call appears in between.
- Source (`app/src/main/java/com/ssilencce/playback/PlaybackService.kt`, media3 1.10.1):
  - `onUpdateNotification` (line 1174) returns after `removePlaybackNotification()` whenever
    `AppVisibility.isAppContentVisible` is true, so `super.onUpdateNotification(...)` is never called.
  - The default `MediaSessionService.onUpdateNotification` is the only path that reaches
    `MediaNotificationManager.updateNotification(...)` and its `startForeground(...)` promotion
    (media3 contract: an override that hides notifications must start/stop the service itself).
  - `MediaButtonReceiver` starts the service with `startForegroundService()`, so a media key while
    the UI is visible creates an unfulfilled foreground-start requirement; the service had no
    direct `startForeground` call on this path.
- The active-named queue, close semantics and notification-visibility policy are untouched by the
  fix. The media key only starts playback; no queue change is involved.

## Fix

- On `ACTION_MEDIA_BUTTON` in `onStartCommand` while `AppVisibility.isAppContentVisible`, satisfy
  the platform requirement with a deferred, secret placeholder notification and immediately
  `stopForeground(REMOVE)`. This is the same start-then-stop handshake media3 uses for its own
  shutdown path; it clears the platform foreground-start requirement without changing the
  visible-UI notification behavior.
- The real notification remains hidden while the app content is visible and is still posted and
  promoted by the existing activity-stop path when the app goes to the background.

## Files changed

- `app/src/main/java/com/ssilencce/playback/PlaybackService.kt` (import, `onStartCommand` guard,
  `satisfyMediaButtonForegroundStart()`).

## Pending narrow runtime check (QA owner only)

1. Force-stop/relaunch the app, open Songs, mute stream 3, keep `MainActivity` visible.
2. Trigger the restored SystemUI media path (`adb shell input keyevent 126`) after a reboot or
   force-stop, so the service is started with `startForegroundService()`.
3. Wait past the platform FGS deadline and verify `adb logcat -b events` contains no
   `am_anr` for `com.ssilencce.debug` and logcat has no
   `Context.startForegroundService() did not then call Service.startForeground()`.
4. Verify the media notification stays absent while the UI is visible, playback starts, then
   background the app and verify the normal notification/foreground promotion returns.
5. Repeat once with the app already backgrounded at the media-key press: the existing
   background promotion path must remain unchanged.

No emulator, adb, device or other agent was used in this triage.
