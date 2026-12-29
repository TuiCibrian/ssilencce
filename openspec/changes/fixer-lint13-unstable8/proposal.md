# Fixer: lint checkpoint 13 UnstableApi opt-in

## Why

Lint checkpoint 13 reports exactly one error: `SongVideoView.kt:209` uses
`ExoPlayer.Builder.setTrackSelector`, which Media3 marks `@UnstableApi`, without an opt-in.

## What Changes

- Add `androidx.annotation.OptIn` and `androidx.media3.common.util.UnstableApi` imports to
  `SongVideoView`.
- Annotate the private `bindVideo(file)` method with `@OptIn(UnstableApi::class)` so the opt-in
  is limited to the one method that touches the unstable builder API and is not propagated to
  the class or its callers.

No behavior, layout, resource, dependency, schema or version changes.
