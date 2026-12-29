# Aurora drawer inline editing and lyrics removal

## Why

The Aurora library drawer can only be customized from Settings. Users want to reorder,
remove and restore drawer sections directly from the drawer (option D1) while keeping the
Settings editor in sync. Full lyrics should no longer be a navigation entry: it is a Now
Playing feature and its drawer/More entries are dead weight.

## What Changes

- Long-press any drawer row (or the drawer header) to enter drawer edit mode. Every row
  gets a red remove button at the start and a drag handle at the end, the header shows a
  Done button, and an "+ Add section" row opens a grouped list of removed sections.
- Rows are reordered by dragging the handle (or long-press-dragging the row) inside their
  category with animated displacement. Every change persists immediately through the
  existing `NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_*` preferences.
- An empty drawer category disappears completely. If all sections are removed the drawer
  keeps only its header and, in edit mode, the "+ Add section" row.
- Back press or tapping the scrim exits edit mode before dismissing the drawer; normal
  taps still navigate when not editing.
- Settings → Aurora library drawer keeps exposing the same three groups with reorder,
  hide and restore, and now allows hiding every entry of a drawer group.
- Remove the full-lyrics entry from the More navigation row, the drawer and every
  navigation editor list. Old persisted customization strings containing `lyrics` are
  ignored gracefully.
