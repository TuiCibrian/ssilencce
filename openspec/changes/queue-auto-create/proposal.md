# Musicolet-style automatic named queues

## Why

Playing a song from any library list currently replaces the active named queue in place. Musicolet
keeps one named queue per source list, so switching albums/folders/playlists never destroys the
previous queue and its position. The requested Musicolet behaviour is the new default.

## What Changes

- Playing from a library source (album, artist, genre, year, folder, playlist, search, all songs,
  smart lists, home rails, shuffle-all) creates (or reuses) a named queue for that source and makes
  it active, leaving the previous queue untouched.
- A source list that is already the active queue's source only seeks inside the current queue.
- An existing queue with the same name is replaced (content and resume state) and activated.
- Named queues are capped at 20; creating another queue evicts the least recently used inactive
  queue and reports it with a toast.
- Queue sources (type + id/identifier + display name) are persisted outside Room.
- Playlist edits keep playlist-sourced queues in sync (append new songs, drop removed songs, never
  the playing item). The active queue's player timeline is updated in place without interrupting
  playback; playlist reordering does not reorder the queue.
- Play next / add to queue actions still edit the current queue.
