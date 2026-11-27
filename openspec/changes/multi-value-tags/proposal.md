# Multi-value tags

## Why

Music files often store several artists, album artists, composers or genres in a single tag
using separators such as `;`, `/`, `,`, `&` or ` feat. `. The current library indexes those
raw strings as one entity, so a song such as "Artist A; Artist B" does not appear under
Artist A or Artist B.

## What Changes

- New "Multi-value tags" library settings section with per-field toggles for artist, album
  artist, composer and genre splitting, a built-in separator multi-select (`;`, `/`, `,`,
  `&`, ` feat. `, comma) and a user-editable custom separator list.
- All options default off, so the current grouping is preserved until the user opts in.
- When enabled, the artist, album artist, composer and genre repositories expand tag values
  and build one entry per value. Each entry lists only the songs that carry that value.
- Artist and album-artist details opened from split entries resolve the expanded name and
  show the matching subset. Composer and genre details are derived from the split value.
- The raw tag strings stay untouched in `Song` and remain the text shown in song rows and
  player screens.
- Split results are cached per raw value and separator signature; synthetic ids keep the
  existing navigation contracts without database changes.
- `ArtistNamePolicy` (album-artist fallback for missing artists) and `ComposerNamePolicy`
  (trim/case-insensitive comparison) are honoured by the split values.
