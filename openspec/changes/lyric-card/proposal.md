# Lyric card (run 8, S2)

## Why

Selected lyric lines can currently only be copied or shared as plain text. Users want a
ready-to-post image card (Instagram post/story sizes) with the selected lines, song metadata
and the ssilencce mark. The renderer must be reusable by the future profile card and recap
pages.

## What Changes

- Add a "Share as card" action to the inline lyrics selection bar (`LyricsSelectionBar`).
- Add a card editor modal bottom sheet: live preview, 4:5 (1080x1350) / 9:16 (1080x1920)
  toggle, background choices (cover blur, cover palette color, plain dark), auto-sized text and
  a truncation note when more than 6 lines are selected.
- Add a reusable `ShareCardRenderer` (Compose `DrawScope` rendering off-screen to a PNG) plus a
  `ShareCardStore` (cache/`share/`, FileProvider share intent, MediaStore gallery save on API 29+,
  >24 h cache cleanup) in a shared package under `ui/component/compose/sharecard`.
- Route the card PNG through the existing FileProvider with
  `FLAG_GRANT_READ_URI_PERMISSION`; add the `cache/share` provider path.
- Keep existing text copy/share untouched and all new behavior opt-in (no default visual change).
