# PROGRESS — fgs-crash-fw12c (checkpoint)

## Status

Implementation and the mandatory three-flavor compile gate are green. Emulator
reproduction on `ssilencce-mcp` (Android 16 / API 36, silent `-no-audio`) captured the
foreground-service rejection and confirmed the new fallback does not crash. Remaining work is
documentation/evidence finalization and the final focused diff review.

## Root causes established

1. **Uncaught Media3 async provider callbacks.** In Media3 1.10.1 only the
   `MediaSessionService.onUpdateNotification()` future catches
   `ForegroundServiceStartNotAllowedException`. Provider callbacks (System default bitmap future,
   Classic/Custom artwork/palette/per-song-color `rebuild()`) call
   `MediaNotificationManager.onNotificationUpdated()` directly, which calls `startForeground()`
   → `ContextCompat.startForegroundService()` outside any catch. Confirmed emulator stack:
   `MediaNotificationManager.startForeground` → `ContextCompat.startForegroundService` →
   `IActivityManager.startService` → `Parcel.createException`
   (`ForegroundServiceStartNotAllowedException: startForegroundService() not allowed due to
   mAllowStartForeground false: service com.ssilencce.debug/...PlaybackService`).
   Those callbacks also bypassed the visible-UI/closed/paused notification gate.
2. **Retrying listener fallback.** `PlaybackService.onForegroundStartBlocked()` called
   `super.onUpdateNotification(session, false)`. Media3 recomputes `shouldRunInForeground(false)`
   as `true` while playing/ready, so the fallback retried the rejected promotion in an endless
   main-thread loop (background audio-focus regain, resume-on-connect, session recovery, etc.).
3. **Incomplete startForegroundService handshake.** Run-9 only handled visible-UI
   `ACTION_MEDIA_BUTTON`. MediaButtonReceiver, notification play actions, widget
   `PendingIntent.getForegroundService` actions (including Next/Previous custom actions), other
   service starts and Media3 `stopSelfSafely()` in `onStartCommand()` could leave the platform
   foreground-start obligation unfulfilled (`ForegroundServiceDidNotStartInTimeException`).
   Confirmed emulator: shell `am start-foreground-service -a androidx.media3.session.MediaSessionService`
   against the old build produced `ForegroundServiceDidNotStartInTimeException`; with the fix the
   `onStartCommand` placeholder handshake satisfied the requirement (no crash/ANR after >44 s).
4. **Detached quick-search fragment callbacks.** `QuickSearchHost`'s posted margin runnable,
   LiveData observers and activity IME frame listener called
   `navigationHeightProvider` (`mainActivity` → `getMainActivity()` / `requireActivity()`) and
   `fragment.resources` after detach; `AbsRecyclerViewFragment` and `SearchFragment` had the same
   `mainActivity` access in `snapshotFlow`/inset callbacks.

## Completed fixes

- New `playback/notification/SafeMediaNotificationProvider.kt` wraps all three installed Media3
  providers: main-thread callback dispatch, generation guard across style switches, drops
  callbacks while `shouldSuppressNotification()` is true, caches the latest built
  `MediaNotification`, catches `ForegroundServiceStartNotAllowedException` with `@RequiresApi`
  API-31 guard and routes it to the service fallback.
- `PlaybackService`:
  - shared `shouldSuppressNotification()` gate reused by `onUpdateNotification` and provider
    wrapper callbacks;
  - non-retrying `onNotificationPromotionBlocked()`: try typed
    `Util.setForegroundServiceNotification` (mediaPlayback type), otherwise
    `NotificationManager.notify` resumable notification; throttled failure log; pauses periodic
    progress refresh while blocked and resets on visibility changes;
  - `satisfyForegroundStartRequirement()` in `onStartCommand`: uses current media notification
    when allowed, else deferred secret placeholder start/stop; applies to all non-Media3-custom/
    self-start intents; catches rejected `super.onStartCommand()` promotions;
  - `onTaskRemoved` uses the shared notification gate;
  - `onDestroy` invalidates provider generation and latest notification.
- Detached-view hardening in `QuickSearchHost.kt`, `AbsRecyclerViewFragment.kt` and
  `SearchFragment.kt` (`isAdded`/`activity`/`view`/`_binding` guards, no `requireActivity()` /
  `fragment.resources` in asynchronous callbacks).
- Merged manifest verified: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`,
  `PlaybackService android:foregroundServiceType="mediaPlayback"`.

## Completed gates / verification

- Shared two-slot build gate: `:app:compileGithubDebugKotlin`,
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` — **BUILD SUCCESSFUL**
  (69 tasks, exit 0).
- Emulator `ssilencce-mcp` (debug github x86_64 APK, `-no-audio`, stream 3 muted):
  - background paused → HEADSET_PLUG/Bluetooth resume path while service not foreground:
    logcat showed `startForegroundService() not allowed ... PlaybackService`, Media3 caught and
    notified the listener, direct `startForeground()` was also rejected and caught, service
    logged `Foreground service start not allowed; posting resumable notification`; playback
    continued `PLAYING(3)`; notification posted without `FOREGROUND_SERVICE` flag; **no app
    FATAL/crash**. Both System and Classic notification styles verified.
  - shell `am start-foreground-service` with `MediaSessionService` action against stopped app:
    placeholder handshake executed (`startForegroundCount=1`), no
    `ForegroundServiceDidNotStartInTimeException`/ANR after >44 s (old build crashed with it).
  - normal UI play → home → background notification/foreground promotion, media key pause/play,
    session restore: no crash/ANR.

## Remaining

- Finalize `evidence-logcat.txt`, `tasks.md`, `DOCS_DELTA.md`, one focused diff self-review and
  `STATUS`.
- Clean up emulator test mutations (restore app preferences, remove temporary QS tiles, unroot
  adbd, force-stop app, audio muted).

## Emulator/platform limits

- Emulator Android 16 `AudioHardening` blocks background audio-focus requests for a background
  app (mutes/denies focus and pauses playback); the resume test therefore used the app's existing
  `ignore_audio_focus` test preference to reach the Media3 foreground-promotion path. This is an
  emulator test-harness condition, not an app regression.
- Protected Bluetooth/headset broadcasts cannot be sent from ordinary shell uid; adb root on the
  emulator was used to deliver `HEADSET_PLUG`/A2DP state broadcasts for the resume test (the final
  clean capture uses `HEADSET_PLUG`; malformed A2DP broadcasts without a device extra crash
  Settings/SystemUI and were not used as app evidence).
- No physical POCO C75/HyperOS device was available (only `ssilencce-mcp` is leased); the user
  release crash is reproduced via the same Android 12+/16 background FGS rejection path on the
  API 36 emulator.
