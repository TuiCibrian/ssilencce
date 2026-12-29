# Song video Now Playing fix and display modes

## Why

A 16:9 song video on the Aurora (and legacy) Now Playing cover was drawn smaller than the
cover, pinned to the top-left and covered around the edges. The `SongVideoView` texture
transform scaled an already view-stretched `TextureView` by `viewSize / videoSize`, which
shrank and offset the frame instead of turning the default stretch into a centered fill.
The brief also asks for two display modes (in-cover / fullscreen background), a persisted
global default plus Now Playing overflow toggle, and playback-synced clips when the clip
duration is within ±3 s of the song duration.

## What Changes

- Fix `SongVideoView`'s `TextureView` matrix to center-crop the video using the aspect-ratio
  correction (only the overflowing axis is scaled around the view center), matching the
  GIF center-crop rendering in both display modes and orientations. Match the in-cover clip
  outline to the cover's actual Shapeable shape (including styles without a shape).
- Add `SongVideoDisplayMode { InCover, FullscreenBackground }` persisted in Preferences under
  `song_video_display_mode` (default `InCover`).
  - Settings › Appearance › Song videos: new list preference.
  - Now Playing overflow (Aurora Compose menu and legacy menu): quick toggle.
- Fullscreen background mode: a `SongVideoBackgroundHost` places a muted `SongVideoView`
  behind the whole Now Playing panel (Aurora Compose root, legacy fragment root or gradient
  background container) without changing UI bounds; the cover pager is hidden; the cover is
  kept behind UI. Aurora draws a bottom/landscape gradient scrim behind its light text
  (WCAG AA over arbitrary video); legacy uses a palette-surface-tinted gradient scrim so the
  existing scheme colours stay readable. All lifecycle rules from run 8 are preserved
  (expanded panel, resumed page, screen on, no lyrics/edit overlay, release when hidden).
- Playback-synced clips: when `|clip duration - song duration| <= 3 s`, the clip seeks to the
  song position on song seeks, pauses/resumes with music (even when Pause video with music is
  off), and force-resyncs after resume / screen-on / rebinding. Other clips keep looping.
  GIFs keep looping (the platform animated drawable has no seekable timeline).
- Settings/strings added in the main English resources only.
