# merger-feedback-fw12e - feedback placement integration

## Why

The accepted `feedback-placement-fw12e` patch was exported relative to the crop-only seed, while
this worktree inherits the compile-green five-feature integration tree `99d26d14` (crop,
NP/video lyrics, profile artists, queue persist, play-from-list plus lintfix). The patch must be
integrated without losing any inherited feature.

## What Changes

- Apply the full `patches/feedback-placement-fw12e.patch` (43 files) in this worktree: shared
  window-scoped bottom-chrome anchor registry and feedback hosts, shell/IME/player placement 8 dp
  above the topmost bottom chrome, Compose modal/sheet in-window hosts, bottom-chrome anchors on
  editors/crop/tag-editor/queue/player/lock-screen/fullscreen-lyrics, visible Toast/Snackbar
  migration to `AuroraFeedback`, and the original `feedback-placement-fw12e` openspec docs.
- Resolve the four conflicting files against the integrated tree:
  - `AbsPlayerFragment.kt`: keep fullscreen video visibility/backdrop-exclusive hiding and add the
    legacy bottom-chrome feedback anchor plus `AuroraFeedback.showAction` balance hint.
  - `InlineLyricsFullscreen.kt`: keep fullscreen video visibility, soft top/bottom gradients,
    transparent overlay and chrome hiding, and anchor the transport column.
  - `ProfileShareCardSheet.kt`: keep the shared artist-image pipeline and anchor the bottom action
    row.
  - `ProfileRecapStory.kt` (extra conflict beyond the three named in the brief): keep the profile
    artist images/bitmap loading and add the dialog `AuroraFeedbackWindowHost`.
- No Room schema, version, dependency, preference or maintained-doc changes.
