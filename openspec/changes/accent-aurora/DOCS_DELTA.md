# Docs delta — accent-aurora

## docs/FEATURES.md

Replace the existing **Accent color** bullet in section 13 (currently line ~176) with:

- **Accent color** (`Settings > Appearance > Accent color`) - Choose the accent from a preset palette or an HSV custom picker; the color overrides the theme-derived accent in Compose (`SsilencceTheme`) and in legacy views on devices with Material dynamic-color support. "Default" restores the theme-derived accent. Aurora Glass keeps its monochrome backgrounds, cards and glass surfaces but tints interactive accents with the same colour: primary/progress bars and sliders, checked switches and radio/check controls, selected navigation indicator/icon, active repeat/shuffle state, lyric selection and the current lyric line, play-all/shuffle mode, chips, mini-player progress and the Customize UI preview. Accent colours are resolved through the dark Material tone scheme, so the accent stays visible over Aurora's near-black background, and every on-colour is checked for WCAG-AA contrast. Accent `Default` keeps Aurora's exact previous monochrome white look. The picker is available while Aurora is on.

Replace the existing **Aurora lyrics legibility** bullet in section 13 (currently line ~189) with:

- **Aurora lyrics legibility** - Inline and fullscreen lyrics draw directly over the cover-tinted player backdrop with inactive lines at `.62` alpha and a semi-bold active line, with no lyrics backplate; the active line uses the Aurora accent (white by default) while legacy/default inactive alpha remains `.4`.

Replace the existing **Accent color** note in the Customize UI bullet (currently line ~177) where it says "the existing accent color dialog"; append instead: "the existing accent color dialog (the live preview progress bar and the accent swatch follow the saved accent, and the preview falls back to white for Aurora's monochrome default)".

## docs/CODE_MAP.md

Add this file entry after `ui/theme/AuroraDesign.kt` (before `ui/theme/AuroraMotion.kt`):

- `ui/theme/AuroraAccent.kt` — Aurora interactive accent palette.
  - **Purpose:** Resolve the saved Custom accent into accessible Material accent roles without tinting Aurora's surfaces.
  - **Responsibilities:** Build a dark `SchemeContent` palette from the ARGB accent; expose `primary`/`onPrimary` and `secondaryContainer`/`onSecondaryContainer`; enforce a WCAG-AA on-colour and 3:1 visibility over `#010101`; cache the last resolved accent; build `auroraAccentColorScheme` by copying only those roles over `AuroraDesign.colors`.
  - **Inputs:** ARGB accent preference (`0` = monochrome default).
  - **Outputs:** `AuroraAccentPalette` and an Aurora `ColorScheme` variant.
  - **Dependencies:** Kyant m3color HCT/SchemeContent, Compose Color, AndroidX ColorUtils, `AuroraDesign`.
  - **Consumed by:** `SsilencceTheme` (Compose), `AuroraLegacyStyling` and `MiniPlayerFragment` (Views).
  - **Related files:** `ui/theme/Theme.kt`, `ui/theme/AuroraDesign.kt`, `ui/theme/AuroraLegacyStyling.kt`, `util/Preferences.kt`.
  - **Notes:** Accent `0` bypasses the palette entirely and returns `AuroraDesign.colors`, preserving the old monochrome output. No Room/preference-schema change.

Update `ui/theme/Theme.kt` responsibilities (currently line ~4593) to append:

- "Run 9 resolves a saved accent through `AuroraAccent` and copies only `primary`/`onPrimary`/`secondaryContainer`/`onSecondaryContainer` into the Aurora scheme, leaving every surface role monochrome."

Update `ui/theme/AuroraLegacyStyling.kt` responsibilities/notes (currently lines ~4626-4632) to append:

- "Run 9 adds `applyAuroraAccentTint`: checked switch thumb/track, checkable compound buttons, checkable chips, checkable toggle-group buttons, seek/progress bars and Material sliders are tinted from `AuroraAccent.palette(Preferences.accentColor)`. A `WeakHashMap`-guarded `RecyclerView.OnChildAttachStateChangeListener` tints preference/list rows created lazily after the first hierarchy pass; accent `0` returns before any tinting."

Update `ui/component/compose/aurora/AuroraNavigation.kt` responsibilities or notes (currently lines ~4657-4665) to append:

- "The selected top-bar indicator, selected icon and drawer selected-row icon use `MaterialTheme.colorScheme.primary`, so a saved accent colours navigation while the selection backgrounds stay neutral."

Update `ui/component/compose/lyrics/LyricsView.kt` responsibilities (currently line ~4312) to append:

- "While Aurora is active the current synced line uses `MaterialTheme.colorScheme.primary` (white by default), matching the accent selection highlight."

Update `ui/screen/player/aurora/AuroraPlayerScreen.kt` responsibilities (currently line ~6044) to append:

- "The seek thumb/active track, squiggly slider colour and active repeat/shuffle tints use `MaterialTheme.colorScheme.primary`, so the saved accent colours them (white by default)."

Update `ui/screen/other/MiniPlayerFragment.kt` notes (currently line ~5355) to append:

- "While Aurora is active the circular progress indicator is tinted with the saved accent through `AuroraAccent.palette`; no accent leaves the theme default."

Update `ui/screen/settings/customizer/UiCustomizerScreen.kt` responsibilities (currently line ~4328-4333) to append:

- "The live preview's progress bar uses `MaterialTheme.colorScheme.primary`, so it reflects the saved accent (white for Aurora's monochrome default)."

Also add these smaller notes where the docs agent finds them:

- `ui/screen/profile/ProfileInsightsSections.kt`: achievement progress uses the Aurora accent (white by default) instead of fixed foreground white.
- `ui/screen/player/screencast/ScreencastNowPlayingScreen.kt`: the external Now Playing progress bar uses the saved accent only while Aurora is active, otherwise the existing white.
- `ui/screen/queue/QueueScreen.kt`: the queue lock toggle's checked tint follows the Aurora accent.
- `ui/screen/lockscreen/LockScreenPlayerScreen.kt`: the seek thumb/active track and active repeat/shuffle tints use the Aurora accent while Aurora is active (white by default); the non-Aurora lock screen is unchanged.
- `ui/screen/other/MiniPlayerFragment.kt`: also registers a SharedPreferences accent listener while its view exists, so clearing the accent restores the monochrome indicator without an activity recreate.
- `ui/dialogs/MultiCheckDialog.kt`: the dialog root runs `styleAuroraHierarchy`, so its lazily attached checkbox rows get the accent tint.
- `ui/screen/settings/AccentColorDialog.kt`: while Aurora is active the "Default" swatch is monochrome white rather than the current accent.
- `ui/screen/settings/PreferencesScreenFragment.kt`: the Accent color preference stays enabled while Aurora is active (only Theme/Material You/Black remain disabled).

## docs/MISSING_FEATURES.md

No change (no previously missing item is implemented by this brief).

## docs/agents/domain.md

No change (no new ADR; ADR count unchanged).

## AGENTS.md

Update the `ui/theme/` bullet in the Repository Code Map (currently line 112) to:

- `ui/theme/` - SsilencceTheme (custom accent), AuroraDesign (incl. the 56 dp `floatingCircleSize` token plus snapshot `amoledBackground`/`cornerRadius`), `AuroraAccent` (WCAG-AA accent roles for interactive Aurora controls; accent `0` keeps monochrome), AuroraMotion (260 ms shell motion), `UiCustomizationTheme` (scaled Material typography and radius-derived shapes), `CoverShapeStyling` (Shapeable cover shape), static M3 palettes, typography, Monet dynamic schemes.

Also append to the `ui/component/compose/aurora/` bullet (currently line 108), after the existing `AuroraDesign` bridge sentence: "The selected navigation indicator/icon and the drawer selected icon follow `MaterialTheme.colorScheme.primary`, so a saved accent colours navigation without tinting its glass surfaces."

## ADR

None. This is a theme-token extension of ADR-036/ADR-073, not a new architectural decision.

## Decisions

- Accent colours are tone-mapped through the dark `SchemeContent` palette instead of using the raw ARGB value: an arbitrary picker colour can be near-black and invisible on Aurora, while tone 80 keeps the chosen hue readable. The raw value is still what the picker/summary displays.
- Only `primary` and `secondaryContainer` families are replaced. Global `secondary` stays the monochrome secondary-text grey (overriding it would tint secondary labels and violate the "no other surface changes" acceptance); `primaryContainer` stays dark so the shared `MaterialSwitch`-style cards remain monochrome surfaces. Checked chips/FilterChips use `secondaryContainer` as Material intends.
- The Accent color preference is enabled while Aurora is on; the theme/black/Material You preferences remain disabled because Aurora ignores them.
- Legacy checkbox/switch state lists are rebuilt from their `defaultColor` because Android does not expose a `ColorStateList`'s individual state arrays to app code. The rebuilt list keeps checked/unchecked enabled and disabled entries; accent `0` never reaches this path.
