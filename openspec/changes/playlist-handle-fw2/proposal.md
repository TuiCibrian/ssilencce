# Playlist reorder handle on the left

## Why

In the playlist detail song list the reorder handle sits between the song metadata and the
overflow menu, on the right. Users coming from the queue rows expect the same left-side
handle there, so the row reads handle, cover, title/data, menu. The current position also
puts the drag target next to the overflow button, making both easy to hit by mistake.

## What Changes

- Move the `drag_view` handle of `res/layout/item_list.xml` to the start of the row, before
  the cover, sized as a 36 dp left handle with the same `ic_drag_handle_24dp` icon. The
  handle keeps its `gone` default so every other list that shares `item_list.xml` is
  unchanged.
- Keep the existing playlist reorder wiring (`PlaylistSongAdapter` /
  `RecyclerViewDragDropManager`) and its persistence on pause; no model or schema change.
- No other playlist surface has a reorder handle today (the playlist editor edits name,
  description and cover only), so the detail list is the only changed surface.
