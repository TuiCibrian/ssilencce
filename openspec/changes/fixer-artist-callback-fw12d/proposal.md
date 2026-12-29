# Proposal: Reachable artist-image actions on similar-artist rows and detail lists (RUN 12 fw12d)

## Why

`ArtistDetailFragment`'s similar-artist rows and `DetailListFragment`'s artist grid use `ArtistAdapter`,
which prepares the Set/Reset artist-image entries in its row popup and single-artist CAB. Those two
fragments implement `IArtistCallback.artistMenuItemClick` as `false`, so menu clicks were dropped and
never reached the existing `AbsMainActivityFragment` Photo Picker/reset flow, unlike the other
artist surfaces that delegate through `Artist.onArtistMenu`.

## What Changes

- Route `ArtistDetailFragment.artistMenuItemClick` and `DetailListFragment.artistMenuItemClick`
  through the existing `artist.onArtistMenu(this, menuItem)` helper using the clicked `Artist`
  callback target and the current fragment as the lifecycle-safe host (only when attached and at
  least STARTED), so Set/Reset artist image and the shared artist menu actions work on similar-artist
  rows and detail-list artist grids without reusing `getArtist()` or a stale host.
- Audit the remaining `IArtistCallback` implementations and the Search artist callback route; they
  already delegate to `Artist.onArtistMenu` (composers stay hidden/non-operative).
- No new preferences, strings, Room schema, legacy editor revival, drawer artist surface or
  unrelated features.
