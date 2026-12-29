# QA chunk 25 — About/update, notes, screencast, widget fallback

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-25\`.

## Cases

1. **About.** Open About; open translators/licenses sheets; check version/links. **Expected:** shared
   Aurora sheets, scroll to last row, links open or explain unavailability; no crash.
2. **Update check.** Run Check for updates (github flavor) with no update/available states. **Expected:**
   update modal uses the shared modal, changelog markdown renders, dismissing does not download;
   download path is bounded/tested only if a safe test build is available, otherwise record N/A.
3. **Notes.** Open song notes; add/edit a note and a bookmark; delete with Undo; open an empty notes
   list. **Expected:** IME-safe editor, save persists, Undo restores, empty state shows; Back keeps
   the song.
4. **Screencast + fullscreen art.** Open the screencast picker and fullscreen artwork; pinch/save
   (cancel the share) and set wallpaper with cancel. **Expected:** picker lists displays/settings,
   presentation opens/closes on disconnect; fullscreen viewer zooms/returns; cancels leave no state.
5. **Widget preview fallback.** Reconfigure a widget on a launcher that lacks a host (or remove its
   host) and reopen the config. **Expected:** clear fallback/unavailable state, no crash; the same
   empty/loading language is used.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-25-<n>`.
