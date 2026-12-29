# Icon semantics: one icon per meaning

## Why

Several actions and modes reuse the same glyph for different meanings: the play-order "Off" row
and "Pure random" both use the list-with-arrows icon, "Smart mix" and "More shuffle modes" both use
the crossed-arrows shuffle icon, and "Most played album artists" is indistinguishable from "Most
played artists". Settings, menus, notifications, lock screen and widgets repeat the same
collisions, so the same picture means different things depending on where it appears.

## What Changes

- Add dedicated R2-family vectors (24 dp, 2.2 stroke, round caps) for Play in order, Pure random,
  Smart mix (brain), More shuffle modes (two sliders) and Album artist (artist + disc). Keep
  Shuffle = crossed arrows and Randomize = five-pip die unchanged.
- Use these glyphs in the shared shuffle chooser, the special-mode list, the library play-all
  circle, the player styles, queue, lock screen, notifications (custom and System card), Android
  Auto buttons and widgets.
- Sweep the app inventory for other one-glyph/many-meanings cases and fix the clear ones:
  web search vs language, recently added vs history, album artists vs artists, Instagram story
  vs color palette, seek-to vs history, decoder/codec vs graphic EQ vs tempo, "Last added" vs
  album, overflow dots, settings access glyphs and import glyphs.
- No new strings, no Room change, no version change. Preferences/DataStore untouched.
