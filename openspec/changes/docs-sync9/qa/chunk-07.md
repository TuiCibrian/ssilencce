# QA chunk 07 — Global search and Back origins

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-07\`.

## Cases

1. **Search from Songs.** Open Songs, scroll to a non-zero position, open Search (toolbar/ribbon),
   type a query, press Back once (IME), Back again (query), Back again. **Expected:** keyboard
   hides first, query clears second, then Songs returns with the same scroll and tab; toolbar arrow
   closes directly to Songs.
2. **Search from Albums.** Repeat from Albums with a different query. **Expected:** origin is Albums,
   not Home; grid/list mode and scroll survive.
3. **Search from Folders subfolder.** Enter a subfolder, open Search, search, Back ×3. **Expected:**
   returns to the same subfolder level with breadcrumb/path and scroll; not the Folders root.
4. **Search from Settings.** Open Settings, scroll, open Search, query a preference, Back ×3.
   **Expected:** returns to the Settings position; the transient search does not force a query-clear
   step beyond the defined behavior; no IME remains after dismissal.
5. **Entry points + result list.** Open Search from Home, ribbon, drawer, list toolbar and
   hold-to-search; type while results load; scroll results to the last row with IME open. **Expected:**
   all entry points push on top of their origin; results scroll above the keyboard; grouped results
   and chips render; no origin is silently replaced with Home.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-07-<n>`.
