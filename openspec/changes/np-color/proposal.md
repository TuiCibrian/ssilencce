# np-color — Now Playing backdrop color, per-song color and Classic notification color

## Why

The Now Playing backdrop can take a color that does not match the cover, and can keep showing the
previous song's color while the next cover loads. Light covers and light manual colors can make the
white player chrome unreadable. The Classic notification cannot follow the Now Playing backdrop.

## What Changes

- Root-cause and fix the cover palette: use the whole cover, rank swatches by population and
  saturation (dominant/vibrant with population weighting), clamp the effective background so white
  text/icons always meet WCAG AA, and reset the palette on song change so the previous song's color
  is never shown for the new one.
- Apply the effective color to every legacy player style that colors its background (Vibrant,
  Material You, Blur, Gradient, Full cover, Peek and their controls).
- New per-song manual background color (`song_appearance` Room table, DB v10, migration 9→10),
  stored through a new floating "Background color" sheet opened from the Now Playing overflow:
  suggested cover swatches, recent colors, eyedropper with loupe, hue ring with saturation/brightness
  and a hex field, live preview, "Restore default" and "Apply". Manual colors are included in
  backup/restore.
- New notification setting "Use Now Playing color" (default ON) for the Classic and custom
  notification providers: their background follows the same effective color (including the manual
  override) with readable foreground. The existing manual notification background remains available
  when the setting is off; the System media card is untouched.
