# QA chunk 23 — Audio cutter, Equalizer, Sound, ReplayGain

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-23\`.

## Cases

1. **Audio cutter.** Open from song/queue menus; set a range, preview, export to a runtime folder.
   **Expected:** ±1 s minimum selection, clipped preview, destination SAF, output plays/has correct
   duration; unsupported codec shows a clear state.
2. **Equalizer.** Open from the player; switch engines/bands/profiles, edit a band, apply an output
   association. **Expected:** shared profile/engine pickers, slider accessibility, values persist;
   screencast association row appears only while presenting.
3. **Sound settings.** Open the sheet; change volume/balance/tempo/mono, use per-song override and
   Reset. **Expected:** shared sheet with nav-bar padding, live changes, balance warning appears/
   recenters, per-song values persist; no double inset.
4. **ReplayGain.** Open the ReplayGain card/screen; toggle use embedded tags/prevent clipping/
   constant volume/skip tagged; run Calculate on one disposable file. **Expected:** shared controls,
   mode/preamp persist, result counts reported, failure reasons listed, playback gain applies.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-23-<n>`.
