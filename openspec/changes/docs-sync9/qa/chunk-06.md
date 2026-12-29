# QA chunk 06 — Folders, subfolder levels, folder modes, folder play-all

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-06\`.

## Cases

1. **Folders root.** Open Folders (hierarchy on). Check the fixed header title (root folder name or
   "Folders"), ancestor breadcrumbs, H3 "N songs / Includes subfolders" row; scroll so the row
   passes under the header. **Expected:** title/breadcrumb stay readable; row fades/blurs instead of
   colliding; flat-view mode hides the row.
2. **Subfolder navigation.** Enter two subfolder levels, jump with the breadcrumb, hardware Back up
   one level, then to root and exit. **Expected:** each level has its own H3 row, remembered scroll,
   no go-above-root; quick search hides the play-all row.
3. **Folder modes persistence.** At a subfolder choose the play-order circle → **Shuffle**, Play;
   reopen and choose **More shuffle modes** → one special mode (e.g. Most played), Play; relaunch
   the app. **Expected:** direct mode was saved; special mode saves as `special:<mode>`, is checked
   and shows its glyph; after relaunch both screen-type choices persist; old Off/Shuffle/Randomize
   still parse.
4. **Folder play-all scope.** Play a subfolder folder-level row; inspect the active queue. **Expected:**
   the queue contains the folder and every subfolder below it, ghost/exclusion-filtered, in folder
   song order; playing a single song still plays only that level; no other queue is reordered.
5. **Last row.** Scroll to the final song/folder row and tap it. **Expected:** row clears the mini
   player/search/nav chrome and remains tappable.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-06-<n>`.
