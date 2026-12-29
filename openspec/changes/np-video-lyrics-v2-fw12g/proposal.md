# np-video-lyrics-v2-fw12g — One-line over-video lyrics, navigation and lyrics button

## Why

Over a fullscreen background song video (`SongVideoDisplayMode.FullscreenBackground`), the
fw12f surface split lyrics into a reading (three-line) variant and a hidden karaoke variant with
two sizes, showed a previous/next fallback during gaps, placed lyrics at fixed screen positions
that could overlap the XML/Aurora player controls, kept faded-out chrome touchable, put a
full-screen hidden tap catcher above the lyrics overlay, and exposed a separate fullscreen-video
lyrics surface with its own Back/chrome state. Users reported navigation drags not scrolling when
they started in the former player-controls area, a top-left close that differed from the no-video
lyrics controls, and a missing persistent lyrics show/hide affordance over video.

## What Changes

- **One line, one look**: synced over-video lyrics always show only the real active line (30sp
  ExtraBold white, `-0.01em`, centered) plus its translation when enabled, identical with chrome
  visible or hidden (no 26sp reading variant, no size/crossfade toggle). Blank active lines and
  the intro draw nothing (no fallback to the previous non-blank line, no note/dots); TalkBack
  gets no empty-line description.
- **Stronger shadow**: tight/wide text shadows darken and enlarge from `.55/2dp` and `.45/18dp`
  to `.80/4dp` and `.65/26dp`, applied to the line, translation and navigation list. No box,
  panel, stroke or black scrim.
- **Measured positioning**: the lyric block centers in the free band between the screen top and
  the top of the visible controls (Aurora: `SongVideoScrimState` root/anchor bounds; legacy:
  measured real XML control views), or screen center while chrome is hidden; the move animates
  ~250 ms (instant at animator scale 0 / reduced motion). Height is bounded so long lines and
  translations never overlap the controls or the top-right button; landscape centers in the area
  left of the controls column.
- **Lyric-area taps**: the lyric and its full-width, >=160dp centered reserved space (also while a
  gap draws nothing) open navigation directly with chrome visible or hidden, without revealing
  the chrome first. Taps on the video outside that area reveal hidden chrome or hide visible
  chrome without activating a control on the revealing tap.
- **Navigation scroll and inert chrome**: drag/fling works across the whole list down to the
  bottom bar. The legacy hidden tap-catcher overlay is stacked below the over-video lyrics overlay,
  faded chrome is made invisible/inert to touch and TalkBack (Aurora `clearAndSetSemantics` +
  consuming pointer input; legacy `INVISIBLE` + `IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS`),
  and the navigation container consumes touches only outside its content.
- **Navigation controls**: the navigation screen uses the shared `LyricsTopControls` at top-right
  (three dots then close) without the fullscreen button; the top-left close is removed. Close/Back
  returns to the one-line view and restores the previous chrome visibility. The three-dots menu
  keeps editor, sync, translation, source and select-lines working and holds auto-hide; bottom bar
  (play/pause, title, thin progress), "Back to current line" pill, line seek, blur/vignette and
  long-press selection stay.
- **Lyrics button (top-right)**: fullscreen video with lyrics not shown has a persistent show-lyrics
  button (48 dp/floating token, icon shadow, safe insets, same corner as lyrics controls) even
  while chrome is auto-hidden, working on first tap. With lyrics shown, a hide-lyrics button in the
  same spot fades with the chrome. The button is hidden when the current song has no displayable
  lyrics (nothing found, instrumental, loading) and reacts to song/lyrics changes; the action
  row/menu lyrics action stays in sync. One-line view no longer shows the three-dots/fullscreen/
  close row.
- **No fullscreen-video lyrics surface**: the transparent fullscreen-over-video lyrics surface and
  its `videoBackdropExclusive` plumbing are removed; entry points use the inline one-line view or
  navigation, and activating fullscreen video while fullscreen lyrics are open returns to inline.
  Fullscreen lyrics without video are unchanged. Dead English strings
  (`lyrics_video_expand`, `lyrics_video_collapse`, `lyrics_video_state_three_lines`,
  `lyrics_video_state_full`) are removed.
- **Plain lyrics over video**: keep the scrollable text block with the new shadow, free-band height
  while chrome is visible, same placement and tap-to-navigation; dragging scrolls and does not
  open navigation.

No preference keys, Room schema or behavior outside fullscreen background video change.
