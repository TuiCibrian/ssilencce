# Playback interruption audit and QA report (playback-interrupt-fw12e)

## Scope and verification status

- Device target: POCO C75 (HyperOS 3 / Android 16), release fw4 APK. Symptom: playback pauses or
  stops by itself while the screen is off or the app is in the background, on speaker, wired
  headset and Bluetooth headphones, with no clear pattern.
- This worker had **no device lease** (`.orchestra/DEVICE_LEASE.md` was not granted) and the fw12e
  protocol permits emulator use only through an explicit subdirector lease. Therefore no
  emulator/device measurement was performed in this session and no runtime pass is claimed.
  All findings below are from a static source audit, the changes are compiled through the shared
  gate, and runtime/device checks remain for the emulator-QA / user-checks list.
- No physical device, no main repository, no user Music folder and no sound output were touched.

## Root causes found and fixed (source audit)

1. **Blind becoming-noisy pause.** The main ExoPlayer was built with
   `.setHandleAudioBecomingNoisy(true)`. Media3 pauses on every `ACTION_AUDIO_BECOMING_NOISY`
   broadcast without checking whether the active output actually disconnected. Bluetooth route
   flaps/voice/codec renegotiation can deliver that broadcast without a real disconnect.
   *Fix:* the player no longer handles becoming-noisy itself; the service owns a dynamically
   registered receiver with a short grace period and a fresh active-output/external-sink check.
   It pauses only when the active external output was lost and no external output remains, with a
   longer grace for Bluetooth, and records every ignored event in diagnostics.

2. **Bluetooth A2DP/ACL disconnect paused unrelated playback.** `BluetoothA2dp.STATE_DISCONNECTED`
   and `ACTION_ACL_DISCONNECTED` called `pauseForDisconnect()` whenever
   `pause_on_bluetooth_disconnect` was enabled (XML default `true`), even if playback was on the
   speaker or another output, and without allowing for transient profile flaps.
   *Fix:* disconnect broadcasts now schedule the same verified active-output check; unrelated BT
   device disconnects and route flaps are ignored (recorded as `OUTPUT_DISCONNECT_IGNORED`).

3. **Wired headset unplug paused unrelated playback.** `ACTION_HEADSET_PLUG` state 0 paused
   unconditionally when the opt-in was enabled regardless of the active output.
   *Fix:* gated through the same verified active-output check.

4. **Crossfade secondary player had no wake lock.** `CrossfadePlayer` used
   `WAKE_MODE_NONE` while the main player kept `WAKE_MODE_LOCAL`, leaving the overlap/handoff
   without a CPU wakelock fallback if the main lock was dropped during transitions.
   *Fix:* both main and crossfade players use `C.WAKE_MODE_LOCAL`; network (`http`/`https`) media
   items switch to `C.WAKE_MODE_NETWORK` (main on media transitions, secondary before prepare).

5. **Volume policy could react to route/device noise.** `AudioOutputObserver.requestVolume()` was
   called from audio-device add/remove callbacks and headset-plug broadcasts, emitting a fresh
   `VolumeState` during route switches where `STREAM_MUSIC` can transiently read 0/muted. The
   playback service paused immediately for `pause_on_zero_volume` and blocked deferred plays.
   *Fix:* the observer updates its volume snapshot only on real `VOLUME_CHANGED_ACTION`
   broadcasts (route changes only update the audio device). The service verifies mute state with
   fresh queries after a delay and requires two confirmations while the screen is off; blocked
   play requests get a one-shot recheck instead of waiting forever for a volume broadcast.

6. **Session recovery lost playback intent during buffering/transient focus loss.** `wasPlaying`
   was captured from `player.isPlaying`, and `onIsPlayingChanged(false)` called
   `persistentStorage.markNotPlaying()` unconditionally, so a process death during buffering,
   seek or transient focus loss restored the queue paused. Conversely a pause while buffering
   could leave the intent armed.
   *Fix:* the service tracks `playbackIntentActive` (play through buffering and transient focus
   loss, cleared on real pauses/end/idle/errors), persists it through the existing playback state
   write path, and keeps the inactive marker in sync. Restore also has a one-shot retry/check for
   a resume request that was rejected (still respecting mute and Ask consent).

7. **Foreground notification/service gap on screen off.** Notification/FGS suppression was based on
   `AppVisibility.isAppContentVisible` alone; if the activity was still started when the screen
   turned off (or before the activity-stop callback), the notification was removed and the
   service dropped foreground state while playback continued.
   *Fix:* the gate now requires an interactive screen. A dynamic screen on/off receiver (present
   only while playing/ready) promotes the notification on screen off and hides it again when the
   interactive app content is visible; the session diagnostics marker is refreshed on these
   transitions. Foreground-start denials remain non-retrying and are diagnosed.

8. **Audio focus resilience.** Repeated `AUDIOFOCUS_LOSS_TRANSIENT` while already paused
   overwrote `resumeOnGain` with false, so the next `AUDIOFOCUS_GAIN` left playback paused.
   *Fix:* resume intent is preserved across repeated transient losses; only real permanent
   `AUDIOFOCUS_LOSS` pauses and releases focus; ducking still only lowers volume; all four focus
   changes are recorded with their type. Request failures and Ask-pending pauses are also
   attributed.

## Diagnostics added (ships in release)

- `PlaybackDiagnostics` keeps a bounded in-memory ring buffer (last 200 lines, <=400 chars each)
  persisted off-main to `files/playback_diagnostics.log` by a single coalescing executor. No
  per-frame writes, no polling.
- Each entry has timestamp (ms), event, cause/source, app visibility, screen state and active
  output device type. Recorded events include: `PAUSE`/`PLAY`, `STOPPED_IDLE`, `QUEUE_ENDED`,
  `AUDIO_FOCUS_*`, `BECOMING_NOISY`, `OUTPUT_DEVICE_CHANGED`, `OUTPUT_DISCONNECT_EVENT`,
  `OUTPUT_DISCONNECT_IGNORED`, `OUTPUT_DISCONNECTED`, `SLEEP_TIMER_END`, `MUTE_POLICY_*`,
  `PLAY_BLOCKED_MUTED`, `PLAY_BLOCKED_AUTOPLAY`, `CROSSFADE_ABORT`, `PLAYER_ERROR` (with
  `PlaybackException.errorCodeName` and raw code), `ON_TASK_REMOVED`, `SERVICE_TEARDOWN`,
  `APP_ON_TRIM_MEMORY`, `APP_ON_LOW_MEMORY`, `SERVICE_ON_TRIM_MEMORY`, `SERVICE_ON_LOW_MEMORY`,
  `FGS_START_DENIED`, `SESSION_RECOVERY*` and `PROCESS_RESTARTED` (after an abruptly ended
  process whose active-session marker survived).
- Settings > Advanced > **Playback diagnostics** opens an Aurora modal with Copy, Share and Clear.
  Copy/Share include the complete bounded log text; Clear clears the ring only (an active session
  marker is preserved).
- One-time battery prompt: when the previous process ended while playback was active in the
  background (or an unexpected background service teardown), and `PowerManagementGuide` reports
  the app is battery-restricted (background restriction, not battery-optimization exempt, or
  rare/restricted standby bucket), the next MainActivity shows a one-time Aurora modal with an
  **Open battery guide** action that navigates to the existing Settings > Battery & background
  guide. Dismissing also marks it shown (`playback_death_battery_prompt_shown`).

## Emulator reproduction checklist (when a lease is granted)

Run only on the silent `ssilencce-mcp` AVD under the protocol's NO SOUND rules (`-no-audio`,
default GPU, stream 3 volume 0 + mute before/after relaunch, never PC audio). Do not include
these as passed until actually executed. Baseline app-data capture/restore is mandatory before
mutations.

1. **Doze/idle:** start playback, turn screen off, `adb shell dumpsys deviceidle force-idle`
   (and `cmd deviceidle tempwhitelist` checks), optionally `am make-uid-idle`, wait through a
   deep-idle window; verify audio playback continues via `dumpsys media_session` / UI and that
   diagnostics has no unexpected `PAUSE`/`SERVICE_TEARDOWN`.
2. **Standby bucket restriction/rare:** `adb shell am set-standby-bucket com.ssilencce.debug
   restricted` (then `rare`), lock screen and play; verify the foreground notification remains
   and playback keeps playing; restore bucket to active/working set.
3. **Second-player audio focus:** use a second app/media player on the silent emulator:
   - transient loss -> playback pauses then resumes on gain (check `AUDIO_FOCUS_LOSS_TRANSIENT`
     and `PLAY` in diagnostics);
   - can-duck -> playback keeps playing at reduced volume (`AUDIO_FOCUS_LOSS_TRANSIENT_CAN_DUCK`,
     no `PAUSE`);
   - permanent loss -> playback pauses and stays paused (`AUDIO_FOCUS_LOSS` + `PAUSE` cause
     `audio_focus_loss`).
4. **Becoming noisy / output change:** with the emulator speaker active, inject a becoming-noisy
   broadcast; playback should **not** pause (ignored entry, no active external output). Simulate
   an active wired/BT route where possible; an actual disconnect should pause after the grace
   window and show `OUTPUT_DISCONNECTED`. Repeated/flap broadcasts while an external sink still
   exists must not pause.
5. **Mute/zero-volume policy (screen off):** enable `pause_on_zero_volume` /
   `prevent_playback_when_muted`, start playback, turn screen off, inject spurious
   `VOLUME_CHANGED_ACTION`/route-change broadcasts; playback must not pause; with real media
   volume zero it pauses only after the two screen-off confirmations.
6. **Session recovery:** enable `Restore playback after restart`, play, kill the process while
   playing (e.g., while buffering/seek) without force-stop, relaunch the service; queue restores
   playing. Pause deliberately, kill/relaunch; queue restores paused (no false resume).
7. **Diagnostics UI:** open Settings > Advanced > Playback diagnostics; verify list, Copy, Share,
   Clear, and that `PROCESS_RESTARTED` appears after an abrupt process kill. Save the shared text
   as evidence outside the repo.
8. **Battery prompt:** with battery optimization/background restrict condition true, reproduce
   a background playback death; next launch shows the one-time prompt once; Open battery guide
   opens Settings > Battery & background. Set condition false and repeat: no prompt.

## HyperOS-only paths — USER CHECKS ON POCO

These paths need the real POCO C75 / HyperOS 3 / Android 16 device and cannot be proven on the
silent emulator; check them on the device and include the exported diagnostics text if a stop
still reproduces.

1. **Battery / background management:** Settings > Apps > ssilencce > Battery: set
   **No restrictions** (or **Allow background activity**) and turn **Autostart** on; verify
   HyperOS's "Pause app activity if unused" is off. Repeat screen-off playback for 15+ minutes
   and after clearing recents (without `Stop when closed from recents`).
2. **HyperOS lock-screen / notification kill:** play with the screen locked for 10+ minutes
   on speaker, wired headset and Bluetooth headphones; check the media notification remains and
   playback continues; if it stops, open Settings > Advanced > Playback diagnostics and share
   the log (look for `SERVICE_TEARDOWN`, `FGS_START_DENIED`, `PROCESS_RESTARTED`, `AUDIO_FOCUS_*`).
3. **Bluetooth route flaps/codec renegotiation:** while playing on a BT headset, toggle codec
   (AAC/LDAC/aptX), walk out of range briefly, or connect/disconnect a second BT device while
   playing on the phone speaker. Playback must not pause; diagnostics should show
   `OUTPUT_DISCONNECT_IGNORED` or no disconnect event.
4. **Real wired/BT disconnect:** while playing through wired or BT headphones, unplug/disconnect
   the active device; playback should pause (if the pause-on-disconnect preference applies) and
   `OUTPUT_DISCONNECTED` / `PAUSE` cause should appear. With playback on speaker, unplugging an
   inactive wired headset or disconnecting another BT device must not pause.
5. **HyperOS audio focus:** play, then trigger WeChat/QQ voice message, navigation prompt or a
   short second player; transient focus must resume playback when the prompt ends; ducking must
   not pause; a permanent focus takeover should pause and log `AUDIO_FOCUS_LOSS`. If HyperOS
   sends spurious focus loss while screen off, share diagnostics.
6. **Doze/deviceidle on HyperOS:** with screen off over a long period (15-30 minutes), ensure
   playback continues and the notification/foreground service survives; HyperOS may ignore
   standard Doze rules — the diagnostics log distinguishes `SERVICE_TEARDOWN` vs process death
   (`PROCESS_RESTARTED`).
7. **Background starts:** from background/lock screen press a headset media button, widget play
   or notification action; verify playback starts/resumes and `FGS_START_DENIED` (if any) does
   not stop audio. HyperOS may also require MediaButton/FGS exemptions.
8. **One-time battery prompt:** after forcing background restriction (or leaving battery
   optimization on) and killing playback in the background, reopen the app and verify the prompt
   appears once and its **Open battery guide** reaches Settings > Battery & background; dismiss
   and verify it does not show again.

## Files changed

- New: `app/src/main/java/com/ssilencce/playback/PlaybackDiagnostics.kt`,
  `app/src/main/java/com/ssilencce/ui/screen/settings/PlaybackDiagnosticsDialog.kt`,
  `app/src/main/java/com/ssilencce/ui/screen/settings/PlaybackDeathBatteryDialog.kt`.
- Modified: `PlaybackService.kt`, `AudioFocusController.kt`, `PersistentStorage.kt`,
  `AudioOutputObserver.kt`, `crossfade/CrossfadeController.kt`,
  `crossfade/CrossfadePlayer.kt`, `App.kt`, `MainActivity.kt`, `SettingsFragment.kt`,
  `PreferencesScreenFragment.kt`, `Preferences.kt`, `PowerManagementGuide.kt`,
  `res/xml/preferences_screen_advanced.xml`, `res/values/strings.xml` (English only).
- Compile gate: shared `build-gate.ps1`, all three flavor compile tasks (see final log).
