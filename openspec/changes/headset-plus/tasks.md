# Tasks: Headset plus

## 1. Next/Previous override

- [x] 1.1 Add `HeadsetNextPreviousMode` enum (SkipTracks / Seek / SeekLongAudioOnly).
- [x] 1.2 Add preference key, getter/setter and reset coverage.
- [x] 1.3 Intercept MEDIA_NEXT/MEDIA_PREVIOUS in `PlaybackService.onMediaButtonEvent`, seeking by
      the configured intervals and honoring the existing long-audio rule.
- [x] 1.4 Add the mode picker to the headset mapping dialog.

## 2. Per-device filtering

- [x] 2.1 Add pure `OutputDeviceFilter` tokens and matching.
- [x] 2.2 Add `OutputDeviceCatalog` (current/available outputs from AudioManager, opaque BT/USB keys).
- [x] 2.3 Add filter preferences (enabled + token set, default off) and reset helper.
- [x] 2.4 Gate the headset button mapping on the active output device.
- [x] 2.5 Gate resume-on-connect for wired and Bluetooth devices on the filter.
- [x] 2.6 Add the device filter settings row and Compose dialog.
- [x] 2.7 Keep preference summaries in sync in `PreferencesScreenFragment`.

## 3. Verification

- [x] 3.1 Compile gate passes.
- [x] 3.2 Self-review diff (no debug code, unused imports or unrelated edits).
