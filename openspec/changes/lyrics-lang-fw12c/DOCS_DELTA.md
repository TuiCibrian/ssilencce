# DOCS_DELTA — lyrics-lang-fw12c

## Root causes

- The translation editor picker wrote its selection to the single global
  `Preferences.lyricsTranslationLanguage` (`setTranslationLanguage`), and `LyricsViewModel` only
  had one global target flow/document. Choosing a language for one song therefore changed the
  target for every other song.
- No per-song language choice existed in `LyricsTranslationStore` or in the lyrics-translations
  backup entry, and the picker had no favorites storage or pinned section; Settings > Lyrics had
  no favorite-language management entry.

## Decisions

- Per-song choices are stored in `files/lyrics_translations/song_languages.json` as a JSON object
  keyed by the same stable song id already used by `<songId>_<language>.json` documents (no Room
  change). `LyricsTranslationStore.backupFiles()` already lists every `.json` file in that
  directory, so the existing `LyricsTranslations` backup extra includes the selection map
  automatically; `restoreFrom` accepts that one reserved file name and merges its selections with
  the current map.
- The global `lyrics_translation_language` preference remains the default for songs without a
  per-song choice. The picker's first item is now `Default (<global target>)`; selecting it clears
  the song's override. Saving a manual translation or completing automatic translation for a song
  pins that song to the translated language.
- Favorite languages are stored in Preferences key
  `lyrics_translation_favorite_languages` as a comma-separated ordered list of normalized base
  language tags (backed up with Settings). The picker star toggle appends new favorites at the end;
  the Settings > Lyrics sheet manages add/remove/reorder (up/down buttons) and persists each change
  immediately. No ML Kit/nomlkit code or contract changed; `fdroid` compiles unchanged.

## docs/FEATURES.md

- Replace the **Manual lyrics translation** bullet with:

  "- **Manual lyrics translation** - The inline/fullscreen lyrics overflow adds **Translation…**: a full-screen Compose editor with one field per original line, a target-language picker (defaults to the global translation target, which itself follows the system/app language unless set; changeable per song), **Paste block** (splits pasted text by line into the fields), **Clear translations** and Save. Documents are stored per song and language as JSON in `files/lyrics_translations/<songId>_<lang>.json` (no Room schema change) and can be edited again at any time. The language chosen for a song is remembered per song in `files/lyrics_translations/song_languages.json` (same song id; included in the Lyrics translations backup extra and restored with it); choosing a language no longer changes other songs, and saving a manual or automatic translation pins that song to the translated language."

- After the **Translation display** bullet, add:

  "- **Favorite translation languages** - Each language row in the translation language picker has a star toggle; favorites are listed first in a pinned **Favorites** section (in their saved order) above **All languages**. Settings > Lyrics adds **Favorite translation languages**, a Compose sheet to add, remove and reorder (up/down) favorites, persisted immediately in the `lyrics_translation_favorite_languages` preference and backed up with Settings. Existing behavior stays the default when no favorites are set."

- In the **Automatic lyrics translation (github/playstore)** bullet, append after "manual translation/editing stay available in every flavor.":

  " Automatic and manual translations both use the per-song language (global target only as fallback)."

## docs/CODE_MAP.md

- Update `data/local/lyrics/LyricsTranslationStore.kt`:

  - **Responsibilities:** Load/save/delete documents, atomic temp replace, delete empty documents, read/write the per-song language selection map (`song_languages.json`, mutex-protected, JSON object keyed by song id, null removes the override), list backup files (documents plus selection map), validated restore from canonical archive names and the reserved selection-map file (merged with existing choices), negative extra-format ids.

  - **Notes:** Text entries, so they are not subject to the 20 MiB media guard. Per-song language choices ride in the existing `LyricsTranslations` backup extra; selecting the default clears the song's entry.

- Update `ui/screen/lyrics/LyricsViewModel.kt`:

  - **Responsibilities:** ... (replace "translation state (document, target language/system flag, busy, messages, model-download events)" with "translation state (document, effective per-song language flow, default-language flow, default-flag, busy, messages, model-download events)"). Add: per-song language selection is loaded from `LyricsTranslationStore` on song load and stored by `setTranslationLanguage` (null clears to the global default; no global preference write), with a load-generation guard against stale reloads; manual save and automatic translation pin the song's language; `LYRICS_TRANSLATION_LANGUAGE` changes only affect songs without a per-song choice.

- Update `ui/screen/lyrics/LyricsTranslationEditorDialog.kt`:

  - **Responsibilities:** Per-line fields, paste-a-block splitter, language picker (Default entry labelled with the global target + 58 ML Kit languages, star toggle per language, pinned Favorites section first in saved order, All languages section), clear, save, busy state, explicit model-download dialog with Wi-Fi-only switch and approximate size, auto-translate action hidden when unavailable.

  - **Inputs:** Song title, original lines, effective language, default language, using-default flag, current document, engine availability, busy flag, event flow.

- Update `ui/screen/settings/PreferencesScreenFragment.kt`:

  - Add to Responsibilities: Route `lyrics_translation_favorite_languages` to the Compose `LyricsFavoriteLanguagesDialog` sheet, refresh its summary on open and change (default summary or pinned display names), and import `LyricsTranslationLanguages`/the dialog.

- Update `util/Preferences.kt`:

  - Add to Responsibilities/Notes: `lyricsTranslationFavoriteLanguages` getter/setter (ordered normalized unique tags stored comma-separated under `lyrics_translation_favorite_languages`, removes the key when empty); read at picker/management time so defaults remain empty.

- Add new entry:

  "- `ui/component/preferences/dialog/LyricsFavoriteLanguagesDialog.kt` - Compose `AuroraSheetDialogFragment` for Settings > Lyrics favorite translation languages.

  - **Purpose:** Manage the ordered favorite translation languages pinned first in the translation language picker.

  - **Responsibilities:** `PreferenceSheetScaffold` list with up/down reorder and remove per favorite, **Add language** `ChoiceModal` listing supported non-favorite languages sorted by display name, immediate persistence through `Preferences.lyricsTranslationFavoriteLanguages`; empty state text.

  - **Inputs:** `LyricsTranslationLanguages`, `Preferences`.

  - **Outputs:** Updated ordered favorites preference.

  - **Dependencies:** Compose Material 3, `AuroraSheetDialogFragment`, `PreferenceSheetScaffold`, `AuroraActionRow`, `ChoiceModal`.

  - **Consumed by:** `PreferencesScreenFragment` via the `lyrics_translation_favorite_languages` preference click.

  - **Related files:** `util/Preferences.kt`, `ui/screen/lyrics/translation/LyricsTranslationEditorDialog.kt`, `res/xml/preferences_screen_lyrics.xml`, `res/values/strings.xml`."

- Update `util/BackupHelper.kt` Notes/Responsibilities mention: `lyrics_translations/*.json` includes `song_languages.json`; restore accepts that reserved name through `LyricsTranslationStore.restoreFrom` (still under the existing bounded JSON entry limit; no new content type).

## AGENTS.md (condensed code map)

- `core/` or `data/local/` bullet: in the `data/local/` lyrics store mention, append "and `lyrics_translations/song_languages.json` per-song language choices (included in the lyrics-translations backup)". In `util/Preferences.kt` bullet after translation target mention, add "`lyricsTranslationFavoriteLanguages` (`lyrics_translation_favorite_languages`)".
- `ui/component/` bullet: under `ui/component/preferences/` mention `LyricsFavoriteLanguagesDialog` (Settings > Lyrics favorite-language add/remove/reorder sheet).
- Strings paragraph / ui/screen lyrics bullet: note per-song language choice and favorites picker section.

## docs/agents/domain.md

- No change needed (no new ADR; ADR count unchanged).

## docs/MISSING_FEATURES.md

- No change (no listed gap implemented by this brief).

## docs/architecture

- No ADR required: storage reuses the existing file-backed `LyricsTranslationStore` and backup extra; UI reuses the shared Aurora sheet/modal pair with no Room or stack change.
