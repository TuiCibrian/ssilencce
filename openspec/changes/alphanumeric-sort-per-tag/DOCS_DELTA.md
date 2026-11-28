# Docs delta — alphanumeric-sort-per-tag

## docs/FEATURES.md

Replace the **Sorting** bullet in section 4 (Library & Organization):

```markdown
- **Sorting** — Locale-aware collation with optional per-tag natural (numeric) ordering: Settings > Library > **Natural (alphanumeric) sorting** opens a multi-select of title, album, artist, album artist, composer, genre, file name and path/folder. Every field is selected by default (the historical numeric-aware behavior); clearing a field switches only that field to plain lexical order, and the choice is applied centrally by the sort collators to lists, details, file browser and queue sources. Article-ignoring sort (The/A/El…) with a user-editable keyword list, per-entity sort keys with persistence, and filename, path, track-number, date-modified, date-last-played, most-played and least-played keys on the all-songs, folder-song, genre-song and year-song lists. Play-statistics keys join the cached play-count table in memory (5 s TTL).
```

## docs/MISSING_FEATURES.md

Replace the ssilencce bullet in section 10 (Sorting):

```markdown
- ssilencce: locale-aware collator with per-tag natural (alphanumeric) ordering that can be
  disabled per field (title, album, artist, album artist, composer, genre, file name,
  path/folder), article-ignoring (The/A/El…) with a user-editable keyword list, per-entity sort
  keys including filename, path, track number, date modified, date last played and most/least
  played; only Musicolet-specific sort options remain missing.
```

## docs/CODE_MAP.md

Add after `core/sort/IgnoreKeywordPolicy.kt`:

```markdown
- `core/sort/SortField.kt` — Tag fields that support natural (numeric-aware) ordering.
  - **Purpose:** Stable identity and display labels for per-field sort preferences.
  - **Responsibilities:** Title, album, artist, album artist, composer, genre, file name and path tokens; preference-value parsing; label resources.
  - **Inputs:** Stored preference tokens.
  - **Outputs:** `SortField` values.
  - **Dependencies:** Android string resources (`R.string.title`, `album`, `artist`, `album_artist`, `composer`, `genre`, `sort_order_file_name`, `natural_sort_field_path`).
  - **Consumed by:** SortCollator, Preferences, SortMode callers, NaturalSortFieldsDialog, PreferencesScreenFragment.
  - **Related files:** core/sort/SortCollator.kt, util/Preferences.kt, ui/component/preferences/dialog/NaturalSortFieldsDialog.kt.
  - **Notes:** `preferenceValue` strings are persisted, so renaming one requires a preference migration.
```

Update the `core/sort/SortCollator.kt` entry:

```markdown
- `core/sort/SortCollator.kt` — Cached locale Collators with optional per-field numeric collation, plus name-based sorting helpers (article/custom-keyword aware).
  - **Purpose:** Provide cached locale Collators (natural or lexical per field) and name sorting helpers.
  - **Responsibilities:** Frozen collator cache keyed by locale + numeric flag (PRIMARY; numeric collation follows `Preferences.isNaturalSortEnabled(field)`), sortedByName/sortedByMediaName with an optional field, one sort normalizer per call.
  - **Inputs:** Locale, optional `SortField`, Iterable plus name selector.
  - **Outputs:** Collator instances, sorted lists.
  - **Dependencies:** android.icu.text.Collator, IgnoreKeywordPolicy, Preferences, SortField.
  - **Consumed by:** SortMode, SpecialRepository, ArtistDetailViewModel, folder pickers, tag-editor genre selector, AlbumListFragment composer filter.
  - **Related files:** core/sort/IgnoreKeywordPolicy.kt, core/sort/SortField.kt, core/sort/SortMode, extensions/media/DataExt.
  - **Notes:** ConcurrentHashMap cache; custom keywords apply only while the article switch is on.
```

Update the `core/sort/SortMode.kt` entry dependencies and notes:

```markdown
  - **Dependencies:** Koin (KoinComponent), Preferences, SortKey/SortItem, sortingCollator, SortField, IgnoreKeywordPolicy, PlaylistWithSongs.
```

```markdown
  - **Notes:** Preference keys "<id>_sort_order"/"<id>_descending"; SongSortMode.Dynamic variant. AllSongs and FolderSongs expose Track/Path; AllFiles exposes Path for folders and songs; string comparators resolve the per-field collator (title, album, artist, album artist, composer, genre, file name, path), while playlist names and unfielded helpers keep numeric collation. `ArtistSortMode.sorted(field)` lets composer/album-artist screens pick their own field. `normalizer()` snapshots the article toggle and custom keywords before building comparators, and `ignoreKeywords` feeds the section-letter helper. Genre detail uses dedicated GenreSongs/GenreAlbums/GenreArtists modes so its sort choices stay screen-local.
```

Update the `util/Preferences.kt` entry notes with:

```markdown
`sorting_natural_fields` is a string set of enabled `SortField` tokens and defaults to all fields when absent, preserving the previous numeric-aware ordering; an explicitly empty set means plain lexical ordering for every field.
```

Add after the `IgnoreKeywordsPreferenceDialog` entry:

```markdown
- `ui/component/preferences/dialog/NaturalSortFieldsDialog.kt` — Compose per-tag natural-sorting dialog.
  - **Purpose:** Choose which tag fields use natural (numeric-aware) collation.
  - **Responsibilities:** Checkbox list of all `SortField` values, scrollable bounded list, Cancel/OK, persists the selected set on OK.
  - **Inputs:** `Preferences.sortingNaturalFields`, `SortField`.
  - **Outputs:** Updated string-set preference; dialog dismissal.
  - **Dependencies:** MaterialAlertDialogBuilder, Compose Material3, SsilencceTheme, Preferences, SortField.
  - **Consumed by:** PreferencesScreenFragment (`SORTING_NATURAL_FIELDS`).
  - **Related files:** core/sort/SortField.kt, core/sort/SortCollator.kt, res/xml/preferences_screen_library.xml, res/values/strings.xml.
  - **Notes:** The row summary is refreshed by PreferencesScreenFragment and library data is reloaded when the set changes. All fields are checked by default.
```

Update the `ui/screen/settings/PreferencesScreenFragment.kt` entry:
- Responsibilities: add "Route SORTING_NATURAL_FIELDS to the Compose natural-sorting dialog, refresh its all/none/selected summary and reload the library on change."
- Dependencies: add `NaturalSortFieldsDialog`.
- Related files: add `NaturalSortFieldsDialog.kt`, `core/sort/SortField.kt`.

## AGENTS.md

Replace the condensed code-map line:

```markdown
- `core/sort/` — Locale-aware sorting with optional per-tag natural ordering (SortCollator, SortField, SortMode, SongPlayStatisticsCache).
```

## Decisions

- **No master switch.** The per-field multi-select is the advanced setting itself. Every field defaults to natural ordering, which matches the previous unconditional `numericCollation = true`; turning the feature off for a field is opt-out. This keeps the default byte-for-byte identical to the old ordering while exposing granular control.
- **Settings placement:** the row lives in Settings > Library next to the existing article-ignore sorting options rather than Settings > Advanced, because it directly changes library ordering and needs to be discoverable.
- **Composer and album-artist lists reuse `ArtistSortMode`** with an explicit `SortField` argument instead of new sort-mode objects, so the existing per-screen sort selection is preserved and the collator alone changes.
- **Folder names use the Path field**, matching the brief's combined "folder/path" field; playlist names are not tag fields and keep the existing natural ordering.
- **No Room/version change** was needed; the setting is a SharedPreferences string set and is included in existing backup/restore automatically.
- No ADR was added: this is a settings/ordering refinement, not a stack, layering or persistence decision.
