# queue-menu-fw12c

## Why

Run 12 fix wave 3 POCO feedback on the queue screen:

1. Rows above the current song (already played) could not be moved next: Play next was only
   offered for rows below the current song, and the duplicate "Put after current track" action had
   the same limitation. The shown non-active saved queue had no Play next action at all.
2. The queue row menu and song menus exposed two entries for the same action ("Play next"/"Play
   after current song" and "Put after current track"), duplicated again in the menu customization
   catalog.
3. Queue row covers often stayed blank/placeholder even though Now Playing showed the artwork.

## What Changes

- Keep one **Play next** entry (English label from `action_queue_next`) across the queue row menu,
  song/playlist-song menus and the Song menu-customization catalog. Removed the duplicate
  `action_play_after_current` / `queue_action_play_after_current` / `put_after_current_track` menu
  entries; saved menu customization referencing `play_after_current` migrates to `play_next`
  (order and visibility preserved, hidden only when every saved occurrence was hidden).
- Play next now works for rows above the current song: in the active queue the row moves right
  after the current item, with the rest of the order unchanged and the active named queue
  persisted from the timeline change; in a shown non-active saved queue the stored row moves right
  after that queue's stored resume row through `NamedQueueRepository`, without activating it.
- Fix `MediaImage` so its bounded constraints size resolver stays attached to the root layout in
  every state (placeholder, loading, success). Coil no longer suspends forever waiting for size
  constraints while the loading placeholder hides the image node; thumbnails decode at the row's
  laid-out size instead of full-size.
