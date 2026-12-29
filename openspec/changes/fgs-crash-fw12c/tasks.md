# Tasks — fgs-crash-fw12c

- [x] Read the brief, protocol, Media3 1.10.1 notification-manager bytecode and the existing
      foreground-service handshake/notification gate.
- [x] Audit every `startForegroundService` / `startForeground` path: Media3 notification manager,
      provider async callbacks, listener fallback, MediaButtonReceiver, notification actions,
      widgets, QS tile, audio-focus regain, resume-on-connect, session recovery, queue chain,
      playback resumption, Cast, and Media3 `stopSelfSafely`.
- [x] Add `SafeMediaNotificationProvider` with main-thread callback forwarding, suppression gate,
      latest-notification cache and foreground-start-rejection catch.
- [x] Replace the retrying foreground fallback with direct typed promotion or notification-only
      delivery; throttle failure logging and pause periodic progress retries while blocked.
- [x] Broaden the `onStartCommand` handshake and catch rejected `super.onStartCommand` promotions.
- [x] Fix detached-fragment callbacks in `QuickSearchHost`, `AbsRecyclerViewFragment` and
      `SearchFragment` (`mainActivity` / `resources` / binding guards).
- [x] Verify manifest `FOREGROUND_SERVICE` + `FOREGROUND_SERVICE_MEDIA_PLAYBACK` permissions and
      `foregroundServiceType="mediaPlayback"` in the merged manifest.
- [x] Compile gate for `github`, `fdroid` and `playstore` debug flavors.
- [x] Emulator (ssilencce-mcp, silent) verification of background playback, media keys,
      session-recovery start, and background resume path; capture logcat evidence.
- [x] Write `DOCS_DELTA.md`, `evidence-logcat.txt`, self-review diff and write `STATUS`.
