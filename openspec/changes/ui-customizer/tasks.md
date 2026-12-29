# ui-customizer tasks

- [x] Add `UiThemePreset` serializable model (version, format, color stops,
      intensity, motion, accent, AMOLED, corner radius, cover shape, text scale)
      with defaults and validation.
- [x] Add preference keys/getters next to the existing Aurora/accent settings.
- [x] Apply AMOLED background, typography scale and Material shapes in
      `SsilencceTheme`; keep defaults identical to the current look.
- [x] Tint the Aurora ribbon from the color stops + intensity and refresh it
      reactively.
- [x] Add the Customize UI Compose screen with the live Now Playing preview.
- [x] Add the Appearance preference row and settings navigation destination.
- [x] Reuse the accent color dialog; add a shared color picker for ribbon stops.
- [x] Apply the cover shape to the Now Playing cover and mini player thumbnail.
- [x] Export/import presets through SAF with validation and user feedback.
- [x] Add English strings; write DOCS_DELTA; run the compile gate.
