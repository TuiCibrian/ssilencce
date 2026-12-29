# emulator-qa-fgs2-fw12c — fresh FGS retest after the Koin-cycle fixer

## Why

`emulator-qa-fgs-fw12c` could not evaluate any foreground-service behaviour on the previous
final integration build because the app crashed at launch/service construction with a Koin
`StackOverflowError` (`ExtraTagsIndex` / `RealSongRepository` circular dependency). The
`fixer-di` / fgs-crash fixes and the refreshed final integration APK now need a fresh,
narrow retest of only the four failed/blocked FGS cases.

## What Changes

QA only, no source changes:
- Install the refreshed final integration DebugApk (`apks.json` Tree
  `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`, SHA256 `36787BD4...CDE8A`) over preserved data
  with `adb install -r`; verify installed base.apk hash.
- Retest on the sole leased AVD `ssilencce-mcp` (default GPU, `-no-audio`, stream 3 volume 0 +
  muted before each launch/relaunch/playback):
  1. launch/service DI initialization, play, background, `make-uid-idle`; notification, logcat
     and exit-info consistent, no crash/ANR;
  2. background media keys 126/127/85 and the safe denied-start reproduction from the
     inherited `fgs-crash-fw12c` evidence; no uncaught
     `ForegroundServiceStartNotAllowedException`;
  3. audio-focus loss/regain with documented emulator `AudioHardening` limits; no repeated
     invalid Bluetooth broadcasts;
  4. swipe from recents, then resume by media key/notification with consistent session and
     notification.
- Carry ReleaseApk smoke as `BLOCKED-SIGNATURE / USER CHECK ON POCO` (do not repeat the
  incompatible install, do not uninstall or clear the pre-existing release data).
- Restore changed appops, focus, device-idle and app preferences; stop the emulator with
  `-KillEmulator`; write the evidence under
  `runtime/verify/results/run12-fw12c/fgs-retest/` and the report in `QA_REPORT.md`.
