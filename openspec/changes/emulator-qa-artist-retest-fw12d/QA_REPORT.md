# QA_REPORT — emulator-qa-artist-retest-fw12d (RUN12 fw12d RETEST of queue QA Case 5)

QA-only fresh session; no source edits, no fixes, no rebuilds, no instrumentation, no commits.
Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\emulator-qa-artist-retest-fw12d`.
Evidence root: `runtime/verify/results/run12-fw12d/artist-retest/` (`evidence/`, `screenshots/`,
`tools/`, `fixture/`). Canonical one-page summary: `evidence/ar-FINAL-RESULTS.txt`; toolcraft/
exploratory-pass notes: `evidence/ar-exploratory-passes-README.txt`.

Scope: retest only the failed Case 5 of `openspec/changes/emulator-qa-queue-fw12d/QA_REPORT.md`
(deterministic duplicate-stable-id crash on Artists/Album artists grid long-press CAB) after
`fixer-artist-stable-id-fw12d` (album-artist groups now get deterministic synthetic name-based ids,
`Artist.albumArtistFallbackId`), in three bounded cases.

## Final APK / environment

- Manifest: `C:/Users/geode/Documents/Repos/ssilencce-orchestra/qa-artifacts/fw12d/apks.json`
  (Tree `8dc28deabf2283e6634947e317b5790ea6213dfc`). DebugApk `final-debug-x86_64.apk`,
  77,246,759 B; local SHA256 `8842d502492ab17c268629897bc6ee7280469ff8ad51e5268d05985f6ab4fbbf`
  = manifest `8842D502...FBBF` = device `base.apk` SHA256 before and after install
  (`evidence/apk-verification.txt`, `apk-verification-pre.txt`). Installed with `adb install -r`
  only (no uninstall/clear/wipe); `firstInstallTime` preserved (2026-11-25 16:22:38),
  `lastUpdateTime` 2026-12-19 10:39:58; `versionName=1.4.0-beta.3.debug`, `versionCode=1400103`.
- Device: only AVD `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36 x86_64,
  540x1200 @ 210 dpi (pre-existing `wm` overrides), launched with our own `start-silent.ps1`
  copy (default GPU, `-no-audio`, helper `mcp-emulator.ps1 start`: `-no-snapshot -no-boot-anim
  -no-audio`). One MCP session reused (`tools/mcp.py` + `tools/session.txt`). Stopped with our own
  `stop-graceful.ps1` copy (`stop -KillEmulator`).
- NO SOUND: `cmd audio set-volume 3 0` + `cmd audio adj-mute 3` applied immediately at first adb
  online, at every baseline/restore/stop, and `qa.mute()` before every snapshot/action; verified
  `Muted: true`, stream 3 volume 0 (`evidence/audio-mute-*.txt`). PC audio untouched; no physical
  device, main repo, or user Music folder accessed; protected YouTube ids never used.
- Inherited docs read: `openspec/changes/emulator-qa-queue-fw12d/QA_REPORT.md` (Case 5 FAIL +
  crash logs) and `openspec/changes/fixer-artist-stable-id-fw12d/DOCS_DELTA.md`.

## Verdicts

| Case | Status | Short result |
|---|---|---|
| 1. Default Artists grid (Only album artists ON) + Album artists grid: long-press first/several cards, CAB opens, no crash, More options Set + conditional Reset; scroll/rotate/return from detail with CAB and with custom image set; no duplicate-stable-id crash in logcat | **PASS** | Previously deterministic crash is gone: long-press first/second/third/multi cards, multi-select, scroll, rotate and return-from-detail on both grids all open CAB without crash (pid stable 4691 through Case 1–2; final logcat grep and crash buffer empty). CAB menu shows `Set Artist image` and no `Reset Artist image` without a custom image. |
| 2. Set and Reset artist image through CAB on an album-artist grid entry and on the real Artists list; immediate refresh list/detail/Home; artist detail navigation from album-artist grid opens right artist + right songs | **PASS** | Album-artist grid CAB Set/Reset 26/26 PASS (synthetic id `#12670216602#Alpha Album Artist.jpeg`, card red 35254, detail header 89424 + Alpha One/Alpha Two, Home rail 12539, reset to 0). Real Artists list CAB Set/Reset 23/23 PASS (real artist keeps MediaStore id `#239755847265943014#Alpha Artist.jpeg`, card blue 35276, detail header 89476 + Alpha One/Alpha Two, Home rail 12546, reset to 0); conditional Reset present with image; detail navigation also verified for Beta Album Artist (Beta One/Beta Two) and QA Split One. |
| 3. Custom image set via detail + cold relaunch remains matched after id scheme change; backup restore of artist images maps to right artist | **PASS** | Detail-set `#12670216602#Alpha Album Artist.jpeg` matched after cold relaunch (card red 35254, detail header 89425). Crafted pre-fix filename `#239755847265943014#Alpha Album Artist.jpeg` also matched after cold relaunch (name-index fallback) and was recognized/removed by conditional Reset. Backup `Backup_2026-12-19_113302.bmgbak` (188,102 B SHA `736073b9...fd5ba4e`) carried both image files + prefs xml. After resetting both and restoring only `Artist images`, UI recreated in the same process (pid 12480, no restart) and images mapped immediately to the right cards/detail (legacy-named red on Alpha Album Artist, blue on QA Split One real + album-artist surfaces; QA Split Two/Alpha Artist 0). |

No FAIL or BLOCKED case. No product defect was found; no fixer action required.

## Data preservation (hard gate) — PASS

Before any fixture/mutation, with the app force-stopped and verified (`pidof` empty):

- Raw app-data tar: `evidence/baseline-app-data.tar`, 1,287,168 B, SHA256
  `b4569908b3639bafb430820b14bd33038bdc3e009b7cf5535fc4641b0094a866`
  (`baseline-app-data-tar-sha256.txt`); normalized tree 35 lines / 29 files
  (`baseline-tree.txt`; raw device per-file hashes `baseline-device-file-hashes.txt`); raw
  DB/WAL/SHM in `baseline-db-raw/`.
- Populated baseline confirmed (`baseline-table-counts.txt`): HistoryEntity 56, NamedQueueEntity 11,
  NamedQueueItemEntity 129, PlaylistEntity 2, PlayCountEntity 52, PlayEventEntity 220,
  QueueEntity 3, SongEntity 4, InclExclEntity 3, `setup_wizard_completed=true`, `active_named_queue_id=`
  `d33148b5-3fd8-4745-b7eb-9e60f7aa3116` (Sub Two); prefs 14,729 B / 204 keys SHA
  `04cabf5b...69182`; ordered all-table rows SHA `0a50f2e3...225a`; canonical logical dump
  `9fcccaed...5c67f` (18 tables); SQL dump `baseline-logical-dump.sql`; settings global/secure/
  system + display captured (`baseline-settings-*.txt`, `baseline-capture-summary.txt`).
- MediaStore baseline: audio rows 58 (`baseline-mediastore-audio.txt`), image rows 149
  (`baseline-mediastore-images.txt`), video rows 0; `/sdcard/Music/QA` 5 baseline dirs
  (`Album Alpha`, `Album Beta`, `Formats`, `Long`, `MultiDisc`); `/sdcard/Download` empty
  (`baseline-download-ls.txt`); display `user_rotation=0`, `accelerometer_rotation=1`,
  `font_scale=1.0`, `wm` override 540x1200 / density 210.
- Own removable fixtures: `fixture/qa_artist_red.jpg` (20,911 B), `qa_artist_blue.jpg` (21,135 B)
  to `/sdcard/Pictures/QA/ArtistImageFw12d/`; `qa_split_track.mp3` (257,215 B; artist
  `QA Split One; QA Split Two`, album_artist `QA Split One`) to `/sdcard/Music/QA/ArtistImageFw12d/`.
  `content call --method scan_file`: audio row 1873, image rows 1870/1871 (blue row initially
  `is_pending=1` after an adb daemon blip; re-running scan_file completed it before use).
  Manual backup artifact `Backup_2026-12-19_113302.bmgbak` (copied to
  `evidence/ar-C3B-manual-backup.bmgbak`).

After QA:

- Removed only own fixture dirs (`/sdcard/Pictures/QA/ArtistImageFw12d` + empty `/sdcard/Pictures/QA`,
  `/sdcard/Music/QA/ArtistImageFw12d`) and own backup file; `content call --method scan_volume
  --arg external_primary`. MediaStore back to exactly baseline: audio rows 58 equal, image rows 149
  equal (sorted-line SHA audio `eba6af11...75bb4a`, images `c90dbe53...e29411`), video rows 0;
  `/sdcard/Download` empty; `/sdcard/Music/QA` 5 baseline dirs; `/sdcard/Pictures` only system
  `.thumbnails` (`cleanup-summary.txt`, `cleanup-mediastore-compare.txt`, `cleanup-fs-check.txt`).
- Exact full baseline restored while force-stopped (`restore-baseline.ps1 -Label final`;
  `restore-final-summary.txt`): tar SHA equals `b4569908...4a866` before and after sync; tree
  35/35 lines; 29/29 device file hashes; counts match; ordered rows SHA `0a50f2e3...225a`;
  canonical logical dump `9fcccaed...5c67f`; prefs SHA `04cabf5b...69182`; MediaStore audio 58;
  `sync exit=0`; final raw re-extract tar SHA equal; app stopped (`pidof` empty).
  (Note: `baseline_recheck_tar match=False` in `baseline-capture-summary.txt` is the capture
  script's post-tar device `sqlite3` key-table read touching WAL/SHM; the first raw tar was the
  restore source and restored byte-identically.)
- Restored device state verified equal to baseline (`restored-final-device-state.txt`):
  `user_rotation=0`, `accelerometer_rotation=1`, `airplane_mode_on=0`, `wifi_on=1`,
  `mobile_data=1`, `wifi_scan_always_enabled=0`, `http_proxy=null`, `font_scale=1.0`,
  `screen_off_timeout=2147483647`, wm override 540x1200 / density 210, app stopped, stream 3
  volume 0 + muted, installed `base.apk` SHA `8842d502...fbbf`.
- Graceful stop (`stop-graceful.ps1 -Label final`; `stop-final-log.txt`, `stop-final-summary.txt`):
  guest sync exit 0, own helper `mcp-emulator.ps1 stop -KillEmulator` invoked 11:44:11 → "Emulator
  stopped"; actual emulator/qemu processes exited 11:44:32.843 (~21.7 s, remaining 0);
  `adb devices` empty; host `userdata-qemu.img.qcow2` lastWrite 11:44:03.941. No device use after stop.

## Case 1 — PASS (grid CAB / stable-id retest)

Canonical evidence: `ar-C1-run-stdout.txt` (A0–B3, 27 PASS / 0 FAIL), `ar-C1-part3-stdout.txt`
(B9–B10, A20–A23 + final logcat, 17 PASS / 0 FAIL), valid rows of `ar-C1-part2-stdout.txt`
(B0b–B8, 4 PASS; 5 FAIL rows there are a crashcheck-regex false positive documented below).
Screenshots `ar-C1-*.png`, state dumps `ar-C1-*.txt`.

- **Default Artists grid (`Only album artists` pref absent → default ON; lists album-artist groups)**:
  first cards were `Alpha Album Artist` (left) / `Alpha Artist` (right), then `Aurora Test` /
  `Beta Album Artist`, `Beta Artist` / `Gamma Artist`, `Long Artist`, `Nova Band`, `QA Multi Artist`,
  `QA Split One`… — exactly the duplicate-id scenario pre-fix (`Alpha Album Artist` and
  `Alpha Artist` both resolved to track-artist id `239755847265943014`).
  - Long-press first card (`Alpha Album Artist`, card image area (136,304)) → CAB opens immediately
    with title `Alpha Album Artist`, ImageButton `Done`, `Shuffle play`, `Shuffle and then…`,
    `More options`; no crash (`ar-C1-A1-cab-first.png`, crashcheck ok).
  - CAB `More options` menu: `Play next, Add to playlist, Add to queue, Share, Tag editor,
    Set Artist image, Calculate ReplayGain, Trim audio, File actions, Delete from device,
    Select all` → `Set Artist image` present, `Reset Artist image` absent (no custom image).
  - Long-press second card (`Alpha Artist`), third (`Aurora Test`), `Beta Album Artist`:
    CAB each time. Multi-select: long-press `Aurora Test`, tap `Beta Album Artist` → action bar
    shows `2 selected`.
  - Scroll grid while CAB open (swipe to bottom rows) → CAB stays, `2 selected`, no crash.
  - Rotate to landscape while CAB open → orientation `1200x540 landscape`, app survives, no crash;
    rotate back → `540x1200 portrait`, still on Artists grid. Observed behavior: activity recreation
    clears the CAB selection (`cab=False` after rotation); no crash.
  - Return from detail with CAB: tap `Alpha Album Artist` card → detail opens `Alpha Album Artist`,
    `1 album • 2 songs`, Album `Alpha Album` `2024 • 2 songs`, Songs `Alpha One`, `Alpha Two`;
    Navigate up returns to Artists grid; long-press `Alpha Album Artist` → CAB opens again.
  - Scrolled entry `QA Split One` (split fixture): long-press → CAB opens; CAB menu still
    `Set Artist image` present / `Reset Artist image` absent.
- **Album artists grid** (drawer `Album artists`): first cards `Alpha Album Artist` / `Alpha Artist`,
  `Aurora Test` / `Beta Album Artist`; long-press first → CAB; menu Set present / Reset absent;
  long-press `Beta Album Artist` + tap `Aurora Test` → `2 selected`; scroll with CAB; rotate
  landscape/back; return from `Beta Album Artist` detail (`Beta Album`, `Beta One`, `Beta Two`)
  then CAB on `Alpha Album Artist`; scrolled `QA Split One` long-press → CAB. All no crash.
- **Logcat**: final grep for `Two different ViewHolders|stable ID|FATAL EXCEPTION|E/AndroidRuntime|
  Process: com.ssilencce` empty; `logcat -b crash` empty; app pid remained `4691` across Case 1 and
  Case 2 (`ar-C1-part3-results.txt` Z, `ar-C1-logcat-crash-grep.txt`, `ar-C1-logcat-crash-buffer.txt`).

Toolcraft note (not an app failure): `ar-C1-part2-stdout.txt` recorded 5 `[FAIL]` crashcheck rows
because the helper regex included bare `AndroidRuntime`, matching benign
`D/AndroidRuntime(...) START ... RuntimeInit` lines from shell tool processes; pid stayed alive and
no FATAL/stable-id lines existed. Regex corrected to `E/AndroidRuntime` + FATAL EXCEPTION/stable ID/
`Two different ViewHolders`; subsequent crashchecks and final logcat are clean. Pass-1 rows A9–A12
(`ar-C1-run-stdout.txt`) were exercised from Home rail after a stray Back from rotation; the grid
returns-from-detail and scrolled-entry flows were redone in pass 3 (A21–A23, B9–B10).

## Case 2 — PASS (CAB Set/Reset on album-artist grid entry and real Artists list; refresh; detail)

Canonical: `ar-C2A-results.txt` (26/26 PASS, `ar-C2A-run-stdout.txt`) and `ar-C2B2-results.txt`
(23/23 PASS, `ar-C2B2-run-stdout.txt`); screenshots `ar-C2A-*.png`, `ar-C2B*.png`.

**Part A — Album artists grid CAB (`Alpha Album Artist`)**
- Baseline card red 0; long-press → CAB; menu `Set Artist image` present / `Reset Artist image`
  absent → tap `Set Artist image` → system Photo Picker
  (`ssilencce (Debug) will only have access to the photos you select`) with red/blue fixtures;
  color-detected red tile → tap → snackbar **`Artist image updated.`** (`ar-C2A-03-snackbar.txt`).
- Saved file `#12670216602#Alpha Album Artist.jpeg` (synthetic album-artist id 12670216602, not
  `239755847265943014`), prefs `custom_artist_images.xml` flag matches filename (`ar-C2A-files-*`).
- Grid refreshed immediately (no navigation): `Alpha Album Artist` card red pixels 35,254; neighbor
  `Alpha Artist` card red 0.
- CAB reopened: menu now shows **both** `Set Artist image` and `Reset Artist image`
  (conditional Reset).
- With custom image set: scroll with CAB open, rotate landscape → portrait with image/CAB set —
  no crash (same observed CAB-clear-on-rotate behavior).
- Detail: card tap opens `Alpha Album Artist` detail immediately showing the red header
  (top-region red 89,424; total 98,891), `Alpha Album` `2024 • 2 songs`, Songs `Alpha One`,
  `Alpha Two`.
- Home: Top artists rail `Alpha Album Artist` card red 12,539 immediately; `Alpha Artist` rail
  card red 0.
- Reset via CAB (Album artists grid): menu `Reset Artist image` → tap → snackbar
  **`Artist image reset.`**; `files/custom_artist_images` empty, prefs map empty; card red 0
  immediately; Home rail red 0.

**Part B — real Artists list CAB (`Alpha Artist`, `Only album artists` OFF)**
- Artists list overflow → `Only album artists` toggled OFF (`only_album_artists=false`); real list
  shows `Unknown Artist`, `Alpha Artist` (`2 albums • 4 songs`), and scrolled split entries
  `QA Split One`, `QA Split Two` (`B01`/`B01c` in `ar-C2B-run-stdout.txt` and B2-01).
- Baseline `Alpha Artist` card blue 0; long-press → CAB; menu Set present / Reset absent → Set
  → Photo Picker → color-detected blue tile → snackbar `Artist image updated.`; saved file
  `#239755847265943014#Alpha Artist.jpeg` (untouched real artist keeps its MediaStore id
  239755847265943014), prefs flag matches.
- Real Artists card blue 35,276 immediately; `QA Split One` blue 0; CAB menu shows Set + Reset.
- Detail: `Alpha Artist` detail header blue 89,476 (total 98,952), `2 albums • 4 songs`,
  `Alpha Album` `Unknown Year • 2 songs`, `Appears on` `Alpha Album` `2024 • 2 songs`, Songs
  `Alpha One`, `Alpha Two` visible on scroll; back returns to real Artists grid.
- Home: rail `Alpha Artist` blue 12,546; `Alpha Album Artist` blue 0.
- Reset via CAB on real Artists list: menu `Reset Artist image` → snackbar
  `Artist image reset.`; files/prefs empty; card blue 0 immediately; Home rail blue 0.
- `Only album artists` toggled back ON (`only_album_artists=true`); grid lists album artists again.

**Detail navigation from album-artist grid**: `C1-A21` (`Alpha Album Artist` → `Alpha Album`,
`2024 • 2 songs`, `Alpha One`/`Alpha Two`), `C1-B8` (`Beta Album Artist` → `Beta Album`,
`2023 • 2 songs`, `Beta One`/`Beta Two`), `C2A-09` with image set, `C3A-10` (`QA Split One` →
`QA Split Album`, `QA Split Track`).

Superseded exploratory pass notes (`ar-C2-run-stdout.txt` 25/5, `ar-C2B-run-stdout.txt` 28/2):
all FAIL rows were QA-tool assumptions — snackbar snapshot taken after timeout, `ls` filename split
on spaces, detail songs below scroll fold, Home rail measurement region overlapping adjacent card,
an inapplicable "Alpha Album Artist" card lookup on the real list, and a leftover CAB before detail
tap; plus the blue fixture row pending MediaStore scan (re-scanned). All were redone cleanly in
`ar-C2A-run-stdout.txt` and `ar-C2B2-run-stdout.txt`.

## Case 3 — PASS (detail-set image + cold relaunch; legacy filename; backup restore mapping)

Canonical: `ar-C3A-results.txt` (27/27 PASS, `ar-C3A-run-stdout.txt`),
`ar-C3B-run-stdout.txt` (10/10 PASS for backup + archive inspection + legacy-file reset),
`ar-C3B2-results.txt` (28/28 PASS, `ar-C3B2-run-stdout.txt`); `ar-C3B-backup-inspect.txt`.

**Set via detail + cold relaunch (no reinstall possible, per brief)**
- `Album artists` grid → `Alpha Album Artist` detail → overflow menu (`Play next, Add to, Tag editor,
  Set Artist image, Calculate ReplayGain, Play info, Horizontal albums, Compact song view, Ignore
  singles`; Set present, Reset absent) → `Set Artist image` → Photo Picker → red tile → snackbar
  `Artist image updated.`; file `#12670216602#Alpha Album Artist.jpeg` + prefs flag; header red
  89,425 immediately.
- Cold relaunch (force-stop, pid empty, mute, `am start`): pid 4691 → 12127; `Album artists` grid
  card `Alpha Album Artist` red 35,254 (matched), `Alpha Artist` red 0; detail header red 89,425,
  songs `Alpha One`/`Alpha Two`; no crash/duplicate-id lines.

**Pre-fix id-scheme filename compatibility (crafted fixture, app stopped)**
- To model an image set on a pre-fix build for the album-artist group (which then used the track
  artist's MediaStore id in the filename), while force-stopped the saved file was renamed to
  `#239755847265943014#Alpha Album Artist.jpeg` and `shared_prefs/custom_artist_images.xml`
  rewritten with that boolean flag (`ar-C3A-legacy-file-craft-note.txt`, `ar-C3A-files-C3A-06-after-legacy-craft.txt`).
- Cold relaunch (pid 12480): `Alpha Album Artist` card red 35,254 matched via normalized-name
  index; `Alpha Artist` red 0; detail header red 89,425; CAB conditional Reset recognizes the
  legacy-named file (`C3B2-16`, `C3B-05b`); tapping Reset removes the legacy file and flag
  (`C3B-06b`: remaining names only `#11900156496#QA Split One.jpeg`; card red 0).

**Second image + backup/restore**
- `QA Split One` detail overflow → Set Artist image → blue tile → snackbar updated; file
  `#11900156496#QA Split One.jpeg` (synthetic album-artist id 11900156496) + flag; header blue
  89,478; grid blue 35,251 on QA Split One and red 35,239 on Alpha Album Artist.
- Backup: Settings (`More` → `Settings`) → scroll `Advanced` → `Backup app data` → `Backup content`
  dialog (Profile photo, UI customization + presets, Lyrics translations, Song videos) →
  `Create backup` → SAF save in Downloads default `Backup_2026-12-19_113302.bmgbak` → `SAVE` →
  `Backup saved` sheet → `Done`. Pulled archive 188,102 B SHA256
  `736073b9eef5e433101c228911bc62a63703ab5afcd817c2498b29788fd5ba4e` contains
  `artistImages/custom_artist_images/#11900156496#QA Split One.jpeg`,
  `artistImages/custom_artist_images/#239755847265943014#Alpha Album Artist.jpeg`, and
  `artistImages/prefs/custom_artist_images.xml` with both flags (`ar-C3B-backup-inspect.txt`).
- Reset both: `Alpha Album Artist` via CAB (legacy-named file + flag removed; card red 0);
  `QA Split One` via CAB (`ar-C3B2-01..02`, snackbar `Artist image reset.`); files dir and prefs
  map empty; grid split blue 0 / alpha red 0.
- Restore: Settings → `Advanced` → `Restore backup` → SAF open picker shows our backup file →
  `Select content to restore:` dialog → scrolled to `Artist images`, selected only that item → `OK`
  → dialog closed and UI recreated back at `Advanced settings` (`ar-C3B2-14-after-restore.png`);
  app pid 12480 before and after (no app restart). Both files + prefs flags restored
  (`ar-C3B2-files-C3B2-14-after-restore.txt`).
- Mapping without restart: `Album artists` grid → `Alpha Album Artist` card red 35,250,
  `QA Split One` card blue 35,276, `Alpha Artist` card red 0 / blue 0; CAB on `Alpha Album Artist`
  shows Set + Reset for the restored legacy-named file; `QA Split One` detail header blue 89,478
  immediately; real Artists list (`Only album artists` OFF) → `QA Split One` blue 35,276,
  `QA Split Two` blue 0, `Alpha Artist` blue 0; `Only album artists` toggled back ON.

## Limitations / honest notes

- Final manifest DebugApk is instrumentation-free: no internal logcat of RecyclerView stable IDs
  or repository ids. Uniqueness/root-cause evidence is behavioral (the previously deterministic
  long-press crash sequence reproduced cleanly across both grids, selection, scroll, rotation and
  detail returns) plus observed synthetic-id filenames (`12670216602` for `Alpha Album Artist`,
  `11900156496` for `QA Split One`, real untouched artist `Alpha Artist` keeping
  `239755847265943014`).
- "Previously set custom image (set before reinstall)" is not possible from the current baseline;
  per brief this was tested as set-via-detail → cold relaunch plus a crafted pre-fix filename
  fixture while the app was force-stopped to prove name-index compatibility with older file names.
- Rotating while the CAB is open recreates the activity and clears the selection (CAB closes)
  while returning to the same grid; no crash and no duplicate-id error. CAB persistence across
  rotation was not a stated requirement.
- The final APK's photo picker caches/serves fixture thumbnails; tile order varied between runs
  (red/blue swapped), so tiles were located by solid-color pixel detection rather than fixed
  coordinates. The blue fixture row was left pending by an adb daemon blip during initial
  `scan_file`; re-running `scan_file` completed it (fixture setup only).
- Backup creation/restore was exercised through the real Settings/SAF/dialog UI; the restore
  picker screenshot (`ar-C3B2-13-selected-artist-images.png`) shows the scrolled list before OK,
  and the selection outcome is proven by the restored files/prefs/mapping after OK.
- `/sdcard/Pictures/.thumbnails` is the system-managed MediaStore thumbnail cache directory (no
  fixture files remain; MediaStore image rows equal baseline). Baseline/evidence archives are
  retained under this worktree's `runtime/verify/results/run12-fw12d/artist-retest/`.
- MCP screen-state calls are read-only accessibility snapshots; touches used `adb shell input`.
  No sound was produced (AVD `-no-audio`, stream 3 volume 0 + muted).

## User visual checks on POCO (not emulator-QA-able)

- Look/feel of artist images in card grids, detail header and Home rail on the POCO, and the
  debug-only StrictMode flash if used on a debug build.

## Evidence index (`runtime/verify/results/run12-fw12d/artist-retest/`)

- Summary/notes: `evidence/ar-FINAL-RESULTS.txt`, `evidence/ar-exploratory-passes-README.txt`,
  `evidence/ar-C2A-results.txt`, `evidence/ar-C2B2-results.txt`, `evidence/ar-C3A-results.txt`,
  `evidence/ar-C3B2-results.txt`, `evidence/ar-C1-part3-results.txt`, stdout logs
  `evidence/ar-C*-run-stdout.txt`.
- Baseline/restore/stop/APK/audio: `evidence/apk-verification*.txt`, `baseline-*`,
  `restore-final-*`, `restored-final-*`, `cleanup-*`, `stop-final-*`, `audio-mute-*.txt`,
  `identity-*.txt`, `processes-*.txt`, `host-avd-*.txt`.
- Case 1: `evidence/ar-C1-*`, screenshots `screenshots/ar-C1-*.png`, recordings none.
- Case 2: `evidence/ar-C2A-*`, `ar-C2B*`, screenshots `screenshots/ar-C2A-*.png`, `ar-C2B*.png`.
- Case 3: `evidence/ar-C3A-*`, `ar-C3B*`, `ar-C3B-manual-backup.bmgbak`,
  `ar-C3A-legacy-file-craft-note.txt`, screenshots `screenshots/ar-C3*.png`.
- Tools/fixtures: `tools/` (copied queue helpers + `artist_qa.py`, `case1*.py`, `case2*.py`,
  `case3*.py`, `session.txt`), `fixture/` (red/blue JPEGs + split MP3).
