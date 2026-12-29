# RETEST — Aurora visible normal seek bar (thumb-only)

Unrun / previously failed assertions only (thin bar, squiggly/legacy and backup QA already
completed and must not be repeated). Setup: rebuilt final APK, Aurora (`aurora_appearance=true`),
`squiggly_seek_bar=false`, fullscreen background video visible chrome (Rock One 430),
`seek_bar_touch_only_on_thumb=true` unless stated.

- [ ] Thumb-only true: far track tap (e.g. x=400 at current position ~11970, or x=200 when
      thumb near x=121) leaves engine position within 40 ms of pre-tap position and chrome
      remains visibly present (C3.2b).
- [ ] Thumb-only true: drag starting at computed thumb x (`84.5 + 13.1 + 345.75 * pos/180036`)
      shows preview while dragging and performs a single seek on release (~90 s for x=270)
      with chrome visible.
- [ ] Thumb-only true: long drag holds chrome (no auto-hide mid-drag) and releasing over the
      "Release here to cancel" pill cancels the seek and clears the preview.
- [ ] Thumb-only false (relaunch): tapping the track at x=270 seeks to ~90018 ms (normal
      full-track seek restored).
