# DOCS_DELTA — emulator-qa-fgs2-fw12c

## Summary

QA-only retest of the four failed/blocked FGS cases on the refreshed final integration
DebugApk (Tree `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`, SHA256
`36787BD4AFEF303557A33351C1465787E757AB7EE4F67BF3FCC93488C18CDE8A`). No source files
were modified. Results: Cases 1-4 **PASS**; release smoke carried as
**BLOCKED-SIGNATURE / USER CHECK ON POCO** (not retried; pre-existing release package
untouched).

## Decisions

- Followed the brief strictly: retested only the four required FGS cases, no broad new QA.
- Verified installed on-device `base.apk` SHA256 matches `qa-artifacts/fw12c/apks.json`
  before testing; installed with `adb install -r` over preserved data.
- Did not repeat the incompatible ReleaseApk install and did not uninstall/clear the
  pre-existing `com.ssilencce` release package.
- Used the inherited `fgs-crash-fw12c` safe denied-start reproduction exactly: paused
  background playback + valid `HEADSET_PLUG` broadcast (via temporary `adb root`) with
  temporary preferences `resume_on_connect=true` and `ignore_audio_focus=true`; repeated
  for both System and Classic notification styles. All temporary preferences were
  restored to baseline. Also ran the inherited `start-foreground-service` handshake with
  `androidx.media3.session.MediaSessionService` and waited >44 s.
- For audio-focus loss/regain, used emulated GSM call `accept` (ACTIVE call /
  `MODE_IN_CALL`) to deliver `AUDIOFOCUS_LOSS_TRANSIENT` and `gsm cancel` for
  `AUDIOFOCUS_GAIN`, since RINGING alone did not change audio mode/focus on this AVD.
  Documented emulator `AudioHardening` limits (background focus requests blocked,
  background output muted) and kept NO SOUND (stream 3 volume 0 + muted; ring/notification
  temporarily muted for the call test and restored; `-no-audio` emulator).
- Sent no Bluetooth/A2DP broadcasts; only valid `HEADSET_PLUG` broadcasts (3 total, one
  per denied-start scenario).
- Restored app preferences, `playback_state.xml`, stream volumes, `stay_on_while_plugged_in`,
  unrooted adbd, force-stopped both packages, and stopped the emulator with
  `stop -KillEmulator`; final `adb devices` empty.

## docs/FEATURES.md

No change required (QA verification only; no user-facing behavior change).

## docs/MISSING_FEATURES.md

No change.

## docs/CODE_MAP.md

No change.

## docs/agents/domain.md

No change; no ADR.

## AGENTS.md

No change.
