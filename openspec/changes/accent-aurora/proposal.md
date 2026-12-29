# Accent color for Aurora Glass

## Why

Settings > Appearance > Accent colour is ignored while Aurora Glass is active because
`SsilencceTheme` always returns the monochrome `AuroraDesign.colors` scheme first. Users can pick
an accent, but every Aurora control stays white.

## What Changes

- Resolve the saved accent into an accessible, dark-theme accent palette (tonal primary plus a
  tonal container) that keeps Aurora surfaces monochrome.
- Apply it to the Compose `ColorScheme` accent roles and to legacy Views through
  `AuroraLegacyStyling` (switches, progress bars, seek bars, sliders, check/radio tint, chips).
- Tint the explicit Aurora hardcoded accent states: navigation selected indicator/icon, player
  repeat/shuffle active state, player and lyrics sliders, current lyric line, mini player
  progress, play-all shuffle mode and profile/screencast progress bars.
- Show the accent in the Customize UI preview.
- Accent `0` (default) keeps today's monochrome look byte-for-byte.
