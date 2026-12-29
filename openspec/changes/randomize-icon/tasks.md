# randomize-icon — tasks

- [x] Replace `ic_randomize_24dp.xml` with the R2 rounded-square die (16 × 16 at 4,4,
      radius 4, five pips).
- [x] Verify all in-app Randomize surfaces reference `ic_randomize_24dp` (legacy player
      styles, Expressive, Aurora, lock screen, queue, shuffle modal) and keep shuffle
      off/on on the crossed arrows.
- [x] Use the die for the System and Custom notification shuffle action while Randomize
      is active.
- [x] Use the die for Android Auto shuffle media buttons while Randomize is active.
- [x] Carry the Randomize flag in the widget playback state and use the die in the
      Glance main/card/full widgets.
- [x] Refresh notification, widget and media-button icons when shuffle changes between
      Shuffle and Randomize.
- [x] Compile gate passes.
- [x] Self-review diff.
