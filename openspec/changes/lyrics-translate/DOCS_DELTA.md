# Docs delta — lyrics-translate

## docs/FEATURES.md — Section 3 (Lyrics), append these bullets

- **Manual lyrics translation** - The inline/fullscreen lyrics overflow adds **Translation…**: a full-screen Compose editor with one field per original line, a target-language picker (system/app language by default, changeable), **Paste block** (splits pasted text by line into the fields), **Clear translations** and Save. Documents are stored per song and language as JSON in `files/lyrics_translations/<songId>_<lang>.json` (no Room schema change) and can be edited again at any time.
- **Translation display** - A **Show translation** item in the same overflow (sharing the existing `lyrics_show_translation` setting, default on) renders manual/automatic translations under each line, smaller and dimmer; karaoke/word highlighting stays on the original line. A nonblank manual/automatic translation takes precedence per line and suppresses the embedded source translation for that line; the embedded translation is only drawn as the fallback where no manual line is available, so translations are never duplicated. Plain lyrics render them under each line too.
- **Automatic lyrics translation (github/playstore)** - **Translate automatically** detects the lyrics language with ML Kit Language Identification, asks for explicit confirmation showing the approximate model size (about 30 MB per missing model, Wi-Fi-only download default on and persisted) and translates on-device with ML Kit Translation. Results are saved to the same editable JSON cache and reused offline. The action is hidden and ML Kit is absent in `fdroid` (`src/mlkit` vs `src/nomlkit`, same pattern as cast/nocast).

## docs/FEATURES.md — Backup/restore bullet (section 9, line 198)

Replace “lyrics cache, song notes and custom artist images” with “lyrics cache, lyrics translations (`lyrics_translations/*.json`, included by default), song notes and custom artist images”.

Replace “a picker over all twelve content types - Settings, Playlists, Favorites, Play counts, Queues, Per-file settings, Per-song speed and pitch, Now Playing background colors, Profile, Synced lyrics, Song notes & bookmarks and Artist images -” with “a picker over all thirteen content types - Settings, Playlists, Favorites, Play counts, Queues, Per-file settings, Per-song speed and pitch, Now Playing background colors, Profile, Synced lyrics, Lyrics translations, Song notes & bookmarks and Artist images -”.

## docs/MISSING_FEATURES.md

No translation gap was listed; no removal needed.

## docs/CODE_MAP.md — add entries

- `data/model/lyrics/LyricsTranslation.kt` - Per-song/per-language translation document and language policy.
  - **Purpose:** Serialize editable lyric translations and resolve them back to display lines.
  - **Responsibilities:** JSON document (`songId`, `language`, `updatedAt`, lines with original text + translation), positional/text-fallback resolution, system-language normalization, supported-language list and display names.
  - **Inputs:** Original lyric line texts, language tags.
  - **Outputs:** `LyricsTranslationDocument`, aligned `List<String?>` translations, normalized base language.
  - **Dependencies:** kotlinx.serialization, `java.util.Locale`.
  - **Consumed by:** `LyricsTranslationStore`, `LyricsViewModel`, `LyricsTranslationEditorDialog`, ML Kit engine.
  - **Related files:** `data/local/lyrics/LyricsTranslationStore.kt`, `ui/screen/lyrics/LyricsViewModel.kt`.
  - **Notes:** Base language code (es-ES → es) keeps one file/model per language.

- `data/local/lyrics/LyricsTranslationStore.kt` - File-backed translation cache.
  - **Purpose:** Persist translations without Room (`files/lyrics_translations/<songId>_<lang>.json`).
  - **Responsibilities:** Load/save/delete documents, atomic temp-file replace, delete empty documents, list backup files, validated restore from archive entries (canonical name and document re-encode, negative extra-format ids allowed).
  - **Inputs:** Song id, language, document JSON, archive entry stream.
  - **Outputs:** `LyricsTranslationDocument?`, success flags, backup `File` list.
  - **Dependencies:** kotlinx.serialization, `LyricsTranslationDocument`.
  - **Consumed by:** `LyricsViewModel`, `BackupHelper`; registered in `MainModule`.
  - **Related files:** `util/BackupHelper.kt`, `util/backup/BackupArchivePolicy.kt`.

- `data/local/translation/LyricsTranslationEngine.kt` - On-device translation contract.
  - **Purpose:** Hide the flavor-specific ML Kit implementation.
  - **Responsibilities:** Availability, language identification, model presence/download, line translation, approximate model size; `TranslationModelResult` (Ready/WifiRequired/Failed).
  - **Inputs:** Source/target language, lyric lines, Wi-Fi-only flag.
  - **Outputs:** Detected language, translated lines, model result.
  - **Dependencies:** None (main source set).
  - **Consumed by:** `LyricsViewModel`, `LyricsTranslationEngineProvider`.
  - **Related files:** `src/mlkit/.../MlKitLyricsTranslationEngine.kt`, `src/nomlkit/.../LyricsTranslationEngineProvider.kt`.

- `src/mlkit/java/com/ssilencce/data/local/translation/MlKitLyricsTranslationEngine.kt` - GMS-flavor ML Kit implementation.
  - **Purpose:** On-device translation for github/playstore.
  - **Responsibilities:** Language identification, `TranslateRemoteModel` presence check, Wi-Fi-aware model download, per-line translation, translator cleanup, unmetered-network check.
  - **Inputs:** Context, text, languages, Wi-Fi-only flag.
  - **Outputs:** `TranslationModelResult`, translated lines.
  - **Dependencies:** ML Kit translate/language-id, play-services-tasks.
  - **Consumed by:** `LyricsTranslationEngineProvider` in `src/mlkit`.
  - **Related files:** `src/mlkit/.../LyricsTranslationEngineProvider.kt`.

- `src/mlkit/java/com/ssilencce/data/local/translation/LyricsTranslationEngineProvider.kt` - github/playstore provider returning `MlKitLyricsTranslationEngine`.
- `src/nomlkit/java/com/ssilencce/data/local/translation/LyricsTranslationEngineProvider.kt` - fdroid provider returning an unavailable no-op engine (no ML Kit dependency).

- `ui/screen/lyrics/LyricsTranslationEvent.kt` - One-shot editor events; currently `ModelDownloadRequired(language, approxSizeMb)` for the explicit download confirmation.

- `ui/screen/lyrics/translation/LyricsTranslationEditorDialog.kt` - Full-screen manual/automatic translation editor.
  - **Purpose:** Edit and trigger translations from the lyrics overflow.
  - **Responsibilities:** Per-line fields, paste-a-block splitter, language picker (system + 58 ML Kit languages), clear, save, busy state, explicit model-download dialog with Wi-Fi-only switch, auto-translate action hidden when unavailable.
  - **Inputs:** Song title, original lines, target language/system flag, current document, engine availability, busy flag, event flow.
  - **Outputs:** Save callback with aligned translations, language change, auto request/confirm callbacks.
  - **Dependencies:** Compose Material 3, `LyricsTranslationDocument`, `LyricsTranslationLanguages`, `ObserveAsEvent`.
  - **Consumed by:** `InlineLyricsLayer`.
  - **Related files:** `ui/screen/lyrics/InlineLyrics.kt`, `ui/screen/lyrics/LyricsViewModel.kt`.

## docs/CODE_MAP.md — update existing entries

- `ui/screen/lyrics/LyricsViewModel.kt`: add translation state (document, target language/system flag, busy, messages, model-download events), manual save and auto-translate orchestration, show-translation toggle, and translation-document reload on song/language changes. Dependencies add `LyricsTranslationStore`, `LyricsTranslationEngine`, `LyricsTranslationDocument`/languages.
- `ui/screen/lyrics/InlineLyrics.kt`: overflow adds Translation…, Show/Hide translation and language-aware translation rendering; hosts `LyricsTranslationEditorDialog` and translation message toasts.
- `ui/screen/lyrics/InlineLyricsContent.kt`: accepts aligned manual translations; renders them under plain lines and forwards them to `LyricsView`, where a nonblank manual translation takes precedence over the embedded translation.
- `ui/component/compose/lyrics/LyricsView.kt`: `manualTranslations` parameter; draws a nonblank manual/cache translation under the original line smaller/dimmer and suppresses the embedded translation for that line, falling back to the embedded translation only where no manual line is available.
- `util/Preferences.kt`: `lyricsTranslationLanguage` (null = system), `lyricsTranslationTargetLanguage`, `lyricsTranslationWifiOnly` (default true), and the two new keys.
- `util/BackupHelper.kt`: `LyricsTranslations` backup extra, zip items, restore kind, content option.
- `util/backup/BackupExtras.kt`: `LyricsTranslations` extra (included by default).
- `util/backup/BackupArchivePolicy.kt`: `lyrics_translations/` archive path and entry kind (checked before `lyrics`).
- `util/RestoreSummary.kt`: `LyricsTranslations` entry kind.

## AGENTS.md — Repository Code Map additions

- In `data/local/`: mention `lyrics/LyricsTranslationStore.kt` (per-song/per-language JSON translation cache under `files/lyrics_translations`, backup/restore helper) and `data/model/lyrics/LyricsTranslation.kt`.
- In `ui/screen/lyrics/`: mention the `translation/` editor and the overflow Translation…/Show translation entries.
- In `util/`: mention `BackupExtra.LyricsTranslations` default-on backup entry.
- In Build/verification/flavor notes: mention `src/mlkit` (github/playstore ML Kit translate + language-id) vs `src/nomlkit` (fdroid, none).

## Decisions

- No Room schema change; translations live in JSON files as required.
- `Show translation` reuses `lyrics_show_translation` so the overflow toggle and Settings stay in sync; default stays true and nothing changes until a translation exists.
- Automatic translation is hidden in fdroid; no ML Kit dependency is added there (verified with `:app:dependencies --configuration fdroidDebugRuntimeClasspath`).
- Model downloads always require explicit confirmation when any required model is missing; the approximate size is 30 MB per missing language model and Wi-Fi-only defaults on.
- ~~Manual translations are only drawn when the resolved lyrics have no embedded translation, avoiding duplicate lines.~~ **Superseded by `fixer-translation-display8`:** a nonblank manual/cache translation is displayed first under each original line; the embedded translation is only drawn as the fallback where no manual line is available, so duplicate translations are still never drawn.
- Negative synthetic ids from extra-format songs are supported in translation file names and restore validation.
- No new ADR: the flavor source-set split reuses the existing cast/nocast pattern; the storage decision is covered by the run-8 "no Room bump" rule.
