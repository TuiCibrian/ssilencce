# Fixed-APK retest - qa-close-notification

Status: **BLOCKED** by the known host qemu crash. The fixed APK was installed
successfully, but both allowed emulator recovery attempts died the moment
playback started, before any Close behavior could be observed. No fixed-APK
PASS or FAIL is claimed. The pre-fix BUG-1 failure evidence remains preserved
and unchanged.

## Build installed

- Tree APK: `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`
- SHA-256: `59D34BD2885765728E4BAC615A5722F308E1956C8DC8562E13459FF5DD5D3BAF`
- Build timestamp: 2026-11-25 16:52:43 local.
- Install: `adb -s emulator-5554 install -r ...` -> **Success** at 17:00:27.
- Package state after install: `versionName=1.4.0-beta.3.debug`,
  `versionCode=1400103`, targetSdk 36.
- Device: AVD `ssilencce-mcp`, API 36, data preserved (`install -r`, no wipe,
  no other AVD touched). Display override 540x1200 / density 210 persisted.

## Recovery attempts (exactly two, as authorized)

### Attempt 1 - SwiftShader, Vulkan disabled

Command (window hidden):

```powershell
emulator -avd ssilencce-mcp -port 5554 -no-window -no-snapshot -no-boot-anim
  -gpu swiftshader_indirect -no-audio -feature -Vulkan
```

- Cold boot completed; app launched; Home + mini player rendered.
- The restored session had no active queue (`PlaybackState.state=NONE`), so the
  Home "Shuffle" card was tapped to start playback.
- Result: the host qemu process died at **17:01:06** as playback started.
  Crash dump: `qemu-system-x86_64-headless.exe.28852.dmp`.
- No app FATAL/ANR was captured; the device disappeared before a Close test.

### Attempt 2 - ANGLE host path, Vulkan disabled

Command (window hidden):

```powershell
emulator -avd ssilencce-mcp -port 5554 -no-window -no-snapshot -no-boot-anim
  -gpu angle_indirect -no-audio -feature -Vulkan
```

- Cold boot completed in 30.4 s; app launched; no restored queue.
- Home "Shuffle" was tapped to start playback.
- Result: the host qemu process died at **17:02:16** as playback started.
  Crash dump: `qemu-system-x86_64-headless.exe.34708.dmp`.
- No Close, expanded/collapsed, favorite, or Play-after-Close observation was
  possible.

Host logs: `evidence/emulator-retest1.log{,err}`,
`evidence/emulator-retest2.log{,err}`. Crash dumps listed above are under
`%LOCALAPPDATA%\CrashDumps`.

## Retest matrix (fixed APK)

| Check | Result | Note |
| --- | --- | --- |
| Install newest x86_64 GithubDebug APK | PASS | Success, hash recorded, data preserved. |
| Activity-open Close: paused activity, notification disappears immediately, no foreground/started playback, queue/position persisted (bound service object allowed) | **BLOCKED** | Host qemu died at playback start in both attempts; no observation. |
| Swipe-away Close: notification disappears, playback stopped | **BLOCKED** | Not reached. |
| Expanded/collapsed Classic notification regression | **BLOCKED** | Not reached on fixed APK. |
| Favorite toggle regression | **BLOCKED** | Not reached on fixed APK. |
| Explicit Play after Close restores notification/playback | **BLOCKED** | Not reached on fixed APK. |

## Original failure evidence (preserved, pre-fix APK)

The earlier pass recorded BUG-1 on the prior APK
(`90013C43...1997450`): activity-open Close paused playback and left the
activity open, but the notification and service remained for 9+ s;
swipe-away Close passed. Evidence remains at
`evidence/38-closeA-before.png`, `39-closeA-after.png`,
`40-closeA-app-open-after.png`, `42-after-swipe-recents.png`,
`43-closeB-before.png`, `44-closeB-after.png`. It has not been overwritten.

## Conclusion

The fixer's code is reported green, but the fixed-APK user-visible behavior is
**unverified** on this host. BUG-1 should remain open/pending verification, not
be marked fixed from this retest. A future retest needs a stable API 36
emulator host with a working GPU path; the existing AVD data is intact.
