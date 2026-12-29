# Risk QA 03 — Folder and library play-all

Fresh opencode session. Run only this chunk. No case has been run by the planning worker.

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
  and `... shell cmd audio adj-mute 3`. Verify `STREAM_MUSIC` muted/0. Verify playback only via
  `dumpsys media_session`/UI, never by listening.
- Evidence root:
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\runtime\verify\results\run9\risk-03\`.
- QA is evidence-only: no app/source/config/test edits, no Gradle builds, no history changes.
  Temporary scripts/dumps belong only in the evidence folder. No test configurations.
- If the same interaction fails three times, stop and report; do not loop.
- Judge **behavior/state only**. Do not fail this chunk for glyphs, blur, colours, spacing or the
  look of the modal/sheet.

Record the installed integrated run-9 build (APK SHA-256, package `com.ssilencce.debug`, version)
and the AVD/serial at start. Do not install another build.

## Preconditions

Choose two distinct play-all sources with known titles and counts:

- a **subfolder detail** (for example `QA7Rock`/`Rock` with at least four songs), and
- the **Songs** list (or an album/playlist with a different count).

Record the source title, song count and ordered title list for each. For a special mode, make two
of the folder/source songs favorites and record which ones; leave two non-favorites. Playback is
muted. Record `play_all_mode_songs`, `play_all_mode_folder_detail` and the current queue state
before starting.

If a source is too small to show an order difference, choose another source with at least four
songs. Do not edit the database or preferences by hand.

## Cases

### 1. Modal Off/Shuffle/Randomize actually apply to the source songs — PASS/FAIL

Use the subfolder detail source (four or more known songs).

1. Open the H3 play-all header's order circle → **Off** → **Play**. Open the queue screen and
   record the row order, count, source label and current song. Pause.
2. Return to the source; choose **Shuffle** → **Play**. Record the same fields.
3. Return; choose **Randomize** → **Play**. Record the mode state (header label/preference
   `play_all_mode_folder_detail=randomize`), the queue rows and two consecutive **Next** actions.

Expected:
- **Off:** queue count equals the source count; queue order equals the source order; first row is
  the source's first song; shuffle is Off.
- **Shuffle:** same set/count; shuffle state is Shuffle; the order differs from Off (if a small
  source happens to produce the same order, repeat once and record it); every row belongs to the
  source; no song is duplicated or lost.
- **Randomize:** state is Randomize; the queue still contains exactly the source songs; two Next
  actions stay inside that source and do not restart the source or switch to another queue.
- No case leaks songs from another folder/album/playlist.

Use the queue UI dump/title list and `dumpsys media_session` queue size; do not judge the icon.

### 2. More shuffle modes applies the chosen special mode to that source — PASS/FAIL

Use a **different** source from case 1 (for example Songs) so the per-screen state is independent.

1. Open the order circle → **More shuffle modes** → choose **Favorites first** (available on this
   API). Confirm the header selection and `play_all_mode_songs` is
   `special:FavoriteSongs`.
2. Press **Play** and open the queue.

Expected: the queue is a permutation of **all** Songs source songs (exact count, no duplicates or
lost songs), the special mode is persisted for the Songs screen, and shuffle is Off so the special
order is what plays. Because this mode is weighted, do not assert an exact order; assert the
source set, count, mode state and that the folder source from case 1 did **not** change. No other
queue is reordered.

### 3. Per-screen mode persists across restart — PASS/FAIL

1. Set Songs to a distinctive mode (for example **Randomize** or
   `special:RecentlyAdded`) and the subfolder detail to a different mode (for example **Off** or
   **Shuffle**). Record both preference keys and both header labels.
2. Force-stop the app, relaunch, and re-apply the silence commands.
3. Reopen Songs and the subfolder detail. Record the header labels and both preference keys;
   press **Play** on each and record the resulting state.

Expected: both screens keep their own saved mode after the restart (no reset to Off, no
cross-contamination), the two values remain different, and each Play applies its own saved mode
(queue state/order as in cases 1–2). The comparison is across **two screens**, not just one.

### 4. Now Playing shuffle chooser and ongoing playback are not regressed — PASS/FAIL

1. Start a queue from a play-all source and let it play. Open **Now Playing** and open the shuffle
   chooser (shuffle button or overflow → Shuffle mode).
2. Select **Shuffle**; wait and sample position/state. Select **Randomize**; press **Next** once.
   Select **Off**; press **Next** once. Return to the library source.

Expected: changing the mode does not stop, restart or rename the queue; the current song/position
continue normally when the mode is toggled (except for the explicit Next actions); Randomize's
Next stays in the active queue and Off's Next advances in queue order; the play-all header's saved
per-screen mode from case 3 is not changed by the Now Playing chooser. No crash/ANR. Do not judge
the icons or modal look.

## Result and handoff

Write `notes.md` under the evidence folder with build/serial/mute data, source/title lists,
preference values before/after, queue row evidence, a case table with PASS/FAIL and evidence
filenames, and any finding IDs `R9-R3-<case>`. A failure stops this chunk: report it, do not start
`risk-04`. Fixer → compile re-gate → failed-only retest.

Leave the AVD running and silent. Do not stop it before the final risk chunk.
