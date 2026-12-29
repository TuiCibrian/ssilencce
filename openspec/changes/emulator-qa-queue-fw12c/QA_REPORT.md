# RUN12 fw12c QA chunk 2 (queue) — emulator-qa-queue-fw12c

QA-only fresh session, five assigned cases, no source fixes or source edits. Evidence lives in
`runtime/verify/results/run12-fw12c/queue/` (`evidence/`, `screenshots/`, `tools/`).

## Verdict

| Case | Status | Short result |
|---|---|---|
| 1. Play next on already-played row and on shown non-active queue keeps expected timeline/persistence | **PASS** | Active `Sub Two` row 0 (Long Test Chapter) moved directly after current Beta Two -> `[Beta One, Beta Two, Long Test Chapter]`, current index 2->1, active queue persisted after relaunch. Shown non-active `All songs` row 0 moved after stored resume row (resume 10->9, row 0->10, rest order kept), active queue and playback untouched; `Beta Album` likewise swapped `[Beta One, Beta Two]` -> `[Beta Two, Beta One]` resume 1->0; both persisted across relaunch. |
| 2. Only one Play next menu action across queue/song/Now Playing/customization | **PASS** | Exactly one `Play next` in active/non-active queue row menus and song menu; zero in Now Playing overflow; Song menu customization lists `Play next` once. No `Play after current song`/`Put after current track`/`Queue next` duplicate anywhere. |
| 3. Covers load in 200+ row queue with bounded scrolling | **PASS** | Own temporary 220-track fixture with unique embedded covers gave a 273-row active queue. Top/mid/bottom screenshots show distinct colored covers loaded for QA Queue Track 001-007 and 217-220; scrolled the whole queue; PSS 220.9 -> 238.6 MB stable (~17.7 MB delta), no OOM/FATAL/ANR. |
| 4. Compact drag + edge autoscroll/reorder once on drop and persists on relaunch | **PASS** | Compact 28 dp title-only rows observed live (pitch ~38 px vs 98 px full); held at bottom edge scrolled from Track 097-108 to 210-220 in 2.1 s and dropped Track 100 at queue index 272 (was 145); DB unchanged during held drag and reordered once on UP; order persisted after force-stop/relaunch. No drag loop needed. |
| 5. Locate pill spacing and IME motion with/without mini player | **BLOCKED** (spacing with mini player **PASS**) | Locate pill measured at `[396,827][519,890]`: right margin 16 dp, pill bottom 8.4 dp above the mini-player chrome slot (`sheet_view` top 897) / visual pill bottom 886 -> mini capsule top 905 = 19 px (~14.5 dp, matching mini->search visual gap 18 px); no overlap. Without-mini state is not UI-reachable in the Aurora shell queue; IME motion could not be observed because this AVD's Gboard runs as a hardware-keyboard floating toolbar/floating keyboard that delivers no IME insets. POCO visual check required (see below). |

No crash, ANR, OOM, or app-side exception occurred during the five cases. Benign
`AudioCoverFetcher`/`RealImageLoader` "No album art found" stack traces were logged only for
existing fixture files without embedded art.

## Environment and artifacts

- Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\emulator-qa-queue-fw12c` (QA only).
- Device: only AVD `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36 x86_64,
  540x1200 @ 210 dpi, launched with `scripts/mcp-emulator.ps1 start` (default GPU,
  `-no-audio`). Stopped with `scripts/mcp-emulator.ps1 stop -KillEmulator`; final
  `adb devices` empty, no emulator/qemu processes (`post-stop-adb-devices.txt`,
  `post-stop-processes.txt`).
- Supplied manifest: `C:/Users/geode/Documents/Repos/ssilencce-orchestra/qa-artifacts/fw12c/apks.json`
  (Tree `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`).
- DebugApk: `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration12\app\build\outputs\apk\github\debug\ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`.
  Local SHA256 and already-installed device `base.apk` SHA256 both
  `36787bd4afef303557a33351c1465787e757ab7ee4f67bf3fcc93488c18cde8a` (matches supplied
  `36787BD4...CDE8A`, `baseline-package-debug.txt`). Device already carried the verified
  final DebugApk from the previous chunk, so no reinstall/clear was performed; data preserved.
- NO SOUND: `adb shell cmd audio set-volume 3 0` and `cmd audio adj-mute 3` before all
  playback/relaunch and at end; final `STREAM_MUSIC` `Muted: true`, volume 0
  (`baseline-dumpsys-audio.txt`, `post-dumpsys-audio.txt`). PC audio untouched.
- UI inspection used the MCP screen-state tool (`tools/mcp.ps1`) after `uiautomator dump`
  began returning stale/`could not get idle state`; both tools are read-only inspection.
- Scratch fixtures used only for Case 3/4/5: 220 generated MP3s in
  `/sdcard/Music/QA/QueueFw12c/qf12c-fixture` (own folder, removed afterwards).
  No YouTube download/network feature was used. Forbidden IDs were never used.

## Case details

### Case 1 — PASS

Evidence: `case1a-*`, `case1b-*`, `screenshots/case1a-*`, `screenshots/case1b-*`.

**1a Active queue `Sub Two` (`d33148b5-...`) — already-played row above current.**
Baseline: rows `[138 Long Test Chapter, 348 Beta One, 337 Beta Two]`, current index 2
(Beta Two, paused), header `3 / 3` (`case1a-queue-before`, `case1a-active-before.sql.txt`).
Row 0 menu showed enabled `Play next` (`case1a-row0-menu.xml`). Tapping it produced:
- UI order `Beta One`, `Beta Two` (current highlight, `2 / 3`), `Long Test Chapter`
  (`case1a-after-playnext.xml`, `case1a-after-playnext.png`).
- DB active queue rows `[348, 337, 138]`, `resume_index=1`, current count unchanged at 3
  (`case1a-after-playnext.sql.txt`, `case1a-after-playnext-playback-state.xml`).
- After force-stop + cold launch + opening Queue, UI and DB still `[Beta One, Beta Two,
  Long Test Chapter]` with `2 / 3` (`case1a-after-relaunch-queue.xml`,
  `case1a-after-relaunch.sql.txt`). Rest of order unchanged; no duplicate/lost row.

**1b Shown non-active saved queue.**
Opened saved `All songs` (`957d9665-...`; header `Not playing`, 53 songs, stored
`resume_index=10` = media 138 Long Test Chapter). Before order began `334,345,335,346,336,
348,337,349,338,339,138,...` (`case1b-allsongs-before.sql.txt`). Play next on row 0
(media 334, above resume) produced:
- UI reordered row 1 to Alpha Two with header still `All songs` / `Not playing`
  (`case1b-after-playnext.xml`, `case1b-after-playnext.png`).
- DB stored order `[345,335,346,336,348,337,349,338,339,138,334,364,371,...]`, i.e. old
  row 0 moved directly after the resume row; resume row 138 kept identity with
  `resume_index=9`; all other rows preserved (`case1b-after-playnext.sql.txt`).
- Active pref remained `active_named_queue_id=d331...` (Sub Two) and `Sub Two` rows stayed
  `[348,337,138]`; playback stayed not playing (`case1b-after-playnext-active.sql.txt`).
- After force-stop/relaunch, reopening saved `All songs` from the queue picker showed the
  same reordered rows and DB order (`case1b-after-relaunch.sql.txt`,
  `case1b-after-relaunch-allsongs.xml`, `screenshots/case1b-after-relaunch-allsongs.png`).

Also tested crisp unique-title saved queue `Beta Album` (`ab47...`, stored resume 1 =
Beta Two): before `[Beta One, Beta Two]` (`case1b-betaalbum-before.sql.txt`); Play next on
row 0 swapped UI and DB to `[Beta Two (resume index 0), Beta One]`, `resume_index=0`
(`case1b-betaalbum-after.xml`, `case1b-betaalbum-after.sql.txt`); DB persisted after
force-stop (`case1b-betaalbum-after-relaunch.sql.txt`).

### Case 2 — PASS

Evidence: `case1a-row0-menu.xml`, `case1b-row0-menu.xml`, `case1b-betaalbum-row0-menu.xml`,
`case2-song-menu-mcp.txt`, `case2-nowplaying-overflow*.txt`, `case2-menu-customization-song-mcp.txt`,
`screenshots/case2-*`.

- Active queue row menu (`screenshots/case1a-row0-menu.png`): `Play again`, `Pause after
  this song`, **`Play next`**, `Load next song and pause`, `Remove from queue`, `Add to
  playlist`, `Share`, `Delete from device`, `Details` — one Play next.
- Non-active shown queue row menu (`case1b-row0-menu.xml`, `case1b-betaalbum-row0-menu.xml`):
  `Play next`, `Remove from queue`, `Add to playlist`, `Share`, `Delete from device`,
  `Details` — one Play next.
- Song menu from Beta Album detail (`case2-song-menu-mcp.txt`): `Preview`, **`Play next`**,
  `Add to queue`, `Pause after this song`, `Load next song and pause`, `Add to playlist`,
  `Notes & bookmarks`, `Go to`, `File actions`, `Tag editor` — one Play next, no
  `Play after current song`.
- Now Playing overflow (`case2-nowplaying-overflow-mcp.txt`,
  `case2-nowplaying-overflow-scrolled-mcp.txt`): full 19-entry list checked, **0** `Play
  next` and 0 `Play after current song`/`Put after current track` duplicates.
- Settings > Appearance > Song menu customization (`case2-menu-customization-song-mcp.txt`,
  `screenshots/case2-menu-customization-song.png`): `Play`, **`Play next`**, `Add to
  queue`, `Pause after this song`, `Load next song and pause`, `Add to playlist`, `Go to`,
  `File actions`, `Tag editor`, `Calculate ReplayGain` — one Play next; legacy duplicate
  keys absent.

### Case 3 — PASS

Evidence: `case3-*`, `fixture-*`, `screenshots/case3-*`, `screenshots/fixture-*`.

- Generated own 220-track fixture (`tools/make_queue_fixtures.py`), each a 16 s 32 kbps MP3
  with a unique embedded 256 px cover (8-color rotation) and unique title/album
  `QA Queue Track 001..220` / `QA Queue Album 001..220`. A first 2 s batch was rejected by
  the app's existing 15 s minimum song-duration preference (library stayed 53); the 16 s
  files passed. Pushed to `/sdcard/Music/QA/QueueFw12c/qf12c-fixture`, MediaStore scan
  yielded 220 rows; app Albums header then showed `273 songs` (`fixture-library-home-mcp.txt`).
- Tapped Albums `Play all` -> active queue `All songs` `273` rows, current `6 / 273`
  (`case3-queue-top-mcp.txt`, `screenshots/case3-queue-top.png`).
- Scrolled progressively through the queue. Mid screenshot
  (`screenshots/case3-fixtures-visible.png`) shows rows `QA Queue Track 001`..`007` with
  distinct red/orange/yellow/green/teal/blue/purple covers, no blanks, alongside existing
  QA Format art. Continued 40 swipes (220 ms, 350 ms wait, 36.8 s total) + 5 more swipes to
  the bottom; bottom screenshot (`screenshots/case3-fixtures-bottom.png`) shows tracks
  217-220 with distinct covers; non-art tracks show the expected note placeholder.
- Memory: `TOTAL PSS` 220,941 KB start -> 238,233 KB mid -> 238,642 KB end (+17.7 MB,
  stable after rendering 200+ rows; `case3-meminfo-start.txt`, `-after2.txt`, `-end.txt`).
  Logcat: no `OutOfMemoryError`, `FATAL EXCEPTION`, or `ANR in` (`case3-scroll*-logcat.txt`).
  Covers decoded at row size; no blank-resolution deadlock observed.

### Case 4 — PASS

Evidence: `case4-*`, `screenshots/case4-*`.

- Baseline queue was the 273-row active `All songs`; `QA Queue Track 100` was at queue
  index 145 (id 1428; `case4-active-queue-order.txt`, `tools/map_queue.py`), shown after 15
  swipes with full rows (`case4-scroll-mid-mcp.txt`, `screenshots/case4-scroll-mid.png`).
- **Compact drag:** injected `input motionevent DOWN 42 388` on Track 100's Reorder handle
  then `MOVE 42 425`, waited 500 ms. MCP state showed one-line compact rows (title at
  `x=74`, pitch ~38 px = ~28.9 dp vs 98 px full rows; cover/artist/album/duration/menu
  absent). `screenshots/case4-mid-drag-test.png` captures the compact list (~25 rows
  visible) with Track 100 floating highlighted; `case4-mid-drag-test-mcp.txt`.
- **Edge auto-scroll + drop:** continued the same gesture with `MOVE` steps to `y=875`
  (inside the 64 dp bottom edge zone; unobstructed edge y≈887.6) and held. Over ~2.1 s the
  visible rows advanced from `QA Queue Track 097..108` to `210..220`; dragged Track 100
  followed at `y=819..851` (`case4-edge-hold-mcp.txt`, screenshots `case4-edge-hold-t0.png`,
  `-t06.png`, `-t14.png`). Released `UP 42 875`; rows expanded, drop reveal kept Track 100
  (green cover) fully visible above Locate/mini chrome
  (`screenshots/case4-after-drop.png`, `case4-after-drop-mcp.txt`). DB after drop: media
  1428 moved from order 145 to 272 (last), total 273 rows, 273 distinct media ids, min 0 /
  max 272 (`case4-after-drop-id.sql.txt`, `case4-after-drop-count.sql.txt`).
- **Commit once on drop:** a second held drag of `Sub One A` (media 430) queried DB while
  pointer was still down: order 262..272 unchanged `[1546,1547,1548,430,431,433,434,436,
  437,438,1428]` (`case4-once-mid-drag.sql.txt`, `case4-once-mid-drag.png`); after `UP`
  the DB showed the single reordered result `[1546,1547,1548,433,430,431,434,436,437,438,
  1428]`, still 273/273 distinct (`case4-once-after.sql.txt`, `case4-once-count.sql.txt`).
- **Persistence after relaunch:** force-stop/relaunch; disk DB immediately after stop and
  DB after reopening Queue retained `[...433,430,431,434,436,437,438,1428]` and
  `active_named_queue_id=957d...`; Queue header `All songs` `6 / 273`
  (`case4-after-relaunch-disk.sql.txt`, `case4-after-relaunch.sql.txt`,
  `case4-relaunch-queue-mcp.txt`, `screenshots/case4-relaunch-queue.png`).
- Known injected-drag limit was not hit on this AVD with `motionevent`; only the two
  necessary gestures above were performed (no repeated drag loop). Real-device touch feel is
  still a POCO visual check; emulator screenshots are supplied for that comparison.

### Case 5 — BLOCKED (spacing with mini player PASS)

Evidence: `case5-*`, `screenshots/case5-*`, `pixel` analysis via `tools/pixels.py`.

**5a Locate pill spacing with mini player (Aurora shell queue) — PASS.**
With active `All songs` scrolled so the current row was off-screen, MCP state
(`case5-rest-with-mini-mcp.txt`, `screenshots/case5-rest-with-mini.png`) gave:
- Locate pill clickable bounds `[396,827][519,890]` (48 dp touch target; visual pill pixels
  y=827..885 at x=450; right edge 519 leaves 21 px = 16 dp end margin).
- `mini_player_container` `[16,905][524,981]`, `sheet_view` top `897`,
  quick-search field `[16,999][524,1062]`, bottom nav `[0,1074][540,1200]`.
- Measured gaps: visual pill bottom 885/886 -> mini capsule top 905 = 19-20 px
  (~14.5-15.2 dp); pill slot bottom 890 -> mini container 905 = 15 px (11.4 dp); pill bottom
  -> chrome stack slot top 897 = ~11 px (~8.4 dp = intended 8 dp). Mini capsule bottom 981
  -> search top 999 = 18 px (13.7 dp); search bottom 1062 -> nav top 1074 = 12 px (9.1 dp).
  The Locate pill therefore sits on the same visual rhythm as the mini-player/search stack
  with no overlap (old defect was 24-32 dp above the stack).
- Tapping Locate/its `go_to_current_track` behavior was not exercised again; no overlap or
  clipping observed at rest.

**5b Without mini player — BLOCKED / not UI-reachable in the tested shell queue.**
In the Aurora shell destination, an active queue with a current row always renders the
mini player (`floatingChromeMargin.margin > 0`), and Locate is only shown for an active
queue with `position.current in playQueue.indices`; the `margin == 0` fallback branch in
`Modifier.floatingChromeStackOffset` (`stackHeightPx = accessoryHeight - gapPx`) could not be
reached from this UI without clearing the queue (which hides Locate). The dialog-hosted
`followShellChrome=false` path (`searchBottomPadding + 48dp + 8dp`) belongs to the classic
non-Aurora queue and was not switched to in this QA session. Source inspection only; POCO
visual check requested for a no-mini-player layout if reachable there.

**5c IME motion — BLOCKED (emulator limitation).**
- This AVD exposes a physical keyboard (`dumpsys input`: `AT Translated Set 2 keyboard`);
  Gboard initially showed only a floating hardware-keyboard toolbar. Setting
  `secure show_ime_with_hard_keyboard=1` and using Gboard's "Show on-screen keyboard" showed
  the full QWERTY **floating keyboard** (title `English (US) (QWERTY)`, bounds ~93..540 x
  430..817, later moved to bottom ~762..1128 by one position drag and Reset tap; no more
  drag attempts were made). It never became a docked IME window: `dumpsys input_method`
  reported `mImeWindowVis=3 mInputShown=true`, but the app window bounds stayed full-size and
  `EditText` `[16,999][524,1062]`, Locate `[446,842][501,874]`, mini player
  `[16,905][524,981]`, nav `[0,1074][540,1200]` never moved (`case5-ime-open-with-mini-3-mcp.txt`,
  `case5-gboard-drag-mcp.txt`, `case5-gboard-reset-mcp.txt`, `case5-inputmethod-open.txt`).
  Because Gboard was floating, no IME window insets reached the app (`imeBottom = 0`), so
  the frame-synchronised rise could not be observed.
- `screenshots/case5-rest-with-mini.png` shows the resting spacing; `case5-ime-open-with-mini-3.png`
  and `case5-gboard-drag.png` show the floating Gboard overlay. Restored
  `show_ime_with_hard_keyboard=0` afterwards (`post-show-ime-hard-keyboard.txt`).
- **POCO user visual check:** on the POCO, open Queue with a long active queue, scroll so
  Locate appears, tap "Search in queue" and confirm: (1) docked keyboard opens; (2) Locate
  pill, mini player and search pill rise/fall together in the same frame (no lag/overlap);
  (3) pill is 8 dp above the mini player when shown and 8 dp above the search pill when no
  mini player is shown; (4) Locate tap returns to current row.

## User visual checks requested on POCO

- Case 5 IME rise/fall and pill spacing with/without mini player (blocked on emulator as
  above).
- Case 4 compact-row feel, edge auto-scroll acceleration and drop reveal with real touch
  (`screenshots/case4-mid-drag-test.png`, `case4-edge-hold-t14.png`, `case4-after-drop.png`).
- Case 3 cover crispness/scroll smoothness at POCO resolution/density
  (`screenshots/case3-fixtures-visible.png`, `case3-fixtures-bottom.png`).

## Cleanup / state restoration

- Own fixture `/sdcard/Music/QA/QueueFw12c` removed; MediaStore rescanned; audio rows back
  to 58, 0 `QA Queue Track` rows; `/sdcard/Music/QA` shows only the pre-existing
  `Album Alpha, Album Beta, Formats, Long, MultiDisc` (`post-music-qa-ls.txt`,
  `post-mediastore-audio.txt`).
- App prefs and `playback_state.xml` restored byte-for-byte from baseline captures (SHA256
  `04cabf5b...69182` and `788042bb...c4f4` match reconstructed baseline bytes). Queue DB
  tables restored from captured baseline dumps: `NamedQueueEntity` all 11 baseline rows
  (e.g. Sub Two resume 2/95000, Beta Album resume 1, All songs resume 10), `Beta Album`
  items `[336,337]`, `Sub Two` items `[138,348,337]`, `All songs` items restored to its 53
  baseline rows (captured 16-row prefix matched title+ascending-id sort exactly; remaining
  37 rows reconstructed from the untouched Music queue ID set + MediaStore titles),
  `QueueEntity` `[138,348,337]`; totals `NamedQueueEntity=11`, `NamedQueueItemEntity=129`,
  `QueueEntity=3` (`post-restore-*.sql.txt`). Test playback's one HistoryEntity row for Beta
  Two (`time_played=1797396997761`) was removed; PlayEvent/PlayCount had no test-time rows.
- `files/extra_tags_index.json` contains no fixture IDs (`post-restore-extra-tags-index.txt`).
  App force-stopped; final `pidof com.ssilencce.debug` empty. Stream 3 remains muted at
  volume 0 (`post-dumpsys-audio.txt`). `show_ime_with_hard_keyboard` restored to 0.
- Data preserved (no clear/uninstall); test history/stat counters untouched except the one
  removed test history row above.
- Emulator stopped via `scripts/mcp-emulator.ps1 stop -KillEmulator`; `adb devices` empty and
  no emulator/qemu processes (`post-stop-adb-devices.txt`, `post-stop-processes.txt`).

## Evidence index (`runtime/verify/results/run12-fw12c/queue/`)

- Tools/scripts: `tools/qa.ps1` (adb/evidence helpers), `tools/mcp.ps1` (MCP screen state),
  `tools/make_queue_fixtures.py` (own 220 fixture generator), `tools/map_queue.py`,
  `tools/pixels.py`, `tools/restore_baseline.sql`, `tools/make_restore_sql.py`.
- Baseline/device: `evidence/baseline-*`, `post-*` (audio, package, MediaStore, restore
  checks, stop checks).
- Case 1: `evidence/case1a-*`, `case1b-*`, `screenshots/case1a-*`, `case1b-*`.
- Case 2: `evidence/case2-*`, `case1a-row0-menu.xml`, `case1b-*-menu.xml`,
  `screenshots/case2-*`.
- Case 3: `evidence/case3-*`, `fixture-*`, `screenshots/case3-*`, `fixture-*`.
- Case 4: `evidence/case4-*`, `screenshots/case4-*`.
- Case 5: `evidence/case5-*`, `tools/pixels.py` measurements, `screenshots/case5-*`.
