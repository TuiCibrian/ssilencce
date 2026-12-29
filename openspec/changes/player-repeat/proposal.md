# player-repeat — combined repeat icons and a Musicolet-like repeat modal

## Why

The two-axis repeat policy (song end / queue end) is only readable today as a main icon
with a tiny overlaid badge, and the repeat options open as a long, single-list bottom
sheet. Musicolet shows one combined icon per state and a repeat dialog with a Basic
section of common presets plus an Advanced section for the full two-axis choice.

## What Changes

- New original vector artwork for every combined repeat state (4 song-end modes × 3
  queue-end modes), used in the Aurora player, the queue header, the view-based player
  styles, the lock screen player and the repeat options rows.
- The repeat options sheet is reorganized into a **Basic** section (Repeat off / Play
  through queues / Repeat queue / Repeat song presets mapped onto the two axes) and an
  **Advanced** section (the existing song-end and queue-end choices plus the three queue
  behavior switches). Tapping the repeat button in any player style now opens this modal;
  long-press keeps the quick song-end cycle.
- Changes apply immediately and both sections show the current selection. All defaults
  keep the current behavior (the stored two-axis state is unchanged).
