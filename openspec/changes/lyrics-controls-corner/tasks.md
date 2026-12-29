# Tasks

- [x] Add a shared selection request to `LyricsViewModel` so the moved row can open the
      selection sheet in the active lyrics layer.
- [x] Extract the top-end ghost row, its overflow menu, source picker and translation editor
      into `ui/screen/lyrics/LyricsTopControls.kt`.
- [x] Remove the row and its dialogs from `InlineLyricsLayer`; keep the selection sheet there
      and react only when that layer's layout is active.
- [x] Host the inline row at the player root (`AbsPlayerFragment`) as a top-end Compose
      overlay, visible only while inline lyrics are shown and not fullscreen.
- [x] Host the fullscreen row in `FullscreenLyricsSurface` at the screen top-end with the same
      insets.
- [x] Keep 56 dp hit targets, 24 dp ghost icons, labels and 12 dp gaps.
- [x] Compile gate green.
