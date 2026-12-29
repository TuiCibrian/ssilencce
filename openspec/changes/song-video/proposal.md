# Song videos (F7)

## Why

Musicolet-style per-song clips let a song's artwork come alive on Now Playing without turning
the player into a video app. No database row is needed: the file's existence in app storage is
the whole state.

## What Changes

- New **Set video or GIF…** / **Remove video** actions in the song overflow menu and the Now
  Playing overflow (legacy XML menu and Aurora Compose menu).
- Picked MP4/WebM/GIF files are copied to `files/song_media/<songId>.<ext>` (50 MiB cap, magic
  byte validation). Unsupported or oversized picks show a clear error.
- The current cover page on Now Playing (Aurora and legacy pager) loops the clip muted, clipped
  to the effective cover shape. A lightweight video-only Media3 player (no audio focus, no wake
  lock) handles video; GIFs use the platform animated-image decoder. Playback requires Now
  Playing to be visible, the page resumed and the screen on; leaving the screen releases it.
- New Appearance switches: **Song videos** (global, default on) and **Pause video with music**
  (default on).
- Manual backup offers an optional **Song videos** entry (off by default) and restore recognizes
  `songVideos/*` entries; the existing 20 MiB per-media guard applies.
- No Room change, no new dependencies.
