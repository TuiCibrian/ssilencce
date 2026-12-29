# DOCS_DELTA

No documentation updates required. This is a visibility/timing fix for the already documented
`Create edit` Now Playing entry; menu order, dispatch, editor prefill and all other entries are
unchanged.

## Decisions

- Keep `action_create_edit` hidden only while the player has no current song (`Song.emptySong`),
  and re-evaluate that guard when the asynchronous current song arrives instead of removing the
  guard or reordering the menu again.
- Refresh the two song-dependent items (`Create edit`, `Remove video`) together because both use
  the same visibility snapshot. Other catalog entries are untouched.
- No new preference, customization key, schema or version change.

## Evidence

- `_integration8/runtime/verify/results/run8/chunk-edits/RESULTS.md` E0: classic overflow
  `Set video or GIF.` y295 then `Background color` y358 with no `Create edit`; Aurora
  `Create edit` y347-374 and editor prefill PASS.
- `AbsPlayerFragment.inflateMenuInView`/`onMenuInflated` inflate once for classic styles;
  `PlayerViewModel.onGenerateQueue` publishes the current song later (`viewModelScope.launch`,
  IO lookup, and the combined queue/position `debounce(500.milliseconds)`), so the guard was
  evaluated against `Song.emptySong` and never refreshed.
- `AuroraPlayerFragment.onOverflowItem` creates a fresh `PopupMenu` and calls `onMenuInflated` on
  every tap, which is why Aurora passes.
