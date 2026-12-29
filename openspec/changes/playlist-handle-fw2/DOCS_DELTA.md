# DOCS_DELTA — playlist-handle-fw2

## Root cause

`res/layout/item_list.xml` declared its `drag_view` **after** `title_container` and just
before the overflow `menu`, so every user of that shared row (including the playlist detail
song list) rendered the handle at the trailing edge. The queue rows are a separate Compose
row whose design already starts with the handle; this was purely an XML child-order issue,
not a drag-coordinate or persistence issue. `PlaylistSongAdapter` mutates the same ordered
list that `PlaylistDetailFragment.onPause` saves, so moving the view keeps reordering and
persistence working unchanged.

## docs/FEATURES.md

Replace the §5 Playlists bullet:

- **Playlist management** — Drag & drop reordering, internal search, song counts, multi-select.

with:

- **Playlist management** — Drag & drop reordering with the reorder handle first on the left (the same `ic_drag_handle_24dp` icon and 36 dp column as the queue rows), followed by cover, title/data and the overflow menu; reordering persists on pause. The handle is hidden while playlists are locked, while a quick-search filter is active, or while ghost mode hides songs. Internal search, song counts and multi-select are unchanged.

## docs/CODE_MAP.md

In the `res/layout/item_list.xml`, `item_song.xml`, `item_song_detailed.xml`,
`item_image.xml` entry (around line 8709), replace the **Responsibilities** line:

- **Responsibilities:** Hidden-by-default extra text view bound by `SongListInfoBinder`.

with:

- **Responsibilities:** Hidden-by-default extra text view bound by `SongListInfoBinder`; `item_list.xml` also hosts the leading 36 dp `drag_view` used by playlist reordering (first child, so the row reads handle, cover, title/data, overflow) and keeps it `gone` for every other list sharing the layout.

In the `ui/adapters/song/PlaylistSongAdapter.kt` entry, append to **Notes:**

- The playlist detail drag handle is the leading `drag_view` of `item_list.xml`; `onCheckCanStartDrag` hit-tests that view, moves mutate the adapter's ordered list, and `PlaylistDetailFragment.onPause` saves the full list (never a filtered subset), so one reorder persists.

## docs/MISSING_FEATURES.md

No change: playlist drag reordering was already implemented and is not listed as missing.

## AGENTS.md / docs/agents/domain.md

No change: no new source file, no architectural decision and no ADR.

## Decisions

- The playlist row has no duration column in `item_list.xml`, so the row ends with its
  existing overflow menu. A duration was not added because that would change every list
  that shares this layout; the brief's row order is satisfied as handle, cover, title/data,
  menu.
- `item_list.xml` is shared by song, file, search, home and playlist-list rows. The handle
  stays `gone` by default, so only `PlaylistSongAdapter` (playlist detail) shows it.
- No preference key, Room schema change, new string, background work or new Compose surface
  was needed. The playlist editor (`PlaylistEditorModal`) edits name/description/cover only
  and has no song reorder surface.
