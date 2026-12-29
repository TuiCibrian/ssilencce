# DOCS_DELTA — song-video-fw12c

## Root causes

- `SongVideoView.updateTextureTransform()` scaled `TextureView` by `max(viewW / videoW,
  viewH / videoH)` on both axes. `TextureView` already stretches the decoded frame to the view
  bounds by default, so the absolute scale shrank the frame and `postTranslate` pinned it to
  the top-left of the cover while the cover stayed visible around it.
- The fix uses the ExoPlayer-style aspect correction: only the overflowing axis is scaled
  around the view centre (`scaleX = videoAspect / viewAspect` or `scaleY = viewAspect /
  videoAspect`, otherwise identity), which turns the default stretch into center-crop at any
  view/video aspect and orientation.
- The in-cover outline radius was derived from the shape preference instead of the cover's
  real `Shapeable` model (wrong on styles without a shape, e.g. full-bleed styles).

## Decisions

- Global default is `InCover` (existing behavior) under `song_video_display_mode`; the new
  option is Settings › Appearance › Song videos and the Now Playing overflow toggle.
- Fullscreen background on legacy styles uses a gradient scrim tinted with the player scheme's
  `surfaceColor` (instead of a fixed black scrim) so the existing scheme `onSurfaceColor` /
  `onSurfaceVariantColor` controls remain readable on light and dark themes. Aurora uses a
  black gradient scrim satisfying WCAG AA for its light text over arbitrary video.
- Clips keep looping for GIFs (`AnimatedImageDrawable`/`Movie` have no seekable clip timeline)
  and for videos whose duration differs from the song by more than 3 s; synced videos pause /
  resume with music even when "Pause video with music" is off.
- Fullscreen hiding keeps the cover page attached (cover image alpha 0) so cover gestures
  still work and the player layout never shifts; legacy `Peek` root is wrapped in a
  `FrameLayout` so the full-panel background host has a normal parent.
- No Room schema or version change.

## docs/FEATURES.md — add under "7. Now Playing Screen"

- **Song video display modes** - Per-song MP4/WebM/GIF clips can be drawn **In cover**
  (default: replaces the cover inside its bounds, center-cropped, matching the cover shape)
  or **Fullscreen background** (fills the whole Now Playing panel behind the UI, cover hidden).
  The default is set in Settings > Appearance > Song videos and can be toggled from the Now
  Playing overflow (Aurora and legacy players); the choice persists in Preferences. In
  fullscreen mode Aurora draws a readable gradient scrim (WCAG AA over arbitrary video) and
  legacy styles tint the scrim from the player surface colour; UI layout does not jump. A clip
  whose duration is within ±3 s of the song follows playback position (song seek, pause/resume
  and resync after resume/screen-on); other clips and GIFs loop as before. Existing run-8
  visibility/lifecycle rules (expanded panel, resumed page, screen on, no lyrics/edit overlay,
  release when hidden) remain in force.

## docs/CODE_MAP.md — add entries

- `core/model/video/SongVideoDisplayMode.kt` - Song video placement enum.
  - **Purpose:** Persist the Now Playing clip placement (`InCover`, `FullscreenBackground`).
  - **Responsibilities:** `fromPreference` parsing, default `InCover`.
  - **Consumed by:** `Preferences.songVideoDisplayMode`, `ImageFragment`, `CoverPagerFragment`,
    `AbsPlayerFragment`, `AuroraPlayerScreen`.
- `ui/screen/player/video/SongVideoBackgroundHost.kt` - Full-panel song video host.
  - **Purpose:** Draw the current song's clip behind the whole Now Playing panel in fullscreen
    mode without changing UI layout bounds.
  - **Responsibilities:** Inserts a fresh `FrameLayout` container at the bottom of the fragment
    root (or the gradient style's `colorBackground` container), hosts a corner-less
    `SongVideoView` plus a `surfaceColor`-tinted gradient scrim on legacy styles, hides the blur
    backdrop while attached, restores state and removes the container on release.
  - **Inputs:** Player fragment root `ViewGroup`, legacy scrim flag, clip `File`, playback and
    song position state.
  - **Outputs:** Full-panel muted video + scrim; release/detach on hide.
  - **Dependencies:** `SongVideoView`, `AbsPlayerFragment` root/`colorBackground`, `R.id.blur`.
  - **Consumed by:** `CoverPagerFragment.updateFullscreenVideo`.
  - **Related files:** `ui/screen/player/cover/CoverPagerFragment.kt`,
    `ui/screen/player/cover/page/ImageFragment.kt`.
- `ui/screen/player/aurora/AuroraSongVideoScrim.kt` - Aurora fullscreen video scrim.
  - **Purpose:** Keep Aurora title/artist/controls readable over arbitrary video.
  - **Responsibilities:** Portrait, landscape and Peek gradient brushes (black alpha ≥ ~0.8
    where UI text sits); no effect outside fullscreen background mode.
  - **Consumed by:** `AuroraPlayerScreen`.

## docs/CODE_MAP.md — update existing entries

- `ui/component/views/SongVideoView.kt` — fix the `TextureView` center-crop transform
  (aspect-ratio axis correction around the centre), expose `setSongPlaybackState` syncing clips
  within ±3 s of the song duration (seek, pause/resume, resync after resume/screen-on) while
  other clips/GIFs loop, and keep outline clipping for in-cover shape.
- `ui/screen/player/cover/page/ImageFragment.kt` — fullscreen background mode releases the
  in-cover overlay, hides the cover image (alpha 0) while a clip exists, mirrors the actual
  Shapeable corner radius for the overlay, and forwards song playing/position/duration state.
- `ui/screen/player/cover/CoverPagerFragment.kt` — collects `progressFlow`/`durationFlow`/
  `colorSchemeFlow`/`SongVideoStore.revision`, manages the fullscreen `SongVideoBackgroundHost`
  behind the player root (attach on resumed/visible, release on pause/lyrics/edit/screen-off),
  passes playback state to cover pages, and handles `song_video_display_mode`.
- `ui/component/base/AbsPlayerFragment.kt` — Now Playing menu item
  `action_song_video_display` toggles the persisted display mode and keeps its title/checked
  state in sync (Aurora reuses this handler).
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` — observes display mode/videos-enabled/
  `SongVideoStore.revision`, hides the cover-palette backdrop and adds the readable scrim while a
  fullscreen clip is active, adds the overflow quick toggle, and skips the Gradient cover mask
  in fullscreen mode.
- `util/Preferences.kt` — `songVideoDisplayMode` getter/setter and
  `SONG_VIDEO_DISPLAY_MODE` key (default `InCover`).
- `res/xml/preferences_screen_appearance.xml`, `res/values/arrays.xml`, `res/values/strings.xml`,
  `res/menu/menu_now_playing.xml` — Song video display list preference (depends on
  `song_videos_enabled`), English labels and overflow menu item.
- `res/layout/fragment_peek_player.xml` — legacy Peek root wrapped in a `FrameLayout` so the
  fullscreen background host can sit behind its `LinearLayout` content.

## docs/MISSING_FEATURES.md

No change (no listed missing feature was implemented or removed).

## docs/agents/domain.md

No change (no new ADR; ADR count stays 85).

## AGENTS.md

Update the `ui/component/views/` bullet to mention `SongVideoView`'s center-crop transform,
display modes (in-cover/fullscreen background + scrim) and ±3 s playback sync; add
`core/model/video/SongVideoDisplayMode.kt`, `ui/screen/player/video/SongVideoBackgroundHost.kt`
and `ui/screen/player/aurora/AuroraSongVideoScrim.kt` to the condensed code map.

## ADR

No new ADR required: the change stays within ADR-080's file-backed clip and lifecycle-bound
auxiliary player decision (no new storage, player stack or dependency).
