# DOCS_DELTA — tags-website-seek

Worker: `tags-website-seek`. No ADR is required: the change adds display filtering, a seek-drag
cancel affordance and a precision mode on top of existing UI/preference patterns.

## docs/FEATURES.md

Add to **§2. Equalizer & Sound**, under the existing "Per-song speed and pitch" / "Sound settings
sheet" bullets (suggested directly after the per-song bullet):

```markdown
- **Precise speed entry** - Default-off "Precise speed entry" switch in the Speed and pitch card.
  Simple mode keeps the 0.500x-2.000x slider with two decimals. Advanced mode adds a decimal text
  field that accepts up to four decimal places and -/+ buttons stepping by 0.001x; invalid or
  out-of-range input stays editable with an inline 0.5x-2.0x hint. Global tempo and the per-song
  "Apply to this song only" override store the rounded four-decimal value, and the active per-song
  override is formatted with four decimals while the mode is on.
```

Add to **§7. Now Playing Screen**, after the existing "Seek helpers" bullet:

```markdown
- **Cancel seeking** - While dragging the seek bar, a circular X target is overlaid at the start of
  the bar. Tapping it (for example with a second finger) stops the drag and restores the pre-drag
  position without seeking. Implemented in the shared `MusicSlider` (all seven View player styles),
  the Aurora squiggly and Compose sliders, the lock-screen player and the external-audio mini player.
```

Add to **§7. Now Playing Screen** (or §10. Metadata & Info), under the display options:

```markdown
- **Hide website info from tags** - Appearance > Display option with Off / Current song only /
  Everywhere (default Off). Display-only removal of URL schemes, `www.` tokens, bare domain tokens
  and their bracket frames from title, artist and album text. Current song only affects now-playing
  surfaces (player styles, Aurora, lock screen, queue header/current row, mini player, notification,
  widget, Android Auto media metadata); Everywhere also filters library lists, album/artist detail
  headers, search results and queue rows. Files and tags are never rewritten, and tag editors /
  metadata details keep the raw values.
```

## docs/MISSING_FEATURES.md

- Remove from **§7. Tags, lyrics & album art** (line "Hide website info from tags"):
  `- **Hide website info from tags** (current song / everywhere).`
- Remove from **§9. Now Playing screen**:
  `- **Seekbar helper buttons** — cancel seeking.`
  After removal that section has no remaining gap; replace its body with `No remaining feature gaps.`
- Rewrite **§5. Playback speed & pitch** (Appendix: Musicolet reference) to remove the 4-decimal
  gap:

```markdown
## 5. Playback speed & pitch

- Musicolet: up to 4 decimal places, per-song play speed, simple or advanced mode.
- ssilencce: global tempo (speed/pitch), an optional per-song override persisted in Room, and a
  default-off advanced speed mode with four-decimal text entry and 0.001x fine steps. No remaining
  feature gap in this section.
```

## docs/CODE_MAP.md

Add these file entries (same per-file format as the surrounding file, placed in the matching
package sections):

```markdown
- `core/model/tag/WebsiteInfoMode.kt` - Enum for the display-only website filter.
  - **Responsibilities:** Off / Current song only / Everywhere values stored by the
    `hide_website_info_mode` preference.
  - **Related files:** `util/TagWebsiteFilter.kt`, `util/Preferences.kt`,
    `ui/screen/settings` Appearance preferences.

- `core/model/equalizer/TempoFormat.kt` - Speed formatting/validation shared by the sound sheet.
  - **Responsibilities:** Two/four-decimal formatting with suffix, four-decimal rounding
    (BigDecimal HALF_UP), range-checked parsing (`.` or `,` input) and the 0.001x advanced step.
  - **Consumed by:** `ui/screen/sound/SoundSettingsScreen.kt`,
    `ui/screen/sound/AdvancedTempoControls.kt`,
    `ui/screen/sound/SongTempoOverrideControls.kt`.

- `util/TagWebsiteFilter.kt` - Display-only removal of website values from tag text.
  - **Responsibilities:** Remove URL schemes, `www.` tokens, bare domains and their bracket
    frames; clean leftover brackets/separators; expose `forEverywhere` (Everywhere only) and
    `forNowPlaying` (Current song only + Everywhere) helpers backed by
    `Preferences.hideWebsiteInfoMode`. Never writes tags or files; skips all regex work when the
    option is Off or the text has no match.
  - **Consumed by:** `extensions/media/DataExt.kt`, `extensions/media/ArtistNameExt.kt`,
    `data/model/Song.kt` (Media3 metadata only), queue/lock-screen/mini-player/notification/widget
    display paths, `playback/library/LibraryProvider.kt`.
  - **Related files:** `core/model/tag/WebsiteInfoMode.kt`, `util/Preferences.kt`.

- `ui/screen/sound/AdvancedTempoControls.kt` - Advanced speed editor composable.
  - **Responsibilities:** Four-decimal `OutlinedTextField` with decimal keyboard, commit on Done
    or focus loss, inline range error, and 0.001x decrease/increase buttons with 48 dp targets.
  - **Inputs:** Current speed, speed range, commit callback.
  - **Consumed by:** `ui/screen/sound/SoundSettingsScreen.kt`.
```

Update existing entries:

```markdown
- `ui/component/views/MusicSlider.kt` - also renders a 48 dp circular cancel target while tracking
  (synthetic ACTION_CANCEL stops the internal widget, restores the pre-drag value and calls the new
  `Listener.onSeekCancelled`; the listener default is a no-op).
- `ui/screen/sound/SoundSettingsScreen.kt` - also hosts the default-off Precise speed entry switch,
  the advanced four-decimal/fine-step speed controls and four-decimal per-song override formatting;
  the simple-mode slider keeps its previous two-decimal behavior.
- `ui/screen/sound/SongTempoOverrideControls.kt` - new `decimals` parameter selects the original
  two-decimal string (`song_tempo_override_active`) or the advanced string-keyed variant.
- `data/model/Song.kt` - `toMediaItem()` now routes title/subtitle/album title/artist through
  `TagWebsiteFilter.forNowPlaying` for Media3 metadata (notifications, widgets, Android Auto, cast,
  Bluetooth) without changing the `Song` fields.
- `extensions/media/DataExt.kt` - adds `Album.displayName()`, `Song.displayTitle()`,
  `Song.displayAlbumName()`, `Song.listTitle()`, `Song.nowPlayingTitle()`,
  `Song.nowPlayingArtistName()` and `Song.nowPlayingAlbumName()` display helpers.
- `extensions/media/ArtistNameExt.kt` - `String.displayArtistName(applyWebsiteFilter = true)` applies
  the Everywhere filter for display; scrobbling call sites pass `false` so Last.fm/ListenBrainz
  keep the raw resolved artist.
- `util/Preferences.kt` - adds `hideWebsiteInfoMode` and `advancedTempoMode`.
```

## AGENTS.md

- In the `util/` code-map bullet for `Preferences.kt`, append `hide website-info mode and advanced
  tempo mode` to the enumerated settings.
- In `core/model/` add `tag/WebsiteInfoMode.kt` and `equalizer/TempoFormat.kt`.
- In the `ui/screen/` sound bullet, mention `AdvancedTempoControls.kt`.
- In the `ui/component/views/` bullet for `MusicSlider`, mention the drag-cancel target.
- In the `data/model/`/`extensions/` summary, mention that display helpers apply the optional
  website-info filter while tag writing/scrobbling uses raw values.
- No new ADR; `docs/agents/domain.md` ADR count is unchanged.

## Decisions

- "Everywhere" is applied at display helpers and metadata builders, not at the repository/model
  read layer, so search matching, tag editing, scrobbling, M3U export, statistics CSV and file
  naming keep the original tag values. Metadata cached in `Song` is never mutated.
- Current-song-only deliberately leaves library lists and queue rows (other than the current row)
  untouched; it covers player styles, Aurora, lock screen, notification, widget, mini player and
  Android Auto now-playing metadata.
- File-name based song rows (`SongTitleMode.FileName`, or FollowSort while sorting by file name)
  are not filtered because the option targets tag text, not file names.
- Tag editors and the song-details metadata screen keep raw values by design (inspect/edit use
  case); the filter applies to player/library/search presentation surfaces.
- The advanced tempo mode is stored in SharedPreferences (excluded from nothing; normal settings
  backup covers it) and defaults off, so existing two-decimal behavior is unchanged.
- Seek cancel uses a second-finger/second-tap target over the bar; the pre-drag value is captured on
  tracking start and restored without committing a Media3 seek.
