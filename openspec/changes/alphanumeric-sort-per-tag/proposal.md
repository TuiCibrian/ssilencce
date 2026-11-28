# Alphanumeric sorting per tag field

## Why

Every library list currently sorts strings with a single locale-aware collator that always enables
ICU numeric collation. That makes "Track 2" come before "Track 10" everywhere, which is desirable for
most album/title lists but can be wrong for fields where users expect plain lexical order (for
example artist or folder names that intentionally contain numbers).

## What Changes

- Add a per-field natural (alphanumeric) sorting preference covering the tag fields title, album,
  artist, album artist, composer, genre, file name and path/folder.
- Apply the preference centrally through `core/sort` collators so list, detail, file browser and
  queue ordering all agree.
- The default selects every field, preserving today's numeric-aware ordering exactly.
- Users can uncheck a field to switch just that field to plain lexical order.
- Add a Library settings row with a Compose multi-select dialog to edit the field set, plus a dynamic
  summary of the current selection.
