# ADR-075: Per-Song Now Playing Appearance and Shared Notification Color

- **Status:** Accepted
- **Date:** 2026-11-30
- **Context:** Run 7 (Now Playing, drawer and queue polish) user request.

## Context

The Now Playing backdrop is painted over the cover with white controls, but the old palette
extractor sampled only the left half of the artwork for its background, could pick a nearly white
or nearly black swatch, and kept the previous song's palette until the next cover finished
decoding. Light or colorful covers therefore produced unreadable text, and switching songs could
briefly show the previous song's color. The collaborator also asked for a manual per-song backdrop
and for the Classic/custom notifications to follow the same color as Now Playing.

The app already stores derived, transactional state in Room (ADR-008), resolves covers through the
Coil hierarchy (ADR-025) and derives player colors from the cover (ADR-029). Notifications have
separate provider decisions (ADR-064, ADR-065, ADR-066) and the run-5 lifecycle (ADR-072). Settings
restore uses the live SharedPreferences import contract (ADR-047). Fullscreen lyrics already share
the player backdrop (ADR-074).

## Decision

- Add an optional per-song appearance table `song_appearance(song_id INTEGER PRIMARY KEY,
  background_color INTEGER NOT NULL)` to Room. The database moves to version 10 with an additive
  `MIGRATION_9_10`; no other table or column changes.
- Resolve the effective background as the manual color when a row exists, otherwise a
  representative whole-cover color. `PaletteProcessor` ranks meaningful swatches by
  `population × (0.35 + 0.65 × saturation)` with a chromatic preference and an average-color
  fallback; `PlayerBackgroundColor` clamps the chosen color to a relative luminance of 0.08 while
  preserving hue and saturation and derives WCAG-AA foregrounds. Manual colors are stored raw and
  displayed through the same clamp.
- Key cover palettes by the queue position that requested them and reset the player to a neutral
  loading scheme on every song change, so a palette that arrives before the current-song flow
  updates is kept for the incoming song and a previous song's color is never reused.
- The picker is a Material 3 modal bottom sheet opened from Now Playing overflow → "Background
  color", with suggested cover swatches, the last eight recent colors, an eyedropper with a
  draggable loupe, a hue ring, a saturation/brightness field, a `#RRGGBB` field, live preview,
  Restore default and Apply. The np-color brief explicitly requires a bottom sheet; the run-7
  centered floating-card contract applies only to the shuffle modal, while the repeat modal and
  the background-color picker use their explicitly required bottom sheets.
- The Classic and custom RemoteViews notification providers follow the same effective color when
  `notification_use_now_playing_color` is on (default on), including a manual per-song color, with
  readable title/subtitle/icon colors. The System media card remains platform-colored. Providers
  cache the per-song color and invalidate it through `song_appearance_revision` instead of querying
  Room from the seek-bar refresh loop.
- Backups gain `appearance/song_appearance.json` containing `{songId, backgroundColor}` rows.
  Restore is additive and validates a positive song id and an opaque ARGB color; Restore default
  deletes the row.

## Consequences

- Every player surface that colors its background (Aurora, the inline fullscreen lyrics and the
  legacy styles) uses the same readable effective color, and the Classic/custom notifications can
  match it. The System card is not affected.
- Manual colors are persisted per song and survive skipping away and back; deleting a song leaves a
  stale appearance row that is harmless and only applies again if the same song id returns.
- The picker is one scrollable bottom sheet. Its content, live preview and persistence are not
  reduced by the host correction; the fixer-color-sheet change only replaced the original centered
  card with the explicitly required Material 3 bottom sheet.
- Room version 10 and the backup entry extend the schema/backup contracts; existing archives remain
  readable and the migration is additive.
