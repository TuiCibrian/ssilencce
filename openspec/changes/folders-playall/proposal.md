# folders-playall

## Why

The Folders tab shows the current level's name inside the scrolling play-all row, so the name and
its buttons move with the list and pass under the floating header. The play-all row also fades in
abruptly under that header. Finally, the play-order circle still cycles Off → Shuffle → Randomize
instead of opening the shuffle-mode chooser used by Now Playing, and there is no way to start a
library source in one of the special shuffle orders.

## What Changes

- Folders: the current folder name becomes the fixed toolbar title (the root folder name such as
  "Music" when a single library root is open), the breadcrumb stays in the fixed Aurora header, and
  the play-all row fades and blurs progressively as it scrolls away (fade only below API 31).
- Every `LibraryPlayAllHeader` mode circle opens the Now Playing shuffle chooser: the centred
  "Shuffle mode" dialog (Off / Shuffle / Randomize + More shuffle modes) and then the existing
  special-mode sheet. The composables are extracted from `ShuffleModeDialog` and
  `ShuffleModeBottomSheet` and shared, so Now Playing is unchanged.
- `PlayAllMode` additionally stores the chosen `SpecialShuffleMode` per screen type (persisted as
  `special:<Mode>`; old `off`/`shuffle`/`randomize` values still parse). Choosing Play applies the
  special order to the songs of that source only, with shuffle off, and the mode circle shows the
  chosen special glyph.
- No Room schema change. No new background work.
