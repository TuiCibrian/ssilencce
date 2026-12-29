# QA chunk 20 — Player dialogs/sheets

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-20\`.

## Cases

1. **Repeat modal.** Tap repeat in Basic and Advanced; switch tabs, change rows/switches, Done.
   **Expected:** centered Aurora modal (not a sheet), Basic/Advanced sections scroll inside, changes
   apply immediately, modal stays open until Done; player icon matches.
2. **Shuffle modal.** Open shuffle; choose Off/Shuffle/Randomize; open More shuffle modes. **Expected:**
   centered floating modal with radio rows and More row; special sheet reorders only the active
   queue in place; selected state/close correct.
3. **Seek input.** Open Seek to…; enter `mm:ss`, out-of-range and invalid text. **Expected:** shared
   input modal above IME; valid seeks/clamps, invalid shows inline error; player position updates.
4. **Background color sheet.** Open Background color; use swatch, eyedropper, hue/sat field and hex;
   Apply then Restore default. **Expected:** Aurora sheet with live preview; per-song color persists
   after skip/reopen; default removes the row.
5. **Sleep timer picker.** Open Sleep timer; set a duration/end time and a song count; view history.
   **Expected:** shared picker/sheet; values apply, last five time choices appear, clear works; no
   playback start/stop beyond the timer contract.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-20-<n>`.
