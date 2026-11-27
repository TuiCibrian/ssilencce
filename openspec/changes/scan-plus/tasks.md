# Tasks

- [x] Add preferences for scan on start, video-as-audio, full file scan, SAF volumes and last scan time.
- [x] Implement debounced scan-on-start in `LibraryRescan` and call it from `App`.
- [x] Extend `MediaMountRescanReceiver` and its registration to unmount/eject/removal actions.
- [x] Extend `ExtraFormatScanner` with full-file and MediaStore video discovery.
- [x] Open the supplementary merge path when any supplementary scan is enabled.
- [x] Request `READ_MEDIA_VIDEO` when video scanning is enabled; add the manifest permission.
- [x] Add library settings switches and strings for the new scan options.
- [x] Add the setup wizard Storage access step (persisted SAF tree URIs, remove, skippable) and tips.
- [x] Add `SafVolumeAccess` persistence helper.
- [x] Disable video track selection in the main and crossfade players (audio-only playback).
- [x] Compile gate passes; self-review done; docs delta written.
