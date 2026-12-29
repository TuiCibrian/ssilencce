# np-video-seek-r13 — Seekable hidden video progress line

## Why
Over a fullscreen background song video, pausing works from the hidden bottom bar while the
progress line is display-only: the 2 dp `VideoThinProgressLine` has no pointer input, so touches
fall through to `VideoHiddenTapCatcher` (revealing chrome) and the lyrics Navigation blocker
consumes them. The normal seek bar must also stay usable on first touch with the chrome visible
and the chrome must not hide during a drag.

## What Changes
- Add a shared `VideoThinSeekBar` (`ui/screen/player/video/VideoThinSeekBar.kt`) that keeps the
  2 dp thin line at rest and grows slightly (5 dp) with a floating target time while dragging.
  It exposes an invisible 48 dp touch area to the right of the play/pause button, supports tap and
  horizontal drag, previews the target, seeks once on release through `PlayerViewModel.seekTo`,
  reuses the shared `SeekCancelableSliderRow` / "Release here to cancel" pill + haptics and
  consumes its pointer events so it never reveals chrome, opens lyrics Navigation, moves/closes
  the Now Playing sheet or changes songs by swipe.
- Use `VideoThinSeekBar` in `VideoHiddenBottomBar` (hidden fullscreen-video chrome) and in the
  lyrics Navigation bottom bar (`VideoOverlayLyrics.VideoNavigationLayout`).
- Hold the bottom sheet drag lock while a hidden-bar seek gesture is active
  (`AbsSlidingMusicPanelActivity.setVideoSeekDragLock`) and keep the legacy chrome auto-hide held
  while any finger is down (`LegacyVideoChromeController` pointer hold), so the chrome stays
  visible during a normal-bar drag too.
- TalkBack: the seek area exposes an adjustable progress control (`progressBarRangeInfo` +
  `setProgress`), labelled with the existing "Playback position" string and with the formatted
  time as `stateDescription`; unknown duration (`<= 0`) composes no interactive control and stays
  non-seekable. No new polling, no new strings, no preference, schema, version or test changes.
