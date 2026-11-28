# Tasks

- [x] Add `SortField` model (title, album, artist, album artist, composer, genre, file name, path).
- [x] Add `SORTING_NATURAL_FIELDS` preference with an all-fields default and typed accessor.
- [x] Cache both numeric and lexical collators per locale; resolve the collator per field.
- [x] Route every `SortMode` comparator through the field-aware collator.
- [x] Route artist/album-artist/composer repository sorting and genre subcategory lists through the
      matching field.
- [x] Route folder pickers, composer filter, genre selector, file search/browser and similar-artist
      sorting through the matching field.
- [x] Add the Library settings row, Compose multi-select dialog and dynamic summary.
- [x] Reload the library when the field set changes.
- [x] Compile gate passes.
