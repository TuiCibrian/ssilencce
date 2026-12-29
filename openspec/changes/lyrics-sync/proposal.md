# Lyrics sync v1

## Why

The manual lyrics sync editor can assign timestamps line by line, but it cannot correct a
systematic timing drift, shift a group of lines, or use the familiar tap-sync workflow with
reaction compensation and slow playback. Musicolet-like lyric synchronization (ROADMAP F4 v1)
asks for a global offset with live preview, shift-from-line, and an improved tap-sync loop.

## What Changes

- Global lyrics offset in the sync editor: ±50 ms buttons with press-and-hold repeat, a numeric
  millisecond field, and a live highlight preview at the current playback position. The value is
  persisted as the standard LRC `[offset:]` tag, which every lyrics view already applies through
  `SyncedLyrics.offset`.
- Shift this line and all following lines by ±100/±500 ms from a per-line menu.
- Tap-sync: a large Tap button stamps the target line at the current position minus a
  configurable reaction compensation (new settings slider, default 150 ms), Undo last tap,
  Back 5 s, and 0.5×/0.75×/1× playback speed while syncing (the previous speed is restored on
  leaving the mode). The stamped target auto-scrolls into view.
- Save still goes through the existing embedded-tag / `.lrc` write paths; leaving Sync without
  saving discards the stamps.
