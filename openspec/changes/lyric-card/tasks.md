# Tasks

- [x] Shared `ShareCardRenderer` (Compose DrawScope -> Bitmap, PNG) at density 1 so the same
      drawing code renders the on-screen preview and the 1080 px export.
- [x] `ShareCardStore`: cache/`share/` PNG staging, FileProvider URI, share intent with
      FLAG_GRANT_READ_URI_PERMISSION, MediaStore `Pictures/ssilencce` save (API 29+), >24 h cache cleanup.
- [x] Lyric card layout: max 6 lines, auto-sized text, `+N more lines` note, title, artist, small
      cover, app mark, three backgrounds, 4:5 and 9:16 sizes.
- [x] Card editor bottom sheet with preview, size toggle and background chips; share and save actions.
- [x] "Share as card" action in `LyricsSelectionBar` wired from `InlineLyricsLayer`.
- [x] FileProvider path for `cache/share` and English strings.
- [x] Compile gate green.
- [x] Self-review of the focused diff (no debug code, unused imports or unrelated edits).
- [x] DOCS_DELTA.md with exact docs bullets and decisions.
