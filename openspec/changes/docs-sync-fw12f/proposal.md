# docs-sync-fw12f - Run 12 fw12f final documentation sync

## Why

Two fw12f fixes are integrated and compile-green:
- `avatar-crop-load-fw12f` fixes the shared static-image picker launch/decode path
  (`ImageCropProcessor.decodeBounded` treated the expected `inJustDecodeBounds` null as an open
  failure; URI read grant forwarded as `Intent.data` + `ClipData` + flag; API 28+ software
  `ImageDecoder` with sampled `BitmapFactory`/EXIF fallback).
- `np-video-autohide-fw12f` adds fullscreen-video-only 4 s auto-hiding chrome (tap-to-reveal,
  menu/seek/dialog/navigation/TalkBack holds, 200 ms or instant fade) and replaces the fw12e
  compact three-line/dark-pill over-video lyrics with scrim-free reading/karaoke/navigation
  typography, API 31+ host blur / API <31 light radial vignette fallback.

The maintained docs still described the fw12e compact-three-line/4 s-expand overlay and the
pre-fix crop-picker decode/launch behavior.

## What Changes

- Update `docs/FEATURES.md` (song-video UI/lyrics and shared image crop/adjust editor bullets).
- Update `docs/CODE_MAP.md` (new `VideoChromeAutoHide.kt` entry; amended in-place entries for
  over-video lyrics, crop editor/processing/contract/launchers, host/scrim/player/fragment
  entries; new fw12f section with remaining entries and source/evidence verification).
- Update `AGENTS.md` (condensed code map: player, aurora, lyrics, imagecrop, strings).
- Update `docs/architecture/ADR-080-song-videos-and-edits-export.md` and
  `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` (existing ADR notes;
  no new ADR - bug fix and extension under the existing ADRs).
- Update `docs/agents/domain.md` ADR summary/remaining-changes paragraph; ADR count stays 89.
- No source, resource, configuration, version, test, README, metadata, contributor, translation,
  history or device changes; docs-only pass (parent runs full5gate).
