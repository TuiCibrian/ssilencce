# Tasks — artist-image-fw12d

- [x] Audit existing custom artist image storage, Coil fetcher/keyer, backup/restore and dead legacy
      tag-editor entry points.
- [x] Add canonical name resolution + signature bump + change events/revision in
      `CustomArtistImageManager` while preserving existing file naming and backup archive layout.
- [x] Add shared `ArtistImageMenu` visibility rules (non-composer, reset only when custom image exists).
- [x] Add `action_set_artist_image` / `action_reset_artist_image` to `menu_item_artist.xml`,
      `menu_artist_detail.xml` and hidden-by-default `menu_media_selection.xml`; prepare them in
      ArtistAdapter popup/CAB, SearchAdapter artist popup, ArtistDetailFragment overflow and hide
      them in YearAdapter's reuse of the artist popup.
- [x] Add Photo Picker (`PickVisualMedia`, ImageOnly, API 30+) and permission-free `GetContent`
      fallback (API < 30) + pending state across recreation + AuroraFeedback in
      `AbsMainActivityFragment`; route `onArtistMenu` image actions through it.
- [x] Refresh active artist surfaces on image changes (artist list, detail header, Home rail,
      search, genre detail, top-artists detail list).
- [x] Restore custom artist prefs through live SharedPreferences, bump signatures and trigger
      recreation from `BackupHelper`.
- [x] Add English feedback strings in `values/strings.xml` next to existing artist-image keys.
- [x] Format every touched Kotlin/KTS file with `scripts/ktlint.ps1`.
- [x] Run the shared compile gate for github/fdroid/playstore debug Kotlin.
- [x] Write `DOCS_DELTA.md` for the docs worker and record decisions; no maintained docs edited.
