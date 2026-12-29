# Tasks — queue-menu-fw12c

- [x] Find existing Play next/after-current/put-after-current implementations in queue row menus,
  song menus, Now Playing menu and MenuCustomizationGroup.
- [x] Keep one Play next entry in the queue row menu (Aurora + classic) with English string
  "Play next"; remove the duplicate `put_after_current_track` entry and handlers.
- [x] Remove duplicate `action_play_after_current` from song/playlist-song menus, click handling
  and Song menu-customization items.
- [x] Migrate saved menu customization key `play_after_current` to `play_next`, preserving saved
  order and combined visibility; keep obsolete English string keys for translation coverage.
- [x] Allow Play next for rows above the current song: correct timeline target index in
  `PlayerViewModel.playItemAfterCurrent` and `playAfterCurrentSong`; active named queue persists
  through the existing timeline-change save.
- [x] Support Play next on the shown non-active saved queue: load its stored resume index in
  `NamedQueueBrowser`, add `NamedQueueRepository.moveItemAfterResume` and
  `PlayerViewModel.playNextNamedQueueItem`, refresh viewed rows after the edit.
- [x] Fix queue row covers: keep `rememberConstraintsSizeResolver` attached to the root Box of
  `MediaImage` in every state and remember the request, so Coil resolves the bounded row size and
  loads instead of hanging in Loading.
- [x] Format touched Kotlin files with the project ktlint script.
- [x] Run the shared build gate with all three flavor compile tasks
  (`compileGithubDebugKotlin`, `compileFdroidDebugKotlin`, `compilePlaystoreDebugKotlin`).
- [x] Focused self-review of the working diff against `.orchestra/PATCH_BASE`.
