# ADR-080: Song Videos and the Edits Export Pipeline

## Status

Accepted (run 8, 2026-12). Amended by ADR-087 (run 12 fw12d: per-song
`song_video_config.json` show-video/display override/mode transforms, full-screen Compose crop
editor, fullscreen video behind lyrics and full-resolution source rendering). Related decisions:
ADR-003 (flavors), ADR-011 (Media3 playback engine),
ADR-031 (scoped storage/SAF), ADR-039 (release packaging), ADR-043/ADR-048 (scheduled and
selective backup), ADR-059/ADR-070 (custom extractors and the local FFmpeg decoder), ADR-075
(per-song Now Playing appearance) and ADR-078 (cover shape). The `edits-video` DOCS_DELTA proposed
a separate ADR; the run plan keeps the complete song-video + edit-export pipeline in this ADR-080.
Run 9 later assigns ADR-082 to queue order, so the export pipeline remains here. Run 12 fw12e
moved the fullscreen-video lyrics UI to the light soft-gradient contract (no full-panel
dark scrim; see ADR-087). Run 12 fw12f adds fullscreen-video-only 4 s auto-hiding chrome
(tap-to-reveal; menus/seek/navigation/TalkBack hold; see ADR-087). Run 12 fw12g makes the
inline over-video lyrics one always-identical one-line synced view with the real active line
(blank lines/intro silent), an unclipped shadow, measured free-band/screen-centre placement,
lyric-area tap to Navigation with shared top-right controls (no fullscreen button) and a
safe top inset/top fade below them, a persistent show/hide lyrics button, a persistent
hidden-state bottom-left play/pause button shared with the Navigation bottom bar (title only
when lyrics are off), and plain lyrics as a scrollable block, and removes the separate
fullscreen-video lyrics surface. The fw12g fixer wave adds geometry-based legacy landscape
side-column/bottom-block free area with the tap layer confined to the free band, white
over-video Navigation controls, alpha-in-colors translucent shadows, the padded Expressive
landscape overlay host (with its constrained `insetsConsumer` and no-wrap landscape
`actionGroup` layout fix), a sheet drag lock scoped to scrollable lyrics and re-applied on
panel expand, and plain-block bottom-inset/short-text centering.

## Context

Run 8 adds two related media features without a Room schema bump: an optional per-song clip shown
on Now Playing, and an image editor that can export the same edit as PNG, MP4 or GIF. The clip
must not interfere with audio playback, audio focus, notification controls or battery. The editor
must work with the audio/video formats the app already supports, must not add large GPL/network
dependencies, and must leave no temporary files after success, failure or cancel. Room stays v11;
the only new dependencies allowed for this pipeline are `media3-transformer` and `media3-effect`
at the existing Media3 version.

## Decision

- **Song-video storage is file-is-data.** A clip lives at
  `files/song_media/<songId>.<mp4|webm|gif>`. Its existence is the clip state; there is no
  database row. ADR-087 adds a file-backed per-song `song_video_config.json` next to the clips
  for Show video/display override/per-mode transforms (still no Room row or SharedPreferences
  key), with a symmetric 512 KiB UTF-8 read/write/restore/backup bound and lock-free
  snapshot reads. Imports are bounded to 50 MiB, copy the picked bytes unchanged, map
  MIME/extension to the supported container, verify the container signature, run the GIF
  metadata preflight for GIFs (ADR-087: 4096 px side, 4,194,304 frame pixels = 16 MiB
  ARGB_8888, 600 frames, 33,554,432 cumulative frame pixels = 32M pixels, 1024 extension
  records/sub-blocks and 1 MiB extension payload; unsafe GIFs rejected, never downsampled),
  write
  atomically and replace any previous clip for that song (resetting that song's config, which
  must persist first). Removing a clip deletes the file and resets its config, bumping a
  `revision` StateFlow so visible covers rebind.
- **Now Playing uses a dedicated muted player.** `SongVideoView` owns a short-lived ExoPlayer with
  `VideoOnlyTrackSelector` (audio/text tracks disabled), audio focus disabled
  (`setAudioAttributes(..., false)`), `WAKE_MODE_NONE`, volume 0 and repeat-one, rendering into a
  center-cropped `TextureView`; the view clips to the effective cover shape. GIFs use the platform
  `ImageDecoder`/`AnimatedImageDrawable` on API 28+ or `Movie` on API 26-27 after
  `GifPreflight` validates the structure on IO (the API 28+ header listener also guards the
  actual header side/pixels); rejected GIFs are hidden rather than decoded or downsampled. No
  Coil GIF decoder or new dependency is added.
- **Lifecycle is explicit.** The clip plays only while the Now Playing panel is expanded, the
  current cover page is resumed, the screen is interactive and no edit overlay covers it; in
  **In cover** mode inline/fullscreen lyrics also release it, while in **Fullscreen background**
  mode (ADR-087) the clip keeps playing behind the hosted inline one-line/Navigation over-video
  lyrics over a light UI of soft top/bottom gradients and shadows. The player chrome
  auto-hides after 4 s over a fullscreen clip only (tap-to-reveal; tap on visible video outside
  the lyric area hides chrome; menus/sheets/dialogs/seek drag/navigation/touch exploration hold
  it; 200 ms or instant fade); the hidden state shows a persistent bottom-left 48 dp
  play/pause button shared with the Navigation bottom bar (first-tap playback toggle without
  revealing chrome or opening Navigation) plus the 2 dp progress line and "Title - Artist"
  only when lyrics are off. Over-video text uses the unclipped shadow, measured free band
  above visible controls (or screen center with chrome hidden), shared top-right Navigation
  controls with the list starting below them (safe top inset + 32 dp top fade, compensated
  active-line anchor), a persistent top-right show/hide-lyrics button and no separate
  fullscreen-video lyrics surface. It pauses
  with the music when **Pause video with music** is on (default on) and releases the player when
  the panel/page/screen is hidden. The global **Song videos** switch is on by default; a user
  with no clips sees no change. Global display-mode actions (Now Playing toggle and Settings) and
  Show cover/Show video (and per-song display) menu labels await or require the loaded
  `SongVideoStore` config snapshot instead of deciding from the `Default` cold-start snapshot
  (ADR-087). The clip is not shown on the lock screen, widgets or
  notifications.
- **Backup is opt-in.** Manual backup offers `songVideos/<songId>.<ext>` (and, per ADR-087,
  `songVideos/song_video_config.json`) as an extra that is off by default; scheduled backups keep
  their existing default set. Restore validates the file name and magic bytes through
  `SongVideoStore.restore`, applies the same GIF metadata preflight to restored GIF entries
  (unsafe clips fail that entry without replacing the old clip), and treats config as a
  non-media JSON entry merged/sanitized under the same 512 KiB UTF-8 bound on backup write,
  parse and merged write (an over-cap merge fails with existing settings intact). Song-video
  clips use `SongVideoStore.MAX_BYTES` (50 MiB) on backup creation and restore (run 13,
  `backup-big-videos-r13`); the 20 MiB per-media backup guard still applies only to other
  file-backed media (avatar, artist images, etc.), and other oversized media entries are skipped
  and reported. Song-video bytes and entries have separate restore bounds (32 GiB and 1000
  song-video entries, not counted toward the 100 MiB non-video total or 1000 regular entries),
  clips are written as uncompressed `ZipEntry.STORED` entries after a streaming CRC32 pre-pass
  (never loaded into memory, no MP4/WebM/GIF recompression), unselected clips are drained
  without writing, restored clips validate in a temp file and replace atomically (failure or
  cancellation keeps the installed clip), and free-space checks use `util/StorageSpaceGuard.kt`
  where destination capacity is knowable (`file://` estimate, app internal/cache directories,
  declared entry sizes, streaming every 1 MiB) with clear no-space messages. Sharing keeps the
  256 MiB cap: staging enforces it while streaming when SAF length is unknown, shows
  `backup_saved_too_large_to_share` while the backup remains saved, and checks cache space.
- **The edit draft is serializable.** `ImageEdit` carries song id/title/artist/duration, template
  (`Card`, `Karaoke`, `CoverLoop`, `Minimal`, `Recap`), format (1080×1920, 1080×1350,
  1080×1080), background (cover blur, palette, solid, gallery), cover/gallery file names, palette,
  text options, up to six lyric lines, an audio range, `updatedAt` and an optional recap page.
  `ImageEditStore` keeps the last ten drafts as `files/edits/recent.json` with a 512 px cover and
  a gallery image bounded to 1600 px under `files/edits/images/`; images are referenced by name so
  a draft reopens after the original artwork/document is gone. All file work runs on IO.
- **PNG export reuses the share cards.** The editor's preview and PNG are the same
  `drawImageEditCard` code; `ShareCardRenderer` renders 1080 px wide, and `ShareCardStore`/
  `EditExportFiles` save to `Pictures/ssilencce` or share through the FileProvider. Image remains
  the default export format.
- **MP4 export uses Media3 Transformer.** The opaque card PNG is the image input; Karaoke and Cover
  loop animate through a per-frame `TextureOverlay` (explicit GL upload), Card/Minimal/Recap stay
  still, and an optional song MP4/WebM clip can be the moving background with a `Presentation`
  crop while the card is overlaid. The audio range is cut by `AudioClipExporter` when its formats
  apply, otherwise Transformer clips the source; audio is always re-encoded to AAC 48 kHz and
  video to H.264 30 fps. **No audio** omits the audio sequence. Output is capped at 60 s and
  verified with `MediaMetadataRetriever`/`MediaExtractor` (codec, dimensions, duration) before
  delivery.
- **GIF export uses a small in-repo encoder.** `GifEncoder` writes GIF89a with per-frame
  median-cut palettes and LZW compression; `EditMediaExporter` caps GIF at 10 s and 8 MiB,
  lowering width/frame rate on overflow. GIF clips are not used as the video background.
- **Progress and cleanup are bounded.** Encoding reports frame-based progress through a counting
  overlay instead of polling, is cancelled when the editor leaves the screen, and deletes temp/
  base/audio/output files on success, failure or cancel. The editor only encodes while visible.
- **The export sheet is the single share surface.** `ImageEditorExportSheet` exposes the format
  chips, No audio/video-source options and the Instagram/gallery/Other apps destinations; the
  Instagram path follows ADR-079. No Room schema change is involved.

## Consequences

- Removing app storage removes every clip; clearing a draft deletes its images. No migration or
  query path is needed.
- The APK grows with Transformer/effect and Guava artifacts, and MP4/GIF export is CPU-heavy, but
  it is user-initiated, visible and bounded. Songs whose audio neither `AudioClipExporter` nor the
  default Media3 decoders can read report an explicit audio error.
- Song-video clips can be imported and backed up/restored up to 50 MiB (`SongVideoStore.MAX_BYTES`);
  other media entries over 20 MiB are skipped and reported through the existing skipped-media path.
  New archives with clips over 20 MiB (or more than 100 MiB non-video total / more than 1000
  regular entries) fail on older app versions that still enforce the older 20 MiB media /
  100 MiB total / 1000-entry limits; old archives restore as before. Backup/restore failures from
  insufficient free space show the dedicated no-space messages instead of the generic failure.
- The muted second player is short-lived and silent; it does not take audio focus or a wake lock,
  and it is released when hidden. Clips are absent from the lock screen, widgets and notifications.
- Platform GIF decoding is used on API 28+ and `Movie` on 26-27, so playback behavior follows the
  platform decoder; no Coil GIF dependency is introduced.
- The image format remains the default, so users who only export PNGs keep the previous flow.

## Related

- `openspec/changes/song-video/`, `openspec/changes/edits-image/`,
  `openspec/changes/edits-video/`, `openspec/changes/recap/`,
  `openspec/changes/share-edits/`, `openspec/changes/merger-song-video8/`,
  `openspec/changes/merger-edits-image8/`, `openspec/changes/merger-edits-video8/`,
  `openspec/changes/song-video-fw12c/`, `openspec/changes/song-video-v2-fw12d/`,
  `openspec/changes/merger-video-fw12d/`, `openspec/changes/fixer-video-review-fw12d/`,
  `openspec/changes/docs-review-fw12d/`, `openspec/changes/backup-big-videos-r13/`,
  `openspec/changes/np-nav-contrast-r13/`, `openspec/changes/np-video-seek-r13/`.
- ADR-087.
- `docs/FEATURES.md` section 7, `docs/CODE_MAP.md` edits/song-video/renderer entries.
