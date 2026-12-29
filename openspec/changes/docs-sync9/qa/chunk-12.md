# QA chunk 12 — Now Playing Aurora/legacy, inline lyrics, fullscreen

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-12\`.

## Cases

1. **Aurora Now Playing.** Open a song, expand the player, use cover/transport/action row and the
   overflow. **Expected:** current song/queue title correct; play/pause/seek/next work; lyrics entry
   opens; no duplicate actions; cover binds immediately after a skip.
2. **Legacy style.** Switch to one non-Aurora style, open/close it, open the overflow. **Expected:**
   same song/actions; lyrics still reachable; no layout crash with the shared repeat/shuffle modals.
3. **Inline lyrics.** Open inline lyrics over the cover; scroll, tap a line to seek (synced), tap the
   expand control. **Expected:** active line centered/highlighted, tap seeks, expand opens
   fullscreen, close returns to the cover; 56 dp ghost row and first line clear of it.
4. **Fullscreen lyrics.** Expand, scroll to the bottom, use transport at the bottom, system Back.
   **Expected:** progress/transport reachable, last line scrolls above the bottom bar/chrome, Back
   returns to the player (not a separate lyrics destination); status-bar inset respected.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-12-<n>`.
