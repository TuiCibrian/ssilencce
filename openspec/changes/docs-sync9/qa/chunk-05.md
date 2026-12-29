# QA chunk 05 — Playlists, Playlist detail, create/edit/delete

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-05\`.

## Cases

1. **Playlists tab.** Scroll through the shortcut header and user playlists; quick-search; open the
   New playlist row. **Expected:** header rows full width, last row clears chrome, quick search
   above IME/Back preserved, shared centered create form opens.
2. **Create/edit playlist.** Create a disposable playlist with name/description and a cover action;
   reopen it and edit the name/description. **Expected:** IME Next/Done keeps fields above keyboard;
   inline name error on empty/duplicate; cover action list uses the shared modal; save persists.
3. **Playlist detail.** Add songs, reorder by drag, filter with quick search, open the H3 play-all
   header and Play. **Expected:** filtered rows never persist; full order saved on pause; last row
   clears chrome; play starts the playlist queue.
4. **Delete playlist (CANCEL then confirm).** Open playlist menu → Delete; first **Cancel**, then
   repeat and **Delete**. **Expected:** Cancel performs no mutation and keeps the playlist; Delete
   shows the destructive centered confirm, removes it, and the list/empty state updates. Record any
   feedback and confirm no crash.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-05-<n>`.
