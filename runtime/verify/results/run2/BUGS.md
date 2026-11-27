# Run 2 emulator QA - defects

Environment for every entry unless stated otherwise:
- AVD `ssilencce-mcp`, API 36 (x86_64, 1080x2400, 420 dpi), headless emulator,
  `com.ssilencce.debug` 1.4.0-beta.3.debug (1400103) from
  `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`
  (SHA-256 `90013C43B31FCAA9ED7EF3CF30C995B385322C369E2DADBB25283A2BB1997450`).
- Notification style: default `Classic` (`shared_prefs`: `notification_style=classic`).
- Screen on, app activity open unless stated otherwise.

## BUG-1 - Classic "Close" pauses but leaves the notification and playback service alive

Severity: high (explicitly required behavior).

Steps:
1. Fresh install, grant media/notification permissions, scan `/sdcard/Music` (11 songs).
2. Open the app and tap the Home "Shuffle" card; playback starts.
3. Pull down the notification shade (the Classic notification may be collapsed
   or expanded; Close is present in both layouts), tap the close (X) button
   (`notification_classic_close`, bounds `[775,1175][880,1280]` in the collapsed
   state I used; app activity still open behind the shade).
4. Observe the shade, then wait >9 s and query the service/notification state.

Expected: playback pauses, queue/position persist, the notification disappears
immediately, and the playback service stops (activity may remain open in a
paused state).

Actual:
- Playback pauses (`PlaybackState.state=PAUSED`).
- The activity stays open and the mini player shows the paused track (expected).
- **The Classic notification remains in the shade** (now non-ongoing, flags
  `ONLY_ALERT_ONCE`, still `contentView=...notification_classic_small`).
  `dumpsys notification --noredact` still lists
  `NotificationRecord(...pkg=com.ssilencce.debug id=1 ...)` after 9+ seconds.
- `dumpsys activity services com.ssilencce.debug` still lists
  `ServiceRecord{...PlaybackService...}` with `startRequested=false`, so the
  service is not gone.

Evidence: `evidence/38-closeA-before.png`, `evidence/39-closeA-after.png`,
`evidence/40-closeA-app-open-after.png`; raw state was captured inline in the
QA log and is summarized here.

Contrast (PASS): after removing the app task from recents (swipe away) and then
tapping Close in the notification, the notification disappeared, the media
session became inactive, no audio player remained active and the service record
was gone. Evidence: `evidence/42-after-swipe-recents.png`,
`evidence/43-closeB-before.png`, `evidence/44-closeB-after.png`.

Notes: the first time this was hit accidentally (tap at x=810,y=1198 while
collapsed, which is inside the Close button), the service entered a stuck
`Destroying services` record (`destroying=true`, `executeNesting=1`) while the
notification remained. That may be a second symptom of the same close path;
reproduce with the explicit steps above before treating it separately.

## Fixed-APK retest status (post-fix)

- Fixer reported DONE and compile/assemble/lint green. Fixed x86_64 APK
  SHA-256 `59D34BD2885765728E4BAC615A5722F308E1956C8DC8562E13459FF5DD5D3BAF`
  was installed successfully at 17:00:27 with AVD data preserved.
- **Retest BLOCKED:** both allowed emulator recovery attempts (SwiftShader and
  ANGLE host path, Vulkan disabled) died in host qemu when playback started
  (17:01:06 and 17:02:16; dumps `qemu-system-x86_64-headless.exe.28852.dmp`
  and `.34708.dmp`). No fixed-APK Close/notification observation exists.
- Do **not** mark BUG-1 fixed from this retest; it remains open/pending
  user-visible verification. The pre-fix failure evidence above is preserved.
  Details: `RETEST.md`.

## Not yet filed (pending retest)

- None for BUG-1; both required Close cases were exercised on the pre-fix APK.
  The activity-open case fails, the swipe-away case passes. The fixed-APK
  re-run is blocked by the host crash.
