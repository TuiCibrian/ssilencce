# Proposal: Reachable custom artist images (RUN 12 fix wave 4)

## Why

The only remaining callers of `CustomArtistImageManager.setCustomImage` / `removeCustomImage`
were `TagEditorViewModel` and the legacy `ArtistTagEditorActivity`, which is no longer reachable
from any menu after the batch tag-editor migration. Users therefore had no UI to set or reset a
custom artist image. In addition, the stored file identity used the screen's `Artist.id`/`name`
exactly, so surfaces showing the same logical artist through different IDs (split `TagSplitResolver`
artists, album artists, Home rail) could miss a custom image, active screens did not refresh their
Coil requests after a change, and backup restore wrote `custom_artist_images.xml` behind the cached
`SharedPreferences` instance without invalidating cached artwork.

## What Changes

- Add **Set Artist image** and **Reset Artist image** to the artist detail overflow (shared by
  Aurora and legacy appearances), the artist row/grid option popup (including Search artist
  long-press), and the single-artist long-press selection action menu. Reset is shown only while
  a custom image exists; composers do not expose these actions.
- Host both the Android 11+ system Photo Picker (`ActivityResultContracts.PickVisualMedia`,
  `ImageOnly`) and an API < 30 permission-free `ActivityResultContracts.GetContent("image/*")`
  fallback in `AbsMainActivityFragment`, persisting the pending artist across configuration
  changes, saving through `CustomArtistImageManager`, and reporting success/failure with
  `AuroraFeedback`.
- Make `CustomArtistImageManager` resolve custom images across differing surface IDs/names by
  canonical normalized artist name, while keeping the existing `#<id>#<name>.jpeg` files and
  backup archive layout compatible. Setting/resetting bumps the canonical artist signature so
  `ArtistImageKeyer` derives fresh Coil memory/disk keys, and emits a change event/revision that
  lets active artist lists, detail header, Home rail, search, genre and detail-list surfaces
  rebind immediately.
- Keep backup/restore of custom artist images working immediately: restore the custom artist
  preference XML through the live `SharedPreferences` API, bump signatures for restored images,
  and let the restore flow recreate the UI.
- Add the four English feedback strings next to the existing `set_artist_image` /
  `reset_artist_image` keys; no translated string files, no Room schema change and no legacy
  activity revival.
