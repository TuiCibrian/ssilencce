# QA chunk 21 — Profile, Customize profile, recap/share, Ghost

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-21\`.

## Cases

1. **Profile screen.** Open from Home avatar, Settings card and drawer header; scroll to the last
   section and edit the header. **Expected:** all three entries open the same profile; floating
   Back/Edit/More row visible (Aurora), standard app bar with Edit when Aurora is off; last section
   clears chrome.
2. **Profile sections.** Reorder/hide sections in Customize profile, reopen profile; remove a
   favorite lyric and Undo; open Year in music. **Expected:** order/visibility persists; Undo
   re-adds the line; recap card opens the hub.
3. **Recap + share.** Open the recap hub/story to the last page; use Share page; use Share profile
   card. **Expected:** pages scroll, close/back works, PNG share/gallery path runs; full-screen
   surfaces do not show shell chrome; no crash.
4. **Edit sheet.** Open Edit, pick an avatar, edit name/bio, save; then test an invalid/oversized
   image. **Expected:** IME-safe sheet, photo failure reported separately and previous avatar kept;
   name/bio failure separate; save persists after relaunch.
5. **Ghost search + settings.** Open Ghost search from each entry point; set/remove a PIN; open Ghost
   settings. **Expected:** PIN modals use the shared modal, search/PIN above IME, Back order
   (IME → query → leave); master switch off/empty-folder states explained; no crash.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-21-<n>`.
