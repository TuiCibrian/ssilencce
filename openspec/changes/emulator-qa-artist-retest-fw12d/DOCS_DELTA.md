# DOCS_DELTA — emulator-qa-artist-retest-fw12d (QA only)

QA-only retest session: no source, maintained docs, ADR, version, test, metadata, contributor,
locale or `.orchestra/` edits; no source fixes, instrumentation, rebuilds or commits. No
documentation changes are required for this QA itself (the fixer's `docs/CODE_MAP.md` /
`docs/FEATURES.md` notes for artist stable ids were already delivered by
`fixer-artist-stable-id-fw12d`; no ADR needed). All evidence lives under
`runtime/verify/results/run12-fw12d/artist-retest/`; none is part of source patches.

## Result summary

- Manifest DebugApk (`qa-artifacts/fw12d/apks.json`, Tree
  `8dc28deabf2283e6634947e317b5790ea6213dfc`) SHA256
  `8842D502492AB17C268629897BC6EE7280469FF8AD51E5268D05985F6AB4FBBF` verified local + installed
  device `base.apk`; `adb install -r` only, data preserved.
- Case 1 (default Artists grid with Only album artists ON + Album artists grid; long-press
  first/several cards, CAB opens, More options Set + conditional Reset; scroll/rotate/return from
  detail with CAB and with custom image set; no duplicate-stable-id crash in logcat): **PASS**.
  The duplicate-stable-id `IllegalStateException` from `emulator-qa-queue-fw12d` Case 5 no longer
  reproduces; app pid stayed alive, final logcat grep / crash buffer empty.
- Case 2 (CAB Set/Reset on an album-artist grid entry and on the real Artists list; immediate
  list/detail/Home refresh; detail navigation from album-artist grid opens right artist + songs):
  **PASS** (Part A 26/26, Part B2 23/23).
- Case 3 (image set via detail + cold relaunch remains matched after id scheme change; backup
  restore of artist images maps to right artist): **PASS** (Part 1 27/27, restore 28/28; backup
  archive contains both image files + prefs xml; restore recreated UI in same pid 12480 and mapped
  legacy-named + synthetic-named files to the right artists without restart).
- No FAIL/BLOCKED case; no fixer action required.
- Data preservation: populated baseline verified and captured before fixtures; exact raw baseline
  tar restored and verified (tar SHA `b4569908...4a866` equal before/after sync, tree 35/35,
  29 file hashes, ordered/logical/prefs equality, MediaStore 58 audio rows; cleanup returned 58
  audio / 149 image / 0 video rows equal to baseline); own fixtures/backup removed; emulator
  stopped gracefully with own helper `-KillEmulator` (~21.7 s to actual qemu exit, remaining 0,
  `adb devices` empty).

## Decisions / interpretations recorded

- "Previously set custom image (set before reinstall is not possible; instead set via detail,
  cold relaunch)": followed the brief literally by setting the image via artist detail on the new
  build, force-stopping and cold-launching, then verifying card/detail still match. To also prove
  compatibility with pre-fix file names, a second fixture was crafted while the app was stopped:
  the saved file was renamed to the pre-fix track-artist-id filename
  `#239755847265943014#Alpha Album Artist.jpeg` (with matching `custom_artist_images.xml` flag)
  and cold-launched; the app matched it via the normalized-name index, recognized Reset for it,
  Reset removed it, and backup/restore carried and re-mapped it to the right artist. This crafted
  fixture is explicitly labeled in evidence (`ar-C3A-legacy-file-craft-note.txt`).
- Backup restore selected only `Artist images` in the `Select content to restore:` dialog;
  restored files/prefs and pixel mapping on cards/detail were verified in the same app process
  (pid 12480 before/after, UI recreated at Advanced settings).
- Rotating while the CAB is open recreates the activity and clears the CAB selection while
  returning to the same grid; this is observed behavior, not a requirement violation and not a
  crash.
- The `Only album artists` pref was absent at baseline (default ON); toggling OFF/ON during
  Cases 2/3 wrote `false`/`true`, all reverted by the exact baseline restore.
- The final APK is instrumentation-free, so stable-id uniqueness is evidenced by the previously
  deterministic crash sequence completing cleanly on both grids plus observed synthetic-id
  filenames (album-artist groups `#12670216602#Alpha Album Artist.jpeg`,
  `#11900156496#QA Split One.jpeg`; untouched real artist keeps `#239755847265943014#Alpha Artist.jpeg`).

## QA toolcraft corrections (not app failures; details in evidence README)

- Crashcheck helper regex initially included bare `AndroidRuntime` and matched benign
  `D/AndroidRuntime START RuntimeInit` lines from shell tool processes during one Case 1 pass;
  corrected to `E/AndroidRuntime` + `FATAL EXCEPTION`/`stable ID`/`Two different ViewHolders`.
  Final logcat grep and crash buffer are empty; pid stayed alive throughout.
- Exploratory Case 2 pass had tool-side misses: snackbar snapshot after timeout (replaced by quick
  state polling), `ls` filename split on spaces (regex parse), detail songs below scroll fold
  (scroll), Home rail measurement region overlapping the adjacent card (use label bounds),
  inapplicable album-artist card lookup on the real Artists list, and leftover CAB before a detail
  tap. All redone cleanly in `ar-C2A-run-stdout.txt` and `ar-C2B2-run-stdout.txt`.
- During Case 3 resume, tapping a low card's title text landed on the mini-player/search overlay;
  switched to tapping the card image area and nudging low cards upward (`tap_card`/`locate_card`).
- Blue fixture MediaStore row was initially left `is_pending=1` by an adb daemon blip during
  `scan_file`; re-running `scan_file` completed it (fixture setup only).

## Data preservation decision

- Baseline captured 2026-12-19 ~10:40 while app force-stopped: `baseline-app-data.tar` 1,287,168 B
  SHA256 `b4569908b3639bafb430820b14bd33038bdc3e009b7cf5535fc4641b0094a866`; raw DB/WAL/SHM in
  `baseline-db-raw/`; 11 named queues / 129 items / 2 playlists / 56 history / 52 playcounts /
  220 play events; 58 audio + 149 image + 0 video MediaStore rows; prefs 204 keys SHA
  `04cabf5b...69182`; ordered rows `0a50f2e3...225a`; canonical dump `9fcccaed...5c67f`; settings
  and display captured. Note: `baseline_recheck_tar match=False` in `baseline-capture-summary.txt`
  is the capture script's post-tar device `sqlite3` key-table read touching WAL/SHM; the first raw
  tar was the restore source and restored byte-identically.
- Own fixtures (red/blue JPEGs in `/sdcard/Pictures/QA/ArtistImageFw12d/`, split MP3 in
  `/sdcard/Music/QA/ArtistImageFw12d/`) and own backup file (`Backup_2026-12-19_113302.bmgbak`,
  copied to evidence) removed; `scan_volume`; audio 58 / images 149 / videos 0 identical to
  baseline; `/sdcard/Music/QA` 5 baseline dirs; `/sdcard/Download` empty.
- Exact baseline restored while stopped (`restore-final`): tar SHA equal before and after sync,
  tree 35/35, ordered/logical/prefs equal, MediaStore 58 rows, guest `sync` exit 0, app pid empty;
  restored rotation/display/global settings equal baseline.
- Emulator stopped with own helper `stop -KillEmulator`; actual emulator/qemu processes exited
  ~21.7 s later, remaining 0, `adb devices` empty; no device use after stop.
