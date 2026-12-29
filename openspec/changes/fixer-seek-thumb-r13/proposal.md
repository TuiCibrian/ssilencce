# fixer-seek-thumb-r13

## Why

QA triage VERDICT=CODE (case3 C3.2b): on the Aurora visible normal seek bar, tapping the
track far from the thumb still seeks even with `seek_bar_touch_only_on_thumb=true`. The
thumb-only swallow `Box` overlays in `PlayerProgress` use `fillMaxHeight()` inside a
`BoxWithConstraints` that sits in an unbounded vertical scrolling `Column`, so
`fillMaxHeight()` is a no-op, the empty overlays measure 0 dp tall, and taps fall through
to the Material3 `Slider`.

## What Changes

- In `app/src/main/java/com/ssilencce/ui/screen/player/aurora/AuroraPlayerScreen.kt`
  (`PlayerProgress`, non-squiggly branch only), bound the `BoxWithConstraints` wrapping the
  Slider to `.height(48.dp)` so the existing `.fillMaxHeight()` thumb-only swallow boxes
  resolve to the 48 dp Slider touch area and swallow off-thumb taps again.
- No preference, string, resource, dependency, schema, version or other file changes.
  Thumb-center/gap geometry, thumb-origin drag, release-only seek/cancel, chrome hold,
  pref OFF full-track taps, squiggly/legacy bars and the hidden thin bar are unchanged.
