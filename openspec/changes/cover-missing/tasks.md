# Tasks

- [x] Audit cover pager, ImageFragment, AudioCoverFetcher and the lyrics action path.
- [x] Make the pager bind the current song page immediately on queue/adapter changes.
- [x] Reuse the adapter when the queue content is unchanged.
- [x] Stop programmatic page syncs from issuing `playSongAt`.
- [x] Use the cover fragment's child FragmentManager for pages and discard restored pages.
- [x] Ignore ViewPager adapter/position state on restore (live queue is the source of truth).
- [x] Include artwork identity in the now-playing memory-cache key.
- [x] Clear the memory entry on failure and retry a failed page when it is shown again.
- [x] Reload the visible page on `MediaEvent.MediaContentChanged` (artwork may appear later).
- [x] Reset the palette state on reload/view recreation so an error color does not stick.
- [x] Keep the published queue index-aligned with the player timeline for unresolvable items.
- [x] Fall back to fullscreen lyrics when the inline cover host is unavailable.
- [x] Toggle cover lyrics from the actual visibility instead of the persisted preference.
- [x] Isolate local cover-source failures in `AudioCoverFetcher`.
- [x] Compile gate.
- [x] Record root cause/repro and doc deltas in DOCS_DELTA.md.
