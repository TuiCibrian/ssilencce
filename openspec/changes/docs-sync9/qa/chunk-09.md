# QA chunk 09 — Ghost, Settings, Add-to-playlist, MusicBrainz, Lyrics search

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-09\`.

## Cases

1. **Ghost search (+ PIN gate).** Enable Ghost mode with a ghost folder and an optional PIN; open
   Ghost search. **Expected:** content and PIN gate stay above the IME; Back hides IME → clears
   query → leaves; with no PIN it opens directly and explains off/no-folder states.
2. **Settings search.** Open Settings search, type a preference, open a result. **Expected:** sheet
   resizes above the IME; matches grouped by section; the selected section opens/scrolled; dismiss
   behavior unchanged.
3. **Add-to-playlist search.** From a song menu open Add to playlist, focus search, type. **Expected:**
   sheet/list above the IME; checkboxes/multi-select work; picker dismisses after the IME; no
   duplicate inset gap.
4. **MusicBrainz search.** Open Song tag editor → MusicBrainz, focus title/artist. **Expected:** both
   fields and Search above the IME; Search disabled until both are filled; result applies without
   closing the editor unexpectedly.
5. **Lyrics search.** Open Lyrics editor → online search, focus the field. **Expected:** fields and
   buttons stay above the keyboard; a non-fitting dialog scrolls; choosing/continuing closes the
   search without losing the editor draft.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-09-<n>`.
