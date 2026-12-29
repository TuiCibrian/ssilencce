# artist-split-fw12b — Split multi-value artist/composer/genre tags by default

## Why
The user is normalizing their library to one multi-value separator (`; `) in
Artist / Album artist / Composer / Genre tags. Today splitting is opt-in (off by
default), so e.g. `Artista A//Artista B` shows as ONE artist in profile favorites
and every raw-string aggregation counts the joined string as a single artist.

## What Changes
- Splitting defaults ON for all four fields (Artist, Album artist, Composer,
  Genre) with Semicolon as the default separator. Absent preference keys mean
  "on" (fresh installs and existing users who never touched the setting);
  explicitly stored choices are preserved.
- Every artist/genre aggregation becomes split-aware: profile favorites/top
  lists, listening statistics (all-time + period), recap/insights/discoveries/
  achievements, Home artist suggestions, artist detail, search and Android Auto
  browse inherit the split-aware repositories; SQL `GROUP BY artist_name`
  results are post-processed in Kotlin (bounded, cached split, IO).
- Downloads tag writer joins multi-artists with the configured separator
  (default `; `).
- Single-line display (rows, now playing, notifications, widgets) shows the
  split values joined with `, ` (display-only; stored tag untouched). No schema
  change (Room v12).
