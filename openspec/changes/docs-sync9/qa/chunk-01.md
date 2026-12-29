# QA chunk 01 — 10-minute smoke, feedback, empty/loading, accessibility

Fresh opencode session. Run only this chunk. QA is evidence-only: no source/config/test edits.

## Mandatory environment

- Target only `ssilencce-mcp`. Start/stop only through the isolated run-9 launcher
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` (invocation only, never edit it); start with `-no-audio` and the
  default GPU, no `-no-window`/swiftshader/angle. Never touch another AVD or PC audio.
- Before playback and after every relaunch:
  `adb -s <serial> shell cmd audio set-volume 3 0` and `adb -s <serial> shell cmd audio adj-mute 3`.
- Evidence root: `_integration9\runtime\verify\results\run9\chunk-01\`.

## Preconditions

App installed from the integrated run-9 build; library has songs, at least one album/artist/
playlist/folder; one disposable playlist or queue exists for Undo checks.

## Cases

1. **10-minute smoke.** Cold start → Home → Songs → Albums → Artists → Genres → Folders →
   Playlists → Queue → Search → Settings → Profile → Now Playing. Play/pause, next/previous,
   seek, open/close queue and lyrics. **Expected:** no crash/ANR, playback state advances, no
   silent audio command is issued (media stream stays 0/muted), navigation returns correctly.
2. **Feedback + Undo.** While a screen is visible trigger a normal result (e.g. rename a queue to
   an existing name → duplicate error; add/remove a song from a disposable playlist). On the
   remove flow choose **Undo**. **Expected:** one Aurora snackbar above the mini player/nav, no
   duplicate toast; Undo restores the exact removed row/state.
3. **Empty/loading states.** Search a nonsense query; open an empty playlist; open the queue with
   no queue; open Notes with no notes. **Expected:** shared tonal-icon empty state with title
   (and action where applicable), no plain text-only label; loading glyph appears on slow loads
   without layout jump.
4. **Accessible controls.** In the queue header, lyrics sheet, profile header and a dialog, inspect
   icon-only controls with uiautomator bounds/semantics. **Expected:** every icon-only control has
   a content description and a ≥48 dp hit box (visual circle may be 36/40 dp); Back/close and
   primary buttons are reachable without TalkBack traps.

## Result

Write `notes.md` with build, serial, mute commands after each relaunch, case table and evidence
names. FAIL IDs `R9-01-<n>`; stop the chunk and report before starting chunk 02.
