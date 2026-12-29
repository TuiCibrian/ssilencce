# Proposal: Consistent queue selection row shape (RUN 12 fix wave 4)

## Why

In queue selection mode the currently playing row was rounded while other selected rows were
square and edge-to-edge in Aurora (and the playing row used a different radius in classic). The
queue row used hard-coded corner radii (`0`/`12`/`50` dp), add-only current-row padding that made
selected rows change height, and the shared legacy selection drawable for song rows was square.

## What Changes

- Queue rows share one rounded shape from `AuroraDesign.cornerRadius` (Customize UI corner radius)
  for current, selected, drop-target and normal states in every theme (light/dark/AMOLED and
  Aurora), with the same outer inset/margins applied to all non-compact rows, so selecting or
  moving the current row never changes row height.
- Selected rows share the same selected background. A selected row that is also the current row
  keeps a distinct full-accent 2 dp stroke (other selected rows use the subtler 1 dp stroke).
- Selection (long-press, tap toggle, Select all, Cancel) also works in a shown non-active saved
  queue with the same rounded/inset selected styling; block drag remains active-playback-queue
  only. Switching the shown queue clears the previous selection.
- `rect_selector_strong` (shared by song/playlist-action/card legacy adapters) gains the same
  rounded corners as `rect_selector` (album/playlist/artist/grid adapters).
- No schema, preference, string, dependency or version change.
