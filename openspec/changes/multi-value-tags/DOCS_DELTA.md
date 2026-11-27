# Docs delta for multi-value-tags

A docs agent should apply the following edits. No ADR is required: the change stays inside the
existing repository grouping layer (ADR-010) and does not alter the database, playback engine,
navigation graph or packaging.

## docs/FEATURES.md — §4 Library & Organization

Add after the **Album-artist fallback** bullet:

- **Multi-value tags** - Default-off per-field switches in `Settings > Library > Multi-value tags`
  expand artist, album-artist, composer and genre tags on user-selected separators (`;`, `/`, `,`,
  `&`, ` feat. ` and a sanitized custom list, up to 20 separators of 20 characters). Each split
  value receives its own artist/composer/genre entry; artist and album-artist details resolve the
  expanded name and list only the matching songs/albums, and genre details use the split songs.
  Song rows, player screens and the raw tags keep the original combined string. The artist policy
  (album-artist fallback for missing artists) and the composer normalization/case-insensitive
  matching are applied before splitting; composer and genre splitting require Android 11/API 30+
  because those tags are only projected there. Split results are cached per raw value and
  separator signature, and derived ids are synthetic (artist 30×10⁹ range, genre 40×10⁹ range) so
  no MediaStore/Room row is added. The album composer filter also lists and matches split composer
  values. Play-statistics artist attribution remains keyed by the recorded raw artist name.

## docs/MISSING_FEATURES.md — §5 Library & browsing

Remove this bullet:

- **Multi-artist / multi-album-artist / multi-composer / multi-genre tags** with custom
  separators (PRO).

## docs/CODE_MAP.md

Add three new file entries in alphabetical/package order:

- `core/model/TagSplitPolicy.kt` - Pure multi-value tag expansion, cache and synthetic ids.
  - **Purpose:** Split raw tag strings into library values without Android dependencies beyond
    resource ids for labels.
  - **Responsibilities:** `TagSplitField`/`TagSplitSeparator` enums, `TagSplitSettings` snapshot,
    separator sanitization/add/remove, case/space normalization, a bounded split cache keyed by
    separator signature + raw value, and stable synthetic artist/genre ids with id→name caches.
  - **Inputs:** Raw tag values, selected separator tokens, field toggles.
  - **Outputs:** Normalized value lists, synthetic ids, remembered display names.
  - **Dependencies:** Kotlin stdlib, Android resource ids.
  - **Consumed by:** `TagSplitResolver`, `RealArtistRepository`, `RealGenreRepository`,
    `NavigationExt`, `AlbumListFragment`, `Preferences`.
  - **Related files:** `data/local/repository/TagSplitResolver.kt`, `util/Preferences.kt`.
  - **Notes:** Fields are off by default; the default separator is `;` only when a field is
    enabled. The split cache clears when the separator set changes and at 20,000 entries.

- `data/local/repository/TagSplitResolver.kt` - Song-level tag expansion policy.
  - **Purpose:** Keep `ArtistNamePolicy`/`ComposerNamePolicy` application in one place.
  - **Responsibilities:** Resolve artist values with the optional album-artist fallback, normalize
    composer values, expose album-artist and genre value lists.
  - **Inputs:** `Song`, `TagSplitSettings`, album-artist-fallback flag.
  - **Outputs:** Value lists (`Artist.UNKNOWN` when the artist resolves empty).
  - **Dependencies:** `TagSplitPolicy`, `ArtistNamePolicy`, `ComposerNamePolicy`.
  - **Consumed by:** `RealArtistRepository`, `RealGenreRepository`.
  - **Related files:** `core/model/TagSplitPolicy.kt`, `core/model/ArtistNamePolicy.kt`,
    `core/model/ComposerNamePolicy.kt`.
  - **Notes:** Pure; no MediaStore or preference access.

- `ui/component/preferences/dialog/TagSplitCustomSeparatorsDialog.kt` - Compose custom-separator
  editor.
  - **Purpose:** Add/remove user-defined multi-value tag separators.
  - **Responsibilities:** Immediate persistence, add/remove validation messages, count/empty
    state and Done action.
  - **Inputs:** `Preferences.tagSplitCustomSeparators`, `TagSplitPolicy` limits/results.
  - **Outputs:** Updated string-set preference; dialog dismissal.
  - **Dependencies:** `MaterialAlertDialogBuilder`, Compose Material3, `SsilencceTheme`,
    `TagSplitPolicy`, `Preferences`.
  - **Consumed by:** `PreferencesScreenFragment` (`TAG_SPLIT_CUSTOM_SEPARATORS`).
  - **Related files:** `res/xml/preferences_screen_library.xml`, `res/values/strings.xml`.
  - **Notes:** Static strings use `stringResource`; it mirrors the sort-keyword dialog.

Update existing entries:

- `data/local/repository/ArtistRepository.kt`
  - **Responsibilities:** Add "multi-value artist, album-artist and composer expansion when the
    matching field is enabled; split artists keep a real MediaStore id only when their value is an
    untouched single tag, otherwise use a stable synthetic id resolved from every library song;
    split album artists use a synthetic album-artist id; similar-artist results exclude the
    current split name".
  - **Dependencies:** add `TagSplitPolicy`, `TagSplitSettings`, `TagSplitResolver`.
  - **Notes:** Add "All split behavior is opt-in; with the fields off the previous MediaStore
    grouping is byte-for-byte unchanged. `artistsForSongs()` also expands split values."
- `data/local/repository/GenreRepository.kt`
  - **Responsibilities:** Add "derive split genres from the projected `GENRE` column on API 30+
    (synthetic ids, counts per value, raw-value search), resolve split genre songs/details, and
    cache resolved split genre song lists for 10 s to keep cover binds cheap".
  - **Dependencies:** add `TagSplitPolicy`, `TagSplitSettings`, `TagSplitResolver`, `Build`.
  - **Notes:** Add "Split genres are unavailable below API 30 and keep the MediaStore.Genres path
    there; the genre query stays duration/ghost filtered."
- `util/Preferences.kt`
  - Add to **Responsibilities**: "`tagSplitSettings` snapshot (enabled fields + built-in/custom
    separators, default `;` when a field is first enabled) and the sanitized custom-separator
    string set."
  - Add to **Notes**: "`tag_split_artist`/`tag_split_album_artist`/`tag_split_composer`/
    `tag_split_genre` default false; `tag_split_separators` defaults to the semicolon value;
    `tag_split_custom_separators` is sanitized (20 chars, 20 entries)."
- `data/model/Artist.kt`
  - **Notes:** add "`isAlbumArtistFallbackId` exposes the synthetic album-artist id range so a
    cold-start lookup can resolve a split (or missing-artist fallback) album artist by scanning
    song album-artist values."
- `extensions/navigation/NavigationExt.kt`
  - Add to **Responsibilities**: "split-aware artist detail args: when artist splitting is on, song
    and album links target the first split artist's synthetic id; when album-artist splitting is on,
    album-artist links target the first split name."
  - Add to **Notes**: "Without the opt-in preferences the original artist-id/album-artist-name
    routing is unchanged."
- `ui/screen/library/albums/AlbumListFragment.kt`
  - **Responsibilities:** mention that the API 30+ composer filter expands split composer values
    through `TagSplitPolicy` and matches any split value per song.
  - **Dependencies:** add `TagSplitPolicy`, `TagSplitField`.
- `ui/screen/settings/PreferencesScreenFragment.kt`
  - **Responsibilities:** add "Multi-value tag switches/separators/custom-separator dialog and
    summaries; composer/genre switches hidden below API 30; changes reload the library."
  - **Dependencies:** add `TagSplitCustomSeparatorsDialog`, `TagSplitField`,
    `TagSplitSeparator`.
- `res/xml/preferences_screen_library.xml` (res section note)
  - Add: "hosts the Multi-value tags category, its four field switches, the built-in separator
    multi-select and the custom-separator dialog row; composer/genre switches are hidden below
    API 30."

## AGENTS.md — Repository Code Map (condensed)

- In `### core/ — Base, models & widgets`, add:
  "`core/model/TagSplitPolicy.kt` — Opt-in multi-value tag expansion (fields, separator
  sanitization, split cache, synthetic artist/genre ids and id→name maps)."
- In `### data/ — Data, repositories & network`, update the repository bullet:
  "`data/local/repository/` — ... + `TagSplitResolver` (song-level artist/album-artist/composer/
  genre expansion) and split-aware artist/genre grouping."
- In `### ui/ — Components, adapters & theme`, update `ui/component/preferences/`:
  "custom preferences + Compose preference dialogs (menu customization, notification layout/
  background, quick access, tag separators)."

## Decisions

- All new switches default off; no library grouping changes until the user enables a field.
- Default built-in separator is `;` only, so users who enable a field without opening the
  separator dialog still get the least aggressive, most common multi-value behavior.
- The custom separator list is trimmed/whitespace-collapsed, case-insensitive, limited to 20
  characters per separator and 20 entries.
- Composer and genre splitting is gated on Android 11/API 30+ because the app only projects those
  columns there; the settings rows are hidden below API 30.
- Split artists use a real MediaStore id when their value is an untouched single tag (covers,
  shortcuts and external intents keep working); derived values use stable synthetic ids.
- Split album artists always navigate by name; derived groups use a synthetic album-artist id to
  keep adapter stable ids unique and resolve shortcuts through the album-artist path.
- Artist play-statistics lists keep their recorded raw names; only library/entity groupings are
  split.
