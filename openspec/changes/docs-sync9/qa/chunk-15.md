# QA chunk 15 — Settings root/search, accent, customizer, clear statistics

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-15\`.

## Cases

1. **Settings root.** Scroll to the last preference row and tap it; open Settings search; open the
   profile card. **Expected:** last row clears the chrome, search sheet IME-safe, profile card opens
   the profile; no clipped group headers.
2. **Accent + Customize UI.** Set a bright accent and a dark accent; check Aurora controls, then
   Default; open Customize UI and change stops/radius/cover shape/text scale. **Expected:** accent
   tints interactive controls but not surfaces; Default restores monochrome white; customizer
   applies live and Reset restores the saved default; no recreate loop.
3. **Clear statistics CANCEL.** Profile → Customize profile → Clear statistics; press Cancel.
   **Expected:** no play counts/events/history are deleted; confirmation is a centered destructive
   modal; profile data unchanged after reopening.
4. **Clear statistics confirm.** Repeat and confirm. **Expected:** play counts, play events and
   history are deleted; playlists, queues, favorites and profile remain; charts/heatmap/recap empty
   states update; no crash.
5. **Settings sub-screen bottom.** In Sound/Playback/Appearance, scroll a long preference screen to
   its last row and toggle it. **Expected:** last row above navigation/search/mini player, toggle
   responds, no double padding or blank gap.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-15-<n>`.
