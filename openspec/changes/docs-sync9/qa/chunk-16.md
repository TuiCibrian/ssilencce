# QA chunk 16 — Settings dialogs I: choice/input/reorder/multi-select/color

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-16\`.

## Cases

1. **Single-choice modal.** Settings → Playback → Action on cover (or Song-click/Clear-queue). Open,
   pick a row, close. **Expected:** centered 18 dp Aurora modal, radio row, Close/dismiss, selection
   persists; no platform AlertDialog styling.
2. **Short input modal.** Settings → Library → Tag separators custom input. Open, type an invalid
   then valid separator, press IME Done. **Expected:** field/counter/validation above the keyboard;
   Done saves the valid value; duplicate/empty rejected inline; cancel discards.
3. **Drag-reorder sheet.** Settings → Appearance → Navigation customization (and Quick access). Reorder
   a hidden and a visible row, hide one, Done. **Expected:** sheet with drag handle, 48 dp handle,
   animated displacement, immediate/committed persistence per editor contract; reopen keeps order.
4. **Multi-select sheet.** Settings → Library → Natural sort fields (and Notification button layout).
   Toggle rows, Cancel then reopen and Done. **Expected:** checkbox rows only for multi-select;
   Cancel discards (where the editor commits on Done), Done persists; list scrolls above the nav bar.
5. **Color picker sheet.** Settings → Appearance → Accent color; open HSV/presets; also open the
   Customize UI ribbon color picker. **Expected:** shared sheet, hue/saturation controls and hex
   field above IME, live selection, confirm/cancel; Default swatch is monochrome under Aurora.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-16-<n>`.
