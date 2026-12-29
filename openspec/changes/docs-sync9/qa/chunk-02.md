# QA chunk 02 — Home, Songs, Albums list, Most played detail list

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; start/stop via the isolated run-9 copy `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` (invocation only,
`-no-audio`, default GPU); never another AVD or PC audio. Mute media before playback and after
every relaunch (`cmd audio set-volume 3 0`; `cmd audio adj-mute 3`). Evidence:
`_integration9\runtime\verify\results\run9\chunk-02\`.

## Cases

1. **Home.** Scroll to the last row, then to the floating header. **Expected:** last row (and its
   action) scrolls fully above mini player + bottom search + navigation; header/avatar and search
   remain usable; greeting/tiles/rails bind.
2. **Songs.** Use the bottom search pill to filter; clear it; open the play-order circle and pick
   **Off**, then Play. Scroll to the last row. **Expected:** play-all header shows count/source,
   chosen order saved, Play starts the Songs source; keyboard raises the list and the pill, Back
   hides keyboard → clears query → keeps the Songs origin; last row clears floating chrome.
3. **Albums list.** Scroll to the last album and open its row menu, then Album detail via tap.
   **Expected:** all rows/menus reachable above chrome; play-all header present; navigation to
   detail works and Back restores the list scroll.
4. **Most played detail list.** Open Home → Most played (or the equivalent detail list). Scroll to
   the last row; open quick search there, type, then Back. **Expected:** shared H3 header, list
   bottom clears chrome, quick search field above IME, Back clears/keeps the detail origin (not
   Home).

## Result

`notes.md` with case table, screenshots/dumps, build/serial and mute commands. FAIL IDs
`R9-02-<n>`.
