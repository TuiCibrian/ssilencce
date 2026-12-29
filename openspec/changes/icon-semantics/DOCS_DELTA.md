# DOCS_DELTA — icon-semantics

Run 9, wave 2. One icon per meaning across the app. No strings, Room, version, tests,
preferences or inherited code changed; only drawables and the resource IDs used by existing
surfaces.

## Inventory: glyphs that carried more than one meaning

Inventory method: every `R.drawable.*`/`@drawable/*` reference under `app/src/main` was grouped by
drawable, each group was read in context (menus, dialogs, sheets, settings XML, notification
providers, widgets, player styles), and byte-identical drawables were hashed to catch aliases.
The table lists every group with a competing meaning; the "Reviewed and accepted" list covers the
remaining multi-use groups that share one meaning.

| Drawable | Meanings found (sites) | Decision |
|---|---|---|
| `ic_shuffle_24dp` | (a) shuffle **Off / play in order** in the shuffle dialog, play-all header, player styles, queue, lock screen, widgets, custom notification, System card and Auto; (b) **Pure random** special mode; (c) **Shuffle all / Reshuffle / shuffle settings** in home tiles, playlist header, queue menu, media-selection menu and Settings > Playback | (a) → new `ic_play_in_order_24dp`; (b) → new `ic_pure_random_24dp`; (c) → `ic_shuffle_on_24dp` (crossed arrows). `ic_shuffle_24dp` is no longer referenced. |
| `ic_shuffle_on_24dp` | **Shuffle**, **More shuffle modes** row, **Smart mix** special mode | Shuffle keeps crossed arrows; More → new `ic_more_modes_24dp` (two sliders); Smart mix → new `ic_smart_mix_24dp` (brain). The shuffle actions (Shuffle all, Reshuffle, shuffle settings) now reuse crossed arrows. |
| `ic_artist_24dp` | **Artists**, **Most played artists**, **Most played album artists**, **Album artists** navigation category | Artists and Most played artists keep `ic_artist_24dp`; Most played album artists and the Album artists category use new `ic_album_artist_24dp` (artist + small disc) via new `icon_album_artist` selector. |
| `ic_language_24dp` | **Language/translation**, **Web search**, **Network features** toggle, **Website** About button | Web search → `ic_search_24dp`; Network features → `ic_cloud_24dp`; Website → `ic_open_in_new_24dp`; language/translation keeps `ic_language_24dp`. |
| `ic_history_24dp` | **History / recently played / undo**, **Recently added** drawer destination, **Seek to…** | Recently added → `ic_library_add_24dp` (matches home/playlists); Seek to → new `ic_seek_time_24dp` (clock); history/undo keeps `ic_history_24dp`. |
| `ic_palette_24dp` | **Palette / background color / color picker**, **Share to Instagram Story** | Instagram Story → `ic_share_24dp`; palette keeps `ic_palette_24dp`. |
| `ic_album_24dp` | **Album / album art**, **Last added** Aurora home tile, **Tag-split album artist** | Last added → `ic_library_add_24dp` (matches legacy home and the RecentlyAdded mode); tag-split album artist → `ic_album_artist_24dp`; album keeps `ic_album_24dp`. |
| `ic_graphic_eq_24dp` | **Graphic EQ**, **Decoder mode** setting | Decoder mode → new `ic_decoder_24dp` (chip); graphic EQ keeps `ic_graphic_eq_24dp`. |
| `ic_speed_24dp` | **Tempo**, **MediaCodec asynchronous queueing** | MediaCodec queueing → `ic_decoder_24dp`; tempo keeps `ic_speed_24dp`. |
| `ic_queue_repeat_24dp` / `ic_repeat_on_24dp` | **Scheduled Play again**, **Repeat queue** (bytes are identical) | Play again → new `ic_play_again_24dp` (repeat loop + play triangle); repeat queue keeps the Q-loop glyph. |
| `ic_more_horiz_24dp` vs `ic_more_vert_24dp` | Same **overflow / More** job with two glyphs | Normalized to `ic_more_vert_24dp` in the Aurora ribbon More item, Aurora player overflow, queue header and M3 player. |
| `ic_open_in_full_24dp` | **Fullscreen / expand** (art, always-expanded notification) and **Format** tool in the image editor | Format → new `ic_aspect_ratio_24dp`; fullscreen/expand keeps `ic_open_in_full_24dp`. |
| `ic_tune_24dp` | **Customize/options** (UI customizer, lyrics source, favorite-lyric management) and **Write settings access** | Write settings access → `ic_settings_24dp`; `ic_tune_24dp` stays the customize/options glyph. |
| `ic_text_fields_24dp` | **Composers** category and **text fields / text size** | Composers → `ic_person_24dp` (matches the Most played composers special mode); text tools keep `ic_text_fields_24dp`. |
| `ic_download_24dp` | **Download** (lyrics, update) and **Import** (UI preset, notes) | Imports → `ic_file_open_24dp` (matches the EQ profile import); download keeps `ic_download_24dp`. |
| `ic_save_24dp` | **Save** (in-app) and **Export playlist** | Export playlist → `ic_file_export_24dp` (matches the other export actions); save keeps `ic_save_24dp`. |
| `ic_settings_24dp` vs `ic_settings_applications_24dp` | **System settings** and **app management** | Settings destination/write-settings/display-settings use `ic_settings_24dp`; app settings, Advanced, background guide and setup wizard use `ic_settings_applications_24dp`. |
| `ic_queue_24dp` for **Queue next** in `menu_media_selection.xml` | Same job as the playlist menus' `ic_queue_play_next_24dp` | Queue next now uses `ic_queue_play_next_24dp` in both menu families; `ic_queue_24dp` stays the queue glyph. |

## Reviewed and accepted (not collisions)

- `ic_person_24dp`: generic person for composers, the local profile and scrobble accounts; a
  subject glyph, not an action glyph.
- `ic_radio_24dp`: the Genre category and genre fallbacks only.
- `ic_timer_24dp`: time-of-day/duration/sleep timer; all time-based.
- `ic_history_24dp`: history, recently played and undo; one history meaning.
- `ic_graphic_eq_24dp` vs `ic_equalizer_24dp`: the band editor section vs the equalizer
  destination; two related EQ surfaces, no duplicate action glyph.
- `ic_queue_repeat_24dp`/`ic_repeat_on_24dp`, `ic_repeat_one_24dp`/`ic_repeat_one_on_24dp`/
  `ic_song_repeat_24dp` and `ic_repeat_pause_24dp`/`ic_song_load_next_pause_24dp`: byte-identical
  aliases for the same repeat states, retained for compatibility.
- `ic_playlist_play_24dp`, `ic_queue_music_24dp` and `ic_music_note_24dp`: playlist, music list
  and generic music/song subjects; distinct from queue surfaces.

## Retained but no longer referenced

- `ic_shuffle_24dp` (the old list-with-arrows Off glyph) and `ic_more_horiz_24dp` stay in
  `res/drawable/` for resource compatibility but no screen references them. New code should use
  `ic_play_in_order_24dp`/`ic_shuffle_on_24dp` and `ic_more_vert_24dp`.

## Decisions

- The new special-mode glyphs are `ic_pure_random_24dp` (scattered dots), `ic_smart_mix_24dp`
  (brain, explicit user decision) and `ic_more_modes_24dp` (two horizontal sliders). Shuffle
  (crossed arrows) and Randomize (five-pip die) are unchanged.
- New glyphs are 24 dp, 2.2 dp round-cap/join strokes in the R2 family. Filled dots/triangles are
  used where a stroke knob would be unreadable at 14–20 dp (pure random, slider knobs, play-again
  triangle, die pips).
- The `icon_album_artist` selector uses the outline vector for both checked states; selected-state
  emphasis still comes from the navigation tint. A filled variant was not added so the brief's
  single `ic_album_artist_24dp` stays the only album-artist glyph.
- No architectural decision: no ADR needed. No strings were added, so `values/strings.xml` is
  untouched and no translation keys change.
- Keyboard/IME handling, Back navigation and bottom-chrome padding are untouched: this brief adds
  no screens, input fields or scrolling containers, only glyph swaps on existing surfaces.

## Doc updates to apply

### docs/FEATURES.md

1. Replace the existing `- **Repeat/shuffle icon family (R2 rounded)** ...` bullet with:

```
- **Repeat/shuffle icon family (R2 rounded)** - 24 dp vectors used by the player, queue header,
  lock screen, notifications, Android Auto and the Glance widgets: repeat loop with a bold "1"/"Q",
  `ic_play_again_24dp` (repeat loop with a play triangle) for scheduled Play again, song and queue
  next arrows, song and queue stop glyphs, load-next-and-pause, play in order (three list lines
  with a short down arrow), shuffle (crossed arrows), randomize (a rounded-square die with five
  pips), pure random (scattered dots), smart mix (a brain), more shuffle modes (two sliders) and
  album artist (an artist plus a small disc). The System and Custom media notifications, Android
  Auto and the Glance widgets show the die while Randomize is active, crossed arrows while Shuffle
  is active and the play-in-order glyph while shuffle is off. Repeat artwork stays
  Media3/session-driven. The 12 combined two-axis drawables were removed.
```

2. In the `- **Playback modes** ...` bullet, replace
   `shuffle off/on/randomize icons (randomize shows a rounded-square five-pip die)` with
   `play-in-order/shuffle/randomize icons (three list lines with a down arrow, crossed arrows and a
   rounded-square five-pip die)`.

3. In the same bullet, replace `plus a More shuffle modes row` with
   `plus a More shuffle modes row (two-slider glyph)`.

4. Add this new bullet after the repeat/shuffle icon-family bullet:

```
- **One icon per meaning** - Glyphs are unique per action across the app: play in order (list
  with a down arrow), shuffle (crossed arrows), randomize (five-pip die), pure random (scattered
  dots), smart mix (brain), more shuffle modes (two sliders), album artist (artist + small disc)
  and play again (repeat loop with a play triangle). The same audit split web search (search) from
  language/translation, recently added (library add) from history, album artists (artist + disc)
  from artists, seek-to (clock) from history, decoder/codec (chip) from graphic EQ/tempo, and
  Instagram Story share (share) from the color palette; overflow menus use the vertical-dots
  glyph everywhere.
```

### docs/CODE_MAP.md

1. Append to the `core/model/CategoryInfo.kt` **Notes** sentence:
   `AlbumArtists uses icon_album_artist (artist + small disc) and Composers uses ic_person_24dp,
   matching the special-shuffle rows, so neither duplicates the Artists glyph.`

2. Append to the `core/model/shuffle/SpecialShuffleMode.kt` **Notes** sentence:
   `Icons keep one meaning per glyph: Pure random uses ic_pure_random_24dp (scattered dots),
   Combined/Smart mix uses ic_smart_mix_24dp (brain) and MostPlayedAlbumArtists uses
   ic_album_artist_24dp; ShuffleModeChooser.kt uses ic_more_modes_24dp for More shuffle modes and
   ic_play_in_order_24dp for Off.`

3. Add this bullet to the next run-9 additions section:

```
- `res/drawable/ic_{play_in_order,pure_random,smart_mix,more_modes,album_artist,play_again,seek_time,decoder,aspect_ratio}_24dp.xml`,
  `res/drawable/icon_album_artist.xml`, `ui/component/compose/shuffle/ShuffleModeChooser.kt`,
  `core/model/shuffle/SpecialShuffleMode.kt`, `ui/component/compose/library/LibraryPlayAllHeader.kt`,
  player/queue/lock-screen/notification/widget/Auto shuffle mappings, `core/model/CategoryInfo.kt`,
  `core/model/navigation/NavigationCustomization.kt`, `res/menu/*`, `res/xml/preferences_screen_*.xml`
  - icon-semantics: one glyph per meaning. Off uses the new three-line play-in-order glyph; Pure
  random gets scattered dots; Smart mix gets a brain; More shuffle modes gets two sliders; album
  artists get an artist + disc glyph. The same pass split web search, recently added, seek-to,
  decoder/codec, Instagram share, export/import and settings-access glyphs and normalized overflow
  menus to vertical dots. No string, preference, Room or version change.
```

### AGENTS.md

1. In the `drawable/` bullet, replace
   `the R2 repeat/next/stop/load-next-pause and shuffle/randomize family (`ic_randomize_24dp` is
   the standalone rounded-square five-pip die; crossed arrows remain Shuffle off/on)`
   with
   `the R2 repeat/next/stop/load-next-pause, play-in-order/shuffle/randomize and special-shuffle
   family (`ic_randomize_24dp` is the standalone rounded-square five-pip die; crossed arrows are
   Shuffle, `ic_play_in_order_24dp` is Off/play in order, and pure random, smart mix, more shuffle
   modes, album artist and play again have their own glyphs)`.

2. In the `player/` bullet, replace
   `the R2 repeat/shuffle icon family (randomize is the rounded-square five-pip die)`
   with
   `the R2 repeat/shuffle icon family (randomize is the rounded-square five-pip die, Off is the
   three-line play-in-order glyph and Smart mix is the brain)`.

### docs/MISSING_FEATURES.md

- No change; no previously missing feature was implemented by this brief.

### ADRs

- No ADR. This is a pure icon/semantics standardization with no architectural decision.
