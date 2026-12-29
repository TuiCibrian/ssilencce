# Risk QA 05 — Search Back and IME

Fresh opencode session. Run only this chunk. No case has been run by the planning worker.
This is the **final** risk chunk.

## Mandatory environment

- Target only the `ssilencce-mcp` AVD; one QA session at a time. Confirm no other QA session owns
  the AVD; if it is busy, stop and report.
- Start/stop only through
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1 start`
  / `stop -KillEmulator` (invocation only). Require `-no-audio` and the default GPU, no
  `-no-window`/swiftshader/angle. Never edit the launcher. Reuse a running `ssilencce-mcp` after
  the identity check.
- Never touch another AVD, the physical POCO, or PC audio.
- Before playback and after every app/emulator relaunch:
  `C:\Users\geode\AppData\Local\Android\Sdk\platform-tools\adb.exe -s <serial> shell cmd audio set-volume 3 0`
  and `... shell cmd audio adj-mute 3`. Verify `STREAM_MUSIC` muted/0; verify playback only via
  `dumpsys media_session`/UI, never by listening.
- Evidence root:
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\runtime\verify\results\run9\risk-05\`.
- QA is evidence-only: no app/source/config/test edits, no Gradle builds, no history changes.
  No test configurations.
- If the same interaction fails three times, stop and report; do not loop.
- Judge behavior/state only. Do not run a general screen-bottom, accessibility or dialog-look sweep.

Record the installed integrated run-9 build (APK SHA-256, package `com.ssilencce.debug`, version)
and the AVD/serial at start. Do not install another build.

## Preconditions

- Songs and Albums lists have several rows so a scroll position can be recorded.
- Folders has a subfolder (for example `QA7Rock`/`Rock`) with rows.
- Settings has enough rows to scroll; a queue is active and playing (muted) for case 5.
- Record a fixed reference element and the first visible row/scroll position for each origin before
  opening search. Use `uiautomator dump` bounds and screenshots; `dumpsys input_method`/window
  bounds for the IME.

For every case, fold in the IME assertions:

- focusing the field is the **only** thing that lifts; the field stays fully above the IME and is
  not clipped;
- the background header/title and surrounding content keep their bounds (no push/clip/negative
  offset) while the keyboard is open;
- Back first hides the IME and keeps the query; the next Back clears the query; the origin screen
  and its scroll/state are preserved. A third Back may leave the origin only after the query is
  clear.

## Cases

### 1. Songs origin — PASS/FAIL

1. Open **Songs**; scroll to a known row and record the first visible title/offset. Tap the bottom
   search pill, type a query that filters the list, and capture the IME/field/header bounds.
2. Press Back once; capture state. Press Back again; capture. Press Back a third time only after
   the query is clear.

Expected: keyboard lifts the search field only and keeps it visible above the IME; the fixed Songs
header and list are not pushed/clipped; Back #1 hides the keyboard, query intact; Back #2 clears the
query and restores the unfiltered Songs list at the preserved scroll position; Back #3 leaves
Songs only after the query is clear. The origin is Songs, not Home or another tab.

### 2. Albums origin — PASS/FAIL

Repeat case 1 on **Albums** with an album-name query. Record the first visible album/offset and the
header bounds.

Expected: same IME behavior; Back #1 hides the IME, Back #2 clears the filter and restores the
Albums list/scroll, and the screen remains Albums. No navigation to album detail or Home. The
background is not clipped or pushed.

### 3. Folders subfolder origin — PASS/FAIL

1. Open **Folders**, enter a subfolder, and record the folder name, breadcrumb and first visible
   row/offset.
2. Use the subfolder's quick search, type a query, and capture the IME/field/header/breadcrumb
   bounds.
3. Back out of search as in case 1.

Expected: the keyboard only lifts the field; the fixed folder header/breadcrumb and list are not
clipped; Back #1 hides the IME, Back #2 clears the query; the screen is still the **same
subfolder** with the same breadcrumb and scroll, not the Folders root and not Home.

### 4. Settings origin — PASS/FAIL

1. Open **Settings**, scroll to a known row (for example Advanced/Backup), and record the first
   visible setting and the header bounds.
2. Open **Search settings**, type a query, and capture the dialog field, IME and background
   Settings bounds.
3. Press Back once.

Expected: the search dialog is the only surface lifted above the keyboard; its field stays visible
and unclipped; the background Settings header/content keep their bounds (no push/clip). Back
dismisses the search dialog and returns to Settings at the same scroll position; the query is not
applied to Settings and no setting is changed. Do not judge the sheet look.

### 5. Queue search entry — PASS/FAIL

1. With an active queue playing (muted), open **Queue** and record the current song, position,
   queue title and first visible row/offset.
2. Tap **Search in queue**, type a query, and capture the IME/field/mini-player/header bounds.
3. Press Back once; capture. Press Back again; capture.

Expected: the IME lifts only the queue search field and keeps it visible above the keyboard; the
queue header and mini player/background are not clipped or pushed. Back #1 hides the IME with the
query intact; Back #2 clears the query and restores the full queue at the preserved scroll. The
queue remains open, the current song/position and playback state are unchanged, and no navigation
to Home/Now Playing or playback stop occurs.

## Result and handoff

Write `notes.md` under the evidence folder with build/serial/mute data, origin/scroll/bounds
before and after, IME/field evidence, a case table with PASS/FAIL and evidence filenames, and any
finding IDs `R9-R5-<case>`. A failure stops this chunk: report it and leave the AVD running for the
failed-only retest.

If all five cases PASS and the coordinator confirms no earlier risk finding is still open, this is
the final risk chunk: stop the AVD with
`powershell -NoProfile -ExecutionPolicy Bypass -File C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1 stop -KillEmulator`
and record the stop output. Do not stop it on a failure. Do not edit `QA_STATE.md`; the
coordinator records the final verdict.
