# Advance Shuffle within-group song order

## Why

Advance Shuffle shuffles groups (albums, artists, album artists and composers) while keeping
the songs inside each group in order, but that within-group order is hardcoded (track number
for albums, title for artists). Musicolet exposes sorting rules per entity, so users can pick
title, date added, file name or album-then-track order and reverse it. ssilencce currently
only lists this as a gap in `docs/MISSING_FEATURES.md`.

## What Changes

- Add a per-entity within-group order setting for Album, Artist, Album artist and Composer.
- Reuse the existing `SongSortMode`/`SortCollator` ordering; each preference stores a single
  `<sortKey>:<asc|desc>` value backed by the existing `SortKey` keys.
- Defaults preserve the current order exactly: album = track number ascending,
  artist / album artist / composer = title ascending.
- Expose the new selectors next to the Album shuffle mode and Artist shuffle mode settings in
  Playback settings; the artist-family selectors share the same option list.
- Genre and folder lists do not expose Advance Shuffle in this app (their shuffle action plays
  one entity and their list shuffle buttons are hidden), so no genre/folder order setting is
  added; the policy is entity-driven and can cover them if such a strategy is added later.
