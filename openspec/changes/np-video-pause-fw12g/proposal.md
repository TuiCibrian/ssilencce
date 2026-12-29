# Proposal — np-video-pause-fw12g

## Why

The fw12g review (director finding 2026-12-22 09:45) found two issues in the over-video lyrics
implementation:

1. The wide shadow of the one-line lyric over a fullscreen background video is cut in a straight
   horizontal line at the top and bottom of the text, reading as a dark rectangle (brief item 2
   forbids any box).
2. In lyrics navigation, scrolled lines pass under the three-dots/close top controls and are cut
   hard at the status bar.

The user also decided (2026-12-22, option B, brief item 11) that while the fullscreen-video player
chrome is auto-hidden, a small play/pause button must stay visible at the bottom left next to the
hidden title and thin progress line, so playback can be toggled without revealing the interface.

## What Changes

- **Shadow clipping fix:** remove the `clipToBounds()` on the one-line lyric block (the clipping
  layer that cut the 26 dp blur at the text bounds) and skip the alpha graphics layer for fully
  opaque lines so the wide shadow fades out naturally on all sides with no box.
- **Navigation header collision fix:** start the navigation list viewport below the shared top
  controls (clearance + floating circle size + 8 dp) and apply a short top alpha fade mask
  (`CompositingStrategy.Offscreen` + `BlendMode.DstIn`) so scrolled lines fade out before reaching
  the three-dots/close controls and are never cut hard at the status bar. The active-line anchor
  offset is compensated so the current line stays at its previous vertical position. Applies to
  synced and plain navigation lists.
- **Persistent hidden-state play/pause (item 11):** extract the lyrics navigation bottom-bar
  play/pause button (`VideoPlaybackToggleButton`, 48 dp target, 28 dp icon with icon shadow, white,
  existing Play/Pause strings) and reuse it in the hidden fullscreen-video chrome. Render the hidden
  bottom bar (button + optional `VideoHiddenTitle` when lyrics are not shown + `VideoThinProgressLine`)
  once in the shared over-video overlay (`AbsPlayerFragment.setupVideoLyricsOverlay`, topmost view
  for Aurora and all legacy players) with safe-drawing insets + navigation ribbon inset, and a
  200 ms fade (instant at animator scale 0) matching the other hidden elements. Remove the old
  duplicated hidden title/progress from `AuroraPlayerScreen` and the legacy hidden overlay. The
  button sits above the tap catcher and lyric area, toggles playback without revealing the chrome
  or opening lyrics navigation, and only exists while the chrome is hidden. In-cover video and
  non-video players are untouched.
- No new preferences, no Room change, no new strings, no version/test/translated-string changes.
