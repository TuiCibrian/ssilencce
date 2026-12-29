# fixer-sync-layout-r11 — Fix lyrics Sync editor layout at default scale

## Why

RUN 11 emulator QA FINDING-1: the lyrics Sync editor is unusable at default settings on a
411x914 dp portrait display (font_scale 1.0). The sync editor was a fixed `Column` whose controls
consumed the whole available height, so the aligned line rows `LazyColumn(weight(1f))` measured
to zero visible height, "Save synced lyrics" was clipped below the navigation chrome and no
scroll container existed (swipes did not scroll). Save only worked with a temporary
`font_scale=0.85` workaround, and line rows still did not render.

## What Changes

- `LyricsSyncEditor` becomes a bounded single-scroll composition: a `LazyColumn(weight(1f))`
  holds all optional/banner content, transport row, the lyric line rows and the secondary
  offset/speed options, while a compact pinned footer keeps the current-line preview, the
  primary Tap/undo/back-5s stamping row and "Save synced lyrics" reachable at any height.
- In portrait Sync mode, `LyricsEditorScreen` passes the song header, source selector and
  Edit/Sync mode selector as the scroll list's leading content instead of fixed siblings above
  the editor, so compact screens, larger fonts and the keyboard shrink the scroll viewport
  rather than starving the sync editor to zero height.
- The lyric list keeps automatic target following, but now scrolls only the minimum needed to
  keep the target line visible with a margin (placing an off-screen target near the lower edge
  rather than unconditionally jumping to the top), so the pinned controls stay put and the
  editor no longer scrolls sideways on open. The offset field requests bring-into-view when the
  IME opens so it stays usable above the keyboard.
- Manual sync, AI alignment states/review notice, save destinations and text/timing semantics are
  unchanged; no strings, preferences, Room schema, networking or job logic change.
