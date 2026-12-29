# QA chunk 04 — Genres, Genre detail, Years, Year detail

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; start/stop via `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`,
default GPU); no other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-04\`.

## Cases

1. **Genres list.** Scroll to the last genre; quick-search; use the group-shuffle control. **Expected:**
   last row clears chrome; quick search above IME and Back restores the genre list; group shuffle
   opens the shared shuffle chooser.
2. **Genre detail.** Switch Songs/Albums/Artists/Album artists/Composers; choose a special play
   order and Play. **Expected:** subcategory rows derive from the same genre query; H3 header keeps
   the full genre count; chosen special order is saved; Composers hidden below API 30.
3. **Years list.** Scroll to the last year; quick-search; open a year. **Expected:** last row clears
   chrome; Back restores list state; Year detail opens.
4. **Year detail.** Scroll to the last song; open the play-order circle, choose **Randomize**, then
   Play; reopen the circle. **Expected:** Randomize persists for this screen type after reopen;
   Play starts the year source; last row tappable.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-04-<n>`.
