# DOCS_DELTA — song-video-v2-fw12d

## docs/FEATURES.md — update the "Song videos and GIFs" bullet (Now Playing section)

Replace the display-mode/lifecycle portion with these points (keep the existing intro and
GIF/player facts):

- **Per-song video settings** — `files/song_media/song_video_config.json` stores, per song id,
  Show video/Show cover (default show video), an optional per-song display-mode override
  (Follow global / Fullscreen background / In cover), and separate crop/scale transforms for
  In cover and Fullscreen background (`scale` 1x–4x and normalized center offsets `-1..1`).
  The file is written on IO, cached in memory after an app-start IO warm-up and included in the
  Song videos backup entry as `songVideos/song_video_config.json` (restore merges valid entries;
  importing a new clip or removing a clip resets that song's settings).
- **Adjust video editor** — Selecting **Fullscreen background** (global Settings list, the Now
  Playing global display toggle, or the per-song display cycle) opens a full-screen Compose
  editor for the current song when it has a visible clip; the Now Playing overflow and song
  overflow add **Adjust video** for the current effective mode. The preview uses the Now Playing
  panel aspect ratio for Fullscreen background and the cover bounds for In cover; pinch zooms
  1x–4x, drag pans within the covered bounds, double-tap resets (plus a Reset button), Done
  persists the transform for that song/mode and Cancel discards it. Transforms are applied only
  through `SongVideoView`'s TextureView/GIF matrix (never by resizing the view).
- **Show cover without deleting the clip** — The Now Playing overflow and song overflow
  (including search/file/folder/tags song menus) expose **Show cover** / **Show video** for a
  song with a clip; it keeps the stored file and only hides the video presentation for that song.
  The Settings **Song videos** master switch and global display-mode default remain.
- **Lyrics over fullscreen video** — In Fullscreen background mode the clip keeps playing behind
  inline lyrics and the fullscreen lyrics overlay; lyrics surfaces are transparent over a
  semi-opaque dark scrim (black alpha 0.84–0.94; WCAG AA for active white lines and muted 62%
  lines). Legacy inline lyrics switch to white over the dark scrim while fullscreen video is
  active. In cover mode the existing rule stays: the clip is released while inline/fullscreen
  lyrics cover it. Fullscreen clips are still released when the panel collapses, the screen turns
  off or the app is hidden.
- **Full-resolution clip quality** — Import copies the picked bytes unchanged (no transcode,
  downscale or re-encode; 50 MiB cap stays and oversized/unsupported picks are rejected).
  `VideoOnlyTrackSelector` selects the largest-resolution video track (then frame rate, then
  bitrate) with no video-size/frame-rate/bitrate/viewport constraints and tunneling off; the
  TextureView Surface buffer is set to the decoded frame size; the view is scaled only by the
  filtered transform matrix (live TextureView, no snapshot or RGB_565); GIFs decode at full
  source size (`ImageDecoder` without target size) and scale through the image matrix (legacy
  `Movie` uses a filtered Paint). On-device quality measurement used a temporary probe build
  that was removed before completion; production source has no clip geometry logging.

Also update the Backup/restore bullet: Song videos entry includes
`songVideos/song_video_config.json` alongside `songVideos/<songId>.<ext>`; clip entries still
validate name/magic bytes and single media >20 MiB stays skipped.

## docs/CODE_MAP.md — add entries

- `core/model/video/SongVideoTransform.kt` — Per-song clip transform/config model and crop math.
  - **Purpose:** Serialize per-song Show video, display override and per-mode transforms, and
    share center-crop/pan-range math between the view and the crop editor.
  - **Responsibilities:** `SongVideoTransform` sanitize/clamp (1..4x, -1..1), `SongVideoConfig`
    defaults/sanitize/effective mode/transform lookup, `centerCropAxisScales`, `maxPanPx`.
  - **Consumed by:** `SongVideoStore`, `SongVideoView`, `SongVideoCropScreen`, `ImageFragment`,
    `CoverPagerFragment`, `AuroraPlayerScreen`, `InlineLyrics*`, `AbsPlayerFragment`.
- `ui/screen/player/video/SongVideoCropActivity.kt` — Crop editor host.
  - **Purpose:** Full-screen Compose activity launched with song id, display mode and target
    aspect; persists the transform on Done through `SongVideoStore`.
  - **Consumed by:** `SongVideoActions`, `AndroidManifest.xml` (`Theme.Ssilencce.Dialog.Fullscreen`).
- `ui/screen/player/video/SongVideoCropScreen.kt` — Compose crop/scale picker.
  - **Purpose:** Live `SongVideoView` preview at the target aspect with pinch (1x–4x), pan,
    double-tap reset, Reset/Cancel/Done bars and zoom label.
  - **Dependencies:** `SongVideoView`, `SongVideoTransform` math, string resources.
- `util/BackupHelper.kt` / `data/local/video/SongVideoStore.kt` — Song videos backup includes
  `songVideos/song_video_config.json`; restore handles config entries (bounded read, merge,
  sanitize) and clip entries; config is cached synchronously for UI reads and warmed up on IO in
  `App`.
- `playback/renderer/VideoOnlyTrackSelector.kt` — now creates `DefaultTrackSelector` with a
  `MaxResolutionVideoTrackSelectionFactory` fixed-selection factory (largest area/fps/bitrate),
  clears video-size/viewport constraints and disables tunneling.
- `ui/component/views/SongVideoView.kt` — now owns the ExoPlayer `Surface` from the TextureView
  `SurfaceTexture`, sets the Surface buffer to decoded size, applies `SongVideoTransform` via
  the TextureView/GIF matrices, exposes `setVideoAspectListener`, and decodes GIFs at full source
  size with matrix-based scaling/filtering (no geometry logging probes remain).
- `ui/screen/player/video/SongVideoActions.kt` — adds `prepareSongMenu`, `toggleVisibility`
  (`Show cover`/`Show video`), `adjust`, `cycleSongDisplayMode` (Follow global → Fullscreen
  background with editor → In cover), and `openAdjustForActivity` for Settings.
- `ui/component/base/AbsPlayerFragment.kt` — observes `SongVideoStore.revision`, manages
  visibility/titles for Show cover/video, Adjust video and the per-song display cycle; opening
  global Fullscreen from the menu launches the crop editor when the current song is fullscreen
  active; exposes current cover size for the editor aspect.
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` — reads per-song config/showVideo/override,
  keeps the scrim/backdrop active while lyrics show over fullscreen video, and adds the per-song
  Show cover/video, Adjust video and display-cycle overflow items.
- `ui/screen/player/aurora/AuroraSongVideoScrim.kt` — adds the `lyrics` stronger full-panel
  black gradient (0.84/0.88/0.94) for inline lyrics over fullscreen video.
- `ui/screen/lyrics/InlineLyricsFullscreen.kt` — fullscreen lyrics surface switches to a
  semi-transparent black scrim (0.84–0.94) when fullscreen video is active instead of the opaque
  cover backdrop.
- `ui/screen/lyrics/InlineLyrics.kt` — `CoverLyricsScreen` forces white lyrics/62% inactive alpha
  when fullscreen video is active so legacy themes stay readable over the dark video scrim.
- `ui/screen/player/video/SongVideoBackgroundHost.kt` — `show(file, transform)`, `setLyricsMode`
  (dark black scrim for legacy inline lyrics over video; surface-tinted otherwise).
- `ui/screen/player/cover/CoverPagerFragment.kt` — per-song effective mode/visibility; lyrics
  suppress the clip only when fullscreen video is not active; passes fullscreen transform to the
  host and exposes `currentCoverSize`.
- `ui/screen/player/cover/page/ImageFragment.kt` — In cover/Fullscreen checks use per-song
  effective mode + Show video; applies the In cover transform; exposes `coverViewSize`.
- `ui/screen/settings/PreferencesScreenFragment.kt` — Appearance displays `song_video_display_mode`
  change listener that opens the crop editor when switching to Fullscreen background with a
  visible current clip.
- `core/model/menu/MenuCustomizationGroup.kt`, `ui/adapters/song/SongAdapter.kt`,
  `ui/screen/tags/TagsFragment.kt`, `ui/adapters/SearchAdapter.kt`, `ui/adapters/FileAdapter.kt`,
  `ui/component/menu/MenuItemClickExt.kt`, `res/menu/menu_now_playing.xml`,
  `res/menu/menu_item_song.xml`, `res/values/strings.xml`, `AndroidManifest.xml` — new
  visibility/adjust menu items, menu catalog keys, English strings, crop activity registration.
- `util/BackupHelper.kt` — Song videos zip items add `songVideos/song_video_config.json`
  (`fileContent`, not a media-cap entry).
- `App.kt` — starts `SongVideoStore.warmUp(this)` on the IO application scope.

## docs/MISSING_FEATURES.md

No change (no listed missing feature was implemented or removed).

## docs/agents/domain.md

No change (no new ADR; ADR count stays 86/ADR-001..086).

## AGENTS.md

Update the `core/model/video` code-map fragment to mention `SongVideoTransform`,
`SongVideoConfig` and `maxPanPx`; update the `ui/component/views/` bullet for the decoded-size
Surface buffer, full-size GIF decode and filtered transform matrix (no clip geometry logging);
update the player/video bullet with `SongVideoCropActivity`/`SongVideoCropScreen`,
per-song Show video/display override and lyrics-over-fullscreen-video behavior; update the
preferences/backup bullet for `songVideos/song_video_config.json`; add
`VideoOnlyTrackSelector` max-resolution selection note.

## Decisions

- Per-song `displayMode` is an optional override (null = follow global); the existing Now Playing
  `action_song_video_display` remains the global display-mode toggle and the Settings Appearance
  list remains the global default. A new per-song cycle menu item selects Fullscreen background
  (opens the editor), In cover, or Follow global; the global display toggle and Settings
  selection open the editor for the current song when it is fullscreen-active and has a clip.
- Editor target aspect: In cover uses the current cover view bounds (fallback 1:1 when launched
  outside Now Playing); Fullscreen background uses the player fragment view bounds (fallback
  player container/display metrics). Pan offsets are normalized to the maximum pan range at the
  current scale so they survive rotation/view-size changes and match between preview and host.
- Importing a new clip or removing a clip resets that song's `song_video_config` entry (fresh
  default show video + identity transforms). Restoring backup config merges valid entries over
  existing ones; malformed/oversized config entries are rejected.
- Legacy inline lyrics over fullscreen video switch to white text/62% inactive alpha over the
  dark scrim for consistent WCAG AA readability; the normal theme color remains when no
  fullscreen video is behind lyrics.
- Quality measurement was completed on silent ssilencce-mcp with the 1920x1080 fixture using a
  temporary probe DebugApk (x86_64 APK 71,466,487 B SHA256
  `D6382F54A5BB4013172BAF21BB26F1B0895F807A02C36EBDCE5051C61CA5DDBD`, installed `-r` only):
  In cover decoded `1920x1080`, surface buffer `1920x1080`, view `466x466` (matrix-only scale
  1.7778/1.0; saved scale 2.0 matrix 3.5556/2.0 view unchanged); Fullscreen decoded
  `1920x1080`, surface buffer `1920x1080`, view `540x1200` (base 3.9506/1.0; saved scale 1.5
  matrix 5.9259/1.5 view unchanged); crop editor preview 406x902 Fullscreen / 498x498 In cover;
  GIF decoded `gif 1920x1080`; stored clips byte-identical to fixture hashes; editor
  pinch/pan/double-tap/Done/Cancel, Show cover retention, per-song isolation, lyrics over
  fullscreen video (inline + fullscreen scrim) and release on collapse/screen-off/Home verified.
  Probe code was removed from source; final source is ktlint-clean and three-flavor compile gate
  green. Full report: `openspec/changes/song-video-v2-fw12d/QA_REPORT.md`; evidence under
  `runtime/verify/results/run12-fw12d/video-v2/evidence/`.
- Baseline/data preservation: captured complete baseline before mutation, removed fixtures,
  restored exact baseline raw tar (1,250,304 B SHA256
  `f5a97c3ff9525abcd32f45ec5d2c76f7c73f3e4485f2f1ce919108f296255d6b`, logical DB SHA256
  `4405379f7c9b9ccdf6504f293ea8f06c35233847f478f4032f268ab00ecb9dfd`, 58 MediaStore audio rows,
  11 queues/129 items/2 playlists/56 history/52 play counts/220 events, setup complete),
  re-extracted raw baseline after SQLite verification, synced, gracefully stopped emulator
  (actual emulator/qemu exit verified in 20.3 s), wrote `.orchestra/DEVICE_RELEASED`.
- Premeasurement `shared_prefs/playback_state.xml` drift: cover final baseline had 454 B
  (SHA256 `edcbaaa5...`) with an orphan `shuffle_order` (`[2,1,0]`) while `shuffle_state=off`;
  our premeasurement capture after cold boot had 348 B (SHA256 `1e76346a...`) with the same six
  keys/values and no `shuffle_order`. Source `PersistentStorage.restoreState` (lines 325-330)
  deliberately drops orphan `shuffle_order` with a committed edit whenever saved shuffle state
  is Off (and `persistCurrentState` writes null when shuffle is off), so this is an expected
  derived-state rewrite by the app's restore path, not queue/DB data loss: logical DB, named
  queues, playlist/queue order, last index/position/repeat state and all other 28 files are
  identical. The inactive improved shuffle order is gone (re-enabling Shuffle later generates a
  new order); the exact process-start trigger after boot was not captured in logcat. Both XML
  versions are preserved under `runtime/verify/results/run12-fw12d/video-v2/evidence/
  playback_state-cover-final-baseline-454B.xml` and `playback_state-our-baseline-348B.xml`.
- No Room schema change and no new ADR: per-song settings live in `files/song_media` next to the
  clip, extending ADR-080's file-backed clip storage/auxiliary player decision.
