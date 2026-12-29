# QA chunk 17 — Settings dialogs II: backup/statistics/restore cancel/scrobble/EQ

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-17\`.

## Cases

1. **Backup options.** Settings → Backup → create backup; open the content picker. **Expected:**
   multi-select sheet lists the 16 restore types and the 4 optional extras with correct defaults
   (Lyrics translations on, Song videos off); navigation-bar padding; confirm proceeds.
2. **Backup share.** After a successful manual backup open the "Backup saved" sheet → Share.
   **Expected:** sheet uses the shared surface, shares a `application/zip` via FileProvider; Done/
   cancel leaves the archive intact; scheduled backups never auto-share.
3. **Scheduled backup + statistics sheets.** Open the scheduled-backup sheet and the statistics CSV
   sheet; change cadence/destination. **Expected:** sheets resize/pad correctly; values persist;
   invalid/empty SAF folder reports a clear error without crash.
4. **Restore picker + CANCEL.** Open Restore, select some content, start, then CANCEL/back before
   confirmation. **Expected:** no data imported, no partial write; the picker is the shared
   multi-check sheet; reopening shows the previous state.
5. **Scrobbling login + EQ profile picker.** Open a scrobbling service login sheet and the Equalizer
   profile/engine picker. **Expected:** login fields above IME; EQ pickers use the shared
   modal/sheet; selecting an engine/profile applies and closes; nested choice modal closes before
   the parent sheet.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-17-<n>`.
