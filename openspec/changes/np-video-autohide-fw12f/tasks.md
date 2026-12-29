# Tasks — np-video-autohide-fw12f

- [x] Proposal/tasks kept short; DOCS_DELTA.md written with exact doc bullets + decisions.
- [x] Shared state: PlayerViewModel video-chrome hidden / lyrics navigation / interaction flows.
- [x] Shared helpers: touch-exploration + animator-scale detection, thin progress, hidden title,
      hidden tap catcher, touch observer, legacy chrome controller (fade, 4 s timer, window
      focus/menu/sheet/dialog block, seek block, TalkBack block, window touch observer).
- [x] VideoOverlayLyrics rewrite: reading mode typography + double soft shadow, no boxes/pills,
      karaoke 30sp hidden mode, Navigation mode (blur/vignette, full list typography current
      26/adjacent 60%/farther 40%, close top-left, play/pause + title + thin progress bar,
      Back to current pill, tap-line seek, long-press selection, Back closes), status states
      without dark panels, accessibility labels/live region, reduce-motion handling.
- [x] Inline + fullscreen lyrics surfaces: suppress the cover-area video lyrics and host a
      full-screen over-video inline lyrics overlay; fullscreen video surface becomes full-
      screen overlay with auto-hide chrome; remove the 0.84-0.94 fallback scrim; non-video
      paths unchanged.
- [x] Aurora player auto-hide: 4 s timer, interactions/seek/open overlays/pointer-down block,
      window focus + touch exploration block, navigation replacement, hidden title + 2dp
      progress (no title in karaoke), tap catcher without control trigger, fade 200 ms /
      instant at scale 0, gradients fade with controls.
- [x] Legacy players auto-hide: fade XML chrome (excluding cover/video/overlays), hidden
      Compose overlay (title + 2dp progress + tap catcher), tap to reveal, 4 s timer resets
      on any window touch / seek drag / gestures, blocked by menu/sheet/dialog window focus,
      lyrics navigation, TalkBack; host scrim fade; host soft blur.
- [x] SongVideoBackgroundHost: soft RenderEffect blur (API 31+) and scrim alpha fade.
- [x] CoverPagerFragment: observe chrome hidden / navigation / fullscreen lyrics flows to
      drive host scrim + blur; re-apply on show.
- [x] LyricsTopControls interaction reset; Strings in values/strings.xml only.
- [x] Format touched Kotlin/KTS, run shared one-slot build gate all 3 flavors until green.
- [x] Focused self-review; QA_REPORT/PROGRESS; six required screenshots on own Debug APK;
      exact baseline restore/sync/graceful actual exit + DEVICE_RELEASED; STATUS DONE.
