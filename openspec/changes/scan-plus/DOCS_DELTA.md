# Docs delta — scan-plus

Apply these edits in a separate docs pass. No new ADR is required: the change extends existing
scan/indexing and wizard flows; the audio-only track selection is a playback policy detail.

## docs/FEATURES.md

Replace the **First-run setup wizard** bullet (section 4, line 65) with:

> - **First-run setup wizard** — A Compose `SetupWizardActivity` is shown once after the permission screen on a new installation (upgrades never see it automatically). It offers a welcome step, a folder step that edits the existing whitelist/blacklist tables and the `start_directory` main music folder with a Compose storage browser plus short folder tips, a skippable Storage access step that persists SAF tree URIs for SD cards/USB drives (grant/remove, stored in `saf_volume_uris`, validated against Android's persisted permissions), a scanning step with the optional auto-rescan switch, and a finish step with a library rescan and a storage-access summary. Skip leaves the folder lists untouched; SAF grants made in the step are kept. It is re-openable from Settings > Library > Setup wizard.

Replace the **Library rescan** bullet (section 4, line 66) with:

> - **Library rescan** — Rescan library asks `MediaScannerConnection` to refresh the chosen folders (the whitelist when non-empty, otherwise the mounted storage roots, always including the main music folder). It is available from the wizard and from Settings > Library, serializes concurrent scans, has a 120 s completion guard and records the last scan time. When the optional auto-rescan switch is on, a process-scoped, 2.5 s-debounced receiver schedules the same rescan for `ACTION_MEDIA_MOUNTED`, `ACTION_MEDIA_UNMOUNTED`, `ACTION_MEDIA_EJECT`, `ACTION_MEDIA_REMOVED` and `ACTION_MEDIA_BAD_REMOVAL`; it is permission-guarded and off by default. A separate opt-in **Scan on app start** setting schedules the same rescan 5 s after process start, skips it when a scan ran in the last 15 minutes, and shares the mount debounce.

Replace the **Supplementary extra-format indexing** bullet (section 4, line 85) with:

> - **Supplementary extra-format indexing** — Opt-in "Index extra audio formats" library setting (default off). Scans the whitelist folders (or MediaStore song folders plus the public Music folder) for `.aif/.aiff/.aifc/.dsf/.dff` files MediaStore does not index, reads tags/duration with TagLib (header fallback for DSD/AIFF), applies the library duration range and blacklist, and caches results in `filesDir/extra_formats/library.json`. Cached songs appear in song lists/search, play from `file://` URIs, and survive queue/favorite/history round trips through stable negative ids. The cache is refreshed on a manual rescan, when a switch is toggled, or after six hours at startup. APE/WMA are excluded while the bundled FFmpeg cannot decode them. Two opt-in companions reuse the same cache: **Full file scan** walks the included folders (all mounted volumes when none are included) for common audio extensions MediaStore missed, and **Scan videos as audio** queries `MediaStore.Video` inside the included folders, applies the duration/blacklist filters and exposes each video as a song whose audio track plays; Android 13+ requests `READ_MEDIA_VIDEO` when the switch is enabled. All three toggles feed `supplementaryLibraryScanEnabled`, which opens the existing merge path; video tracks are disabled in the player, so no video frames are decoded.

## docs/MISSING_FEATURES.md

Replace section 6 lines 46–48 with:

> - **Welcome/setup wizard** — implemented: folder include/exclude, main music folder, rescan, a skippable SAF per-volume Storage access step (persisted tree URIs) and in-wizard tips.
> - **Scan options** — video files can be scanned as audio (opt-in) and a Full file scan option covers audio files MediaStore missed. Hidden-folder and `.nomedia` overrides are still not offered because the MediaStore-based scanner cannot override Android's media index (documented in the wizard).
> - **Rescan controls** — force rescan, scan on app start, auto rescan on media mount and unmount are implemented. A Musicolet-vs-system scanner choice is not offered; the opt-in Full file scan covers the practical gap on top of the system scanner.

## docs/CODE_MAP.md

Update the `data/local/LibraryRescan.kt` entry:

> - Responsibilities: ... debounced background variant, opt-in `scheduleOnStartIfNeeded` (5 s startup delay, 15 min freshness, shares the mount debounce), permission check, 120 s guard and `last_library_scan_time` recording.
> - Consumed by: `SetupWizardViewModel`, library preferences, `MediaMountRescanReceiver`, `App`.

Update the `data/local/MediaMountRescanReceiver.kt` entry:

> - Purpose: Trigger the library rescan when a storage volume mounts or unmounts.
> - Responsibilities: Filter `ACTION_MEDIA_MOUNTED`, `ACTION_MEDIA_UNMOUNTED`, `ACTION_MEDIA_EJECT`, `ACTION_MEDIA_REMOVED` and `ACTION_MEDIA_BAD_REMOVAL`, require the auto-rescan preference and audio-read permission, hand off to `LibraryRescan.scheduleDebounced`.

Update the `data/local/extra/ExtraFormatScanner.kt` entry:

> - Purpose: Find supplementary audio MediaStore does not index: AIFF/DSF/DFF, common audio files missed by MediaStore (Full file scan) and MediaStore videos exposed as audio.
> - Responsibilities: Scan allowed folders, six-hour freshness, blacklist/duration filters, video query with `READ_MEDIA_VIDEO`, ghost filtering and cache refresh.
> - Dependencies: `ExtraFormatFileProbe`, `MetadataReader`, `ExtraFormatSupport`, `StorageUtil`, IO dispatcher.
> - Notes: All scan modes are off by default; APE/WMA are excluded while unplayable; video files only contribute their audio track.

Add:

> - `data/local/SafVolumeAccess.kt` — Persisted SAF storage-tree access for the setup wizard.
>   - **Purpose:** Keep SD card/USB tree grants across restarts.
>   - **Responsibilities:** Add a tree (`takePersistableUriPermission`, read+write with read fallback), list stored trees validated against Android's persisted permissions (pruning revoked entries), resolve a display name via `DocumentFile`/`DocumentsContract`, and release the grant on removal.
>   - **Inputs:** Context, tree `Uri`.
>   - **Outputs:** `SafVolume` list, preference writes to `saf_volume_uris`, released permissions.
>   - **Dependencies:** Preferences, `DocumentFile`, `DocumentsContract`.
>   - **Consumed by:** `SetupWizardViewModel`.
>   - **Related files:** `SetupWizardScreen.kt`, `extensions/files/SAFExt.kt`.
>   - **Notes:** `@WorkerThread`; the system permission list is authoritative.

> - `playback/renderer/AudioOnlyTrackSelector.kt` — Audio-only `DefaultTrackSelector`.
>   - **Purpose:** Never select video tracks so video containers scanned as audio only decode audio.
>   - **Responsibilities:** Build a `DefaultTrackSelector` with `C.TRACK_TYPE_VIDEO` disabled.
>   - **Inputs:** Context.
>   - **Outputs:** Configured `DefaultTrackSelector`.
>   - **Dependencies:** Media3 track selection.
>   - **Consumed by:** `PlaybackService`, `CrossfadePlayer`.
>   - **Related files:** `SsilencceRenderersFactory.kt`.
>   - **Notes:** The app has no video surface.

Update the `ui/screen/setup/SetupWizardScreen.kt` entry responsibilities to include "Storage access step (SAF tree picker, granted list, remove), folder/storage tips and storage summary".

Update the `ui/screen/setup/SetupWizardViewModel.kt` entry dependencies/responsibilities to include `SafVolumeAccess` and add/remove of SAF volumes (immediately persisted, independent of Finish).

Update the `util/Preferences.kt` entry to list the new keys `scan_on_start`, `scan_videos_as_audio`, `full_file_scan`, `saf_volume_uris`, `last_library_scan_time` and the computed `supplementaryLibraryScanEnabled`.

Update the `data/local/repository/SongRepository.kt` entry: the supplementary merge gate is `supplementaryLibraryScanEnabled` (extra formats, full-file scan or videos).

## AGENTS.md

In the condensed Repository Code Map, update:

- `data/local/` bullet: `LibraryRescan` (chosen-folder rescan, opt-in startup scan with freshness guard) and `MediaMountRescanReceiver` (mount/unmount/eject/removal, process-scoped, debounced).
- `data/local/extra/` bullet: scanner now also supports Full file scan and MediaStore video-as-audio.
- `ui/screen/setup/` bullet: wizard includes the Storage access SAF step and tips.
- `playback/renderer/` bullet: add `AudioOnlyTrackSelector` (video tracks disabled).

## docs/agents/domain.md

No change (no new ADR; count unchanged).

## Decisions

- **Scan-on-start freshness**: 5 s startup delay, skipped when any scan ran within the last 15 minutes. This keeps quick process restarts from rescanning repeatedly while still refreshing at most once per 15 minutes.
- **Unmount reuses the mount switch**: `auto_rescan_on_media_mount` now covers mount and removal instead of adding a second switch. Default remains off and behavior with the switch off is unchanged. The preference key kept its name for upgrade compatibility; only the user-facing title/summary says "storage changes".
- **Video scanning permission**: `READ_MEDIA_VIDEO` is requested only when the user enables the video switch (Android 13+); pre-13 relies on the existing storage permission. A denied request leaves the switch off and shows a toast. If the permission is revoked later, the next scan simply drops cached video entries.
- **Video entries use the existing supplementary path**: they get negative ids and `file://` URIs like extra formats, so they participate in the existing song/search merge and queue/favorite/history round trips. They are not merged into album/artist/genre aggregates, matching the existing extra-format behavior.
- **Audio-only playback**: both the main and crossfade ExoPlayers disable `C.TRACK_TYPE_VIDEO`. The app has no video surface, so this is safe for all content and prevents video decoding when a video file is scanned as audio.
- **Full file scan scope**: extra formats remain controlled by their own switch; Full file scan only adds common audio extensions (mp3/mp2/flac/m4a/m4b/aac/ogg/oga/opus/wav/wave/mka/ac3/eac3/dts/amr) missed by MediaStore. With no included folders it walks the mounted volumes instead of only known song folders.
- **Scanner choice (Musicolet vs System)**: the full Musicolet-style scanner is not implemented. The cheap "Full file scan" option on top of the existing indexer is provided instead, per the brief's fallback.
- **SAF grants persist immediately**: adding/removing a tree in the wizard writes preferences and takes/releases the persisted permission right away, so the earlier Skip/cancel behavior (leave folder lists untouched) still applies to folders but not to an explicit storage grant.
