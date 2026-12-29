# dl-tags-lyrics (run 12)

## Why

Downloaded MP3s must carry the exact ID3v2.3 tag set of the user's library
(guide §3/§6) and synced lyrics must be embedded so that the `.lrc` file,
`USLT` and `SYLT` are exactly equal (guide §4.6), with the lyrics status
mirrored to `TCON` (§5). No existing writer exposes raw `SYLT` frames:
the kyant TagLib wrapper only offers a property map/pictures, and
Jaudiotagger's `FrameBodySYLT` takes an opaque byte payload instead of
structured per-line entries.

## What Changes

- `Id3v23TagCodec` (src/main, `data/download`): hand-written ID3v2.3
  read/write/strip for MP3 files — text frames (UTF-16), `APIC`, `COMM`,
  `USLT`/`SYLT` (UTF-8, lang `XXX`), frame parsing for verification.
- `Id3DownloadTagWriter : DownloadTagWriter`: writes guide §3 frames
  (`TIT2`, `TPE1` joined with `/`, `TPE2`, `TALB`, `TRCK`, `TPOS`, `TDRC`,
  `APIC` type 3 `image/jpeg`, `WOAS` only when `spotifyUrl` is non-null,
  `COMM` eng/empty-desc with the YouTube Music URL, `TENC` label,
  `TSSE Lavf58.76.100`, `TCON` only as the lyrics-status marker) and
  verifies them by re-reading the file.
- `OnlineDownloadLyricsResolver : DownloadLyricsResolver`: LRCLIB
  `/api/get` then `/api/search` (closest duration within ±2 s), then
  NetEase (cloudsearch + lyric v1); Deezer lyrics are skipped (no
  unauthenticated lyrics endpoint). `embed` deletes previous
  `USLT`/`SYLT`, writes the `.lrc` file from the resolved text,
  embeds `USLT == SYLT == .lrc` and verifies by reading back.
- Koin bindings for both implementations in `MainModule` (`dataModule`).
