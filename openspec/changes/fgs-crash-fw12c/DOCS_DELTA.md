# DOCS_DELTA — fgs-crash-fw12c

## Root causes fixed

1. **Uncaught `ForegroundServiceStartNotAllowedException` from Media3 async notification
   callbacks.** Media3 1.10.1 catches a rejected foreground promotion only in
   `MediaSessionService.onUpdateNotification()` via its future. A provider callback (the default
   System provider's asynchronous bitmap future, and the Classic/Custom providers' artwork,
   palette and per-song-color `rebuild()` callbacks) reaches
   `MediaNotificationManager.onNotificationUpdated()` directly, which calls
   `startForeground()` → `ContextCompat.startForegroundService()` with no catch. From a
   background app on Android 12+/16 the platform rejects that call and the exception reaches the
   crash handler on the main thread (the release crash screen showed it rethrown through
   `Parcel.createException`). Those callbacks also bypassed the visible-UI/closed/paused
   notification gate.
2. **Retrying fallback loop.** `PlaybackService.onForegroundStartBlocked()` called
   `super.onUpdateNotification(session, false)`. Media3's `MediaNotificationManager` recomputes
   `shouldRunInForeground(false)` as `true` while a session is playing/ready, so the fallback
   called `startForeground()`/`startForegroundService()` again and failed again, posting another
   listener callback in an endless main-thread loop for every notification update (including the
   per-second progress refresh) on background resume paths (audio-focus regain, resume-on-connect,
   session recovery, queue/crossfade transitions, playback resumption, Cast).
3. **Incomplete foreground-start handshake.** The run-9 handshake covered only
   `ACTION_MEDIA_BUTTON` while `AppVisibility.isAppContentVisible`. Start-foreground-service calls
   also arrive through Media3's `MediaButtonReceiver`, notification play actions and home-widget
   `PendingIntent.getForegroundService` actions (including widget Next/Previous custom actions),
   and Media3's `stopSelfSafely()` in `onStartCommand()` calls `startForeground()` directly. A
   pursuit that suppressed the real notification (visible UI, closed notification, paused
   background) or whose Media3 promotion was rejected could leave the platform start obligation
   unfulfilled (`ForegroundServiceDidNotStartInTimeException`). Manifest checks:
   `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK` and
   `android:foregroundServiceType="mediaPlayback"` are present in the merged manifest.
4. **Detached-fragment quick-search crash.** `QuickSearchHost` posted margin runnables, LiveData
   observers and the activity IME frame listener invoked `navigationHeightProvider`
   (`mainActivity.navigationHeightWithInsets` → `AbsMainActivityFragment.getMainActivity()`) and
   `fragment.resources` after the fragment detached or its view was destroyed.
   `AbsRecyclerViewFragment` and `SearchFragment` also read `mainActivity` from `snapshotFlow` and
   inset callbacks.

## Decisions

- Wrapped every Media3 `MediaNotification.Provider` (System, Classic, Custom) in
  `SafeMediaNotificationProvider` with a generation check so old callbacks after a style switch
  are ignored. Provider callbacks are normalized to the main thread, dropped while
  `shouldSuppressNotification()` is true (visible UI, closed notification, paused background),
  and a caught `ForegroundServiceStartNotAllowedException` degrades through the service fallback
  instead of propagating.
- Kept the fallback non-retrying: try a direct typed `Util.setForegroundServiceNotification`
  (succeeds when the service already has a foreground allowance/foreground state), otherwise post
  the built notification with `NotificationManager.notify()` and keep the MediaSession/controls
  resumable. Failure logs are throttled; the periodic progress refresh pauses retries while
  promotion is blocked and the blocked state resets on visibility changes. No notification layout,
  visibility policy, close semantics or Media3 provider behavior was redesigned.
- Broadened `onStartCommand` handshake to all non-Media3-custom/self-start intents: when the media
  notification may be shown and exists, promote with it; otherwise use the deferred secret
  placeholder start/stop handshake (visible UI, closed notification, paused background, no
  notification built yet). `super.onStartCommand()` is wrapped for a rejected promotion from
  Media3 `stopSelfSafely()`. Media3 custom-action and self-start intents are skipped because they
  do not carry a new start-foreground obligation (self-start is promoted by Media3 immediately).
- Hardened quick-search callbacks with `isAdded`/`activity`/`view`/`_binding` guards and safe host
  resolution instead of `requireActivity()`/`fragment.resources`; no behavior change while
  attached.

## docs/CODE_MAP.md

Add a new entry in the `playback/notification/` area:

> **SafeMediaNotificationProvider.kt** — Wraps a Media3 `MediaNotification.Provider` so
> asynchronous notification callbacks cannot crash the process or bypass the service notification
> gate.
> - **Responsibilities:** forwards provider callbacks on the main thread, drops them while the
>   service suppresses notifications (visible UI/closed/paused background), caches the latest
>   built `MediaNotification` for the service, catches
>   `ForegroundServiceStartNotAllowedException` from a provider callback and routes it to the
>   service's notification-only fallback; guards API-31+ exception checks with
>   `ForegroundStartGuard`/`@RequiresApi`.
> - **Inputs:** delegate provider, active-generation check, suppression predicate, latest-built
>   and promotion-blocked callbacks.
> - **Outputs:** wrapped `MediaNotification.Provider`.
> - **Dependencies:** Media3 `MediaNotification.Provider`, `android.app.ForegroundServiceStartNotAllowedException` (API 31+ guarded).
> - **Consumed by:** `PlaybackService.installNotificationProvider()`.
> - **Related files:** `playback/PlaybackService.kt`, `playback/notification/SsilencceMediaNotificationProvider.kt`,
>   `CustomLayoutMediaNotificationProvider.kt`, `ClassicMediaNotificationProvider.kt`.
> - **Notes:** Media3 1.10.1 only catches rejected foreground promotions on the
>   `MediaSessionService.onUpdateNotification()` future path; provider callbacks bypass that catch.

Update the `playback/PlaybackService.kt` entry **Responsibilities** to include: "installs
SafeMediaNotificationProvider wrappers for all three providers, shares the notification
suppression gate with async callbacks, satisfies background start-foreground obligations in
`onStartCommand` with the media notification or a deferred secret placeholder, and degrades a
rejected foreground promotion to a direct typed startForeground or a notification-only update
without retrying/looping."

Update the `playback/notification/` bullet in `AGENTS.md`:
> `playback/notification/` — Media3 `MediaNotification` providers: `SsilencceMediaNotificationProvider`
> (System), `CustomLayoutMediaNotificationProvider`, `ClassicMediaNotificationProvider` and
> `SafeMediaNotificationProvider` (main-thread callback wrapper, suppression gate, latest
> notification cache and foreground-start-rejection fallback).

Update the `playback/PlaybackService.kt` bullet in `AGENTS.md` by inserting after the
`onUpdateNotification`/notification phrase:
> with the media-button foreground-start handshake that keeps a visible-UI or background start
> from violating the platform `startForegroundService` contract and the non-retrying
> notification-only fallback for rejected foreground promotions (SafeMediaNotificationProvider
> also wraps async provider callbacks),

Update the `ui/component/base/` bullet in `AGENTS.md` by appending:
> `QuickSearchHost`, `AbsRecyclerViewFragment` and `SearchFragment` resolve the host
> activity/resources through attached-view guards so posted margin/inset/IME callbacks cannot
> touch a detached fragment.

## docs/FEATURES.md

Add to the stability/lifecycle notes (or the playback/notification section):
- Background playback no longer crashes with `ForegroundServiceStartNotAllowedException` when the
  platform rejects a foreground-service promotion (audio-focus regain, Bluetooth/headset resume,
  session recovery, widgets/media keys/notification actions/Auto, Cast or asynchronous
  notification artwork/palette rebuilds). The media session keeps running and a resumable media
  notification is posted without foreground state when promotion is not allowed.
- Quick-search detail/search screens no longer crash if their fragment is detached while a margin,
  inset or IME callback is in flight.

## docs/MISSING_FEATURES.md

No change.

## docs/agents/domain.md

No ADR count or structural doc change; no new ADR (localized foreground-service lifecycle and
detached-fragment callback correction following existing ADR-072 notification policy).

## ADR

No new ADR. This preserves the existing visible-UI/closed notification policy (ADR-072) and fixes
platform foreground-start handling around it; no architectural decision changed.

## Evidence

See `openspec/changes/fgs-crash-fw12c/evidence-logcat.txt` for the emulator logcat excerpt and
the reproduction steps (`ssilencce-mcp`, Android 16/API 36, silent).
