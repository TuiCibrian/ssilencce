# Song video v2 (fw12d)

## Why

The run-12 song video overlay needs per-song crop/scale control, a per-song way to keep a
stored clip while showing the cover, lyrics drawn over fullscreen video, and guaranteed
full-resolution rendering of videos and GIFs.

## What Changes

- Per-song song-video settings stored next to the clip store (`song_media/song_video_config.json`):
  show video / show cover, an optional per-song display-mode override, and separate crop
  transforms for In cover and Fullscreen background. Included in the Song videos backup entry.
- New Compose full-screen crop editor (1x..4x pinch zoom, drag pan, double-tap reset, Done/Cancel)
  opened when Fullscreen background is selected (global or per song) or from the Now Playing
  overflow "Adjust video" entry. Transforms are applied by `SongVideoView`'s TextureView/GIF
  matrices without resizing the view.
- Now Playing overflow and song-video actions expose "Show cover" / "Show video" (keeps the clip
  stored) and the per-song display-mode override; the global Settings switch stays.
- In Fullscreen background mode the clip keeps playing behind inline lyrics and the fullscreen
  lyrics overlay with a readable WCAG-AA scrim; In cover mode keeps releasing the clip while
  lyrics cover it.
- Quality: import stays byte-for-byte (no transcode/downscale, 50 MiB cap), the video track
  selector selects the max-resolution video track without size/viewport constraints, the
  TextureView Surface buffer is set to the decoded size, GIFs decode at full size, and scaling
  happens only via the transform matrix with filtering.
