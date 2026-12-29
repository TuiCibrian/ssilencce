# emulator-qa-tags-fw12c — Run 12 fw12c QA chunk 4 (Tags / genre split / sort search)

## Why

Run 12 fw12c QA chunk 4 verifies the user-reported tags/genre/search fixes on the final
integration DebugApk using the leased `ssilencce-mcp` emulator, without changing app source,
clearing app data, touching the user's Music folder or operating physical devices.

## What Changes

- No app source or behavior changes (QA only).
- New 4-file removable fixture set under `/sdcard/Music/QA/TagsFw12c`:
  genre `Pop; Rock` / `Pop` / `Rock`, `TXXX:LYRICS_STATUS` values
  `No sincronizado` / `Letra a corregir`, existing `TXXX:QA_ORIGINAL=KeepMe`,
  and title U+7121 U+80FD with `TSOT` (title sort) `Munou`.
- Verify five cases: (1) split genre `Pop; Rock` appears in `Pop` and `Rock` with sane
  detail/subcategory lists; (2) Tags navigation lists `LYRICS_STATUS` values with correct
  counts and songs; (3) single tag editor add/edit/remove custom tag round-trips to file
  read-back and Tags; (4) batch custom tag write and undo preserve originals; (5) search
  `munou` finds the U+7121 U+80FD title via `TSOT=Munou` case/accent-insensitively.
- Capture exact app-data baseline while stopped, restore it byte-for-byte at the end,
  remove own fixtures and rescan, verify restoration, stop the emulator.
- Evidence lives under `runtime/verify/results/run12-fw12c/tags/`.
