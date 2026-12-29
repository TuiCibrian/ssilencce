# np-video-autohide-fw12f

## Why

Over a fullscreen background song video in Now Playing, the controls stay on screen
permanently and the lyrics overlay still draws dark pills/panels and a dark scrim that the
user finds "dirty". The user wants an option-C auto-hiding chrome (show on entry/tap, fade
after 4 s, minimal hidden state) and a clean white/shadow lyric treatment with a dedicated
navigation mode (blurred video, full lyric list, close + minimal bottom bar).

## What Changes

- **Auto-hide controls (FullscreenBackground video, In cover unchanged):** Aurora first and
  legacy styles where the fullscreen video host exists. Controls show on entering and on
  any tap, hide after 4 s without interaction; any button/seek drag/menu/sheet/dialog/drag
  gesture resets the timer; never hide while an overlay/dialog/seek drag/lyrics navigation
  is open or when touch exploration (TalkBack) is enabled. Hidden state shows only a small
  single-line "Title - Artist" (13sp SemiBold, text shadow) and a 2dp progress line at the
  bottom (lyrics karaoke: current line 30sp + thin progress). Tapping the video reveals the
  controls without triggering a control. 200 ms fade, instant at animator scale 0. Only the
  existing light top/bottom gradients (faded with the controls), no global scrim.
- **Lyrics over video restyle:** remove the 0.84-0.94 full-panel dark lyrics scrim and all
  dark pills/panels. Reading mode: centered, current line 26sp ExtraBold white, previous/
  next 17sp SemiBold white 60%, letter-spacing -0.01em, soft double text shadow, no box.
  Karaoke (controls hidden): only the current line 30sp ExtraBold plus thin progress. Tap
  the lyric -> persistent Navigation mode (replaces the 4 s expand): full list with the same
  typography/alignment/shadow (current 26sp ExtraBold full alpha, adjacent 60%, farther
  40%), video behind blurred (RenderEffect ~10dp on API 31+, otherwise a light 10-28%
  radial vignette), close button top-left, minimal bottom bar (play/pause + title + thin
  progress), "Back to current line" pill when scrolled away, tap line to seek, close returns
  to reading. Applies to inline and fullscreen lyrics surfaces over fullscreen video; non-
  video lyrics unchanged. New English strings only in `values/strings.xml`.
- Out of scope: device screenshots (off-device until the coordinator hands over the device
  lease; recorded as READY_FOR_DEVICE), non-English strings, docs (DOCS_DELTA.md instead).
