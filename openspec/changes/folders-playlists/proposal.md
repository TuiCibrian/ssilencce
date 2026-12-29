# Folders root, compact folder rows, crisp playlist covers, Favorites cover

## Why

The Folders tab still starts at the device/storage root even when the user chose specific library
folders during setup, folder rows repeat folder/song counts that add noise inside the hierarchy, and
playlist covers (custom images and mosaic previews) are cached at small sizes and then reused by
larger views, so they look blurry. The Favorites playlist also shows a random mosaic instead of a
recognizable built-in cover.

## What Changes

- The hierarchical Folders tab starts from the library folders selected in the setup wizard
  (whitelist include paths). One selected folder opens directly at that level (its name is the
  breadcrumb root and back does not go above it); several selected folders are listed at the top
  level. A remembered last path still opens when it is inside a selected folder; otherwise the tab
  falls back to the selected root. No selected folders keeps the current storage-root behavior.
- Folder rows show only the folder name (no "N folders · M songs" / item-count subtitle) and the
  folder detail header no longer prints the song-count/duration line.
- Playlist covers are generated/loaded at the view's real pixel size: mosaic tiles are requested at
  the size they are drawn, custom covers are saved at display resolution with a fill scale and
  fetched at the requested size, and both fetchers report sampled results so Coil never reuses a
  small cached cover for a larger view. Memory stays bounded by the requested size instead of
  always building a 1600 px mosaic.
- Favorites has a built-in Aurora-style cover (dark tinted gradient with a heart), used whenever the
  playlist has no custom cover. The playlist cover menu gains "Use album cover" (album picker) and
  "Remove cover", so picking an album cover or removing it returns to the built-in cover cleanly.
