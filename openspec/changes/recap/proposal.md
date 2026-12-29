# Proposal — recap hub (run 8 wave 4, roadmap S1)

## Why

The profile's "Year in music" story is a single current-year recap computed when the profile opens.
The roadmap asks for a recap hub with a previous-month recap, a yearly recap (year to date, full year
from December 1) and browsable past months/years, and for sharing a recap page through the image
editor. The data already exists in the play-event tables, so no Room schema change is needed.

## What Changes

- `RecapPeriod` (month/year) with a local-time range: months are full calendar months, a current
  year is year-to-date until December 1 and the full calendar year from December 1.
- `ProfileRecap` becomes period-aware and carries top songs/artists/albums, discoveries, peak time,
  longest streak, achievements and play counts for any period. Everything is computed on demand from
  `PlayEventEntity`/`PlayCountEntity` on the IO dispatcher while a recap screen is open.
- The profile "Year in music" card opens a Recap hub (previous month, this year, past months, past
  years). Past months/years come from the existing play events, newest first.
- The story reader has 8 pages (hours, top songs, top artists, top albums with covers, discoveries,
  peak time, streak, achievements). Each page shows a Share action.
- Share opens the image editor prefilled with the page through the generic optional
  `ImageEditorDialogFragment.show(..., initialEdit)` launch (`ImageEdit.recapPage`,
  `EditTemplate.Recap`). Export stays in the existing image-editor pipeline; the recap worker adds no
  export, audio or GIF code.
- Pausing listening history stops new play events at the recording layer, and clearing statistics
  deletes the tables the recap reads, so recaps respect both without extra state.
- No Room schema bump, no new dependency, English strings only in `values/strings.xml`.
