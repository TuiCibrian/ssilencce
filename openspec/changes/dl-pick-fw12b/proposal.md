# dl-pick-fw12b — Browse library picker for downloads Review & edit

## Why
Users editing download metadata (Review & edit sheet and the YouTube form) must
re-type Artist / Album artist / Album / Genre values that usually already exist
in their library, risking spelling variants that split library entries.

## What Changes
- "Browse library" button next to the Artist, Album artist, Album and Genre
  fields in the Review & edit sheet (shared fields + per-track artists) and in
  the YouTube form. It navigates to the existing library list for that section
  (Artists / Album artists / Albums / Genres) in pick mode via new nav args
  `downloads_pick` / `downloads_pick_context`.
- Pick mode in the four existing list fragments/adapters: tap (or long-press)
  toggles selection with checked visuals, normal scroll/search/sort kept,
  play buttons, row menus and the Albums play-all header suppressed (no
  playback while picking). Artists/Album artists/Genres are multi-select;
  Album is single-select. A toolbar "Use selection" confirm returns the names
  through the fragment result API; Back cancels without changes.
- Multi values are joined with the configured tag-split separator
  (`Preferences.tagSplitSettings`, default `;`) so the library splits them back
  on read; fields stay manually editable.
- Picking an Album also fills album artist, year and genre from that library
  album and applies its cover through the existing bounded-JPEG cover path
  (clearable via the existing "Use catalog cover" / cover controls).
- Review & edit + YouTube form state is snapshotted to a JSON file in
  `filesDir` (debounced collector + awaited write before navigating to a
  picker) and restored on ViewModel creation, so it survives the picker round
  trip and process recreation. Room stays v12 (no schema change).
