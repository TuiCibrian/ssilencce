# QA chunk 26 — Last tappable row of five long screens

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-26\`.

## Cases

For each screen scroll to the absolute bottom and tap the **last tappable row** (not just see it).
Confirm the row sits fully above the mini player + bottom search + navigation/More row + system
navigation bar and its action fires.

1. **Songs list.** Scroll to the last song; tap its overflow/row. **Expected:** row above chrome,
   menu/song response fires; no hidden row under the mini player.
2. **Albums list.** Scroll to the last album; tap it. **Expected:** row above chrome, album opens;
   with the grid mode the last cell is also reachable.
3. **Folders list.** At a deep folder level, scroll to the last row; tap it. **Expected:** row above
   chrome; subfolder/song opens; breadcrumb stays usable.
4. **Playlists tab.** Scroll past the shortcut header and user playlists to the last row; tap it.
   **Expected:** row above chrome; playlist opens; New playlist row still reachable above it.
5. **Settings root.** Scroll to the last preference row; tap it. **Expected:** row above
   navigation/search/mini-player chrome; preference opens; re-check with keyboard open and closed.

## Result

`notes.md` with per-screen before/after bounds and evidence; FAIL IDs `R9-26-<n>`.
