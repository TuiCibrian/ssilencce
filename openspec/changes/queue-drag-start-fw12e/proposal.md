# Queue drag start anchoring (RUN 12 fix wave 5)

## Why

Picking up a queue row shifts the compacted list under the finger and makes the dragged
row/selection drift away from the touch point; block drag and drop resolution also used
pre-compaction coordinates.

## What Changes

- Anchor-scroll the dragged row's list position during the 180 ms compact transition so rows
  above/below compact around the picked row without a list jump.
- Compensate the compact row content so the picked row stays centered under the finger from
  the first compact frame (single-row drag and multi-select block drag).
- Track block-drag pointer live, resolve block drop target freshly at release, and resolve
  single-row drop coordinates in the post-compaction row frame.
- Keep compact rows, edge autoscroll, commit-once drop and 220 ms reveal unchanged.
