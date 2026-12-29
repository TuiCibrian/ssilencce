# DOCS_DELTA — ui-customizer (Run 8, F6)

## docs/FEATURES.md

Add under `## 9. UI, Themes & System`, after the **Accent color** bullet:

- **Customize UI (F6)** - `Settings > Appearance > Customize UI` opens a Compose screen with a live mini Now Playing preview (gradient cover, title/artist, play-pause circle, progress and a short Aurora ribbon) above grouped controls that apply immediately and persist: two or three Aurora ribbon color stops (shared HSV picker plus a third-stop switch), ribbon intensity, ribbon motion (same `aurora_ribbon_motion` key as Appearance), the existing accent color dialog, AMOLED pure black background (pure `#000000` behind Aurora), a 0–32 dp corner-radius slider feeding `MaterialTheme.shapes` and the `AuroraDesign.cornerRadius` token (navigation items, titled cards, home action tiles, More menu), cover shape Square/Rounded/Circle for the Now Playing cover and mini-player thumbnail (Rounded keeps the existing per-screen cover radius), and a 90–120 % Compose text scale. Defaults reproduce the pre-customizer look exactly (12 dp, white ribbon, 100 %, Rounded). Reset restores them. Export preset writes a versioned `*.ssilencce-theme.json` via SAF CreateDocument; Import validates format, version, ranges and colors through the shared `UiThemePreset` serializable model and applies atomically, refusing invalid files with an inline message and no change. Text scaling applies to Compose Material typography only; legacy View text keeps the platform font scale.

## docs/CODE_MAP.md

Add entries (paths relative to `app/src/main/java/com/ssilencce/`):

- `core/model/theme/CoverShape.kt` — `CoverShape` enum (Square/Rounded/Circle) with `preferenceValue`; `Rounded` is the default and keeps the existing cover-radius preference.
- `core/model/theme/UiThemePreset.kt` — `@Serializable` UI theme preset (format + version, 2–3 `#RRGGBB` stops, intensity, motion, optional accent, AMOLED, corner radius, cover shape, text scale) with defaults, hex parsing and `validate()`; shared with the media-backup feature.
- `ui/theme/UiCustomizationTheme.kt` — `scaledTypography` (all 15 Material roles, no-op at 1.0) and `uiCustomizationShapes` (keeps the 4/8/12/16/28 dp steps around the chosen radius).
- `ui/theme/CoverShapeStyling.kt` — `Shapeable.applyCoverShape` for the Now Playing cover and mini-player thumbnail.
- `ui/screen/settings/ColorPickerSheetContent.kt` — shared HSV/preset color picker extracted from the accent dialog, now also used by the ribbon stop picker.
- `ui/screen/settings/customizer/UiCustomizerScreen.kt` — UC1 Compose screen: live preview card plus grouped Aurora/theme/layout/presets controls and inline result message.
- `ui/screen/settings/customizer/UiCustomizerFragment.kt` — hosts the screen, owns SAF export/import, applies/resets presets and forwards color-picker results.
- `ui/screen/settings/customizer/ThemeColorPickerDialog.kt` — bottom-sheet stop picker delivering the chosen color through `FragmentResult`.

Update existing entries:

- `ui/theme/AuroraDesign.kt` — adds snapshot-state `amoledBackground` and `cornerRadius` tokens (`applyUiCustomization`) and a background getter that returns pure black for AMOLED.
- `ui/theme/Theme.kt` — observes the accent/AMOLED/corner/text-scale keys; derives typography and shapes and the AMOLED Aurora color scheme.
- `util/Preferences.kt` — new Aurora/UI getters, `uiThemePreset()`, `saveUiThemePreset()` (single atomic edit) and `resetUiTheme()`.
- `util/AuroraPreferences.kt` — new preference keys for stops, intensity, AMOLED, corner radius, cover shape, text scale and the screen row.
- `ui/component/compose/aurora/AuroraRibbon.kt` — applies the color-stop gradient and intensity and the AMOLED base color; re-renders only when a stop/intensity changes.
- `ui/screen/settings/AccentColorDialog.kt` — now delegates its content to the shared `ColorPickerSheetContent` (unchanged behavior).
- `ui/screen/player/cover/page/ImageFragment.kt` / `ui/screen/other/MiniPlayerFragment.kt` — apply the cover shape (Rounded keeps the old radius).
- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — reacts to `UI_COVER_SHAPE` by refreshing the mini-player thumbnail and player cover.
- `ui/component/compose/TitledSurface.kt`, `aurora/AuroraNavigation.kt`, `aurora/AuroraHomeActions.kt`, `aurora/AuroraMoreMenu.kt` — use `AuroraDesign.cornerRadius` (defaults match the old 12/16 dp).
- `ui/screen/settings/PreferencesScreenFragment.kt` — the Appearance row opens `nav_ui_customizer`.
- `res/navigation/graph_settings.xml` + `res/xml/preferences_screen_appearance.xml` — new destination and row.

## docs/MISSING_FEATURES.md

No change: F6 was not listed as a missing feature in Part 1/2/Appendix A.

## docs/architecture/ADR-078 (text for docs-sync)

**ADR-078: UI customizer theming**

- Status: Accepted
- Context: The Aurora look was hard-coded (white ribbon, 12/16 dp surfaces, fixed cover radius, platform text size). F6 needs live customization without per-frame preference reads, activity-recreate loops or a Room schema change.
- Decision: Store the customizer as one `UiThemePreset` in `SharedPreferences` (`util/Preferences.kt`). Compose observes the individual keys (`SharedPreferences.observeKeyAsState`) and derives `MaterialTheme` typography and shapes once per change; global Aurora tokens live as snapshot state in `AuroraDesign`; the ribbon reads its stop/intensity/AMOLED keys directly and re-renders off the main thread only when those values change; the View cover/mini-player apply `CoverShape`. Presets use the kotlinx.serialization `UiThemePreset` class (format/version/ranges/color validation) exported/imported through SAF and applied in a single preferences edit.
- Consequences: Defaults reproduce the previous look exactly. Text scaling is Compose-only (legacy View text follows the platform font scale). The accent remains the existing setting and is included in presets; legacy XML theme attributes still refresh on the next activity recreation, as before. No schema bump, no background computation and no new service.

## Decisions

- Aurora color stops tint the ribbon only; the app accent stays the existing accent setting (not duplicated).
- Reset restores every control on the screen, including clearing the accent to the theme default.
- The Aurora Glass on/off switch is not part of the preset; presets contain the customization values.
- AMOLED pure black applies only while Aurora Glass is on (the existing black theme owns the non-Aurora case).
- Text size scales Compose Material typography; hard-coded `sp` values and legacy View text are intentionally unchanged.
- `Rounded` cover shape keeps the existing `now_playing_corner_radius` (full radius on the player, half on the mini player), so untouched installs do not change.
- Export/import run off the main thread; import parses and validates the whole preset before a single atomic `SharedPreferences` edit.
