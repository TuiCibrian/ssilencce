# Inline lyrics in Now Playing

## Why

Lyrics were split in two places: a compact (black backed) overlay on the player cover and a
separate fullscreen lyrics destination. The fullscreen destination duplicated navigation, and the
inline layer hid the player's cover-tinted backdrop behind an opaque backplate.

## What Changes

- Restyle the inline lyrics layer: lyrics are drawn directly over the player backdrop with soft
  top/bottom fades, muted inactive lines and a full-white, slightly larger/bolder active line. The
  opaque backplate is removed.
- Replace the bottom close/fullscreen buttons with a top-end row of small translucent glass
  circular buttons (48 dp touch targets): overflow, expand/collapse fullscreen and close.
- Add an inline lyrics overflow with the tools that previously lived on the standalone screen:
  lyrics editor, per-song lyrics source picker and select-lines copy/share.
- Expand the lyrics to fill Now Playing inside the player fragment (cover and chrome hidden by the
  fullscreen lyrics surface; progress and transport stay reachable at the bottom). Back or the
  collapse button returns to the normal player.
- Delete the standalone lyrics destination (`nav_lyrics`, `LyricsFragment`, `LyricsScreen`) and the
  unused full-screen-only background effect setting. Keep the lyrics editor destination and the
  full-screen font-size settings (now used by inline fullscreen).
- Aurora More/drawer "Lyrics" entries and the player menu "Show lyrics" now open inline lyrics
  (fullscreen for styles without cover lyrics) instead of navigating to the removed destination.
