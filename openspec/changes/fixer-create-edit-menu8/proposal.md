# Fixer: Create edit entry default-visible in Now Playing overflow

## Why

RuntimeQA run 8 chunk `song-video` reported SV2.4 E0: the Now Playing `More` overflow did not
show `Create edit`, although the edits-image brief requires the entry. The installed APK does
contain the item, the lyric-selection entry works, and the editor itself opens. Investigation
shows the report is a viewport false negative:

- The installed APK's `res/menu/menu_now_playing.xml` contains `action_create_edit`
  (`0x7f0a0053`, title `0x7f140319` = `Create edit`).
- The dumped popup is the Aurora overflow (`aurora_appearance=true` in the QA preimage), not the
  classic popup. Its order matches `AuroraPlayerScreen`'s explicit list, and its queue row shows
  the active named-queue name (`Search: Long Test` / `Search: Rock One`) where the XML uses the
  fixed `queue_label`.
- The dump is clipped to the first 17 rows that fit the popup (`[0,77][303,1157]`, 63 px pitch);
  it ends at `Sound settings`, before the final section that held `Create edit`. A dump with one
  fewer item (no `Remove video`) shows the next below-the-fold row `Go to Album`.
- No menu customization covers `menu_now_playing` (`MenuCustomizationGroup` only catalogs the six
  entity menus), and the visibility guard in both paths is `currentSong != Song.emptySong`.

The action was therefore registered and handled correctly but placed too far down a scrollable
overflow to be reachable in the un-scrolled default viewport.

## What Changes

- Move `action_create_edit` in `menu_now_playing.xml` from the trailing share/delete group to the
  cover-editing group, after the optional `Remove video` and before `Background color`.
- Move the Aurora overflow entry to the same position in `AuroraPlayerScreen.kt`.
- Keep the existing `song != Song.emptySong` guard, the `R.id.action_create_edit` handler,
  the `ImageEditorDialogFragment` prefill path, and every video/Instagram/share/recap entry
  unchanged.

No behavior, preference, dependency, schema or version changes.
