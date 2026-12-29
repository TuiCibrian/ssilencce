# Tasks — emulator-qa-tags-fw12c

- [x] Start fresh silent `ssilencce-mcp` emulator (default GPU, `-no-audio`) and verify
      installed DebugApk SHA256 matches the kit manifest `apks.json` (no reinstall/clear)
- [x] Mute stream 3 (volume 0 + muted) before launch/playback checks
- [x] Capture exact pre-mutation baseline while app stopped: app-data tar, DB/WAL/SHM,
      prefs, playback state, `extra_tags_index.json`, logical SQL dump, table counts,
      MediaStore/audio/thumbnails listings, device APK hash
- [x] Generate own 4-file MP3 fixture set with mutagen and push/scan under
      `/sdcard/Music/QA/TagsFw12c`
- [x] Case 1: fixture genre `Pop; Rock` appears in Pop and Rock, no combined genre entry,
      split detail/subcategory lists sane
- [x] Case 2: Tags navigation lists `LYRICS_STATUS` values with correct counts and songs
- [x] Case 3: single tag editor add/edit/remove custom tag (QA_MOOD) with Uppercase action,
      file read-back verification and Tags appearance/refresh
- [x] Case 4: batch custom tag write (`QA_BATCH_TAG=BatchOne`) and Undo byte-identical
      restoration of both originals
- [x] Case 5: search `munou` finds U+7121 U+80FD via `TSOT=Munou`, case/accent-insensitive
      (`munou`, `MUNOU`, `MÚNOU`)
- [x] Remove own fixture folder, rescan, restore exact baseline app data, verify hashes and
      logical dump, stop emulator with `-KillEmulator`
- [x] Write QA_REPORT.md, DOCS_DELTA.md and STATUS (QA only; no source fixes)
