# nav-fw12 — Aurora ribbon: downloads out of the default bar

## Why

Run 12 added `downloads` to the `AuroraRibbon` default items, giving the bottom
bar 7 entries (home, queue, player, folders, albums, downloads, more). The bar
shows 6 slots, so `more` scrolls off-screen and the user cannot open the second
row or the entries behind More (user POCO feedback, run-12 fix wave 1).

## What Changes

- The Aurora ribbon default is again exactly 6 entries: home, queue, player,
  folders, albums, more. Downloads stays in the ribbon catalog as an opt-in
  entry (the navigation editor can still promote it deliberately), but it is no
  longer a default and is no longer auto-appended when parsing older saved
  states. Its default home is the More row (search, artists, playlists,
  downloads, settings).
- One-time startup migration (marker-gated, in
  `Preferences.migrateLegacyPlaybackPreferences()`): a saved ribbon state that
  is still the untouched run-12 default sequence gets `downloads` hidden in the
  ribbon (kept in order, so the editor shows it unchecked and it can be
  re-enabled) and downloads enabled in the More row. Any other saved state is a
  deliberate customization and is kept as-is.
- `more` must always be reachable in the visible bar: parsing a ribbon state
  forces `more` enabled, the navigation editor refuses to hide it, and the
  rendered ribbon repositions `more` into the first 6 visible slots if a
  deliberate customization puts it beyond them.
- Drawer entry and playstore hiding (`downloadsOnly`) are unchanged; no new
  strings, no Room/schema changes.
