# merger-library9 (run 9)

## Why

The library/playlist/folder/tag-editor dialogs were the last area still mixing platform
`MaterialAlertDialogBuilder` windows, Material 3 `AlertDialog`s, custom `Dialog` + `Surface`
cards and three different bottom-sheet hosts with the shared Aurora modal/sheet pair from
`ui-kit`. The ui-dialogs-library worker migrated them on its own seed; this merger applies that
migration on top of the inherited wave-1, icon-semantics, ux-ime-nav and ui-kit work.

## What Changes

- Apply `patches/ui-dialogs-library.patch` with a 3-way merge and keep its original records under
  `openspec/changes/ui-dialogs-library/`.
- Migrate the library dialog set to the shared containers: confirmations, choice/action lists,
  long list sheets (multi-check, song-list info, import, blacklist/whitelist, folder chooser,
  album cover, add-to-playlist), playlist create/edit/delete/remove, folder info/name/transfer/
  hide/exclude, SAF and web-search prompts, tag-editor image/genre actions, destructive-save
  confirmations, the MusicBrainz search form and the batch per-file editor.
- Reconcile the six known conflicts with the inherited IME/chrome handling instead of reverting
  it: keep `applyImeSafeWindow()` on input-bearing dialog hosts, the shared `imePadding` modal
  surface, `navigationBarsPadding` on sheets, `floatingChromeBottomPadding` in the batch editor
  screen and the inherited 8 dp list bottom padding in the folder transfer picker.
- No behaviour, string, preference, Room schema, version, test, README or metadata change.
