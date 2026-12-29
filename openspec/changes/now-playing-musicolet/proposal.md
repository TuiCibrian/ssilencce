# Aurora now-playing layout closer to Musicolet

## Why

The Aurora player chrome still reads as the old Booming layout: a top bar with a
collapse arrow and song actions, a framed/haloed cover, a horizontally scrollable
action row, a filled play circle and a "List end" line under the transport. Musicolet's
now-playing screen is simpler and cover-first (see `refs/6.png`): cover, centered
metadata, one static action row, seek bar and transport. The cover is also requested
through one fixed small memory-cache key, so a bitmap decoded while the view was small
(peek, collapsed sheet, transition) is reused at full-screen size and looks blurry.

## What Changes

- Remove the Aurora player top bar and its bookmark/cast/lyrics actions, and remove the
  quick-bookmark entry from the Aurora overflow menu.
- Cover: no border, no halo, larger square; tapping the cover now toggles the existing
  in-place cover lyrics view by default (`coverSingleTapAction` default changes from
  play/pause to lyrics). Double-tap, long-press, swipes and the lyrics menu action keep
  working.
- Cover-derived player background: a soft vertical gradient from the cover palette,
  darkened for white-on-dark contrast and cross-faded when the song changes.
- Metadata: bold title, artist and album centered below the cover.
- Single non-scrollable action row: favorite, details, add to playlist, overflow, repeat,
  shuffle. The overflow keeps cast/share/lyrics/sleep timer/tag editor/go to album or
  artist plus the existing items, deduplicated against the row.
- Seek bar keeps elapsed/total labels at both ends; transport row is volume, previous,
  plain (no filled circle) play/pause, next, equalizer. The equalizer appears only once
  and the next-song / list-end line is removed from the Aurora layout.
- Cover loading requests a large exact-size bitmap (screen width capped at 1600 px) with
  a size-aware memory-cache key, so full-screen art stays sharp.
- The in-place cover lyrics view gains a close button that returns to the cover.

## Decisions

- The cover keeps the existing album-cover template (corner radius, inner margin) so the
  user's "Now playing corner radius"/carousel/appearance settings still apply; only the
  Aurora frame border and halo are removed.
- The equalizer stays in the transport row (as Musicolet) and is removed from the Aurora
  overflow menu because the brief also requires it to appear only once.
- The configurable quick-access row is left untouched; it is opt-in (empty by default)
  and its bookmark entry is a user choice, while the player's own bookmark button is
  removed.
