# Proposal: Equalizer profile per screencast display

## Why

Equalizer profiles can already be associated with an audio output type or an exact output device,
but a screencast `Presentation` is a visual target, not an audio route: the phone keeps processing
and playing audio locally while the Now Playing screen is sent to a TV, HDMI screen or wireless
display. Users therefore cannot keep a dedicated EQ curve for that viewing setup.

## What Changes

- Add `EqProfile.associatedDisplayKeys: Set<String> = emptySet()` serialized with a default so
  existing profiles and exports remain valid.
- Persist a display association key derived from the display name (normalized, stable across
  reconnects) with the transient display id only as a fallback for unnamed displays.
- Publish the active screencast display through a small core state holder updated by
  `ScreencastManager` when the presentation starts and stops.
- Make `EqualizerManager` observe the active screencast display: a profile associated with that
  display is applied while the presentation runs and the profile that was current before the
  presentation is restored when it stops. Manual profile changes made during the presentation are
  kept instead of being overwritten on stop.
- Add a Compose "Use with this display" row to the existing equalizer profile saver/editor
  association card, shown only while a screencast display is presenting.
- Default stays "no association": with no display association the existing output-type,
  exact-device and no-match behavior is unchanged.

## Impact

- Modified: `EqProfile.kt`, `EqOutputAssociationPolicy.kt`, `EqualizerManager.kt`,
  `EqualizerViewModel.kt`, `EqualizerScreen.kt`, `ScreencastManager.kt`, `MainModule.kt`,
  `values/strings.xml`.
- New: `core/screencast/ScreencastDisplayStateHolder.kt`, OpenSpec change.
- No Room schema, dependency or permission change; screencast stays audio-neutral.
