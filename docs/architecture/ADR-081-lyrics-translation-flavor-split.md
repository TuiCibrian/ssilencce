# ADR-081: Lyrics Translation Flavor Split

## Status

Accepted (run 8, 2026-12). Related decisions: ADR-003 (flavors and source sets), ADR-009
(settings storage), ADR-021 (lyrics pipeline), ADR-053 (flavor-scoped Chromecast with a
`src/cast`/`src/nocast` split) and ADR-069 (GMS-only Cast feature).

## Context

Lyrics translation has two very different requirements. Manual translation is useful everywhere
and must work offline without Google services. Automatic translation is best on-device through ML
Kit Translation + Language Identification, which adds GMS dependencies and downloads language
models per target language; the F-Droid flavor must remain GMS-free and must not carry the ML Kit
dependency or source. Run 8 forbids a Room schema bump, so translations cannot become a new table.
The existing lyrics renderer already supports embedded translations and a `showTranslation`
setting, and the app already uses flavor source sets to isolate GMS features.

## Decision

- Store manual/automatic translations as editable JSON documents at
  `files/lyrics_translations/<songId>_<baseLanguage>.json`; the base language keeps one document
  per language (`es-ES` and `es-MX` share `es`). `LyricsTranslationStore` loads/saves/deletes
  atomically, deletes a document when it has no nonblank translations, lists files for backup and
  restores only canonical `<songId>_<lang>.json` names (negative extra-format ids allowed).
- Offer the manual editor in every flavor: one field per original line, a language picker
  (system/app language by default, changeable), Paste block (split by line), Clear translations
  and Save. Documents can be reopened and edited later.
- Reuse the existing `lyrics_show_translation` setting for the **Show translation** overflow item.
  A nonblank manual/cache translation is drawn under its original line, smaller and dimmer, and
  suppresses the embedded translation for that line; the embedded translation is only the
  fallback where no manual line exists, so translations are never duplicated. Karaoke/word
  highlighting stays on the original line. Plain lyrics render translations the same way.
- Keep the automatic engine behind `LyricsTranslationEngine` in `main`, with
  `LyricsTranslationEngineProvider` choosing the implementation from the flavor source set:
  `src/mlkit` (github/playstore) returns `MlKitLyricsTranslationEngine`; `src/nomlkit` (fdroid)
  returns an unavailable no-op engine. `fdroid` declares no ML Kit dependency and compiles no ML
  Kit source.
- Automatic translation only runs in `github`/`playstore`: identify the source language, require
  explicit confirmation when a target model is missing, show the approximate size (about 30 MB
  per missing model), default Wi-Fi-only downloads ON and persist the choice, download through
  ML Kit, translate each nonblank line on-device, save the result to the same editable JSON cache
  and reuse it offline. Close translators after each operation, report the Wi-Fi requirement on a
  metered connection and return a clear failure message for other errors.
- Prefer the target-language setting (`lyricsTranslationLanguage` null = system;
  `lyricsTranslationTargetLanguage` resolves it) and expose the target language in the editor.
- Room stays v11. Translations are file-backed and included in the zip backup as
  `lyrics_translations/*.json` (default-on extra); restore validates the name and re-encodes the
  document. No new preference beyond the target language and Wi-Fi-only flag is required.

## Consequences

- Manual translation works in every flavor, including offline F-Droid installs; automatic
  translation is absent (not merely disabled) in `fdroid`.
- GMS builds gain ML Kit artifacts and may download models on first use; the explicit
  confirmation and default Wi-Fi-only policy keep that user-controlled.
- Translations survive song/queue changes and app restarts as files, and older archives without
  the entry restore unchanged.
- A translation can become stale if the lyrics text changes; the editor exposes the original
  lines and the renderer aligns by position/text fallback, so the user can correct it.
- No Room migration, no database query and no background job; translation work only runs from the
  visible lyrics UI.

## Related

- `openspec/changes/lyrics-translate/`, `openspec/changes/fixer-translation-display8/`,
  `openspec/changes/media-backup/`, `openspec/changes/merger-song-video8/`.
- `docs/FEATURES.md` section 3 and the flavor notes, `docs/CODE_MAP.md` translation entries.
