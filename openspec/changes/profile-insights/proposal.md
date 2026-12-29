# Profile insights (run 8, wave 2)

## Why

The run-7b profile shows all-time stats, favorites and top lists, but it has no year recap, no
achievements, no shareable card, only one pinned lyric line and no sense of when the listener
plays music. The profile-hub reserved the `year_in_music`, `achievements` and `when_you_listen`
section ids for exactly these features.

## What Changes

- **Year in music recap**: a profile card opens a five-page, 9:16 story (progress bars, tap
  previous/next, close) with hours this year, top song and plays, new artists discovered with the
  first one and its date, peak hour/weekday and achievements earned this year. Each page can be
  shared as a PNG rendered with `ShareCardRenderer`.
- **Achievements**: a local, network-free catalog (7/30/100-day streaks, 10/100/500 hours,
  100/1000 songs, 50 artists, first favorite lyric) evaluated from existing Room statistics and
  shown as an earned/locked grid with progress.
- **Shareable profile card**: an overflow action renders a 4:5 card with the avatar, name, hours,
  streak, top song/artist and the three top artists, then shares or saves the PNG.
- **Rotating favorite lyric lines**: up to five pinned lines; `Set as favorite line` adds to the
  list, the profile rotates them every ~8 s only while resumed (not with reduced motion) and
  offers remove/reorder. Extras live in a JSON file; the existing single pinned column keeps the
  first entry. Backups carry all lines.
- **Discovery dates**: first play timestamp per artist/song shown as `Since <date>` in favorites
  and ranked top rows, plus a Discoveries list built from artist first plays.
- **When you listen**: a 7x24 monochrome hour/weekday heatmap with a peak-time summary and an
  empty state.
- The three reserved profile sections become implemented, so the profile-hub editor already
  covers their order and visibility.

No Room schema change (stays v11). No polling: everything is computed when the profile screen
opens, off the main thread.
