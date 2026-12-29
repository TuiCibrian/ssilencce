# Tasks — dl-tags-lyrics

- [x] Check SYLT support: kyant TagLib wrapper exposes only property
      map/pictures (no raw SYLT/USLT frames); Jaudiotagger 2.3.15
      `FrameBodySYLT` takes an opaque payload byte array, not structured
      line entries -> write the ID3v2.3 header (incl. SYLT) by hand
- [x] `Id3v23TagCodec`: ID3v2 (v2.3/v2.4) header strip incl. ID3v1 footer,
      v2.3 frame encode/parse, synchsafe sizes, text/USLT/SYLT/APIC/COMM
      body builders and parsers, LRC line timestamps (ms, fraction padded)
- [x] `Id3DownloadTagWriter.write`: guide §3 frames exactly, `WOAS` omitted
      when `spotifyUrl` is null, `COMM` from `ytUrl` (fallback
      `youtubeMusicUrl`), cover from `coverJpeg` else fetched from
      `coverUrl` (JPEG only), `TCON` from `LyricsStatus.tconValue`
      (omitted for null/Error)
- [x] `Id3DownloadTagWriter.verify`: re-reads the file, checks version 2.3
      and every metadata-derived frame
- [x] `OnlineDownloadLyricsResolver.resolve`: LRCLIB get -> search
      (±2 s closest) -> NetEase (cloudsearch/pc + lyric/v1, placeholders
      filtered, YRC JSON lyrics converted); instrumental flag ->
      `[au: instrumental]`; plain-only -> Unsynced; none -> None;
      all providers unreachable -> Error. Deezer skipped (login-only)
- [x] `OnlineDownloadLyricsResolver.embed`: ensures `.lrc` file holds the
      resolved text UTF-8, deletes previous USLT/SYLT preserving other
      frames, writes new USLT/SYLT in ID3v2.3, read-back verifies
      USLT == .lrc and SYLT entries == .lrc lines
- [x] Koin bindings in `MainModule.dataModule`
- [x] Compile gate green (github; playstore/fdroid attempted)
- [x] Fixture MP3 round-trip harness: tag write/verify, synced +
      instrumental + no-lyrics embed equality, TCON table
- [x] `DOCS_DELTA.md` + self-review of the diff
