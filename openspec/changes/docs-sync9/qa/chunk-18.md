# QA chunk 18 — Library dialogs I

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-18\`.

## Cases

1. **Destructive confirm + info.** Song menu → Delete song (cancel, then confirm on a disposable
   file); Folder menu → Folder info. **Expected:** centered destructive modal with Cancel; cancel
   keeps the file; confirm deletes via the platform/SAF path; info modal shows path/counts/dates.
2. **Input modal.** Folder create/rename; enter empty, duplicate and valid names. **Expected:** field
   autofocuses above IME; inline validation; valid save writes and rescans; rename updates the detail
   title.
3. **Folder chooser.** Folder transfer (move/copy) → Choose destination; traverse via header back
   arrow from a subfolder to a storage root. **Expected:** Compose folder list in a sheet, back arrow
   hidden at root, title "Select storage"; last row above nav bar; picking returns to the transfer
   flow.
4. **Multi-check / song-list info.** Open a multi-check picker (e.g. tag-split fields or restore
   content) and Song list info; reach the 2-field cap. **Expected:** long lists in the shared sheet,
   checkboxes only for multi-select, 2-field cap disables unchecked rows; Done/Cancel semantics
   preserved.
5. **SAF prompt.** Trigger a SAF tree request from folder transfer/setup; cancel it, then retry.
   **Expected:** SAF dialog uses the shared confirm; cancel keeps the sheet open for retry and runs
   no callback; success dismisses and returns the tree URI.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-18-<n>`.
