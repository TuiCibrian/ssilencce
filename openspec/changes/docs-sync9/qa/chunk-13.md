# QA chunk 13 — Lyrics selection, A-B, Sync, whole-song translation

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-13\`. This chunk needs a `debug` build (github)
with logcat access and a synced song with ≥10 lines, some blank/instrumental lines, plus a target
translation language model already downloaded when possible.

## Cases

1. **Selection sheet.** Long-press a line → sheet; tap more lines; Select all; close. **Expected:**
   long-press selects/opens with count; tap toggles while selection persists after sheet dismiss;
   another long-press reopens; X/Back clears; actions disabled appropriately (plain lyrics,
   no song).
2. **A-B + Sync.** Open Repeat… → Repeat selected lines; inspect the player A-B chip; clear. Then
   open Sync. **Expected:** loop spans first-to-last selected line; Clear visible only while active;
   Set B requires staged A + ≥500 ms; plain lyrics show hint/disable timestamp rows; Sync opens the
   editor directly in Sync mode and Back returns to the selection context.
3. **Whole-song translation call count.** With debug logcat cleared, run Translate automatically
   on the synced song. **Expected:** one whole-song request per chunk (not one per line); debug log
   reports the request count; blank lines stay blank; translated lines align 1:1 with originals.
4. **Mismatch fallback.** Use a fixture/song that makes the engine return a wrong line count (or a
   stubbed engine in a temporary runtime probe). **Expected:** per-line context fallback activates
   (debug log), output list length equals input, middle line kept, no dropped/shifted lines; a
   single-line chunk is translated directly.
5. **Manual precedence.** Create/edit a manual translation for one line, enable Show translation,
   then run automatic translation. **Expected:** the manual line wins over automatic/embedded,
   other lines use automatic, embedded is fallback only, no duplicate translation; saved JSON is
   editable and reused offline.

## Result

`notes.md` with logcat excerpts, line counts, before/after table and evidence. FAIL IDs
`R9-13-<n>`.
