# Docs delta: headset-plus

The docs agent applies these to the project docs. Do not regenerate whole files.

## docs/FEATURES.md

§1 Playback & Audio, replace the `**Headset button mapping**` bullet with:

- **Headset button mapping** — Playback → Headphones opens a Compose dialog for single, double,
  triple and long-press actions from a transport-only set (Play/Pause, Next, Previous, Seek
  forward, Seek backward, Nothing), an optional 4+ Seek forward action, a 250–600 ms delay and a
  dedicated Next/Previous mode (skip tracks, always seek by the Rewind/Fast-forward amounts, or
  seek only when the Fast-forward/Rewind long-audio rule allows it). Defaults preserve single
  Play/Pause, double Next, triple Previous, long Play/Pause, 4+ off, 300 ms and track skipping.
  The same dialog owns the output-device filter entry: mapping and resume-on-connect apply to all
  devices by default, or only to the selected wired/USB category and individual Bluetooth devices
  (opaque, hashed keys; saved devices stay selectable while disconnected). Long press and mapping
  depend on the headset/Android/AVRCP stack; the dialog documents the limitation.

Then, in the same section, replace the `**Audio device integration**` bullet with:

- **Audio device integration** (`AudioOutputObserver`) — Resume on headphone/Bluetooth connect,
  pause on disconnect, resume-only-if-paused-by-disconnect, unwanted-autoplay guard (standard and
  strict), pause at zero volume with resume at any non-zero step, don't-start-when-muted, system
  media output switcher (incl. MIUI/Samsung OEM intents), Xiaomi Mi Play detection and bit-perfect
  state. The optional output-device filter scopes resume-on-connect to the selected devices; pause
  on disconnect remains global.

## docs/MISSING_FEATURES.md

Part 1 §1 — remove the bullet that starts with `**Previous-button behavior**` (its remaining gap,
the dedicated Next/Previous override, is implemented).

Part 1 §13 — replace the bullet under `## 13. Headset, Bluetooth & USB` with:

- No remaining feature gaps: configurable single/double/triple/long-press mapping, optional 4+
  Seek forward, 250–600 ms delay, the OEM/AVRCP disclaimer, the dedicated Next/Previous
  FF/Rewind override (always or long-audio-only) and output-device filtering for the headset
  mapping and resume-on-connect are implemented.

Part 2 §3 — in the `ssilencce:` paragraph, append after
`an unwanted-autoplay guard (5-second connect window or strict background blocking).`:
` The headset mapping and resume-on-connect can additionally be scoped to selected wired, USB and
Bluetooth output devices; default is all devices.`

Part 2 §4 — replace the final clause `the remaining gap is dedicated Next/Previous override to
FF/Rewind.` with `and an optional dedicated Next/Previous override to FF/Rewind (always, or only
when the long-audio rule allows seeking).`

## docs/CODE_MAP.md

Add:

- `core/model/action/HeadsetNextPreviousMode.kt` — Purpose: dedicated Next/Previous behavior enum.
  Responsibilities: `SkipTracks`, `Seek`, `SeekLongAudioOnly`; the last reuses the
  fast-forward/rewind availability rule. Inputs: none (pure enum). Outputs: persisted names read by
  `PlaybackService`. Dependencies: none. Consumed by: `Preferences`, `PlaybackService`,
  `HeadsetButtonMappingDialog`. Related: `HeadsetButtonAction.kt`, `PlaybackService.kt`,
  `util/Preferences.kt`.
- `core/model/audiodevice/OutputDeviceFilter.kt` — Purpose: pure allow-list policy for
  output-device scoped behavior. Responsibilities: build `type:`/`device:` tokens, match an
  `AudioDevice` by broad type or opaque device key, count user-visible selections and expose a short
  opaque suffix for saved devices. Inputs: token set + `AudioDevice`. Outputs: matching/count
  results. Dependencies: `AudioDevice`, `AudioDeviceType`, `AudioDeviceKeyPolicy`. Consumed by:
  `Preferences.isOutputDeviceAllowed`, `HeadsetDeviceFilterDialog`,
  `PreferencesScreenFragment`. Related: `AudioDeviceKeyPolicy.kt`, `PlaybackService.kt`.
  Notes: empty tokens = all devices; no raw address/name is persisted.
- `core/audio/OutputDeviceCatalog.kt` — Purpose: read-only snapshot of Android output devices for
  routing policies. Responsibilities: list outputs from `AudioManager`, pick the current route by
  `AudioDeviceType` declaration order (Bluetooth > USB > wired > HDMI/Aux > speaker), build opaque
  keys from address or product name for product types, and build Bluetooth A2DP/wired descriptors
  for connection broadcasts. Inputs: `Context`/broadcast identity strings. Outputs: `AudioDevice`
  descriptors. Dependencies: `AudioManager`, `AudioDeviceInfo`, `AudioDeviceKeyPolicy`.
  Consumed by: `PlaybackService`, `HeadsetDeviceFilterDialog`. Related:
  `AudioOutputObserver.kt`, `AudioDeviceType.kt`. Notes: used instead of the MediaRouter for
  filtering because the router can keep reporting the built-in speaker while a wired headset is
  active.
- `ui/component/preferences/dialog/HeadsetDeviceFilterDialog.kt` — Purpose: Playback → Headphones
  output-device filter dialog. Responsibilities: apply-only-to-selected switch (default off),
  wired and USB category rows, connected Bluetooth rows by advertised name, saved disconnected
  Bluetooth rows with opaque suffix, no-device/empty-selection hints, Reset and Close; persists
  immediately. Inputs: `Preferences` filter tokens, `OutputDeviceCatalog`, `OutputDeviceFilter`.
  Outputs: persisted filter flag/token set. Dependencies: Compose Material 3, `SsilencceTheme`.
  Consumed by: `PreferencesScreenFragment` (`HEADSET_DEVICE_FILTER`). Related:
  `HeadsetButtonMappingDialog.kt`, `util/Preferences.kt`, `res/values/strings.xml`.

Update:

- `playback/PlaybackService.kt` — add to Responsibilities/Notes: dedicated MEDIA_NEXT/PREVIOUS
  interception (`HeadsetNextPreviousMode`; seek uses the existing configured increments and the
  long-audio rule, held repeats are consumed), `isHeadsetMappingAllowed()` gating of the counted
  gesture path and the Next/Previous override by `OutputDeviceCatalog.currentOutputDevice`, and
  `handleRouteConnected`/`bluetoothOutputDevice` gating wired/A2DP resume-on-connect by
  `Preferences.isOutputDeviceAllowed` while still updating `ResumeAutoplayPolicy` for every route.
  Add `OutputDeviceCatalog`, `HeadsetNextPreviousMode`, `AudioDevice`/`AudioDeviceType` to
  Dependencies/Related files.
- `ui/component/preferences/dialog/HeadsetButtonMappingDialog.kt` — add the dedicated
  Next/Previous mode section (three radio rows with a long-audio note) and reset coverage to
  Responsibilities/Inputs/Outputs/Notes.
- `util/Preferences.kt` — add headset Next/Previous mode, filter-enabled flag and string-set
  tokens, `isOutputDeviceAllowed` (disabled/empty = all, null descriptor = legacy apply) and
  `resetHeadsetDeviceFilter`; mention `OutputDeviceFilter`, `AudioDevice` and the new keys in
  Responsibilities/Inputs/Dependencies/Notes.
- `ui/screen/settings/PreferencesScreenFragment.kt` — route `HEADSET_DEVICE_FILTER` to
  `HeadsetDeviceFilterDialog`, refresh its summary from `OutputDeviceFilter.selectionCount`, and
  include the filter keys in the headset change handling.
- `ui/screen/settings/SettingsVisibilityPolicy.kt` — add `HEADSET_DEVICE_FILTER` next to
  `HEADSET_BUTTON_MAPPING` in the unimportant key set.
- `core/appwidgets/WidgetExtension.kt` — `playbackAction` now routes MEDIA_NEXT/MEDIA_PREVIOUS to
  the new `PlaybackService.ACTION_NEXT`/`ACTION_PREVIOUS` start-service actions so widget
  transport always skips tracks and is not affected by the dedicated headset Next/Previous seek
  override; play/pause keeps the media-button intent.
- `res/xml/preferences_screen_playback.xml` — new `headset_device_filter` row after
  `headset_button_mapping` (shown by `PreferencesScreenFragment`).

## AGENTS.md

Replace the condensed code-map lines:

- `core/audio/` → `` `core/audio/` — `AudioOutputObserver` (audio device/volume/mute/bit-perfect
  flows), `OutputDeviceCatalog` (current/available output snapshot with opaque device keys),
  `AutoEqTxtParser`. ``
- `playback/PlaybackService.kt` → append `, dedicated Next/Previous seek override and output-device
  scoped headset mapping/resume-on-connect`.
- `ui/component/preferences/` → append `device filter` to the Compose preference dialog list.
- `util/Preferences.kt` → append `headset Next/Previous mode and output-device filter` to the
  parenthesized settings list.

## docs/agents/domain.md

No change: no new ADR. This feature persists an opt-in filter using the existing opaque device-key
policy (`core/model/audiodevice/AudioDeviceKeyPolicy.kt`) and the existing SharedPreferences and
connect-policy architecture (ADR-009, ADR-057); no schema, permission, service or dependency
change.

## Decisions

- Filter is opt-in with an explicit enable switch plus a token set. Disabled or an empty token set
  means all devices (legacy behavior), so existing installs are unaffected and clearing every row
  cannot silently disable the headset.
- Tokens are `type:<AudioDeviceType>` for wired/USB categories and `device:<opaque key>` for
  individual Bluetooth devices. No raw Bluetooth address or product name is persisted or shown;
  disconnected selections display a short opaque suffix.
- The current output is resolved from `AudioManager.getDevices` using the existing
  `AudioDeviceType` declaration order as routing priority. The MediaRouter route was rejected
  because it can keep reporting the built-in speaker while a wired headset is active.
- Auto-resume gating applies to resume-on-connect only. Pause-on-disconnect stays global, matching
  the brief and avoiding a paused queue when any output leaves.
- An unresolvable output descriptor falls back to the legacy "apply" behavior; a resolvable but
  unselected device does not. When a Bluetooth broadcast and the audio stack expose different
  identities (address vs advertised name because `BLUETOOTH_CONNECT` timing), the service accepts
  any descriptor for the same device that matches the saved selection before giving up.
- Dedicated Next/Previous override acts on the first ACTION_DOWN and consumes repeat events
  without seeking again, so one AVRCP press cannot overshoot the configured amount.
- App widgets keep skip semantics: their Next/Previous actions now use dedicated start-service
  actions instead of ACTION_MEDIA_BUTTON intents, since those intents travel through the same
  media-button callback as AVRCP hardware keys.
- BLE/LE Audio outputs stay outside this filter because `AudioDeviceType` only models Bluetooth
  A2DP; the existing A2DP broadcast receiver and the device catalog do not classify LE devices as
  Bluetooth headsets. They keep the legacy behavior when filtering is off and are not selectable
  when it is on.

## Lint fix (fixer-lint-4)

- `PlaybackService.bluetoothOutputDevice` now reads `BluetoothDevice.address`/`name` only when
  `BLUETOOTH_CONNECT` is granted on API 31+ (older releases keep the legacy `BLUETOOTH`
  behavior) and catches a revocation-race `SecurityException`, so resume-on-connect falls back to
  the audio-stack identity instead of crashing when the permission is missing. No behavior change
  when the permission is granted; defaults stay off.
