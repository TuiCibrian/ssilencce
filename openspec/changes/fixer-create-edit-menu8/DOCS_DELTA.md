# DOCS_DELTA

No documentation updates required. The `Create edit` Now Playing entry is already documented in
the edits-image `DOCS_DELTA.md` and applied feature docs; this fix changes only its position in
the overflow, not its existence, behavior or data flow.

## Decisions

- Keep `Create edit` in the same cover-editing group in both the classic menu XML and the Aurora
  overflow (after the optional `Remove video`, before `Background color`) so it is inside the
  initial, un-scrolled viewport and the two routes stay consistent.
- Keep the existing `currentSong != Song.emptySong` visibility guard and the
  `ImageEditorDialogFragment` prefill path; no new preference, customization key or behavior.
- Do not touch the menu-customization catalog: `menu_now_playing` was never one of the
  configurable entity menus, so there are no explicit user choices to preserve or migrate for
  this item.

## Evidence

- Installed APK: `res/menu/menu_now_playing.xml` contains `id/action_create_edit` (`0x7f0a0053`)
  with title `string/edit_create_title` (`0x7f140319`, `Create edit`).
- QA preimage `aurora_appearance=true`; overflow dumps list the Aurora order and the active named
  queue name, and stop at the 17th row (`Sound settings`) at the popup bottom; the next row is
  visible when the optional `Remove video` row is absent.
