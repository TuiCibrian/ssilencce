# Cover page + lyrics resilience (run 7)

## Why

Sometimes a song starts playing and the Now Playing cover never appears; because the cover
page never binds, tapping it cannot open the inline lyrics either. The user could not pin
down the circumstances, so the whole queue → pager → artwork → lyrics path needs to be made
deterministic instead of relying on one-shot draw callbacks and cached single-shot loads.

## What Changes

- The cover pager is driven by a snapshot of `queue` + `position` + `currentSong` and binds
  the page for the current song immediately when the queue/adapter is rebuilt. The one-shot
  `doOnPreDraw` sync (silently dropped when the pager is detached) is removed.
- The adapter is only replaced when the queue content actually changes; page changes that
  follow the player never issue playback commands (no seek feedback loop).
- Cover pages belong to the cover fragment's own child FragmentManager, restored pages from a
  previous view/process state are discarded, and the pager no longer restores a previous
  adapter/position, so a restarted session always binds the live queue.
- The artwork memory-cache key includes the artwork identity (modified time, album, path,
  artwork policy) plus the requested size, failed loads clear that entry, failed pages retry
  when they are shown again, and a media content change reloads the visible page. Error palettes
  no longer stick across view recreation.
- The queue published to the UI stays index-aligned with the player timeline when a queued
  MediaItem has no library row (stale extra-format entry, deleted file): a placeholder keeps the
  slot instead of shifting every page/row, so `position.current` stays valid and the cover,
  title and lyrics all refer to the same song.
- Lyrics open even when the cover host or artwork is missing: the inline cover lyrics report
  whether they handled the action and the player falls back to the fullscreen lyrics overlay;
  toggling uses the actual lyrics visibility instead of a possibly stale preference.
- `AudioCoverFetcher` isolates local artwork failures so an embedded/folder/MediaStore error
  still falls through to the next source (including online art) instead of failing the request.
