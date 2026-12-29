# QA chunk 03 — Album detail, Artists, Artist detail, Album artists, Composers

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` start/stop invocation only (`-no-audio`,
default GPU); no other AVD/PC audio. Mute before playback and after each relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-03\`.

## Cases

1. **Album detail.** Open from Albums; scroll to last song; use the H3 play-order circle to choose
   **Shuffle**, then Play. **Expected:** header count/source, chosen mode saved, Play starts the
   album queue; multi-disc section headers render; last row clears chrome.
2. **Artists list.** Scroll to the last artist; use inline quick search; open an artist. **Expected:**
   list bottom clears chrome; search field above IME; Back preserves Artists state; artist opens.
3. **Artist detail.** Check Albums vs Appears on, per-album song counts, H3 header and last row.
   Open a song's info or menu. **Expected:** sections correct, play-all header functional, last row
   tappable above chrome.
4. **Album artists.** Open the category, search, open a detail. **Expected:** the artist + small
   disc glyph (not the plain artist glyph) marks the category; detail lists only album-artist-owned
   albums; quick search/Back preserved.
5. **Composers (API 30+).** Open Composers, search, open a composer detail; on API <30 confirm the
   category is hidden. **Expected:** detail songs/playback work; API gate matches the build device;
   no duplicate Artists glyph.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-03-<n>`.
