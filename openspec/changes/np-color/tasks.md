# Tasks

## Palette and backdrop

- [x] Rewrite `PaletteProcessor` background selection (full cover, population-weighted dominant/vibrant, fallback average color)
- [x] Add `PlayerBackgroundColor` WCAG-AA lightness clamp and effective `PaletteColor` factory
- [x] Expose up to six suggested cover colors for the picker
- [x] Reset the player palette on song change (no previous-song color)
- [x] Apply the effective color to Aurora backdrop and legacy player color schemes

## Per-song background

- [x] Add `SongAppearanceEntity` + `SongAppearanceDao`
- [x] Bump Room to v10 with migration 9→10 and register DAO in Koin
- [x] Add appearance state, DB reads/writes, preview and notification refresh to `PlayerViewModel`
- [x] Add `BackgroundColorSheet` (suggested, recent, eyedropper + loupe, hue ring, S/B, hex, actions)
- [x] Add `BackgroundColorDialogFragment` and overflow entry in Aurora + legacy menu
- [x] Store recent colors in preferences

## Classic notification

- [x] Add "Use Now Playing color" preference (default on) and settings switch
- [x] Resolve the same effective color (manual override + cover palette) in Classic and custom providers
- [x] Add notification refresh command after apply/restore

## Backup, strings, docs

- [x] Add appearance entry to backup/restore (archive policy, entry model, summary, UI content)
- [x] Add English strings and the eyedropper drawable
- [x] Write DOCS_DELTA.md and STATUS
