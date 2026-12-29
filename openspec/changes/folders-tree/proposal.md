# Folders tab: hierarchical browsing by default

## Why

The Folders tab with the hierarchy toggle enabled starts at the configured start directory and
shows a flat list of the folders that contain music. Musicolet's "Hierarchical" browser instead
starts at the storage roots ("Internal storage", SD card), lists folders before songs at every
level, shows how many folders and songs live below each entry, and keeps a tappable breadcrumb so
users can jump back to any level. Navigating also rescans the library repeatedly instead of
reusing the scan it already has.

## What Changes

- Hierarchical mode becomes the default for everyone (one-time migration; users can still turn it
  off to get the existing flat list).
- The hierarchy root lists the mounted storage volumes (plus common fallback roots) that contain
  music, with the volume icon, name and a "N folders · M songs" subtitle.
- Every level lists subfolders first (name + folder/device icon + counts) and then the songs stored
  directly in that folder. Folders without music anywhere below them are omitted.
- A horizontally scrollable breadcrumb bar (e.g. `Internal storage › Music › Persona`) replaces the
  "..." go-up row; every crumb jumps to its level, back goes up one level and exits at the root.
- The last opened hierarchy path is remembered in Preferences and the scroll position of each level
  is restored while navigating up/down.
- Folder long-press/overflow actions, song playback and flat mode are unchanged.
- The hierarchy index (direct songs, subfolder links, totals) is built once per scan from the
  already loaded library songs on the IO dispatcher and reused for every navigation.

No Room schema change.
