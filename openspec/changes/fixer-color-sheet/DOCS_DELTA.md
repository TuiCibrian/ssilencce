# Docs delta — fixer-color-sheet

This delta supersedes the picker-host wording in `openspec/changes/np-color/DOCS_DELTA.md`.
Do not apply np-color's "floating modal / centered card" claims for the background-color picker.

## Decisions

1. **Bottom sheet, not a centered floating card.** The np-color brief explicitly requires Now
   Playing overflow → "Background color" to open ONE bottom sheet. The run-7 shared floating-modal
   contract belongs to the shuffle modal only, so np-color's original decision 1 is
   overridden. `BackgroundColorSheet` now renders an
   `androidx.compose.material3.ModalBottomSheet` (hidden → expanded, partially expanded disabled,
   Aurora glass container when Aurora is on). `BackgroundColorDialogFragment` remains the
   transparent full-screen `DialogFragment` entry point, now using
   `Theme.Ssilencce.Dialog.Fullscreen` with its own dim disabled: the sheet draws the scrim and owns
   every dismissal gesture, while the host keeps the activity-scoped `PlayerViewModel` and clears
   the live preview on dismiss/cancel.
2. Every picker section is unchanged: six suggested cover swatches, the last eight recent colors,
   the eyedropper with draggable loupe, the hue ring, the saturation/brightness field, the
   `#RRGGBB` field, live preview, "Restore default" and "Apply". Vertical scrolling, per-song Room
   persistence, backup/restore, palette/backdrop clamping and notification color logic are
   untouched. No schema or version change.

## `docs/FEATURES.md` — section 7

Replace the np-color "Per-song background color" bullet's opening sentence
("Now Playing overflow → "Background color" opens a centered floating picker ...") with:

- **Per-song background color** — Now Playing overflow → "Background color" opens a Material 3
  modal bottom sheet with six suggested cover swatches, the last eight applied custom colors, an
  eyedropper with a draggable loupe, a hue ring, a saturation/brightness field and a `#RRGGBB`
  field. Every choice previews live on the player; "Apply" stores it per song in Room
  (`song_appearance`, DB v10) and "Restore default" deletes the row and returns to the fixed cover
  color. The color is remembered when skipping away and back, is included in backup/restore, and is
  applied by the Aurora player, the inline fullscreen lyrics and the legacy styles that color their
  background.

## `docs/CODE_MAP.md`

Replace the two np-color entries with:

- `ui/screen/player/BackgroundColorSheet.kt` — Purpose: Material 3 modal bottom sheet for the
  per-song Now Playing background. Responsibilities: cover swatches, recent colors, eyedropper +
  loupe, hue ring, saturation/brightness field, hex field, live preview, Restore default and Apply;
  Aurora glass container; vertically scrollable content. Inputs: current `Song`, stored color and
  callbacks. Outputs: preview/apply/restore callbacks. Dependencies: Compose M3, `AuroraDesign`,
  `PaletteProcessor`, `ArtworkStore`, `Preferences`.
- `ui/screen/player/BackgroundColorDialogFragment.kt` — Purpose: transparent full-screen
  `DialogFragment` host that presents `BackgroundColorSheet` as the Material 3 modal bottom sheet.
  Responsibilities: activity-scoped `PlayerViewModel`, current song/stored color collection, preview
  clearing on dismiss/cancel, stable `TAG` and `newInstance()`; it deliberately adds no second dim
  because the sheet owns the scrim.

## ADR-075

In the Consequences paragraph replace "The picker is a centered floating modal per the run-7 visual
contract." with: "The picker is a Material 3 modal bottom sheet, as np-color explicitly requires;
the run-7 centered floating-card contract applies only to the shuffle modal; the repeat modal and
this picker use their explicitly required bottom sheets."

## `AGENTS.md` code map

In the `ui/screen/player/` bullet replace "floating background picker
(`BackgroundColorSheet`/`BackgroundColorDialogFragment`)" with "background-color bottom sheet
(`BackgroundColorSheet`/`BackgroundColorDialogFragment`)".
