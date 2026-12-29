# Fix Aurora mini-player play/pause size

## Why

Run 7b QA visual GLS1 found the Aurora bottom mini-player play/pause button rendered at
48 dp instead of the shared 56 dp glass-circle token. `MiniPlayerFragment` applied a
runtime layout-param override inside the Aurora branch, replacing the size already
declared by `fragment_mini_player.xml`.

## What Changes

- Remove the Aurora-only 48 dp width/height override on `binding.actionPlayPause` so the
  button inherits `@dimen/aurora_floating_circle_size` (56 dp) from the layout.
- No XML or dimension changes: the layout and shared token are already in place in the
  integrated tree.
- Non-Aurora mini-player behavior is untouched.
