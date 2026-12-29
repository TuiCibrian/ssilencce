# QA chunk 08 — Four IME search entries

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-08\`.

## Cases

1. **Top-bar global search.** Open Search, focus the field with the IME visible, type. **Expected:**
   field and result list stay above the keyboard; toolbar arrow/Back closes in the documented order
   and returns to the origin.
2. **Library bottom search pill.** On Songs, focus the bottom pill. **Expected:** pill sits at
   `max(navigation, IME) + 8 dp`, stays visible above the keyboard, list adds IME scroll room, no
   reflow of the background; Back hides IME then clears the query.
3. **Detail quick search.** On Album detail, focus quick search. **Expected:** field above IME, list
   above IME and the pill, Back clears query and keeps the album detail; clearing restores all rows.
4. **Queue search.** Open Queue, focus search. **Expected:** pill above IME; list above IME/pill;
   Back hides IME → clears `queueQuery` → closes queue on the next Back; filtering preserves
   original indices for playback/edit actions.

## Result

Record the exact keyboard/field/list bounds in `notes.md` plus screenshots. FAIL IDs
`R9-08-<n>`.
