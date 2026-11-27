# Scan options: start-up scan, unmount rescan, video-as-audio, SAF wizard step

## Why

Musicolet exposes several scan controls that ssilencce still lacks: scanning on app start,
reacting to media removal, indexing videos as audio, and granting per-volume SAF access
during the setup wizard. The library is MediaStore-based, so these features must reuse the
existing rescan and supplementary-index paths instead of introducing a second scanner.

## What Changes

- New opt-in **Scan on app start**: a debounced, background `LibraryRescan` triggered shortly
  after process start, guarded by the audio permission and a minimum interval between scans.
- `MediaMountRescanReceiver` also handles unmount/eject/removal broadcasts, reusing the
  existing auto-rescan switch and debounce.
- New opt-in **Scan videos as audio**: queries `MediaStore.Video` for files inside the
  included folders and adds them to the supplementary extra-format cache so they appear as
  songs (audio track only). Requests `READ_MEDIA_VIDEO` when enabled on Android 13+.
- New opt-in **Full file scan**: walks the included folders for common audio extensions that
  MediaStore missed, on top of the existing extra-format walk.
- Setup wizard gains a skippable **Storage access** step that persists SAF tree URIs for SD
  cards/USB drives and shows short storage tips; the finish summary reports the grant count.
- Playback disables video track selection so video containers never decode video frames.
