# Documentation delta — playback-interrupt-fw12e

Per fw12e rules this worker did not edit `docs/`, `AGENTS.md` or create an ADR. Apply the
following exact additions/replacements in the docs-sync pass.

## Decisions (chosen defaults / interpretations)

- **"NETWORK for remote" wake mode** is implemented per played media URI: `http`/`https` items
  use `C.WAKE_MODE_NETWORK`; local/content/file items and all other URIs use
  `C.WAKE_MODE_LOCAL`, on the main ExoPlayer (updated on media transitions and restores) and on
  the crossfade secondary player (configured before prepare). Cast remote playback continues to
  run on the receiver; Cast decode-on-device still uses the local players and therefore the same
  URI rule.
- **Battery-restricted** for the one-time prompt means `PowerManagementGuide` sees background
  activity restricted, the app is not battery-optimization exempt, or its standby bucket is
  `RARE`/`RESTRICTED`.
- **Becoming-noisy** matches the historical always-on Media3 behavior but now requires a verified
  actual disconnect of the active external output: the event is ignored when no external output
  was active, when any external output is still connected, or when Bluetooth still reports the
  A2DP profile connected. A2DP/ACL/headset receiver events keep their existing opt-in
  preferences (`pause_on_disconnect`, `pause_on_bluetooth_disconnect`) and share the same
  verification. Grace period is 300 ms (900 ms Bluetooth-related).
- **Mute policy verification** uses fresh `AudioManager` queries after 450 ms when the screen is
  interactive and two confirmations spaced ~1.2 s apart when the screen is off; a blocked play
  request schedules one recheck so a transient mute report cannot strand deferred playback. No
  polling loops.
- **Session recovery intent** is tracked separately from `isPlaying`: active from a play request
  through buffering/seeks/transient audio-focus loss, cleared by real pauses, queue end, idle,
  error or teardown. A restore resume request is retried once if rejected while not muted and
  not waiting for Ask consent.
- No emulator measurements were run because no device lease was granted; see `QA_REPORT.md`.

## `docs/FEATURES.md`

Add after the existing **Background-start resilience** bullet (Section 1. Playback & Audio):

- **Playback diagnostics and interruption resilience** — Settings > Advanced > **Playback
  diagnostics** opens a bounded persisted diagnostic log (last 200 short entries, small file
  under `files/playback_diagnostics.log`, coalesced off-main writes, no per-frame logging) with
  **Copy**, **Share** and **Clear**. Every entry records timestamp, event/source cause, app
  visibility, screen state and active output device type. Logged events include play/pause,
  stopped/idle, queue end/stop-after, each audio-focus change type, becoming-noisy, output device
  changes/disconnects (including ignored flaps), sleep timer, pause-on-zero-volume/prevent-
  playback-when-muted, crossfade aborts, `PlaybackException` code errors, `onTaskRemoved`, service
  teardown, app/service low-memory and `onTrimMemory`, foreground-start denials and a
  `PROCESS_RESTARTED` marker after an abrupt process death while playback was active. Both main
  and crossfade ExoPlayers use `WAKE_MODE_LOCAL` (network URIs use `WAKE_MODE_NETWORK`).
  Becoming-noisy and disconnect broadcasts pause only after a verified actual disconnect of the
  active external output (Bluetooth route flaps/codec renegotiation, unrelated-device
  disconnects and stale output routes are ignored). The mute/zero-volume rules verify with
  fresh queries and require two confirmations with the screen off, ignoring route-change volume
  emissions. Audio-focus transient loss (including repeated transient losses) resumes on gain,
  ducking only lowers volume, and only real permanent loss pauses. Session recovery persists
  playback intent rather than `isPlaying`, so buffering/transient-focus gaps do not lose resume
  and deliberate pauses never auto-resume. When playback dies in the background while
  `PowerManagementGuide` reports battery restriction, the next app open shows a one-time prompt
  whose **Open battery guide** action opens the existing Settings > Battery & background guide
  (`playback_death_battery_prompt_shown` remembers dismissal). ADR-042, ADR-052, ADR-072 and
  ADR-088.

Amend the **Notification lifecycle** bullet:
- Replace “While any in-app content activity is started (the lock-screen overlay is excluded), the
  media notification is not posted and the playback service is not promoted to the foreground;”
  with “While any in-app content activity is started on an interactive screen (the lock-screen
  overlay is excluded), the media notification is not posted and the playback service is not
  promoted to the foreground; when the screen turns off while playback is still wanted, the
  notification is posted and the service is promoted so background playback keeps foreground
  priority, and it is hidden again when the interactive app content is visible;”

## `docs/MISSING_FEATURES.md`

No entries removed or changed (no previously listed missing feature is claimed as implemented
by this run; diagnostics and interruption hardening are new resilience behavior).

## `docs/CODE_MAP.md`

Add new file entries (alphabetical/package placement as appropriate):

- `playback/PlaybackDiagnostics.kt` — Bounded persisted playback-transition diagnostics
  (`object PlaybackDiagnostics`, max 200 lines ≤400 chars in `files/playback_diagnostics.log`,
  single daemon executor with coalesced writes, never written on main). Formats lines as
  `timestamp | event | cause=… | visible=… | screen=… | output=… | detail`; exposes
  `initialize`, `onProcessStarted` (reads/clears active session marker and death marker, records
  `PROCESS_RESTARTED`, arms one-shot background-death flag), `record`, `setSessionActive`,
  `refreshSessionSnapshot`, `recordTeardown`, `readEntries`, `clear`,
  `consumeBackgroundPlaybackDeath`. Uses `AppVisibility`, `PowerManager.isInteractive` and
  `OutputDeviceCatalog.currentOutputDevice` for snapshot fields. Consumed by `App`, PlaybackService,
  AudioFocusController, CrossfadeController and `PlaybackDiagnosticsDialog`.
- `ui/screen/settings/PlaybackDiagnosticsDialog.kt` — `AuroraModalDialogFragment` viewer for the
  diagnostics ring with Copy (ClipboardManager), Share (`ACTION_SEND` chooser) and Clear actions,
  monospace selectable scrollable text, loading/empty states, English strings only; reads/clears
  through `PlaybackDiagnostics` on IO.
- `ui/screen/settings/PlaybackDeathBatteryDialog.kt` — One-time Aurora modal (`RESULT_KEY`,
  `ARG_OPEN_GUIDE`) shown by MainActivity after background playback death under battery
  restriction; confirm navigates to Settings > Battery & background, dismiss marks it handled.

Update existing entries:

- `playback/PlaybackService.kt` — add to responsibilities/notes: own gated becoming-noisy
  receiver (`ACTION_AUDIO_BECOMING_NOISY`) and verified output-disconnect check (grace, active
  external output detection, fresh `OutputDeviceCatalog` query, Bluetooth profile check);
  `BluetoothA2dp`/ACL/headset receivers route through it instead of unconditional
  `pauseForDisconnect`; dynamic screen on/off receiver promotes the foreground notification on
  screen-off even when app content was still started and hides it on interactive app content;
  `shouldSuppressNotification`/progress gate uses `AppVisibility.isAppContentVisible &&
  screenInteractive`; wake mode updated per media item (`WAKE_MODE_NETWORK` for http/https,
  else `WAKE_MODE_LOCAL`, main restored/transitions/switches, crossfade secondary on prepare);
  tracks `playbackIntentActive` and supplies `PersistentStorage.playbackIntentActive`; one-shot
  `ensureSessionRecoveryStarted` retry/check; mute policy delayed verification (450 ms
  interactive, two confirmations ~1.2 s screen-off) and one-shot blocked-play recheck; records
  diagnostics for play/pause causes (controller UI/notification/external, media button key+device,
  audio-focus type, becoming-noisy, output disconnect/flap, sleep timer, mute policies,
  queue/stop-after, crossfade abort, error code, onTaskRemoved, teardown, memory, FGS denial,
  process restart); `onTrimMemory`/`onLowMemory` overrides; `onStartCommand` and promotion failures
  record `FGS_START_DENIED`. Existing foreground timeout/notification policy unchanged.
- `playback/AudioFocusController.kt` — add `onPauseCause` callback and diagnostics records for
  gain/permanent loss/transient loss/duck; preserves `resumeOnGain` across repeated transient
  losses; clears resume arming on granted focus request; marks internal focus pauses around
  Ask/denied/transient paths.
- `playback/PersistentStorage.kt` — `playbackIntentActive` provider used for `wasPlaying` in
  persisted snapshots (falls back to `player.isPlaying`).
- `playback/crossfade/CrossfadeController.kt` — sets secondary wake mode from
  `CrossfadePlayer.wakeModeFor(nextItem)` before prepare; records `CROSSFADE_ABORT` diagnostics.
- `playback/crossfade/CrossfadePlayer.kt` — builder wake mode `C.WAKE_MODE_LOCAL` (was
  `WAKE_MODE_NONE`), adds `internal fun wakeModeFor(mediaItem)` (http/https → `WAKE_MODE_NETWORK`,
  else `WAKE_MODE_LOCAL`).
- `core/audio/AudioOutputObserver.kt` — volume snapshot is updated only on
  `VOLUME_CHANGED_ACTION` (and initial construction); headset-plug/device-added/removed callbacks
  update the audio device only, avoiding transient route-change volume snapshots.
- `ui/screen/MainActivity.kt` — registers `PlaybackDeathBatteryDialog` result listener,
  `maybeShowPlaybackDeathBatteryPrompt` in onCreate/onResume (consumes one-shot death, checks
  battery-restriction helper/one-time pref, shows dialog), `openBatteryGuideFromSettings`
  navigates to `nav_settings` with `SettingsFragment.ARG_OPEN_BATTERY_GUIDE`.
- `ui/screen/settings/SettingsFragment.kt` — handles `ARG_OPEN_BATTERY_GUIDE` argument by posting
  child navigation to `action_to_batteryPreferences`.
- `ui/screen/settings/PreferencesScreenFragment.kt` — `AdvancedPreferencesFragment` wires
  `playback_diagnostics` preference click to `PlaybackDiagnosticsDialog`.
- `util/Preferences.kt` — adds `PLAYBACK_DIAGNOSTICS` key and
  `playbackDeathBatteryPromptShown` / `PLAYBACK_DEATH_BATTERY_PROMPT_SHOWN`.
- `util/oem/PowerManagementGuide.kt` — adds `isPlaybackBatteryRestricted(context)` (background
  restriction || not ignoring battery optimizations || standby bucket rare/restricted).
- `App.kt` — calls `PlaybackDiagnostics.onProcessStarted(this)` in `onCreate`; records
  `APP_ON_TRIM_MEMORY`/`APP_ON_LOW_MEMORY`.
- `res/xml/preferences_screen_advanced.xml` — new `playback_diagnostics` preference under System.
- `res/values/strings.xml` — English strings for diagnostics and one-time battery prompt.

## `docs/agents/domain.md`

- Change “`docs/architecture/ADR-*.md` - 87 ADRs, ADR-001 through ADR-087” to “...
  88 ADRs, ADR-001 through ADR-088”.
- Append to the ADR summary bullet: “ADR-088 adds bounded persisted playback diagnostics
  (`files/playback_diagnostics.log`, ring of 200, off-main coalesced writes, Settings > Advanced
  viewer with Copy/Share/Clear) and hardens background playback: wake mode local/network on main
  and crossfade players, screen-off foreground notification promotion, verified actual-output-
  disconnect handling for becoming-noisy/Bluetooth/wired events, verified mute/zero-volume policy,
  transient-focus resume preservation, playback-intent session recovery, and a one-time battery-
  restriction prompt after background playback death; it amends ADR-042, ADR-052 and ADR-072.”

## `AGENTS.md`

Additions to the condensed Repository Code Map (keep existing wording, add these terms):

- `playback/PlaybackService.kt` bullet: append “, playback-interruption diagnostics
  (`PlaybackDiagnostics` play/pause/idle/queue-end/focus/noisy/output-disconnect/mute/sleep/
  error/crossfade/task-removed/teardown/memory/FGS-denial hooks), gated becoming-noisy and
  verified output-disconnect handling (no pause on Bluetooth flaps/unrelated devices), screen-off
  foreground notification promotion (interactive-screen visibility gate), per-item LOCAL/NETWORK
  wake mode, playback-intent session recovery, verified mute policy”.
- `playback/` resilience bullet: prepend “`PlaybackDiagnostics` (bounded off-main persisted ring
  buffer + process-restarted marker + one-time background-death flag), `PlaybackDiagnosticsDialog`
  and `PlaybackDeathBatteryDialog`”; mention `AudioFocusController` keeps transient resume intent
  across repeated transient losses and ducking only changes volume; `PersistentStorage` persists
  service playback intent.
- `playback/crossfade/` bullet: mention `WAKE_MODE_LOCAL`/`wakeModeFor` network mode and
  crossfade abort diagnostics.
- `core/audio/` bullet: note `AudioOutputObserver` emits system volume only on actual volume
  broadcasts, not device route callbacks.
- `ui/screen/settings/` bullet: mention Advanced > Playback diagnostics modal with Copy/Share/Clear
  and English strings.
- `util/Preferences.kt` keys list: add `playback_death_battery_prompt_shown` one-time prompt flag.
- `App.kt` entry: mention `PlaybackDiagnostics.onProcessStarted` and memory-pressure records.

## `docs/FEATURES.md` (already above) and ADR text

Create `docs/architecture/ADR-088-playback-interruption-diagnostics-and-resilience.md`:

```md
# ADR-088: Playback Interruption Diagnostics and Resilience

## Status

Accepted (run 12 fw12e). Amends ADR-042 (playback resilience), ADR-052 (dual-player crossfade)
and ADR-072 (notification lifecycle).

## Context

Users on HyperOS/Android 16 report playback pausing or stopping by itself while the screen is off
or the app is in the background, on speaker, wired headset and Bluetooth headphones, with no
reproducible pattern and no persisted record explaining the pause. Several existing paths could
produce a false pause: Media3's unconditional becoming-noisy handler, Bluetooth/wired receiver
callbacks that pause without checking the active output, route-change volume snapshots feeding
the mute policies, `isPlaying`-based session recovery losing intent while buffering or in a
transient focus loss, and foreground notification suppression based only on started activities.

## Decision

- Add `PlaybackDiagnostics`: a bounded in-memory ring (last 200 short entries) persisted off-main
  by one coalescing executor to `files/playback_diagnostics.log`. Each entry records timestamp,
  event/cause source, app visibility, screen state and active output device type. Record
  play/pause/stop/idle/queue-end transitions, all audio-focus changes, becoming-noisy and output
  disconnects (including ignored events), sleep timer, mute/zero-volume decisions, crossfade
  aborts, `PlaybackException` error codes, `onTaskRemoved`, teardown, low-memory/trim events,
  foreground-start denials and a process-restarted marker from an active-session marker. Expose
  Settings > Advanced > Playback diagnostics with Copy, Share and Clear.
- Do not let Media3 handle becoming-noisy directly and never pause on an unverified disconnect:
  verify with a grace period that the active output was an external device and that no external
  output remains (and Bluetooth A2DP is not still connected). Unrelated-device and route-flap
  broadcasts are ignored. A2DP/ACL/headset callbacks keep their existing preference opt-ins and
  share the same verification.
- Update `AudioOutputObserver`'s volume snapshot only on actual volume broadcasts; verify
  pause-on-zero-volume/prevent-playback-when-muted with fresh queries after a delay, requiring
  two confirmations while the screen is off, and recheck a blocked play request once.
- Keep `WAKE_MODE_LOCAL` on main and crossfade ExoPlayers, switching to `WAKE_MODE_NETWORK` for
  `http`/`https` items.
- Keep playback intent separate from `isPlaying` in `PersistentStorage`; preserve resume intent
  across repeated transient focus losses, keep ducking volume-only, pause on real permanent loss,
  and retry/check a session-recovery resume once when rejected outside mute/Ask gates.
- Treat the app content as notification-visible only while the screen is interactive: promote the
  media notification/foreground service on screen-off while playback is wanted, hide it again
  when interactive app content returns, and record foreground-start denials without retrying in
  a loop.
- After an unexpected background playback death, show a one-time prompt to the existing
  `PowerManagementGuide` battery/background screen when the app is battery-restricted
  (background restriction, not optimization-exempt, or rare/restricted standby bucket).

## Consequences

- A reproducible log of background pauses survives service/process restarts; diagnostics cost is
  a small file and rare off-main writes.
- Becoming-noisy/wired/BT disconnect pauses are delayed by the verification grace (300 ms, or
  900 ms for Bluetooth) and only happen for the active external output.
- Mute/zero-volume pause reacts after a short verification delay, more so with screen off.
- Room schema and stack choices are unchanged; this amends playback resilience and notification
  lifecycle behavior only.

## Related

- ADR-042, ADR-052, ADR-072, `openspec/changes/playback-interrupt-fw12e/`.
```
