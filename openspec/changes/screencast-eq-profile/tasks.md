# Tasks: Equalizer profile per screencast display

## 1. Model and policy

- [x] 1.1 Add default-empty `associatedDisplayKeys` to `EqProfile` with equality support.
- [x] 1.2 Extend `EqOutputAssociationPolicy` with display keys (exact display wins, then device
  key, then type) and overlap removal.

## 2. Display state and resolution

- [x] 2.1 Add `ScreencastDisplayStateHolder` with an `ActiveScreencastDisplay` name-derived key.
- [x] 2.2 Publish/clear the active display from `ScreencastManager` on start/dismiss.
- [x] 2.3 In `EqualizerManager`, apply the display-associated profile while presenting, skip
  redundant applications, and restore the previous profile when presenting stops.
- [x] 2.4 Keep manual profile selections made during the presentation on stop.
- [x] 2.5 Normalize overlapping display associations on save/edit.

## 3. UI

- [x] 3.1 Pass the active screencast display through the profile saver/editor dialogs.
- [x] 3.2 Add the "Use with this display" row to the association card.
- [x] 3.3 Add the English string next to the existing association strings.

## 4. Documentation and OpenSpec

- [x] 4.1 Create proposal, tasks and `DOCS_DELTA.md`.

## 5. Verification

- [x] 5.1 Compile gate passes (`:app:compileGithubDebugKotlin`, BUILD SUCCESSFUL).
- [x] 5.2 Self-review of the diff (`git status`, `git diff --check`, manual review).
