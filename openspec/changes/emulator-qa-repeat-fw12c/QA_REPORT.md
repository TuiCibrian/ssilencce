# RUN12 fw12c QA chunk 3 (repeat) — fresh resume `emulator-qa-repeat-fw12c`

QA-only fresh session restarting the interrupted repeat chunk. No source fixes or source edits.
All fresh evidence is under `runtime/verify/results/run12-fw12c/repeat-resume-20261216/`
(`evidence/`, `screenshots/`, `tools/`, `fixture/`); old `repeat/` evidence was kept intact.

## Verdict

| Case | Status | Short result |
|---|---|---|
| 1. Count badge centered on cover corner, unclipped | **PASS** (screenshot + zoom saved; **USER CHECKS ON POCO**) | Badge bounds center matches each cover top-right corner within 0.5 px (pixel ring fit within ~1 px); ring 72/72 angular coverage, extends ~19-20 px above cover top and ~22 px right of cover; draws above the current-row separator unclipped; labels `3`, `9+` (count 12), `2`. Observation for POCO visual check: the 30 dp ring slightly overlaps the leading title glyph because the badge extends ~8 px into the title column. |
| 2. Long-press count modal on queue and Now Playing: stepper, quick counts, exact confirm, Remove all | **PASS** | Queue row modal: stepper 0→1→2→1; quick chips 1/2/3/5/10 each set the value; exact 12 confirmed and persisted (`1779:12`); row3 set to 2 (`1780:2`); row4 quick 5 + Remove all → 0 → confirmed absent; Cancel discarded an edit (kept 12). Now Playing chip modal and overflow Play again long-press modal: exact 12 confirmed (`1778:12`), then Remove all → 0 → confirmed removed and chip disappeared. |
| 3. Next via UI and media key preserves count, moves on | **PASS** | UI Next from paused QA Repeat One (count 3) → paused QA Repeat Two, prefix counts unchanged `{1778:3,1779:12,1780:2}`. Media key `KEYCODE_MEDIA_NEXT` (87) while playing QA Repeat Two → playing QA Repeat Three, counts still `{1778:3,1779:12,1780:2}`; paused at 1422 ms item 2. |
| 4. Natural song end consumes one repeat | **PASS** | QA Repeat Three count 2 playing: first natural end → same item restarted/playing, count 2→1; second natural end → same item restarted/playing, count 1→0 (entry removed). After exhaustion normal progression resumed (QA Repeat Four then saved-queue chain jump to Long Album per baseline `repeat_queue_end=jump_to_next_queue`). |
| 5. Previous, seek and explicit stop do not consume pending count | **PASS** | QA Repeat Two count 12 paused at 1410 ms: UI Previous → QA Repeat One pos 0 paused, counts unchanged `{1779:12,1778:3}`; back to QA Repeat Two pos 0 paused, seek-bar tap → position 9417 ms, count unchanged; overflow "Pause after this song" request → Play → natural end paused at 16073 ms still QA Repeat Two, count still 12 (no consume/replay/advance). |

No `FATAL EXCEPTION`, `ANR in`, or `AndroidRuntime` crash for `com.ssilencce.debug` was found in
logcat during the run (`evidence/qa-logcat-crash-check.txt`). No source fixes, downloads, or
forbidden video IDs were used.

## Session restart and exact pre-QA baseline restoration

- New session started the emulator fresh via `scripts/mcp-emulator.ps1 start` (default GPU,
  `-no-audio`); stream 3 volume 0 + mute was applied immediately and before every playback/relaunch.
- Pre-restore contaminated state captured (`prerestore-*`): DB counts `HistoryEntity=60` (baseline
  56), `PlayEventEntity=228` (220), `QueueEntity=4` (3), `NamedQueueEntity=12` (11, stale
  `QA Repeat Album` id `7ee13910-...`), `NamedQueueItemEntity=133` (129), `PlayCountEntity=56`
  (52); prefs `play_again_repeats` had stale counts `11/5/3` and `active_named_queue_id` pointed
  at the stale queue; playback state was 456 bytes (`last_index=1`, `position_in_track=16074`);
  extra-tags index was 3147 bytes; stale fixture files `/sdcard/Music/QA/RepeatFw12c/*.mp3`
  (MediaStore 1773-1776) and `.thumbnails/1773.jpg`; widget `playback_state_v1.json` contained
  stale QA Repeat Two title/art.
- Restored from `repeat/evidence/baseline-*`: `databases/music_database.db` + `-wal` + `-shm`,
  `shared_prefs/com.ssilencce.debug_preferences.xml`, `shared_prefs/playback_state.xml`,
  `files/extra_tags_index.json`. Removed stale fixture dir/thumbnail, rescanned, removed the
  fixture-derived Glance widget cache.
- Pre-QA proof (`restoration-verification.txt`, `restored-full-dump.sql`,
  `restored-db-state.txt`, `restoration-hashes-final.txt`): all six files SHA256 match baseline
  bytes; full logical dump equals `baseline-full-dump.sql` (`True`, 62155 chars) before the final
  raw byte re-push; table counts verified (`HistoryEntity=56`, `PlayEventEntity=220`,
  `QueueEntity=3`, `NamedQueueEntity=11`, `NamedQueueItemEntity=129`, `PlayCountEntity=52`,
  `SongEntity=4`, etc.); `QueueEntity` rows `138|0, 348|1, 337|2`; `Sub Two` items
  `138|0, 348|1, 337|2`; `Beta Album` items `336|0, 337|1`; prefs
  `active_named_queue_id=d33148b5-...` and `play_again_repeats={}`; playback state
  `last_index=2, position_in_track=95000, was_playing=false`; MediaStore audio rows equal
  baseline (`58 rows`); no fixture rows; app not running.
- Scope note: `files/datastore/playback_state_v1.json` and the layout-only
  `appWidgetLayout-*` files are derived Glance caches and were not among the captured
  `baseline-*` files; `playback_state_v1.json` held old fixture text and was removed rather than
  restored. All captured baseline artifacts (DB/WAL/SHM or full logical dump, prefs, playback
  state, index, MediaStore fixtures) were restored and verified exactly.

## APK and environment

- Supplied manifest `C:/Users/geode/Documents/Repos/ssilencce-orchestra/qa-artifacts/fw12c/apks.json`
  Tree `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`.
- DebugApk `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration12\app\build\outputs\apk\github\debug\ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`
  local SHA256 and installed device `base.apk` SHA256 both
  `36787bd4afef303557a33351c1465787e757ab7ee4f67bf3fcc93488c18cde8a` (MATCH; installed package
  unchanged, data preserved; no reinstall/clear; `evidence/apk-verification.txt`).
- Only `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36 x86_64, 540x1200 @ 210 dpi,
  launched with default GPU and `-no-audio`; stopped with `scripts/mcp-emulator.ps1 stop
  -KillEmulator`; final `adb devices` empty (`evidence/post-stop-adb-devices.txt`). No physical
  device, main repo, or user Music folder was accessed.
- NO SOUND: stream 3 volume 0 + muted before every playback/relaunch; final `STREAM_MUSIC`
  `Muted: true`, `streamVolume:0`. PC audio untouched.
- Own removable 4-track fixture (16 s MP3s, generated with `tools/make_repeat_fixtures.py`,
  MediaStore 1778-1781) pushed to `/sdcard/Music/QA/RepeatResumeFw12c`; removed and rescanned
  after QA.

## Case details and evidence

### Case 1 — PASS (centered/unclipped; USER CHECKS ON POCO)

Evidence: `screenshots/case1-queue-badges.png`, `screenshots/case1-queue-badges-zoom.png`,
`evidence/case1-badge-measurement.txt`, `evidence/case1-queue-badges-mcp.txt`,
`evidence/case1-queue-badges-state-summary.txt`.

- Screenshot at 540x1200 with current row QA Repeat One count 3, QA Repeat Two count 12 (`9+`),
  QA Repeat Three count 2.
- Covers/top-right corners (px): current row1 `x=82..141, y=253..312` corner `(142,253)`;
  row2 `x=74..133, y=355..414` corner `(134,355)`; row3 `x=74..133, y=453..512` corner
  `(134,453)`.
- Accessibility badge bounds centers: row1 `[123,233][162,272]` → `(142.5,252.5)`; row2
  `[115,336][154,374]` → `(134.5,355.0)`; row3 `[115,434][154,472]` → `(134.5,453.0)`.
- Pixel ring fit (`analyze_badge_fresh.py`): row1 center `(142.0,251.9)` offset `(+0.0,-1.1)`
  ring bbox y `233..274`; row2 `(133.8,354.1)` offset `(-0.2,-0.9)` ring bbox y `336..373`;
  row3 `(133.8,452.1)` offset `(-0.2,-0.9)`; angular coverage **72/72** for all three (no missing
  arc), ring extends above cover top and right of cover; current-row ring top y=233 sits above
  the row separator/border and is not clipped.
- Observation for POCO visual check: the ring extends into the title column (`x≈146..154` for
  normal rows, `154..162` for the current row) and the zoom crop shows it slightly overlapping
  the leading title glyph (`Q`); criterion centering/unclipped passes, visual polish reserved
  for the user's POCO check.

### Case 2 — PASS

Evidence: `case2-queue-modal-open-mcp.txt`, `case2-queue-modal-stepper-quick.txt`,
`case2-queue-modal-plus2-mcp.txt`, `case2-queue-modal-minus1-mcp.txt`,
`case2-queue-modal-exact12-mcp.txt`, `case2-queue-after-confirm12-*`,
`case2-queue-row3-*`, `case2-queue-row4-*`, `case2-queue-row2-modal-reopen12-mcp.txt`,
`case2-queue-after-row2-cancel-summary.txt`, `case2-np-chip-modal-stepper-quick.txt`,
`case2-np-chip-modal-reopen-initial3-mcp.txt`, `case2-np-after-confirm12-*`,
`case2-np-overflow-modal-open-mcp.txt`, `case2-np-overflow-modal-removeall-zero-mcp.txt`,
`case2-np-after-overflow-removeall-*`, screenshots `case2-*`.

- Queue row QA Repeat Two long-press Play again: modal title `Play again`, target `QA Repeat Two`,
  initial `0 scheduled plays`; `+1`→1, `+1`→2, `−1`→1; quick chips 1→1, 2→2, 3→3, 5→5, 10→10;
  two `+` → 12; Confirm → `play_again_repeats={"e5249e4a-...":{"1779":12}}`, queue badge
  semantics `Plays 12 more times` / `9+`.
- Row QA Repeat Three: modal initial 0, quick 2, Confirm → `"1780":2`.
- Row QA Repeat Four: modal initial 0, quick 5, Remove all → `0 scheduled plays`, Confirm → no
  `1781` entry in pref.
- Row QA Repeat Two reopened: modal initial `12 scheduled plays`; quick 1 → `1 scheduled plays`;
  Cancel → pref still `"1779":12`.
- Now Playing: QA Repeat One with count 3; chip `Plays 3 more times`; long-press chip opens modal
  target QA Repeat One (clean reopen evidence shows initial `3 scheduled plays`); stepper/quick
  sequence recorded 10→11→10→5→10→12, Confirm → `"1778":12`; chip showed `Plays 12 more times`.
  Action-row More → Play again long-press → modal initial `12 scheduled plays`; Remove all →
  `0 scheduled plays`; Confirm → `"1778"` removed, chip gone.
- Interruption note: the AVD MCP server hit its 100-session cap mid-Case-2 because the inherited
  helper created a session per call. Only the MCP server service was restarted (not the
  emulator); the new helper reuses one session per process; clean chip modal evidence was
  recaptured (`case2-np-chip-modal-reopen-initial3-mcp.txt`).

### Case 3 — PASS

Evidence: `case3-ui-before-next-*`, `case3-ui-after-next-*`, `case3-media-before-next-*`,
`case3-media-after-next-*`, `case3-media-after-next-paused-*`, `case3-*-mcp.txt`,
`screenshots/case3-*`.

- Before UI Next: `state=PAUSED position=1130`, active item 0, metadata
  `QA Repeat One, QA Repeat Artist, QA Repeat Album`, counts
  `{"1779":12,"1780":2,"1778":3}`.
- Tap UI Next: `state=PAUSED position=0 activeItemId=1`, metadata `QA Repeat Two...`, counts
  unchanged `{"1779":12,"1780":2,"1778":3}`.
- Play (PLAYING QA Repeat Two, position 0→462), send media key 87: `state=PLAYING position=0
  activeItemId=2`, metadata `QA Repeat Three...`, counts still unchanged
  `{"1779":12,"1780":2,"1778":3}`; pause → `PAUSED position=1422 activeItemId=2`.

### Case 4 — PASS

Evidence: `case4-natural-end-start-*`, `case4-natural-end-1-*`, `case4-natural-end-2-*`,
`case4-natural-end-3-*`, `case4-db-after-natural-ends.txt`, `screenshots/case4-*`.

- QA Repeat Three (count 2) started from pause at 1431 ms; counts before
  `{"1779":12,"1780":2,"1778":3}`.
- After first natural end (16.065 s track): still `PLAYING`, metadata `QA Repeat Three...`, same
  item restarted (position restarted; media session pos 2989 / state pos 421), pref
  `{"1779":12,"1780":1,"1778":3}` (exactly one repeat consumed).
- After second natural end: count 1→0 (`1780` removed, pref `{"1779":12,"1778":3}`), same item
  restarted/playing; after the counter was exhausted the player then progressed normally
  (`QA Repeat Four`, logcat 16:25:32) and at queue end jumped to the next saved queue
  `Long Album` / `qa-long-0001` at its stored resume position (`Long Test Chapter`,
  `628297 ms`; baseline `repeat_queue_end=jump_to_next_queue`).

### Case 5 — PASS

Evidence: `case5-before-previous-*`, `case5-after-previous-*`, `case5-before-seek-*`,
`case5-after-seek-*`, `case5-overflow-pause-menu-mcp.txt`, `case5-after-request-stop-*`,
`case5-explicit-stop-at-end-*`, `screenshots/case5-*`.

- Previous: QA Repeat Two count 12 paused at 1410 ms (`{"1779":12,"1778":3}`); UI Previous →
  `PAUSED position=0 activeItemId=0` metadata `QA Repeat One...`, counts unchanged
  `{"1779":12,"1778":3}`.
- Seek: after Next back to QA Repeat Two paused pos 0, tap seek bar `(300,955)` → `PAUSED`
  position `9417 ms`, metadata `QA Repeat Two...`, counts unchanged `{"1779":12,"1778":3}`.
- Explicit stop: overflow `Pause after this song` → snapshot `PAUSED position=9417` count
  unchanged; press Play → after natural end `PAUSED position=16073 activeItemId=1`, metadata
  `QA Repeat Two...`, counts still `{"1779":12,"1778":3}` (no repeat consumed, no replay, no
  advance).

## Post-QA cleanup and exact restoration

- App force-stopped; own fixtures `/sdcard/Music/QA/RepeatResumeFw12c` removed, thumbnail
  `.thumbnails/1778.jpg` removed, both removed paths rescanned; fixture-derived widget cache
  removed.
- Baseline files restored again (`restore-log-postqa-pass1/2.txt`); `postqa-full-dump-equal=True`
  against `baseline-full-dump.sql` (62155 chars, verified before final raw re-push);
  `postqa-mediastore-equal=True` (58 rows, no `QA Repeat` rows); all six restored device files
  SHA256 match baseline bytes after final raw re-push (`postqa-restoration-verification.txt`);
  app pid empty; stream 3 `Muted: true`, `streamVolume:0`.
- Emulator stopped via `scripts/mcp-emulator.ps1 stop -KillEmulator`; `adb devices` empty
  (`post-stop-adb-devices.txt`); only transient `emulator -kill ... -sleep 20` helper processes
  briefly remained after the kill command.

## Limitations / caveats

- Only `ssilencce-mcp` emulator was available; POCO visual checks (especially Case 1 badge/title
  overlap and look) remain for the user.
- Crossfade is off in the restored baseline prefs; the manual crossfade-skip consume path was not
  exercised (normal UI Next and media-key Next were).
- Explicit stop was exercised via "Pause after this song"; other explicit-stop sources listed in
  the feature doc (sleep timer, stop position, load-next-and-pause, Cast) were not separately
  retested in this five-case chunk.
- Widget `playback_state_v1.json` is a derived Glance cache not present in the baseline capture;
  it was removed to eliminate stale fixture text.
- MCP session limit interruption happened mid-Case-2 (helper per-call sessions); MCP server was
  restarted without relaunching the emulator and clean evidence was recaptured.

## Evidence index (`runtime/verify/results/run12-fw12c/repeat-resume-20261216/`)

- Tools: `tools/qa.ps1`, `tools/qa-repeat.ps1`, `tools/mcp.ps1` (session reuse),
  `tools/restore-baseline.ps1`, `tools/make_repeat_fixtures.py`,
  `tools/analyze_badge_fresh.py`.
- Setup/APK/restoration: `evidence/apk-verification.txt`, `evidence/fixture-*`,
  `evidence/prerestore-*`, `evidence/restore-log*.txt`, `evidence/restoration-*.txt`,
  `evidence/restored-*`, `evidence/qa-setup-*`.
- Case 1: `evidence/case1-*`, `screenshots/case1-queue-badges*.png`.
- Case 2: `evidence/case2-*`, `screenshots/case2-*`.
- Case 3: `evidence/case3-*`, `screenshots/case3-*`.
- Case 4: `evidence/case4-*`, `screenshots/case4-*`.
- Case 5: `evidence/case5-*`, `screenshots/case5-*`.
- Final/cleanup: `evidence/qa-final-state-*`, `evidence/qa-logcat-crash-check.txt`,
  `evidence/postqa-*`, `evidence/post-stop-*`.

**USER CHECKS ON POCO:** review `screenshots/case1-queue-badges.png` and
`screenshots/case1-queue-badges-zoom.png` for the centered/unclipped ring (and whether the slight
overlap with the first title glyph is acceptable).
