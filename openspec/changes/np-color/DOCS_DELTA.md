# Docs delta — np-color

Apply these bullets to the project docs. Do not apply them from this worker.

## Decisions

1. **Floating modal, not a bottom sheet.** The lane text calls the picker a "bottom sheet", but the
   run-7 shared visual contract explicitly says the player modal is a centered Compose `Dialog` card
   "(not a bottom sheet)". `BackgroundColorSheet` is therefore a centered floating card: 18 dp
   corners, 24 dp screen margin, 420 dp maximum width, Aurora glass surface and a dimmed player.
2. **Manual colors are lightness-clamped.** The raw user pick is stored in `song_appearance`; the
   effective color is the same hue/saturation with lightness reduced until white title, controls,
   slider and icons meet WCAG AA (relative luminance ≤ 0.08). This is the brief's "adjust the color"
   option and keeps the manual and notification colors identical. The sheet shows the raw swatch and
   previews the effective color live on the player.
3. **Cover palette root cause.** The old extractor took the dominant swatch from the left half of the
   artwork, could pick a near-white/near-black or tiny-population swatch, and kept the previous
   song's palette until the next cover finished decoding. The new extractor uses the whole cover,
   ranks meaningful swatches by `population × (0.35 + 0.65 × saturation)`, falls back to the average
   color, clamps the result, and the player resets to a neutral scheme/palette on every song change.
   Palettes are keyed by the queue position that requested them, so a palette that arrives before
   `currentSongFlow` updates is kept for the incoming song.
4. **Classic/custom notification setting is ON by default.** Per the run-7 user decision, "Use Now
   Playing color" defaults to on. While on, the Theme / Cover colors / Custom color preferences are
   disabled because they are ignored; turning the setting off restores the previous behavior. The
   System media card is untouched (platform-colored).
5. **Room v10 only adds `song_appearance`.** No other schema changes. Backup entry:
   `appearance/song_appearance.json` (`[{songId, backgroundColor}]`), restored additively and
   validated (positive song id, opaque ARGB). Restore default deletes the row.
6. **Notification cache.** Providers cache the per-song manual color and invalidate it with the
   `song_appearance_revision` preference bump instead of querying Room from the seek-bar refresh loop.

## `docs/FEATURES.md`

### Section 7 — Now Playing Screen (add after the "Color schemes" bullet)

- **Readable cover backdrop** - The Aurora and fullscreen-lyrics backdrops and every legacy style
  that tints its surface use a representative cover color: the whole cover is quantized and swatches
  are ranked by population weighted by saturation, with a fallback to the average cover color. The
  effective background is clamped to a relative luminance of 0.08, preserving hue and saturation, so
  the white title, controls, slider and icons keep WCAG AA contrast even on light or colorful covers.
  The palette is keyed to the queue position that requested it and resets on song change, so the
  previous song's color is never shown for the new one.
- **Per-song background color** - Now Playing overflow → "Background color" opens a centered
  floating picker with six suggested cover swatches, the last eight applied custom colors, an
  eyedropper with a draggable loupe, a hue ring, a saturation/brightness field and a `#RRGGBB` field.
  Every choice previews live on the player; "Apply" stores it per song in Room
  (`song_appearance`, DB v10) and "Restore default" deletes the row and returns to the fixed cover
  color. The color is remembered when skipping away and back, is included in backup/restore, and is
  applied by the Aurora player, the inline fullscreen lyrics and the legacy styles that color their
  background.

### Section 11 — Notifications (extend the "Notification styles" bullet)

- **Now Playing color in notifications** - New "Use Now Playing color" switch under Notification
  style (default on). The Classic and custom RemoteViews providers use the same effective background
  as Now Playing, including the per-song manual color, and derive readable title, subtitle and icon
  colors from it. When the switch is off, the existing Theme / Cover colors / Custom color background
  setting applies again. The System media player card remains colored by Android.

## `docs/CODE_MAP.md`

### New files

- `core/palette/PlayerBackgroundColor.kt` — Pure effective-color policy: clamps any cover/user color
  to a readable background (relative luminance ≤ 0.08, hue/saturation preserved), builds a
  `PaletteColor` with WCAG-AA foregrounds, and can replace a palette's background while keeping its
  accent. Consumed by `PaletteProcessor`, `AbsPlayerFragment`, the notification providers and the
  backdrop luminance constants.
- `data/local/room/SongAppearanceEntity.kt` — `song_appearance(song_id PK, background_color INT)`
  Room entity for the optional per-song Now Playing background.
- `data/local/room/SongAppearanceDao.kt` — Per-song appearance lookup, all(), upsert/upsertAll,
  delete and clear.
- `ui/screen/player/BackgroundColorSheet.kt` — Floating Compose background picker: cover swatches,
  recent colors, eyedropper + loupe, hue ring, saturation/brightness field, hex field, live preview,
  Restore default and Apply.
- `ui/screen/player/BackgroundColorDialogFragment.kt` — Full-screen transparent DialogFragment host
  that dims the player and hosts `BackgroundColorSheet` with the activity-scoped `PlayerViewModel`.

### Updated entries

- `core/palette/PaletteProcessor.kt` — No longer uses the left-half notification palette heuristic.
  Quantizes the whole cover, selects the representative background with population/saturation
  weighting (average-color fallback), clamps it through `PlayerBackgroundColor`, and exposes
  `getSuggestedColors()` (up to six) for the picker.
- `core/SsilencceDatabase.kt` — Version 10, 13 entities and 11 DAOs; `MIGRATION_9_10` creates
  `song_appearance`.
- `core/model/player/PlayerColorScheme.kt` — `loadingColorScheme()` neutral scheme used between
  songs; `simpleColorScheme()` uses the dark cover background as the accent on light app surfaces.
- `playback/Playback.kt` / `playback/PlaybackService.kt` — Internal `REFRESH_NOTIFICATION` command
  so applying/removing a per-song color refreshes the current notification.
- `playback/notification/ClassicMediaNotificationProvider.kt` and
  `CustomLayoutMediaNotificationProvider.kt` — "Use Now Playing color" support: resolve the manual
  per-song color (cached, invalidated by `song_appearance_revision`) or the cover palette and use
  the same effective color as Now Playing; existing Theme/Custom behavior only runs when the setting
  is off.
- `ui/component/base/AbsPlayerFragment.kt` — Resolves the effective player color from the live
  preview, the stored per-song color or the position-keyed cover palette; resets to the neutral
  scheme on song change; opens the background picker from the overflow.
- `ui/screen/player/PlayerViewModel.kt` — Per-song background state, preview, DB reads/writes,
  notification refresh command and `resetPlayerScheme()`.
- `ui/screen/player/cover/CoverPagerFragment.kt` — The color callback now carries the queue position
  so a palette that arrives before the song switch is kept for the incoming song.
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` — Adds the "Background color" overflow entry.
- `ui/screen/player/aurora/AuroraPlayerBackdrop.kt` and
  `ui/screen/lyrics/InlineLyricsFullscreen.kt` — Luminance cap now references
  `PlayerBackgroundColor.MAX_BACKGROUND_LUMINANCE`.
- `util/Preferences.kt` — `notification_use_now_playing_color` (default true),
  `background_color_recent` (last eight colors) and `song_appearance_revision` (notification cache
  invalidation).
- `util/BackupHelper.kt`, `util/backup/BackupArchivePolicy.kt`,
  `util/backup/BackupEntryModels.kt`, `util/RestoreSummary.kt` — `appearance/song_appearance.json`
  backup entry, `SongAppearance` restore kind/content and validation.
- `MainModule.kt` — Registers `MIGRATION_9_10`, the `SongAppearanceDao` factory and the new
  `PlayerViewModel` dependency.
- `res/values/strings.xml` — Picker, notification setting and backup strings.
- `res/xml/preferences_screen_playback.xml` — "Use Now Playing color" switch.
- `res/menu/menu_now_playing.xml` — "Background color" item.
- `res/drawable/ic_colorize_24dp.xml` — R2-style eyedropper icon (24 dp, round caps/joins).

## `docs/MISSING_FEATURES.md`

No bullets need removing: the backlog did not list per-song Now Playing colors or notification
background following as missing features. Optionally extend the section 15 notification paragraph
with: "The Classic and custom providers can follow the Now Playing background (including a per-song
color); the System card remains platform-colored."

## `AGENTS.md`

- Repository Code Map, `core/` section: change
  "`core/SsilencceDatabase.kt` — Room database (v9) with 12 entities, 10 DAOs and migrations through
  8→9." to
  "`core/SsilencceDatabase.kt` — Room database (v10) with 13 entities, 11 DAOs and migrations through
  9→10 (v10 adds the per-song `song_appearance` table)."
- Repository Code Map, `core/palette/` bullet: append
  "`PlayerBackgroundColor` clamps the effective player background to a WCAG-AA-readable luminance
  and builds its foreground colors; `PaletteProcessor` also returns up to six suggested cover
  colors for the picker."
- Repository Code Map, `data/local/room/` bullet: append "`song_appearance` (per-song Now Playing
  background color)" to the entity list.
- Repository Code Map, `playback/notification/` bullet: append "The Classic and custom providers
  can follow the Now Playing effective color, including the per-song manual color
  (`notification_use_now_playing_color`, default on); the System card is platform-colored."
- Repository Code Map, `ui/screen/player/` bullet: append "The Now Playing overflow opens the
  floating background picker (`BackgroundColorSheet`/`BackgroundColorDialogFragment`): cover
  swatches, recent colors, eyedropper with loupe, hue ring, saturation/brightness and hex, live
  preview, restore default and apply."
- Repository Code Map, `util/Preferences.kt` bullet: append "per-song Now Playing background
  (`song_appearance_revision`), recent background colors and the notification
  `notification_use_now_playing_color` switch."
- Build & Verification: the Room version reference in the code map is the only build-adjacent text
  to change; no build command changes.

## ADR draft (optional, next free number — ADR-075)

### Per-song Now Playing appearance and notification color

**Status:** Accepted (run 7).

**Context:** The Now Playing backdrop must be readable for every cover and must never show the
previous song's color. Users also want a manual per-song color and the Classic notification to match
the player. The cover palette was extracted with the notification-oriented left-half heuristic and
was not reset between songs.

**Decision:** Store optional per-song background colors in a new Room table
`song_appearance(song_id PK, background_color INT)` (DB v10, migration 9→10). The effective color is
the manual color when present, otherwise a whole-cover representative swatch; both are clamped to a
relative luminance of 0.08 with hue/saturation preserved and the same `PaletteColor` foreground
policy. Palettes are keyed by the requesting queue position and reset on song change. The Classic
and custom notification providers follow the same effective color through the
`notification_use_now_playing_color` setting (default on) and invalidate their per-song cache with a
preference revision instead of querying Room from the refresh loop.

**Consequences:** Manual colors are stored raw but displayed clamped for readability. The picker is a
centered floating modal per the run-7 visual contract. Backups gain an `appearance/song_appearance.json`
entry. The System media card is unaffected. Deleting a song leaves a stale appearance row; it is
harmless and is restored only if the same song id returns.
