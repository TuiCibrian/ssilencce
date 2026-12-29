# dl-owned-fw12b — owned songs, two folder options, cover choice (run 12 fw2)

## Why
User decisions 3A/4A/5A/6A: downloads need independent Artist/Album folder
choices, album/playlist imports must recognize songs already in the library
(skip by default, existing songs used in created playlists) instead of
re-downloading them, and when an owned song's embedded cover differs from the
catalog cover the user picks which cover new downloads carry.

## What Changes
- Folder options: the single "Create album folder" checkbox becomes independent
  "Artist folder" / "Album folder" checkboxes (none/either/both), in Review &
  edit, the YouTube form and Settings > Downloads. Artist folder = album artist
  falling back to the track artist (3A). Legacy preference migrated
  (on -> both on, off -> both off); choice persisted per job in the serialized
  job metadata (Room stays v12). `DownloadOutputPaths`, previews and the
  pipeline share one rule; sanitization/root containment unchanged.
- Owned detection (4A): catalog tracks compared against MediaStore + extra-
  format songs by normalized title + normalized primary artist (case/accents/
  punctuation-insensitive; feat./ft./with credits and Remastered/Live/Radio
  Edit/Version-style suffixes stripped) AND duration within ±3 s. Computed off
  the main thread from a TTL-cached library index, bounded per screen, never
  per recomposition.
- Review & edit: owned rows show an "Already in your library" badge, are
  skipped by default, and carry a per-row "Download anyway" checkbox (5A).
  Skipped owned jobs keep the existing library path, so created playlists use
  the existing songs in collection order. Single tracks show the same badge.
- Cover choice (6A): when the owned song's embedded cover differs from the
  catalog cover (average-hash on bounded decoded bitmaps, read-only), both
  covers are shown side by side in Review & edit; the choice applies only to
  the new downloads. Existing library files are never modified.
