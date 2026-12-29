# QA chunk 24 — Lock screen, mini player, widget config, song info

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-24\`.

## Cases

1. **Lock screen player.** Enable, lock the device, open the player; use transport, repeat/shuffle
   modals, queue panel, lyrics. **Expected:** overlay appears per settings; same shared modals; queue
   title is the active queue; flick dismisses; no activity leak after unlock.
2. **Mini player.** Collapse Now Playing; tap/swipe the mini player; open the external-audio/preview
   mini player with a file from another app. **Expected:** cover/title/progress correct, swipe-to-skip/
   expand works, external player plays locally and restores main playback on close.
3. **Widget config.** Add/reconfigure the three widget types; change theme/transparency/content and
   open the config activity. **Expected:** Compose config opens, values persist, widget updates with
   playback, empty state compacts; no crash on reconfigure.
4. **Song info.** Open Song info from a song; scroll to the last row (codec/decoder). **Expected:**
   technical rows correct, missing metadata refreshes, unsupported decoder explanation shows only
   when applicable; last row clears chrome.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-24-<n>`.
