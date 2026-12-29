# Lyrics translation

## Why

Users who listen to songs in other languages want a readable translation under each lyric line. The
lyrics card work added lyric selection and sharing; translations complete that surface without
changing the original lyrics or karaoke behavior.

## What Changes

- Add a per-song, per-language translation store at `files/lyrics_translations/<songId>_<lang>.json`
  (JSON, editable, no Room change).
- Add a full-screen `Translation…` editor to the inline/fullscreen lyrics overflow: one editable
  translation field per original line, plus paste-a-block that splits a pasted translation by lines.
- Add a `Show translation` toggle to the same overflow. Manual/automatic translations render under
  each line, smaller and dimmer; karaoke highlighting stays on the original.
- Add optional on-device automatic translation for the `github` and `playstore` flavors using Google
  ML Kit Translation + Language Identification, isolated in `src/mlkit`. `fdroid` compiles
  `src/nomlkit`, has no ML Kit dependency and hides the automatic action.
- The target language defaults to the system/app language and is changeable from the editor. A model
  download requires explicit confirmation showing the approximate size; `Wi-Fi only` defaults ON and
  is persisted. Automatic results land in the same editable JSON cache.
- Manual backups include `Lyrics translations` by default (and restore it), with no Room changes.
