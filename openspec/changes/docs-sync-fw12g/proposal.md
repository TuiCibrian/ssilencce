# docs-sync-fw12g - Run 12 fw12g documentation sync (over-video lyrics v2 + pause/shadow/header)

## Why

Two fw12g features are integrated and compile-green on parent `_integration12`:

- `np-video-lyrics-v2-fw12g` replaces the fw12f over-video lyric modes with one always-identical
  one-line synced view (real active line only; blank lines/intro draw nothing), measured
  free-band/screen-center placement, lyric-area tap to Navigation with shared top-right
  controls (no fullscreen button), a persistent top-right show/hide-lyrics button, plain lyrics
  as a scrollable block, and removes the separate fullscreen-video lyrics surface.
- `np-video-pause-fw12g` fixes the clipped one-line lyric shadow and the navigation list
  collision/hard cut at the top controls, and adds the persistent hidden-state bottom-left
  play/pause button shared with the Navigation bottom bar (`VideoHiddenControls.kt` /
  `VideoPlaybackToggleButton`, hidden-only, title only when lyrics are off, first-tap playback
  toggle without revealing chrome or opening Navigation, rendered once for Aurora/legacy).

The maintained docs still described fw12f reading/karaoke/fullscreen-overlay behavior and
stale hidden-bar wording. This docs pass reconciles them with the integrated source and both
features' `DOCS_DELTA`/`QA_REPORT` records.

## What Changes

- Update `docs/FEATURES.md` (Song videos bullet: hidden-state progress line + bottom-left
  play/pause button and title rule, first-tap toggle, shared geometry/insets/fade; unclipped
  one-line shadow; navigation list top inset/fade/anchor compensation; Aurora landscape vs
  known legacy Default landscape limitation; removed fullscreen-video lyrics surface).
- Update `docs/CODE_MAP.md` entries for `VideoHiddenControls.kt` (new shared hidden-state
  controls), `VideoOverlayLyrics.kt`, `AbsPlayerFragment.kt`, `AuroraPlayerScreen.kt`,
  `VideoChromeAutoHide.kt`, the light video-lyrics/UI and fw12f entries, and the fw12g
  sections (root causes, integrated updates, new second-feature subsection and honest
  verification/evidence/limits).
- Update `AGENTS.md` condensed code map (`ui/component/base`, `player/`, `player/aurora/`,
  `lyrics/`).
- Update `docs/architecture/ADR-080-song-videos-and-edits-export.md`,
  `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` and
  `docs/agents/domain.md` notes for both features; no new ADR is added (ADR count remains 89).
- Update `openspec/changes/docs-sync-fw12g/{proposal.md,tasks.md,DOCS_DELTA.md,STATUS}` to
  cover both features and the full maintained-doc delta.
- No app source, resource, configuration, version, README, metadata, contributor or
  translation changes; no device, emulator or app rebuild.
