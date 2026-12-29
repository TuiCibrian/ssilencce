# QA chunk 22 — Setup wizard, tag editor, batch editor, MusicBrainz

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-22\`.

## Preconditions

A disposable song file (copy) for tag writes; a device playlist/M3U for the setup folder picker.
Run writes only on disposable files.

## Cases

1. **Setup wizard.** Open from Settings → Library → Setup wizard; traverse welcome, folders, storage
   access, scan, profile, finish. **Expected:** folder picker is the shared sheet with an 8 dp last-row
   pad; SAF grant/remove works; Skip leaves folder lists untouched; finish rescans and exits.
2. **Single tag editor.** Open a disposable song → Edit tags; change title/artist/cover; save. **Expected:**
   fields above IME, image/genre actions use the shared choice modal, save FAB above IME, write
   verifies/rebinds lists; destructive confirm uses the shared modal.
3. **Batch tag editor.** Select songs/album → batch editor; set/clear fields, per-file values, change
   cover, save; use Stop and session Undo. **Expected:** per-file editor is the shared Aurora sheet,
   `Varies`/`Keep` semantics, cooperative stop, read-back status and undo restore.
4. **MusicBrainz search.** In the tag editor open MusicBrainz, fill title/artist and search; select a
   result. **Expected:** two-field modal above IME, Search disabled until both fields, result applies
   into the editor without losing edits.
5. **Destructive-save confirmation.** Trigger the tag editor's destructive-save path; cancel then
   confirm on a disposable file. **Expected:** shared destructive confirm; cancel keeps tags, confirm
   writes and reports per-file status; no platform AlertDialog.

## Result

`notes.md` case table + evidence; FAIL IDs `R9-22-<n>`.
