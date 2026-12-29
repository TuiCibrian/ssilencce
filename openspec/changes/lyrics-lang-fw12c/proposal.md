# Per-song translation language and favorite languages (fw12c)

## Why

Choosing a translation language in the lyrics editor currently changes a single global target, so
picking a language for one song changes every other song. Users who regularly translate into a few
languages also have to scroll the full language list every time.

## What Changes

- Remember the translation language chosen for each song (per-song selection stored by song id in
  `files/lyrics_translations/song_languages.json`, included in the existing lyrics-translations
  backup/restore). The global target preference is only the default for songs without a choice.
  Manual editing, automatic translation and translation display all use the song's effective
  language.
- Add favorite translation languages: a star toggle on every language in the translation picker,
  favorites listed first in a pinned section, and a Settings > Lyrics "Favorite translation
  languages" sheet to add, remove and reorder them (order persisted in Preferences).
- Keep `fdroid` compiling without ML Kit: the picker/favorites and per-song selection live in
  src/main; the no-op translation engine is unchanged.
