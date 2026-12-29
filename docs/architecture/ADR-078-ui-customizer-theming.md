# ADR-078: UI Customizer Theming

## Status

Accepted (run 8, 2026-12). Related decisions: ADR-009 (settings storage), ADR-026
(hybrid View/Compose UI), ADR-029 (dynamic color/theming), ADR-036/ADR-037/ADR-073 (Aurora
reference, drawer/header and shell motion), ADR-047 (live typed preferences restore) and
ADR-075 (per-song Now Playing appearance).

## Context

The Aurora look was hard-coded: a white ribbon, fixed 12/16 dp surfaces, a fixed cover radius and
platform text sizing. The run-8 UI customizer needs live color, intensity, motion, radius, cover
shape and text-size changes without reading preferences per frame, without activity-recreate loops
and without a Room schema bump. The defaults must reproduce the previous look exactly for users who
never open the new screen, and the same values must be exportable/importable for presets and
backup.

The app already centralizes settings in `SharedPreferences` through `util/Preferences.kt`
(ADR-009), derives Compose theming from a custom accent (ADR-029), keeps a hybrid View/Compose UI
(ADR-026), and has a single Aurora token bridge (`AuroraDesign`, ADR-036/ADR-037/ADR-073). Room is
reserved for derived/persistent app data (ADR-008) and run 8 explicitly forbids a schema change.

## Decision

- Store the customizer as one `@Serializable` `UiThemePreset` (format `ssilencce-theme`, version 1)
  in `SharedPreferences` through `util/Preferences.kt`: two or three `#RRGGBB` Aurora stops,
  intensity, motion, optional accent, AMOLED flag, corner radius, cover shape and text scale. The
  preset carries defaults equal to the pre-customizer look and validates format, version, color
  syntax, intensity, radius, cover shape and text-scale ranges before use.
- Read the individual preference keys reactively in Compose (`SharedPreferences.observeKeyAsState`)
  and derive `MaterialTheme.typography` and `MaterialTheme.shapes` once per change.
  `UiCustomizationTheme.scaledTypography` scales all 15 Material roles and returns the original
  instance at 1.0; `uiCustomizationShapes` keeps the default relative steps around the chosen
  radius. Global Aurora tokens (`amoledBackground`, `cornerRadius`) live as snapshot state in
  `AuroraDesign`, so surfaces read one stable token instead of the preference each frame.
- Route the ribbon through the same two/three stops, intensity and AMOLED keys and let it
  re-render only when one of those values changes. The existing accent setting remains the single
  accent source and is included in presets rather than duplicated.
- Apply the cover shape (`Square`, `Rounded`, `Circle`) to the Now Playing cover and mini-player
  thumbnail. `Rounded` keeps the existing per-screen cover radius so untouched installs do not
  change; `Circle` uses `RelativeCornerSize(0.5f)` (fraction of the smaller dimension).
- Export/import presets through SAF (`CreateDocument`/`OpenDocument`) using the shared
  `UiThemePresetCodec`; import parses and validates the whole preset first and applies it in one
  atomic preferences edit. Invalid files are rejected without changing any value. Reset restores
  every control to its default, including clearing the accent override.
- Text scaling applies to Compose Material typography only. Hard-coded `sp` values and legacy View
  text intentionally keep the platform font scale; legacy XML theme attributes refresh on the next
  activity recreation, as before.
- No Room schema change, no new dependency, no background service or polling. The customizer is
  one settings screen plus reactive preference reads.

## Consequences

- Defaults (12 dp, white ribbon, 100 %, Rounded) reproduce the previous look exactly, so an
  untouched install has zero visual change.
- The customizer flips every Compose surface in one frame after the atomic preference edit; it
  cannot loop activity re-creation because the activity does not restart to apply values.
- AMOLED pure black applies only while Aurora Glass is on; the existing black theme owns the
  non-Aurora case. The Aurora Glass on/off switch is not part of a preset.
- Compose text scales while legacy View text does not, which is an intentional mixed-stack
  limitation (ADR-026) rather than a bug.
- Presets are human-readable JSON and are also used by the backup's `customization/ui_theme.json`
  entry; importing a preset from a backup follows the same validation and atomic application.
- No Room migration or data migration is required; deleting the preference keys returns to the
  defaults.

## Related

- `openspec/changes/ui-customizer/`, `openspec/changes/media-backup/`.
- `docs/FEATURES.md` section 9, `docs/CODE_MAP.md` theme/customizer entries.
