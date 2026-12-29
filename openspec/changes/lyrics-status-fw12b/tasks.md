# Tasks

- [x] `LyricsStatus`: rename `tconValue` -> `tagValue`, add marker constants/helpers
- [x] `Id3v23TagCodec`: TXXX body builder + parser
- [x] `Id3DownloadTagWriter`/`DownloadTagWriter`: TCON = real genre, TXXX = status; verify read-back (genre + status frame)
- [x] `DownloadTrackMetadata`: add catalog `genres` list; Deezer album detail genres populate it (album/playlist/full-track)
- [x] `WorkDownloadManager`: pass lyrics status to `verify`, refresh TCON comments
- [x] Genre exclusion: `TagSplitResolver.genreNames` filter; `RealGenreRepository` list + per-song genre guard
- [x] `DownloadLyricsStatusDao.all()` query (no schema change)
- [x] `LyricsStatusIndexStore`: off-main index build (TXXX via TagLib, legacy TCON, Room), process cache + invalidation
- [x] `MetadataReader.LYRICS_STATUS` constant
- [x] New Compose section: Fragment + ViewModel + Screen (groups, counts, play-all headers with new `PlayAllScreenType`s, row tap/long-press, empty/loading states)
- [x] Navigation: `nav_lyrics_status` destination, Discover drawer catalog entry (`lyrics_status`), drawer routing
- [x] Strings in `values/strings.xml` next to related entries
- [x] Koin bindings (store + ViewModel)
- [x] Compile gate (3 flavors), focused self-review, DOCS_DELTA + STATUS
