# RUN12 fw12c QA chunk 4 (Tags / genre split / sort search) — emulator-qa-tags-fw12c

QA-only fresh session on the final integration DebugApk. Five assigned cases, no source
fixes or source edits. Evidence lives in
`runtime/verify/results/run12-fw12c/tags/` (`evidence/`, `screenshots/`, `tools/`, `fixture/`).

## Verdict

| Case | Status | Short result |
|---|---|---|
| 1. Fixture genre `Pop; Rock` appears in Pop and Rock; split detail lists sane | **PASS** | Genres list: Electronic 2, **Pop 3**, **Rock 3**, Synthwave 2; no combined `Pop; Rock` entry. Pop detail 3 songs (QA Tags Fourth, QA Tags Second, 無能); Rock detail 3 songs (QA Tags Fourth, QA Tags Third, 無能). Albums/Artists/Album artists/Composers subcategories sane in both (QA Tags Album / QA Tags Artist 1 album · 3 songs / QA Tags Artist / Empty). |
| 2. Tags navigation lists LYRICS_STATUS values and correct counts/songs | **PASS** | Tags names: `LYRICS_STATUS` `2 values · 4 songs`, `QA_ORIGINAL` `1 values · 2 songs`. LYRICS_STATUS values: `Letra a corregir` 2 songs (QA Tags Fourth, QA Tags Second) and `No sincronizado` 2 songs (QA Tags Third, 無能); song lists and play-all headers match. |
| 3. Add/edit/remove custom tag in single tag editor appears in Tags after rescan, read-back verified | **PASS** | Added `qa_mood`/`Calm` (Uppercase → `QA_MOOD`), saved (toast "Changes saved successfully."); device file read-back `TXXX:QA_MOOD=Calm` + LYRICS_STATUS preserved; Tags showed `QA_MOOD` → `Calm` (1 song, QA Tags Second). Edited to `Energetic`; read-back and Tags updated. Removed; read-back has no `QA_MOOD` (LYRICS_STATUS/title/genre preserved), Tags and index drop `QA_MOOD`. |
| 4. Batch custom tag write and undo preserves originals | **PASS** | Batch editor on QA Tags Third + QA Tags Fourth: existing `QA_ORIGINAL=KeepMe` shown, `LYRICS_STATUS` "Varies across files". Added `QA_BATCH_TAG=BatchOne`; report "2 updated · 0 partial · 0 failed …", "All requested fields were verified.", each `QA_BATCH_TAG: Written`. Read-back: only `TXXX:QA_BATCH_TAG` frame added; all originals byte-tag identical. Undo: "2 files restored, 0 failed."; both files SHA256 identical to pre-save originals. |
| 5. Search munou finds fixture title 無能 with TSOT Munou case/accent-insensitively | **PASS (tooling note on accented query text readback)** | Global search Songs mode: `munou` (lowercase, fresh recheck capture), `MUNOU` (uppercase), and `MÚNOU` (accented uppercase) all return SONGS `無能` (0:16 · QA Tags Artist), ALBUM ARTISTS `QA Tags Artist` (1 album · 1 song), ALBUMS `QA Tags Album`. Title 無能 (U+7121 U+80FD) contains no Latin "munou"; match comes from `TSOT=Munou`. |

No app crash, ANR, OOM or uncaught exception occurred in the session (`final-logcat-crash-check.txt`;
benign `MediaMetadataRetriever` "album art" lines occur for fixtures with no embedded cover).

## Environment and artifacts

- Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\emulator-qa-tags-fw12c` (QA only;
  only untracked `runtime/verify/results/run12-fw12c/` and
  `openspec/changes/emulator-qa-tags-fw12c/` added).
- Device: only AVD `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36 x86_64,
  540x1200 @ 210 dpi, started fresh via `scripts/mcp-emulator.ps1 start` (default GPU,
  `-no-audio`), using own helpers under `runtime/.../tags/tools/` (`qa.ps1`, `mcp.ps1` with
  one reused MCP session via temp session-id file). Stopped with
  `scripts/mcp-emulator.ps1 stop -KillEmulator`; final `adb devices` empty, no
  emulator/qemu processes after helper exit (`post-stop-adb-devices.txt`,
  `post-stop-processes.txt`). No physical device, main repo or user Music folder touched.
- Supplied manifest: `C:/Users/geode/Documents/Repos/ssilencce-orchestra/qa-artifacts/fw12c/apks.json`
  (Tree `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`).
- DebugApk:
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration12\app\build\outputs\apk\github\debug\ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`.
  Local SHA256 and device `base.apk` SHA256 both
  `36787bd4afef303557a33351c1465787e757ab7ee4f67bf3fcc93488c18cde8a`, matching supplied
  `36787BD4...CDE8A` (`baseline-device-apk-sha256.txt`). Device already carried the
  verified final DebugApk; no reinstall, clear, uninstall or data reset was performed.
  Package `com.ssilencce.debug`, versionName `1.4.0-beta.3.debug`, versionCode `1400103`.
- NO SOUND: stream 3 set to volume 0 + muted before launch/any playback check and at end;
  final `STREAM_MUSIC` `Muted: true`, `streamVolume:0` (`postqa-dumpsys-audio-before-stop.txt`,
  `postqa-restore-log.txt`). No playback was started; PC audio untouched.
- Own fixture set: four 16 s 32 kbps mono MP3s generated with mutagen
  (`tools/make_tags_fixtures.py`), pushed to `/sdcard/Music/QA/TagsFw12c/tf12c-fixture` and
  MediaStore-scanned (`fixture-push-scan.txt`, `fixture-mediastore-all.txt`):
  - `01 - QA Tags Munou.mp3` — TIT2 U+7121 U+80FD, TPE1/TPE2 `QA Tags Artist`,
    TALB `QA Tags Album`, TCON `Pop; Rock`, TRCK 1/4, TDRC 2026, TSOT `Munou`,
    TXXX `LYRICS_STATUS=No sincronizado`.
  - `02 - QA Tags Second.mp3` — TCON `Pop`, TXXX `LYRICS_STATUS=Letra a corregir`.
  - `03 - QA Tags Third.mp3` — TCON `Rock`, TXXX `LYRICS_STATUS=No sincronizado`,
    TXXX `QA_ORIGINAL=KeepMe`.
  - `04 - QA Tags Fourth.mp3` — TCON `Pop; Rock`, TXXX `LYRICS_STATUS=Letra a corregir`,
    TXXX `QA_ORIGINAL=KeepMe`.
  Original tags/SHA256 recorded in `fixture-original-tags.json` and
  `case3-before-tags.json`; device originals pulled to `evidence/device-before/`.
- Android 16 MediaProvider showed the system write-consent dialog "Allow ssilencce (Debug)
  to modify this audio file?" / "... to modify 2 audio files?" on tag saves/undo; each was
  accepted with Allow (OS-enforced behavior; `case3-after-add-save.png`,
  `case4-batch-save-iter0-mcp.txt`, `case4-undo-iter0-mcp.txt`).

## Case details

### Case 1 — PASS

Evidence: `case1-genres-list-mcp.txt`, `case1-pop-*`, `case1-rock-*`,
`screenshots/case1-genres-list.png`, `screenshots/case1-pop-*.png`,
`screenshots/case1-rock-*.png`.

- Genres list (restored last screen on launch): `Electronic` 2 songs, `Pop` 3 songs,
  `Rock` 3 songs, `Synthwave` 2 songs. No `Pop; Rock` (or any combined) genre tile exists.
- Tap Pop: header `Pop`, `3 songs · 0:48`; list `QA Tags Fourth`, `QA Tags Second`, `無能`
  (each once). View menu → subcategory dialog (Songs / Albums / Artists / Album artists /
  Composers):
  - Albums: `QA Tags Album` / `QA Tags Artist`.
  - Artists: `QA Tags Artist` / `1 album · 3 songs`.
  - Album artists: `QA Tags Artist` / `1 album · 3 songs`.
  - Composers: `Empty`.
- Tap Rock: header `Rock`, `3 songs`; list `QA Tags Fourth`, `QA Tags Third`, `無能`
  (each once). Subcategories:
  - Albums: `QA Tags Album` / `QA Tags Artist`.
  - Artists: `QA Tags Artist` / `1 album · 3 songs`.
  - Album artists: `QA Tags Artist` / `1 album · 3 songs`.
  - Composers: `Empty`.
- Counts match fixture membership: Pop = fixtures 01, 02, 04; Rock = fixtures 01, 03, 04.
  Both multi-value fixtures appear under both genres without duplicate rows; combined genre
  name never appears.

### Case 2 — PASS

Evidence: `case2-drawer-open-mcp.txt`, `case2-drawer-scrolled-mcp.txt`,
`case2-tags-names-mcp.txt`, `case2-lyrics-status-values-mcp.txt`,
`case2-no-sincronizado-songs-mcp.txt`, `case2-letra-a-corregir-songs-mcp.txt`,
`screenshots/case2-*.png`.

- Aurora drawer Discover → `Tags` opens the Tags section (`Tags` title, levels
  tag names → values → songs).
- Names level: `LYRICS_STATUS` `2 values · 4 songs`; `QA_ORIGINAL` `1 values · 2 songs`.
- LYRICS_STATUS values level: `Letra a corregir` `2 songs`; `No sincronizado` `2 songs`.
- `Letra a corregir` songs: header `2 songs`, play-all source `LYRICS_STATUS = Letra a
  corregir`; rows `QA Tags Fourth`, `QA Tags Second` (each once).
- `No sincronizado` songs: header `2 songs`, play-all source `LYRICS_STATUS = No
  sincronizado`; rows `QA Tags Third`, `無能` (each once; screenshot confirms U+7121 U+80FD).
- QA_ORIGINAL values/songs (fixtures 03, 04) are also indexed as expected; after Case 3
  removal Tags names shows only `LYRICS_STATUS` and `QA_ORIGINAL`.

### Case 3 — PASS

Evidence: `case3-before-tags.json`, `case3-after-add-tags.json`,
`case3-after-edit-tags.json`, `case3-after-remove-tags.json`,
`case3-extra-tags-index-after-add.json`, `case3-extra-tags-index-after-remove.json`,
`device-before/*.mp3`, `device-after-*-02.mp3`,
`case3-editor-*`, `case3-tags-*`, `case3-qa-mood-*`, `screenshots/case3-*.png`.

- Opened single tag editor for `QA Tags Second` (search result menu → Tag editor). Custom
  tags section initially listed `LYRICS_STATUS = Letra a corregir` (with Remove tag).
- **Add:** Add tag created empty row with validation ("Enter a tag name.", "Enter a value.").
  Typed lowercase `qa_mood` → hint "Uppercase is recommended, for example LYRICS_STATUS."
  appeared; tapped Uppercase → `QA_MOOD`. Typed value `Calm`. Save → MediaProvider Allow →
  toast "Changes saved successfully." (`case3-after-add-allow-mcp.txt`). Host-side mutagen
  read-back of pulled device file (`device-after-add-02.mp3`): TIT2 `QA Tags Second`,
  TCON `Pop`, TXXX `LYRICS_STATUS=Letra a corregir`, **`QA_MOOD=Calm`**; other frames
  unchanged. Device index entry songId 1785 gained `"QA_MOOD":["Calm"]`. Tags screen names
  level showed `QA_MOOD` `1 values · 1 songs`; value `Calm` → `1 songs` → row
  `QA Tags Second`.
- **Edit:** Reopened editor for QA Tags Second; rows loaded `LYRICS_STATUS=Letra a
  corregir`, `QA_MOOD=Calm`. Changed value to `Energetic`, Save + Allow. Pulled file
  read-back: `QA_MOOD=Energetic`, LYRICS_STATUS/title/genre unchanged. Tags screen showed
  `QA_MOOD` → `Energetic` (`1 songs`).
- **Remove:** Reopened editor, tapped `Remove tag QA_MOOD` → row showed "This tag will be
  removed." with `Keep tag QA_MOOD` restore action. Save + Allow. Pulled file read-back:
  TXXX only `LYRICS_STATUS=Letra a corregir` (no `QA_MOOD`); title `QA Tags Second`, genre
  `Pop`, artist/album unchanged. Index entry 1785 only `{"LYRICS_STATUS":["Letra a
  corregir"]}`. Tags names level no longer lists `QA_MOOD` (only `LYRICS_STATUS`,
  `QA_ORIGINAL`).

### Case 4 — PASS

Evidence: `case4-before-sha256.txt`, `case4-after-save-sha256.txt`,
`case4-after-undo-sha256.txt`, `case4-after-batch-tags.json`,
`case4-after-undo-tags.json`, `case4-tag-comparison.txt`,
`device-before/*`, `device-after-batch-0*.mp3`, `device-after-undo-0*.mp3`,
`case4-selection-*`, `case4-batch-*`, `case4-undo-*`, `screenshots/case4-*.png`.

- Songs list quick-filter `QA Tags` → 4 songs. Long-pressed `QA Tags Third` (selection mode),
  tapped `QA Tags Fourth` → toolbar `2 selected`; overflow → `Tag editor` opened
  `BatchTagEditorActivity` ("2 songs selected", "2 readable · 0 skipped").
- Custom tags section showed `LYRICS_STATUS` with "Varies across files - type a value to
  apply it to all." and `QA_ORIGINAL = KeepMe` (common). Add tag → empty row errors; entered
  `QA_BATCH_TAG` and `BatchOne`. Save bar updated to "1 custom tag changes on 2 songs",
  errors cleared. Save + Allow ("modify 2 audio files?").
- Save report: `Save report`, "2 updated · 0 partial · 0 failed · 0 skipped - 0 unchanged -
  0 cancelled", "All requested fields were verified.", both file cards `Updated` +
  `QA_BATCH_TAG: Written`, with "Undo changes" available.
- **Read-back after write** (host mutagen on pulled device files):
  - `QA Tags Third`: title/genre/QA_ORIGINAL/LYRICS_STATUS unchanged; added
    `QA_BATCH_TAG=BatchOne`. SHA changed `546e8da8…d061` → `e643a067…32fe`.
  - `QA Tags Fourth`: title/genre/QA_ORIGINAL/LYRICS_STATUS unchanged; added
    `QA_BATCH_TAG=BatchOne`. SHA changed `aaf5f3ea…940e` → `2aca1d29…6aa1`.
  - `case4-tag-comparison.txt`: for both files after-save diff is exactly
    `added=['TXXX:QA_BATCH_TAG']`, `removed=[]`, `changed=[]` (every original frame equal).
- **Undo:** tapped `Undo changes`, accepted "Allow ssilencce (Debug) to modify 2 audio
  files?"; screen `Changes undone`, "2 files restored, 0 failed." Both device file SHA256
  hashes equal pre-save originals byte-for-byte (`546e8da810d51d96181d26a86a51d825a5ab72b5ff6529230380ea108d10d061`
  and `aaf5f3ea4b755fec4430999e034f76d8d6a612e714cb028f0f712fbf15a1940e`); pulled-file tags
  identical to before (QA_ORIGINAL=KeepMe, LYRICS_STATUS values, title/artist/album/genre).

### Case 5 — PASS (tooling note)

Evidence: `case5-search-open-mcp.txt`, `case5-search-MUNOU-mcp.txt`,
`case5-search-accent-mcp.txt`, `case5-recheck-lower-munou-mcp.txt`,
`case5-recheck-search-open-mcp.txt`, `case5-recheck-fixture-mediastore.txt`,
`screenshots/case5-search-MUNOU.png`, `screenshots/case5-search-accent.png`,
`screenshots/case5-recheck-lower-munou.png`.

- Opened global Search (Aurora drawer → Search); Songs mode selected. Typed `munou`
  (adb input text) → results: `SONGS` → `無能` (0:16 · QA Tags Artist); `ALBUM ARTISTS` →
  `QA Tags Artist` (1 album · 1 song); `ALBUMS` → `QA Tags Album` (QA Tags Artist).
- Replaced with uppercase `MUNOU` via MCP text input → identical results (`無能` in SONGS);
  `screenshots/case5-search-MUNOU.png` and `case5-search-MUNOU-mcp.txt` capture it.
- Replaced with accented `MÚNOU` (M + U+00DA + NOU) → screenshot shows EditText `MÚNOU`
  (with Gboard suggestion row) and still lists `無能`, `QA Tags Artist`, `QA Tags Album`.
  Note: MCP hierarchy text for that field reported `MAsNOU` (tooling unicode readback
  artifact); the screenshot is the authoritative field-text evidence.
- **Clean lowercase recheck:** the first lowercase `munou` capture shared case-insensitive
  Windows filenames with the uppercase `MUNOU` capture and was overwritten. A short fresh
  recheck re-pushed fixture 01 only, launched the verified app on the restored baseline,
  navigated to global Search, typed lowercase `munou` via MCP, and captured
  `screenshots/case5-recheck-lower-munou.png` / `case5-recheck-lower-munou-mcp.txt`:
  EditText `munou`; results `SONGS` → `無能`, `ALBUM ARTISTS` → `QA Tags Artist`
  (1 album · 1 song), `ALBUMS` → `QA Tags Album`. The fixture was removed, MediaStore
  rescanned back to 58 rows / 0 QA Tags rows, and the exact baseline app data was restored
  and re-verified (see Cleanup).
- Since title U+7121 U+80FD contains no Latin letters matching `munou`, the hit is via
  `TSOT=Munou`; results are case- and accent-insensitive as specified. No unrelated song
  matched.

## Cleanup / state restoration

- App force-stopped; pidof empty. Removed own fixture folder
  `/sdcard/Music/QA/TagsFw12c` and broadcast MediaStore rescans for the four removed paths;
  MediaStore audio rows returned to 58 with 0 `QA Tags` rows;
  `/sdcard/Music/QA` contains only pre-existing `Album Alpha, Album Beta, Formats, Long,
  MultiDisc`; `.thumbnails` listing identical to baseline
  (`postqa-mediastore-audio.txt`, `postqa-music-qa-ls.txt`, `postqa-thumbnails-ls.txt`).
- Exact pre-mutation app data restored from `baseline-app-data.tar` (captured while app was
  stopped before fixture push) with `run-as com.ssilencce.debug tar xf`; app remained
  stopped. SHA256 verified equal to baseline for `databases/music_database.db`,
  `db-wal`, `db-shm`, `shared_prefs/com.ssilencce.debug_preferences.xml`,
  `shared_prefs/playback_state.xml`, `shared_prefs/custom_activity_on_crash.xml`,
  `files/extra_tags_index.json` (`postqa-restore-log.txt`). Logical sqlite dump SHA256
  `a74c7e15c1a9e5e257507bbada982b533164071901678666d59fe8a67f59af02` equals baseline dump;
  all table counts equal baseline (`postqa-restored-full-dump.sql`, `postqa-table-counts.txt`).
  Restored `extra_tags_index.json` has no fixture ids (1784–1787).
- Removed launch-created derived cache `files/datastore/playback_state_v1.json` (absent at
  baseline); restored app-data file set (`shared_prefs`, `databases`, `files`) is identical
  to baseline (`postqa-app-data-listing.txt`). Full detail in
  `postqa-final-verification.txt`.
- After the Case 5 lowercase recheck (only fixture 01 temporarily re-pushed), the fixture
  folder was removed and rescanned (MediaStore back to 58 rows / 0 QA Tags rows), the same
  baseline tar was extracted again with all hashes, logical dump, table counts and file set
  re-verified identical (`postqa-recheck-restore-console.txt`), derived cache removed again.
- Stream 3 remains muted at volume 0; no other stream volumes changed. Emulator stopped via
  `scripts/mcp-emulator.ps1 stop -KillEmulator`; final `adb devices` empty and no
  emulator/qemu processes (`post-stop-adb-devices.txt`, `post-stop-processes.txt`).

## Limitations / notes

- Only `ssilencce-mcp` (Android 16/API 36 x86_64) was leased; no POCO/HyperOS physical test.
- MCP hierarchy text readback misreported the accented query field (`MÚNOU` shown as
  `MAsNOU`); verified via screenshot instead. Also MCP state text renders the U+7121 U+80FD
  title and some punctuation/ellipsis with encoding artifacts, while emulator screenshots
  and device/media queries show the exact Unicode correctly.
- Android 16 MediaProvider requires per-write consent dialog on audio tag modification; it
  appeared on every save/undo and was allowed for the QA fixture files.
- No source fixes were made or attempted.

## Evidence index (`runtime/verify/results/run12-fw12c/tags/`)

- `tools/`: `qa.ps1` (adb/evidence helpers), `mcp.ps1` (single-session MCP helper),
  `capture_baseline.ps1`, `make_tags_fixtures.py`, `dump_tags.py`, `compare_case4.py`,
  `restore_and_verify.ps1`.
- `fixture/`: four generated MP3 fixtures (host copies).
- `evidence/baseline-*`: baseline app-data tar, DB/WAL/SHM, prefs, playback state,
  extra_tags_index, full dump, table counts, MediaStore/music/thumbnails listings, package
  hash, audio dump.
- `evidence/fixture-*`, `device-before/*`: fixture originals and device readback baselines.
- Case 1: `evidence/case1-*`, `screenshots/case1-*`.
- Case 2: `evidence/case2-*`, `screenshots/case2-*`.
- Case 3: `evidence/case3-*`, `evidence/device-after-*-02.mp3`, `screenshots/case3-*`.
- Case 4: `evidence/case4-*`, `evidence/device-after-batch-0*.mp3`,
  `evidence/device-after-undo-0*.mp3`, `screenshots/case4-*`.
- Case 5: `evidence/case5-*`, `evidence/case5-recheck-*`, `screenshots/case5-*`,
  `screenshots/case5-recheck-lower-munou.png`.
- Cleanup/verification: `evidence/postqa-*`, `evidence/postqa-recheck-restore-console.txt`,
  `evidence/post-stop-*`, `evidence/stop-emulator.txt`, `evidence/final-logcat*`.
