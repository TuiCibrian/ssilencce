# QA chunk 19 — Library dialogs II: playlist import/conflict/cover, Not played, SAF/web

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-19\`.

## Cases

1. **Import device playlist.** Open Playlists → Import; choose a device playlist; select songs.
   **Expected:** long Compose list in a sheet, song picker uses the shared choice modal, checked
   songs only; no crash; import result/actual name reported.
2. **Import conflict.** Import a playlist whose exact name already exists. **Expected:** centered
   choice modal with Keep both (default)/Replace existing/Rename imported; Cancel never mutates;
   each choice behaves per FEATURES (transactional, validated name).
3. **Playlist cover picker.** Create/edit playlist → Choose image / Use album cover / Remove cover.
   **Expected:** action list modal, album grid sheet, image picker; chosen cover persists; Remove
   returns to the mosaic/Favorites cover.
4. **Not Recently Played modal.** Open the smart-list threshold dialog; enter 0, 3651 and a valid
   value; use the history-interval reset. **Expected:** centered input/radio modal above IME, inline
   range error for invalid days, valid save updates list/subtitle, reset restores the interval.
5. **Delete songs + web search.** Multi-select songs → Delete (platform/SAF path) and open the web
   search engine picker. **Expected:** shared confirm/progress; no hard-coded English failure; web
   picker uses action rows without radio glyphs and opens the chosen engine.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-19-<n>`.
