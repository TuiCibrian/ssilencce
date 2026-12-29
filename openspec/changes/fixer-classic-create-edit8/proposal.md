# Fixer: classic Now Playing overflow hides `Create edit`

## Why

Run 8 QA chunk `edits` E0 (installed Gate3 `F658…`) reproduced `classicNowPlayingoverflow` for a
valid current song (`Alpha Two`): the non-Aurora Now Playing overflow lists `Set video or GIF.`
then `Background color` with **no `Create edit` row between them**, while Aurora shows the entry
and opens the prefilled editor. `menu_now_playing.xml` already declares `action_create_edit` in
that exact slot, and the previous fix (fixer-create-edit-menu8) only moved it upward.

Root cause: every non-Aurora player style inflates `menu_now_playing` once from
`AbsPlayerFragment.inflateMenuInView`/`onMenuInflated`. The `Create edit` (and `Remove video`)
visibility guards read `playerViewModel.currentSong`, which is still `Song.emptySong` because
`PlayerViewModel.onGenerateQueue` resolves the queue asynchronously (repository IO plus the
500 ms queue/position debounce). The item is hidden at inflation and never re-evaluated. Aurora
inflates a fresh popup on every overflow tap, so its guard sees the loaded song and passes.

## What Changes

- Centralize the song-dependent visibility in
  `AbsPlayerFragment.updateCurrentSongMenuItems(Menu)`, and re-apply it when `currentSongFlow`
  emits and immediately before a cached `PopupMenu` is shown.
- Track the base-inflated `PopupMenu` so popup-style players refresh too; toolbar-style players
  refresh `playerToolbar.menu`.
- Keep the `song != Song.emptySong` guard, the `action_create_edit` handler,
  `ImageEditorDialogFragment` prefill, the XML/Aurora positions and every video/Instagram/share
  entry unchanged.

No preference, data, layout, export-pipeline or version change.
