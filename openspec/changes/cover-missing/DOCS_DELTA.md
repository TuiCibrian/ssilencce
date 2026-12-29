# cover-missing — root cause, decisions and doc deltas

## Root cause (what was actually broken)

The Now Playing cover path had four independent failure modes that together explain "a song
starts, the cover is missing and tapping it cannot open lyrics".

1. **The page index was applied in a one-shot `doOnPreDraw`.**
   `CoverPagerFragment` replaced its `ViewPager` adapter on every `queueFlow` emission and then
   moved to `playerViewModel.position.current` inside `pager.doOnPreDraw { ... }`. A newly set
   `ViewPager` always starts at page 0, and `View.doOnPreDraw` removes itself (without running
   the action) when the view is detached before the next traversal. Any queue/position emission
   processed while the pager was detached (player view recreated by a style/theme change, the
   activity behind a dialog/recents or a task restore, Aurora re-parenting the cover host into
   Compose) therefore left the pager on page 0 or on an unbound page until the next queue
   emission. Fast skipping had the same effect: each position update depended on a draw pass
   that could be superseded or dropped.

2. **Pages were hosted in the wrong `FragmentManager` and the saved pager state was restored.**
   `AlbumCoverPagerAdapter` was created with `parentFragmentManager` although its container
   lives inside the `CoverPagerFragment` view. After a view/process restore the old `ImageFragment`
   pages could be restored into the pager (and the saved adapter state re-used them), shadowing
   the live queue. When the queue had changed in the meantime (e.g. an automatic named-queue
   switch while the process was dead), the page showed a song from the previous session.

3. **Artwork failures and stale successful bitmaps were pinned.**
   `ImageFragment` used a fixed `memoryCacheKey("nowplaying:song:{id}:{w}x{h}")` that ignored
   the artwork identity (`rawDateModified`, album id, path, folder/MediaStore/disable-art
   policy), loaded once per view creation, never retried a failed page, and kept
   `isColorReady = true` with the error palette across view recreation. Art that appeared later
   (folder art added, embedded art written by the tag editor, an extra-format/MediaStore row that
   was not ready yet) could therefore stay as the placeholder. `AudioCoverFetcher` also aborted
   the whole request on any non-`IOException` local failure, skipping the remaining sources and
   the online fallback.

4. **The published queue could be shorter than the player timeline.**
   `SongRepository.songsByMediaItems` omits MediaItems that have no library row (stale
   extra-format index entries, files deleted while queued, tagged/external items) but
   `PlayerViewModel.onGenerateQueue` published that shorter list while `QueuePosition.current`
   and `indicesInTimeline` still described the full timeline. Every queue/position consumer then
   addressed the wrong row: the pager clamped to page 0 or the next song, `currentSongFlow`
   could become `Song.emptySong`, and the lyrics UI showed its empty state.

5. **Lyrics were gated by the player style, not by the host being present.**
   `AbsPlayerFragment` only checked `isAllowedToLoadLyrics` (a `NowPlayingScreen` property).
   When the inline host was missing/detached it still animated a detached view: nothing
   appeared and the fullscreen fallback was never used. Additionally, `toggleLyrics()` decided
   "hide" from the persisted `LYRICS_ON_COVER` preference instead of the actual visibility, so
   after a process/view restore (preference true, view hidden) the first tap hid instead of
   opening the lyrics.

## Reproduction (before the fix)

1. Enable lyrics on the cover in Now Playing. Start an album/folder, collapse the player, use
   the queue screen to switch to another named queue (or let the queue-end chain switch), then
   open the player. The cover pager can remain on the first queue page (or a page that never
   binds), and tapping the cover toggles the lyrics preference without showing anything.
2. Play a song, send the app to the background, let the system kill the process (or enable
   "Don't keep activities"), then reopen from recents. The restored pager state can point at
   pages from the previous queue; the current cover is blank/wrong and the lyrics host is hidden
   while `LYRICS_ON_COVER` is still true.
3. Play a song whose local artwork fails on the first attempt (extra-format file whose index row
   was just removed, an album without MediaStore art while online cover lookups are off, or a
   page created before a folder cover was written). Let the artwork become available, then
   return to the song: the placeholder persisted for the lifetime of the page.
4. Delete a queued file (or let an extra-format index entry disappear) with the player closed,
   then play an item after it and open the player: the cover page/title addressed the next song
   (the queue list was one slot shorter than the timeline) and the lyrics could show the empty
   state.

## Fix summary

- The pager is now driven by a combined `queueFlow + positionFlow + currentSongFlow` snapshot.
  The adapter is rebuilt only when a song signature (id, occurrence, modified time, album id,
  path) changes; otherwise the existing adapter is reused. The current page is bound immediately
  after setting/replacing the adapter (no draw-pass dependency), using the queue position with
  the current-song lookup only as a fallback for an undefined position.
- Programmatic page changes run under `syncingWithPlayer`, so `onPageSelected` only seeks for a
  real user swipe and only when the bound page signatures still match the live queue.
- Cover pages use the cover fragment's `childFragmentManager`; restored `ImageFragment` pages
  (including legacy pages from the player manager) are removed, the `ViewPager` ignores its saved
  adapter/position state, and `isSaveEnabled = false` keeps future saves small.
- `ImageFragment` keys the memory cache with the artwork identity plus the exact size, clears
  that key on failure, retries failed pages when they are shown again, invalidates the visible
  page on `MediaEvent.MediaContentChanged` and on artwork-policy preference changes, and resets
  its palette state on every reload/view recreation.
- `PlayerViewModel.onGenerateQueue` keeps one queue entry per MediaItem by inserting a
  `Song.emptySong` placeholder for unresolvable items, so the queue list is index-aligned with
  `QueuePosition`; the existing media-content pass still removes those items from the timeline.
- The lyrics action checks the inline host (`isLyricsHostAvailable`) and falls back to the
  fullscreen overlay when the host is missing/detached; `toggleLyrics()` uses the actual
  container visibility, and the animator is tracked/cancelled with the view.
- `AudioCoverFetcher` isolates folder, embedded and MediaStore failures (logging them
  individually) and only fails when every source plus the online lookup is exhausted.

## Decisions

- No Room/schema change, no new preferences and no new user-facing strings.
- `Song.emptySong` is used as the temporary queue placeholder (same `-1` id the UI already uses
  for "nothing playing"); it is never persisted by the queue writer, which stores MediaItems.
- The pager intentionally does not restore its previous page position: the live queue and the
  playing song are the source of truth.
- This is a bug fix; no ADR is required.
- Nothing to remove from `docs/MISSING_FEATURES.md` (the cover/lyrics resilience was not listed
  as a missing feature).

## Doc deltas for the docs agent

### `docs/CODE_MAP.md`

Replace the `coil/fetcher/AudioCoverFetcher.kt` **Responsibilities** and **Notes**:

- **Responsibilities:** Reads folder art/TagLib front cover or MediaStore album art, falling
  back to Deezer album/track; each local source is attempted in isolation so a failing
  folder/embedded/MediaStore read falls through to the next source and the online lookup.
- **Notes:** Deezer only when network enabled and artist known. Local source exceptions are
  logged per source; the request fails only when no source returns artwork.

Replace the `ui/screen/player/cover/CoverPagerFragment.kt` **Responsibilities** and **Notes**:

- **Responsibilities:** AlbumCoverPagerAdapter, page transformers, PlayerGesturesController,
  combined queue/position/current-song pager sync (immediate page binding, adapter reuse by song
  signature, no seek feedback on programmatic page changes), child-manager cover pages,
  media-content/policy artwork refresh, lyrics overlay toggle/fullscreen hand-off, keepScreenOn.
- **Notes:** Pages use the fragment's child manager and restored pages/ViewPager state are
  discarded, so a restarted session always binds the live queue. A queue publication can be
  momentarily empty while a timeline is replaced; the playing song is used as a single fallback
  page instead of blanking the cover. Lyrics availability is exposed through
  `isLyricsHostAvailable`; `toggleLyrics()` returns whether the inline host handled the action
  and `AbsPlayerFragment` falls back to the fullscreen overlay otherwise.
  `onSharedPreferenceChanged` and `requestColor` still return when `_binding` is null
  (ADR-047).

Replace the `ui/screen/player/cover/page/ImageFragment.kt` **Responsibilities** and **Notes**:

- **Responsibilities:** Layout selection (carousel/album cover), exact-size (screen-width capped
  at 1600 px) Coil decode with `Precision.EXACT`, artwork-identity memory-cache key
  (`id`, size, modified time, album id, path and artwork policy), corner radius,
  PaletteProcessor extraction, ColorReceiver responses, failed-load retry and cache invalidation.
- **Notes:** Failures clear the memory-cache entry and retry when the page is shown again or a
  `MediaContentChanged`/artwork-policy change arrives; a larger requested size still never reuses
  a small cached bitmap and an error palette no longer survives view recreation.

Replace the `ui/component/views/AlbumCoverViewPager.java` **Responsibilities** and **Notes**:

- **Responsibilities:** Read Preferences.getSwipeOnCover, setAllowSwiping, consume touch events
  when disabled; ignore a restored adapter/page state because cover pages are rebuilt from the
  live queue.
- **Notes:** Returns true for all touches when swiping disabled; `onRestoreInstanceState` passes
  only the empty base state so a previous session's adapter state cannot resurrect stale pages.

Update `ui/screen/player/PlayerViewModel.kt` **Notes** (the queue paragraph) with:

- "`onGenerateQueue` keeps the published queue index-aligned with the MediaItem timeline by
  inserting a `Song.emptySong` placeholder for MediaItems with no library row (stale
  extra-format entries, deleted files, tagged/external ids); `QueuePosition.current` therefore
  always indexes the published list, and the media-content removal pass still removes those
  items from the timeline."

Update `ui/component/base/AbsPlayerFragment.kt` **Notes** with:

- "`NowPlayingAction.Lyrics` checks `CoverPagerFragment.isLyricsHostAvailable` and falls back to
  the fullscreen lyrics overlay when the inline host is missing/detached, so lyrics never depend
  on artwork loading."

### `docs/FEATURES.md`

Add to the Now Playing bullet (section 4, after the cover/lyrics description):

- "**Cover/lyrics resilience** — the current song's cover page is bound immediately after any
  queue change, source/named-queue switch, session restore or fast skip (placeholder art when
  the song has none); artwork failures and policy changes are retried/invalidated, and tapping
  the cover always opens lyrics for the current song, falling back to the fullscreen lyrics
  overlay when the cover host is unavailable."

Even if the exact section number differs, keep the bullet with the other Now Playing bullets.

### `AGENTS.md` (condensed code map)

In the `ui/` entry that mentions the player, add to the Now Playing coverage:

- "Cover pager binds the current page immediately from a queue/position/current-song snapshot
  (adapter reused by song signature, child-manager pages, no restore of old pages) and the
  lyrics action falls back to fullscreen when the inline host is missing."

### `docs/agents/domain.md`

No change (ADR count is unchanged; no new ADR).
