# Tasks — play-all-header

- [x] Add `PlayAllMode` / `PlayAllScreenType` model and `Preferences` get/set (Off default).
- [x] Add the shared Compose `LibraryPlayAllHeader` (glass mode circle + filled Play, a11y labels).
- [x] Add `PlayAllHeaderAdapter` for list-hosted headers.
- [x] Add the playback helper (Off/Shuffle/Randomize through `PlayerViewModel.openQueue`).
- [x] Apply typed shuffle state only on an accepted, still-active source request; refusals/stale/cancel leave the old queue untouched.
- [x] Remove the floating shuffle FAB and its scroll/tip/margin logic from the shared layout/base.
- [x] Songs list, Albums list: header as first list item.
- [x] Folders tree: H3 header replaces `FolderPlayAllRow`, plays folder + subfolders.
- [x] Detail views: folder, album, artist, album artist, composer, genre, year, playlist.
- [x] Remove the old detail-header play/shuffle/search circles and dead shuffle-only callbacks.
- [x] Strings in `values/strings.xml`; compile gate green.
- [x] `DOCS_DELTA.md` written.
- [x] `STATUS` = DONE.
