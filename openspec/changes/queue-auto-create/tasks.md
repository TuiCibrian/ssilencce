# Tasks

- [x] Add `QueueSource` descriptor model and `QueueSourceStore` JSON persistence.
- [x] Cap named queues at 20 (shared maintenance policy).
- [x] Add repository support for auto create/replace-by-name and playlist queue updates.
- [x] Implement auto queue creation on play in `PlayerViewModel.openQueue/openSongs/openPlaylist`.
- [x] Pass source descriptors from every playback entry point (adapters, fragments, menus, search, home).
- [x] Reuse named-queue switch for an interruption-free activation; support non-playing starts.
- [x] Sync playlist-sourced queues on add/remove/favorite changes, including the active timeline.
- [x] Show the Musicolet max-queues toast globally.
- [x] Compile gate and self-review.
