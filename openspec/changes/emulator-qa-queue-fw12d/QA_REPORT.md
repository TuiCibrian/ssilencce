# QA_REPORT — emulator-qa-queue-fw12d (RUN 12 fw12d FINAL QA-1, fresh session)

QA-only session; no source edits or fixes. Worktree:
`C:\Users\geode\Documents\Repos\ssilencce-wt\emulator-qa-queue-fw12d`.
Evidence root: `runtime/verify/results/run12-fw12d/queue/` (`evidence/`, `screenshots/`,
`recordings/`, `tools/`, `fixture/`).

## Final APK / environment

- Manifest: `C:/Users/geode/Documents/Repos/ssilencce-orchestra/qa-artifacts/fw12d/apks.json`
  (Tree `fb7f4bfbee4985473fce65c92445ad44441c0801`, final integration DebugApk).
- DebugApk: `_integration12/app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`
  size 77,246,759 B, local + installed device `base.apk` SHA256
  `2639cf99962e8a687e6f135ed91b20a794dd291a6ed749865cf257aab724a7e7` = manifest
  `2639CF99...A7E7` (matched; `evidence/apk-verification.txt`). Installed with `adb install -r`
  only (previous measurement APK was installed; data preserved; lastUpdateTime 2026-12-17
  18:11:26). The app process launched by package-replaced only checkpointed the DB WAL;
  canonical logical dump matched the captured baseline.
- Device: only AVD `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36 x86_64, 540x1200 @
  210 dpi, launched via our own `mcp-emulator.ps1` copy (`start-silent.ps1`: default GPU,
  `-no-audio`, no snapshot/read-only/wipe). One MCP session reused (`tools/mcp.py` +
  `tools/session.txt`). Stopped with own copy `stop-graceful.ps1` (`stop -KillEmulator`).
- NO SOUND: `cmd audio set-volume 3 0` + `cmd audio adj-mute 3` immediately at first adb
  online and before every playback/app relaunch/stop; verified `Muted: true`, stream volume 0
  in `dumpsys audio` at every check (`evidence/audio-mute-*.txt`). PC audio untouched; no
  physical device/main repo/user Music folder accessed; protected YouTube ids never used.
- Tools created for this session (`queue/tools/`): `common.ps1`, `start-silent.ps1`,
  `capture-baseline.ps1`, `restore-baseline.ps1`, `stop-graceful.ps1`, `qa.py`, `ui_flows.py`,
  `rows_probe.py` (row-title template probe for recordings), `analyze_transition.py`,
  `case4_measure.py`, case scripts `case1_*`, `case2*`, `case3_*`, `case4_*`, `case5_*`,
  `dbproof.py`, `prefsproof.py`, plus copies of `mcp.py`/`dev.py`.

## Data preservation (hard gate) — PASS

Before any fixture/mutation of app data, with the app force-stopped:

- Baseline app-data tar: `baseline-app-data.tar`, 1,250,304 B, SHA256
  `f8d16abb6f7455cb562ed58f5620978563d78540f5118ec6c918707ffd250017` (raw note
  `baseline-app-data-tar-sha256.txt`, 29 file hashes / 35 tree lines in `baseline-tree.txt`).
- Counts (`baseline-table-counts.txt`): HistoryEntity 56, NamedQueueEntity 11,
  NamedQueueItemEntity 129, PlaylistEntity 2, PlayCountEntity 52, PlayEventEntity 220,
  QueueEntity 3, SongEntity 4, InclExclEntity 3, `setup_wizard_completed=true`,
  `active_named_queue_id=d33148b5-3fd8-4745-b7eb-9e60f7aa3116` (Sub Two), prefs 14,729 B /
  204 keys SHA256 `04cabf5b...69182`. MediaStore audio rows 58; raw DB/WAL/SHM in
  `baseline-db-raw/`; ordered all-table rows SHA256 `599d739d...3017`; canonical logical
  dump SHA256 `75cdfdb3...7784`; full SQL dump `baseline-logical-dump.sql`; settings
  global/secure/system + display lists saved (`baseline-settings-*.txt`,
  `baseline-capture-summary.txt`).
- Own removable fixtures: `fixture/qa_artist_red.jpg`, `fixture/qa_artist_blue.jpg` pushed to
  `/sdcard/Pictures/QA/ArtistImageFw12d/`; `fixture/qa_split_track.mp3` (16 s 128k MP3,
  artist `QA Split One; QA Split Two`, album_artist `QA Split One`) pushed to
  `/sdcard/Music/QA/ArtistImageFw12d/`; MediaStore scan_file → audio rows 59 (id 1826),
  images 1823/1824. Manual backup artifact `Backup_2026-12-17_200754.bmgbak` (98,905 B,
  copied to `evidence/case5-manual-backup.bmgbak`).

After QA:

- Removed only own fixture dirs `/sdcard/Pictures/QA/ArtistImageFw12d` (and empty
  `Pictures/QA`), `/sdcard/Music/QA/ArtistImageFw12d`, and own backup file; `content call
  --method scan_volume --arg external_primary`; audio rows back to 58; the 58 audio rows are
  identical to `baseline-mediastore-audio.txt` (normalized hash
  `4150a980acf56e088a0c022d76440587dc76ffd8d909f63808fa03d41f8bff25`); no fixture image rows
  remain; `/sdcard/Music/QA` back to its 5 baseline directories; no fixture-derived
  thumbnails found.
- Exact full baseline restored while force-stopped (`restore-baseline.ps1 -Label final`,
  `evidence/restore-final-summary.txt`): raw tar SHA256 equals `f8d16abb...50017` before and
  after sync; tree 35/35 lines match; 29/29 file hashes match; table counts match; ordered
  rows SHA matches `599d739d...3017`; canonical logical dump matches `75cdfdb3...7784`; prefs
  SHA matches `04cabf5b...69182`; MediaStore 58 rows; raw re-captured after final restore;
  guest `sync` exit 0; app pid empty.
- Graceful stop: `stop-graceful.ps1 -Label final` (`evidence/stop-final-summary.txt`): helper
  `-KillEmulator` at 20:14:15, "Emulator stopped", emulator/qemu processes exited at
  20:14:36.582 (≈21.5 s), remaining 0; `adb devices` empty; audio stream 3 volume 0/muted
  before stop.

## Verdicts (repacked five cases)

| Case | Status | Short result |
|---|---|---|
| 1. Shuffle OFF/ON A->B via selector/manager/library entry, initial frames, tap/Next/Previous, duplicate-row identity | **PASS** | No departed-queue rows or intermediate order in any recorded frame; loading placeholder used for direct/shuffled switches; tap/Next/Prev and duplicate occurrence mapping correct. Debug-only StrictMode red-border frames + 1-frame shown-queue fade blank noted. |
| 2. Special/randomize, Replace/Merge, shown-non-active Resume, cold relaunch ordering matrix | **PASS** | In-place special shuffle keeps current song first with identity/playhead/pause preserved, shuffle off, persisted; Randomize keeps timeline order, random Next, persists; Replace rebuilds and Merge appends while preserving Beta Two identity/playhead/paused; recordings show final order from first queue frame and cold relaunch matches DB. |
| 3. One compact drag/drop, swipe/Undo, Locate, scheduled-repeat manual Next | **PASS** | Compact rows pitch 38 px, DB unchanged while held / one move after drop (334 index 0→2, 53 distinct); swipe removed 335 + Undo restored exact order; Locate scrolled to current row and hid; Play again count 2 persisted queue-scoped and unchanged by manual Next. |
| 4. Selection uniform rounding/insets/height/playing stroke, active + shown-non-active, light/dark/AMOLED, shared lists | **PASS** | Queue rows identical height (Aurora 97 px, classic 85 px) and width 502 px in every state/theme; rounded corners; selected playing row has full 2 dp accent/white stroke vs 1 dp 60% stroke for other selected rows; non-active selection bar has no move hint and switching shown queue clears selection; legacy song/album/playlist selection highlights rounded. |
| 5. Artist image Set/Reset via system picker (detail + row/grid menus), real/album/split identities, refresh, conditional Reset, persistence/cancel/backup | **FAIL** | Detail Set/Reset, conditional Reset, Home/list refresh, split/album cross-identity, cancel, cold relaunch and backup restore all PASS. **But** long-press (single-artist CAB/row-grid menu) in the default Artists / Album artists grid deterministically crashes the app: `IllegalStateException: Two different ViewHolders have the same stable ID ... id=239755847265943014` (ArtistAdapter, GridLayoutManager), reproduced on clean baseline without any custom image. |

---

## Case 1 — PASS (shuffle OFF/ON A->B transitions, tap/Next/Prev, duplicate rows)

Baseline after reset: active `Sub Two` `[138,348,337]` paused 3/3 (`Beta Two`).

**1a. Shuffle OFF via selector (browse `Alpha Album` → Resume)** — `case1-selector-off.py`
- Initial active `Sub Two` rows `[Long Test Chapter, Beta One, Beta Two]`; manager → `Alpha
  Album` shows `Not playing`, rows `[Alpha One, Alpha Two]`, media session still Sub Two.
- Recording `case1-selector-off-resume.mp4` row probe
  (`case1-selector-off-resume-rows.txt`): frames 0-171 `[Alpha One, Alpha Two]` (browsed
  dimmed → active highlighted at the tap), frame 172 single blank frame (shown-queue fade
  alpha 0; header+rows invisible, mini player/search/nav remain; 27 ms), frames 173-337
  `[Alpha One, Alpha Two]`. Departed `Sub Two` rows never appear and the order never changes.
- Settled: active pref = Alpha Album (`29d6b0a5...`), playing, 1/2, item 0 `Alpha One`;
  DB `resume_index=0 position=619 shuffle_enabled=0`, Sub Two unchanged.
- Row tap row2 → 2/2 item 1 `Alpha Two`; row tap row1 → 1/2 item 0; media Next → 2/2
  `Alpha Two`; media Previous → 1/2 `Alpha One` (`case1-selector-off-20..51-*`).

**1b. Shuffle OFF direct active switch via Queues manager chain Previous (`Alpha Album` → `Music`)** — `case1_manager_off.py`
- Manager tap Previous then Back; recording `case1-manager-off-chain-previous.mp4` frames:
  sheet open over Alpha rows, after chain the queue screen shows header `Music` +
  `Loading queue...` + spinner and empty rows (no departed Alpha rows), then first rows
  frame already final Music order `[Sub Two C, Sub Two B, Sub Two A, Rock Two, Sub One B,
  Sub One A]` (matches DB `438,437,436,431,434,433,...`), fade-in, settled through end
  (frames 212-304). `case1-manager-off-10-db` shows active Music `resume_index=48`.
- Playback: 49/53 item48 `Long Test Chapter` → media Next 50/53 item49 `Starlight` →
  media Previous 49/53 item48 (`case1-manager-off-20/30-*`).

**1c. Shuffle OFF library entry (active `All songs` shuffle ON → Albums grid Play `Beta Album / Beta Artist`)** — `case1_library_entry.py`
- Recording `case1-library-entry-album-play-to-queue.mp4`: Albums grid frames 0-165; first
  queue-screen frame after tapping Queue nav (#166) is already final `Beta Album`
  `[Beta One, Beta Two]` (1/2, item0 `Beta One` playing), stable #167-325; no All songs rows.
- DB active pref `Beta Album` (`ab47afa3...`), items `[336,337]`, `resume_index=0`,
  `shuffle_enabled=0`; row tap/Next/Prev: 2/2 `Beta Two` (item1) → 1/2 `Beta One` (item0) →
  Next 2/2 item1 → Previous 1/2 item0.

**1d. Shuffle ON A->B via selector (target `All songs` with saved shuffle ON; active `Rock`)** — `case1_shuffle_on_prepare.py`, `case1_shuffle_on_switch.py`
- `All songs` activated, overflow `Shuffle off` toggled ON: DB `All songs shuffle_enabled=1`,
  `playback_state.xml` `shuffle_state=shuffle`, `shuffle_order` data
  `[10,2,29,41,4,27,45,52,20,30,3,36,...]`, resume index 10; queue scrolled to current row.
- Switched to `Rock` (2 rows, shuffle off) via selector Resume; paused.
- Browsed `All songs` showed stored order rows
  `[Alpha One, Alpha One, Alpha Two, Alpha Two, Beta One, Beta One]`.
- Recording `case1-shuffle-on-resume-shuffled.mp4`: frames 0-181 stored order; Resume →
  frames 182-205 `Loading queue...` + spinner, empty rows (~0.75 s; no departed Rock rows
  and no stored/unshuffled All songs rows); frames 206-211 first rows =
  `[Alpha One, Q5 Track 14, Beta One, Q5 Track 13, Sub One B, Q5 Track 08]`; single fade
  frame 212 blank; frames 215-332 same rows (row-probe matcher confuses near-identical
  dimmed "Q5 Track xx" titles on a few frames; full-resolution frames confirm
  `case1-shuffle-on-transition-frames.png`). New `playback_state.xml` shuffle_order
  `[0,30,5,29,47,24,40,23,21,33,45,36,38,15,41,18,17,48,44,...]` maps stored-index 0→334
  `Alpha One`, 30→401 `Q5 Track 14`, 5→348 `Beta One`, 29→399 `Q5 Track 13`, 47→434
  `Sub One B`, 24→389 `Q5 Track 08` — exactly the visible rows.
- Accepted playback order: settled 33/53 active item id=10 `Long Test Chapter` (display
  index 32 = shuffle[32]=10); settled frames at 21 and 1.8 s later 22 identical (no jump);
  media Next → 34/53 item7 `Beta Two` (shuffle[33]=7); Next → 35/53 item34 `Q5 Track 18`
  (shuffle[34]=34); Previous → 34/53 item7 `Beta Two`. (`case1-shuffle-on-21/22/30/31/32-*`).

**1e. Duplicate-row identity (OFF and ON)** — `case1_duplicates_alpha.py`, created via Queues manager Merge (`Q5 Sync` → `Alpha Album` with `Skip duplicate songs` OFF) giving `Alpha Album` `[334,335,334,335]`; also observed `Add to queue` moves an existing copy instead of duplicating.
- Shuffle OFF: rows `[Alpha One, Alpha Two, Alpha One, Alpha Two]`; tap row 3 (second
  `Alpha One`) → `3 / 4`, active item id=2 `Alpha One`; Next → `4 / 4` item3 `Alpha Two`;
  Previous → `3 / 4` item2; tap row 1 → `1 / 4` item0 `Alpha One`; Next → `2 / 4` item1.
- Shuffle ON: `shuffle_order [1,2,3,0]`; visible rows `[Alpha Two, Alpha One, Alpha Two,
  Alpha One]`; tapping slots 0..3 gives `1/4..4/4` with active item ids `1,2,3,0` and
  metadata `Alpha Two, Alpha One, Alpha Two, Alpha One` (each duplicate occurrence resolves
  to its own stored index); Next sequence 1→2→3→0, Previous → 3.

Observations (not FAIL): single alpha-0 blank frame during the intentional shown-queue fade
(content excludes mini-player/search/nav/status bar); intermittent red full-screen border
frames are the debug-only StrictMode `penaltyFlashScreen()` in `App.kt`
(`BuildConfig.DEBUG`), not a release behaviour.

## Case 2 — PASS (special/randomize, Replace/Merge, shown-non-active Resume, cold relaunch)

- **Shown-non-active Resume invariant**: covered above (OFF unshuffled bridge rows; ON
  loading placeholder → final accepted shuffled order, stale-free).
- **Special shuffle in-place** (`case2a_special.py`, `case2a_special_record.py`):
  - `All songs` shuffle ON paused at 1/53 item0 `Long Test Chapter` pos 6396. Player →
    Shuffle mode → More shuffle modes → `Most played`: DB `All songs` order rewritten in
    place starting `138,367,436,375,438,387,405,385,22,337,...`, `shuffle_enabled=0`,
    `resume_index=0`; `playback_state.xml` `shuffle_mode=false shuffle_state=off
    last_index=0 position_in_track=6396 was_playing=false`; media session active item id=0
    `Long Test Chapter` paused 6396 (identity/playhead/pause preserved).
  - Cold relaunch: header `1 / 53`, rows `[Long Test Chapter, MD One, Sub Two A,
    Q5 Track 01...]` equal DB order; `resume_index=0 position=6396 shuffle_enabled=0`;
    playback state unchanged; persisted.
  - Second special run from a new shuffle ON state (`Pure random`): before rows shuffled
    `[Long Test Chapter, Q5 Track 10, Rock Two, Sub One B,...]`; after selecting Pure random
    and entering Queue the first frame (recording `case2a-special2-enter-queue.mp4`) shows
    final order `[Long Test Chapter, Sub Two B, QA M4A, Gamma Two, Neon Sky, MD Four,...]`
    (DB order `138,437,358,339,22,371,...`), identical after 1.5 s; no old shuffled rows
    flash. (The special-mode bottom sheet stays open after selecting a mode; the user backs
    out and Queue then shows final order with the current row at top/header scrolled —
    observation only.)
- **Randomize** (`case2b_randomize.py`): `Search: Rock` paused 4/7 `Sub One B` pos 5763;
  Player → Shuffle mode → `Randomize`: rows keep timeline order `[Rock One, Rock Two,
  Sub One A, Sub One B, Sub Two A, Sub Two B]`; `shuffle_state=randomize`, `shuffle_mode=
  true`, DB `shuffle_enabled=1`. Media Next picks random items: item1 `Rock Two` (2/7) →
  item3 `Sub One B` (4/7) → item4 `Sub Two A` (5/7); rows order unchanged. Cold relaunch:
  active Search: Rock 5/7 item4 `Sub Two A` paused 0, `shuffle_state=randomize`, DB
  `resume_index=4 shuffle_enabled=1`, timeline rows unchanged.
- **Same-source Replace** (`case2c_replace_merge.py`): `Beta Album` active `[336,337]`
  paused at 2/2 `Beta Two`; removed row1 `Beta One` → DB `[337]`, `resume_index=0`
  position 11778, item0 `Beta Two` paused. Setting Replace (baseline). Library Play all on
  `Beta Album / Beta Artist`: DB rebuilt `[336,337]`, `resume_index=1`, position 11778
  preserved, media session active item id=1 `Beta Two` paused preserved. Recording
  `case2c-replace-merge-replace-playall.mp4` rows probe: frames 212-281 (queue screen)
  `[Beta One, Beta Two]` from the first queue frame, stable; no `[Beta Two]`-only flash.
- **Same-source Merge** (`case2c_continue.py`): removed `Beta One` again → `[337]`
  `resume_index=0` pos 11778 item0 `Beta Two` paused. Settings > Playback > "When a queue
  for the same source exists" → `Merge (append missing songs)` (`queue_same_source_behavior=
  Merge`). Library Play all on `Beta Album / Beta Artist`: DB `[337,336]` (existing kept,
  missing 336 appended), `resume_index=0`, position 11778 preserved, media session item0
  `Beta Two` paused preserved. Recording `case2c-replace-merge-merge-playall.mp4`: first
  queue frame `[Beta Two, Beta One]` stable (no `[Beta One, Beta Two]` rebuild flash);
  settled 1.2 s later identical. Cold relaunch: `1 / 2`, rows `[Beta Two, Beta One]`,
  DB `[337,336] resume_index=0 pos=11778`, playback restored `Beta Two` item0. (Prefs restored
  by final baseline restore.)

## Case 3 — PASS (compact drag, swipe/Undo, Locate, scheduled repeat + manual Next sanity)

All songs 53 rows active; current stored index 10 `Long Test Chapter` (`case3_regression.py`,
`case3_followup.py`).

- **Compact drag once** (row 1 handle `(50,282)` → `(50,294)` → `(50,320)`): mid-drag
  screenshot `case3-10-mid-drag.png` shows one-line compact rows (title-only at x≈74; pitches
  measured `[49,38,38,38,38,38,38,38]` px after lift animation). DB queried while pointer
  held: unchanged (53 items = before). After UP: single reorder `[334,345,335,346]` →
  `[345,335,334,346]` (334 index0→2), 53 items, 53 distinct; UI rows matched; screenshot
  `case3-11-after-drop.png`; `case3-11-items`.
- **Swipe + Undo**: swipe row slot 2 left removed media 335 (52 items), snackbar
  `Removed Alpha Two from the queue.` + `Undo`; tapping Undo restored exact after-drop order
  (53 items, `case3-21-after-undo`).
- **Locate**: at top with current row off-screen, Locate pill at `446,842..501,874`;
  tap → list scrolls so `Long Track` (current, index 11) is at top (y=85), Locate hidden
  (`case3-50/51-*`, screenshots).
- **Scheduled repeat manual Next sanity**: row menu long-press `Play again` → stepper modal
  → quick chip `2` → Confirm → `play_again_repeats` =
  `{"957d9665-b1c8-4b64-ad8e-071622598e70":{"364":2}}` (screenshot
  `case3-54-after-repeat-set.png`). Manual media Next → current moved from item 11
  `Long Track` to item 12 `MD Four` (`resume_index=12 pos=0`), rows advanced, pref still
  `{"364":2}` (count preserved, moves on).

## Case 4 — PASS (selection row shape/stroke, active + shown-non-active, themes, shared lists)

Evidence: `case4_flow.py`, `case4_aurora_more.py`, `case4_classic_run.py`,
`case4_shared_lists.py`, `case4_measure.py`, `evidence/case4-measurements.txt`, screenshots
`case4-*`.

- **Active queue selection (Aurora)**: long-press row 1 → selection bar `1 selected / Select
  all / Cancel / Select at least 2 songs to move.`; tapping current row 3 selects both
  (`2 selected`, hint line disappears). Row containers all `(19, 234..331/345..442/456..553)`
  height 97 px width 502 px before selection; with 1 selected rows `(344,441),(455,552),
  (566,663)`; with 2 selected `(323,420),(434,531),(545,642)` — height stays 97 px and pitch
  111 px (row heights never change; list shifts by the bar height). Pixels: selected
  non-playing row border top_peak 150-153 / strong px 4-10 (1 dp 60% accent); selected
  playing row top_peak 255 / strong px 14 (2 dp full white/accent), corner background ratio
  0.42-0.58 (rounded) in base and AMOLED.
- **Shown non-active queue selection**: `Alpha Album` browsed (`Not playing`, 2 rows); long
  press row 1 → bar without move hint (`1 selected / Select all / Cancel`), tap row 2 →
  `2 selected`; rows height 97 width 502, corner ratio 0.52-0.54, both selected rows
  identical (top_peak 186-190, strong px 14); switching shown queue to `Rock` via manager
  clears selection (no bar, no selected state); returning to active `Sub Two` restores
  active view. Block drag remains active-only by source/gating; selection mode works on the
  saved queue.
- **Themes**: Aurora Glass default (auto/dark) and AMOLED pure black (Customize UI `AMOLED
  pure black` → `aurora_amoled_black=true`) produce identical shapes/insets/heights and
  stroke distinction (background pure black in AMOLED screenshot). General theme/Material
  You/Pure Black are disabled while Aurora Glass is ON (source
  `PreferencesScreenFragment.kt:545`), so Light/Dark/Pure Black (AMOLED) were exercised in
  the classic UI with Aurora Glass OFF: `general_theme=light` (`Light`), `general_theme=dark`
  (`Dark`), `black_theme=true` (`Pure Black`). Classic queue sheet active selection rows
  height 85 px width 502 px (plus fixed header card 95 px/498 px), corner ratio 0.16-0.17;
  selected playing row stroke peak 198/199 vs 147 for selected non-playing row (dark/black),
  visually darker/thicker in Light; non-active two-selected rows identical (147, strong
  px14, corner 0.16-0.17). Screenshots for all 6 theme/state combinations
  (`case4-{base2,amoled2,light,dark,black}-*`).
- **Shared affected legacy lists (classic Light)**: Songs list long-press `Alpha One` row →
  single-item selection top bar + rounded light-purple row highlight
  (`case4-shared-song-selected.png`, row height unchanged, rounded inset corners);
  Albums grid long-press `Alpha Album` card → selection top bar + rounded highlight around
  label area (`case4-shared-album-selected.png`, `rect_selector_strong`/item_card);
  Playlists grid long-press `Favorites` tile → selection CAB with title `Favorites`
  (`case4-shared-playlist-selected.png`; tile cover fills the item); playlist-action header
  rows (`item_playlist_action`) are click-through shortcuts (not toggled; tapping navigates
  to the smart list as before).

## Case 5 — FAIL (artist image; one deterministic Album-artists grid CAB crash; other flows PASS)

Evidence: `case5_part1.py`, `case5_part2.py`, `case5_part3.py`, `case5_backup_reset.py`,
`case5_backup_restore.py`, `evidence/case5-*`, screenshots `case5-*`, fixtures
`fixture/*`, backup copy `evidence/case5-manual-backup.bmgbak`.

**PASS — Set via detail overflow + system picker (`case5_part1.py`)**
- Home rail `Alpha Artist` → artist detail (`Alpha Artist`, `1 album • 2 songs`).
  Overflow menu before set: `Play next, Add to, Tag editor, Set Artist image, Calculate
  ReplayGain, Play info, Horizontal albums, Compact song view, Ignore singles` — `Set Artist
  image` present, `Reset Artist image` absent.
- `Set Artist image` opens the system Photo Picker (`PickVisualMedia` sheet over the app:
  `Photos`/`Albums`, `ssilencce (Debug) will only have access to the photos you select`,
  grid with our red/blue fixture thumbs in the first two tiles).
- Picking red fixture → snackbar `Artist image updated.`; header immediately shows red
  image; saved `files/custom_artist_images/#239755847265943014#Alpha Artist.jpeg`
  (113,859 B) and `shared_prefs/custom_artist_images.xml` flag; overflow now shows both
  `Set Artist image` and `Reset Artist image` (conditional Reset).
- Back to Home: Top artists rail `Alpha Artist` red pixel count 0 → 12,468 (immediate
  refresh). Artists list (default album-artists view): `Alpha Artist` card red pixels
  17,713. Drawer itself has no artist-image surface (only category rows/profile avatar).
- Picker cancel: overflow `Set Artist image` → picker → Back: no feedback, files/prefs
  unchanged, existing image preserved (`case5-C2/C3-*`).
- Reset via detail overflow (`case5_part2.py`): menu includes `Reset Artist image`; tap →
  snackbar `Artist image reset.`; `files/custom_artist_images` empty; prefs empty map;
  header reverted; grid card red 0; Home rail red 0.

**PASS — Split artist identity, album/real cross-surface, cold relaunch (`case5_part3.py`)**
- `Only album artists` switch in the Artists list overflow toggled OFF
  (`only_album_artists=false`; default true makes the Artists screen list album artists).
  Real artists list includes split entries `QA Split One` and `QA Split Two` (from fixture
  MP3 artist `QA Split One; QA Split Two`).
- From `QA Split One` detail overflow → `Set Artist image` → picker → blue fixture:
  snackbar `Artist image updated.`; saved
  `#3963107441474512868#QA Split One.jpeg` (114,372 B) + prefs flag.
- Back to real artists list: `QA Split One` card blue pixels 35,276; `QA Split Two` card
  blue 0 (normalized-name identity does not leak to the other split value).
- Album artists list (`drawer Album artists`) `QA Split One` card (album-artist entity with
  different id) also shows blue 35,276 px — cross-identity lookup by normalized name works
  both ways.
- Cold relaunch (force-stop + start): `QA Split One` card blue 35,276 px from disk (no stale
  cache after restart).

**FAIL — deterministic crash in default Artists / Album artists grid long-press CAB**
- Repro (clean baseline, **no custom image**, `case5-12-album-artist-longpress-crash.png`):
  launch app → Browse library → `Artists` (default `Only album artists` ON lists album
  artists) or `Album artists` → long-press the first card (`Alpha Album Artist`/`Alpha
  Artist`) → app crashes immediately.
- Crash (`evidence/case5-crash-logcat.txt`, `case5-crash-app-log.txt`,
  `case5-crash-baseline-album-artists.txt`, `case5-crash-baseline-app-log.txt`):
  `FATAL EXCEPTION: main` `java.lang.IllegalStateException: Two different ViewHolders have
  the same stable ID. Stable IDs in your adapter MUST BE unique and SHOULD NOT change.
  ViewHolder 1: position=1 id=239755847265943014 ... ViewHolder 2: position=0
  id=239755847265943014 ... adapter:com.ssilencce.ui.adapters.artist.ArtistAdapter,
  layout:androidx.recyclerview.widget.GridLayoutManager` at
  `RecyclerView.handleMissingPreInfoForChangeError` → `dispatchLayoutStep3`. Reproduced
  twice (also earlier after returning from detail with a custom image set).
- Cause (data/source): `RealArtistRepository.splitIntoAlbumArtists` assigns the MediaStore
  single-artist id to untouched album-artist groups; both album-artist groups
  `Alpha Album Artist` (songs 345/346) and `Alpha Artist` (songs 334/335) resolve to id
  `239755847265943014` (`ArrayList(album.artistId)` equals the track artist id). With
  `setHasStableIds(true)` `ArtistAdapter.getItemId` returns duplicate IDs; any
  `notifyDataSetChanged`/layout (long-press entering selection CAB) throws. Because
  `onlyAlbumArtists` defaults true, the default Artists screen
  (`LibraryViewModel.fetchArtists` → `allAlbumArtists()`) is affected as well as the
  explicit Album artists screen. Row/grid artist-image actions via CAB are therefore
  unreachable on those lists; detail overflow still works.
- Note: on the real Artists list (`Only album artists` OFF; unique ids), long-press `QA
  Split One` enters selection mode without crash (toolbar `Done`, `Shuffle play`, `Shuffle
  and then…`, `More options`; More options menu shows `Set Artist image` and conditional
  `Reset Artist image`) — `case5-G2-cab-real-artists.png`,
  `case5-G3-cab-menu.png`.

**PASS — Backup compatibility (`case5_backup_reset.py`, restore flow)**
- Settings > Advanced > `Backup app data` → `Backup content` dialog (Profile photo, UI
  customization + presets, Lyrics translations, Song videos) → `Create backup` → SAF save
  picker in Downloads (default `Backup_2026-12-17_200754.bmgbak`) → SAVE → `Backup saved`
  sheet (Done/Share backup). Pulled archive (98,905 B) contains
  `artistImages/custom_artist_images/#3963107441474512868#QA Split One.jpeg` (114,372 B)
  and `artistImages/prefs/custom_artist_images.xml` with the flag (artist images are always
  included in backups).
- Reset `QA Split One` via detail overflow → files dir empty, prefs empty, list blue 0.
- Settings > Advanced > `Restore backup` → SAF open picker → select the backup →
  `Select content to restore:` dialog (16 types, nothing preselected) → select `Artist
  images` only → OK → UI recreated (back at Advanced settings); file + prefs restored
  immediately; navigating to Artists list shows `QA Split One` blue pixels 12,546 **without
  app restart** (`case5-J4-list-after-backup-restore.png`).

## Limitations / honest notes

- Final APK is instrumentation-free: no internal logcat trace of queue publication was
  available. Order/no-stale-flash evidence is visual frame analysis of `screenrecord`
  captures (rows-title template probe + full-resolution frame inspection) plus accessibility
  state, prefs, playback_state and DB checks; direct manager chain switches occur behind
  the Queues sheet, so the sheet was closed immediately after tapping chain (`Back`) to
  expose the transition.
- StrictMode red-border frames are debug-build-only (`penaltyFlashScreen` in debug
  `enableStrictMode()`), observed on queue bind/switch; not a release feature.
- Special-shuffle trigger UI (Player → Shuffle mode → More shuffle modes) stays open after
  selecting a mode; queue screen frames were captured on re-entry.
- Search-artist popup menu was not separately exercised; row/grid CAB menu was verified on
  the real Artists list, and detail overflow on real/album/split artists. The drawer has no
  artist-image surface.
- Light/Dark/Pure Black theme options are disabled while Aurora Glass is ON; those three
  themes were tested in classic UI (Aurora off), plus Aurora default and Aurora AMOLED.
- MCP screen-state calls are read-only accessibility snapshots; touches used `adb shell
  input` / recorded via `adb shell screenrecord`. No sound was produced (AVD `-no-audio`,
  stream 3 volume 0 + muted).

## User visual checks on POCO (not emulator-QA-able)

- Compact queue drag touch feel/drop reveal and selected-row corner radius/stroke feel.
- Artist image crop/quality in artist header/list/Home rail, and the debug-only StrictMode
  flash (not in release builds).
- Visual look of Light/Dark/Pure Black classic queue selection and shared list highlights.

## Evidence index (`runtime/verify/results/run12-fw12d/queue/`)

- Baseline/restore/stop: `evidence/baseline-*`, `evidence/restore-final-*`,
  `evidence/restored-final-*`, `evidence/stop-final-*`, `evidence/apk-verification.txt`,
  `evidence/coldboot-start-*`, `evidence/audio-mute-*`.
- Case 1: `evidence/case1-*`, `evidence/case1-selector-off-*`, `evidence/case1-manager-off-*`,
  `evidence/case1-library-entry-*`, `evidence/case1-shuffle-on-*`, `evidence/case1-dup-*`,
  recordings `case1-*.mp4`, screenshots `case1-*.png`.
- Case 2: `evidence/case2a-*`, `case2b-*`, `case2c-*`, recordings `case2*.mp4`.
- Case 3: `evidence/case3-*`, screenshots `case3-*.png`.
- Case 4: `evidence/case4-*`, `evidence/case4-measurements.txt`, screenshots `case4-*.png`.
- Case 5: `evidence/case5-*` (incl. crash logs `case5-crash-*`, `case5-manual-backup.bmgbak`),
  screenshots `case5-*.png`, fixtures `fixture/*`, `tools/template_registry.json`,
  `tools/rows_probe.py`, `tools/case4_measure.py`.
