# ui-customizer (Run 8, F6)

## Why

The Aurora appearance is fixed: white ribbon, 12 dp surfaces, the existing cover
radius and the platform text size. Users asked for a single place to preview and
fine-tune the look, and to move a theme between devices.

## What Changes

- New **Settings > Appearance > Customize UI** Compose screen (UC1): a live mini
  Now Playing preview on top and grouped controls below.
- Controls: Aurora ribbon 2–3 color stops, ribbon intensity, ribbon motion,
  the existing accent color (reused, not duplicated), AMOLED pure black
  background, corner radius, cover shape (square / rounded / circle for the Now
  Playing cover and mini player thumbnail) and a 90–120 % Compose text scale.
- Every control is stored in `SharedPreferences`; the ribbon, Compose typography,
  Material shapes and cover views read them reactively. Defaults reproduce the
  current look exactly.
- **Reset to default** restores those defaults.
- **Export preset** writes a versioned `*.ssilencce-theme.json` through SAF;
  **Import preset** validates version, ranges and colors, then applies the preset
  atomically. Invalid files are refused with a clear message and change nothing.
- The serializable preset model (`UiThemePreset`, kotlinx.serialization) is kept
  in one class so the media-backup brief can reuse it.
- No Room schema change. No new background work: the preview ribbon animates only
  while the screen is resumed and the existing motion/battery-saver policy allows
  it.
