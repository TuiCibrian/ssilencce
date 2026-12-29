# Documentation delta for nav-more-popup

Apply these to the docs after merging. Do not copy this file itself into the docs.

## docs/FEATURES.md

### §9 UI, Themes & System — update the **Aurora appearance** bullet

- Change "five primary destinations" to "six primary destinations".
- Replace "The retired top-bar More slot and its expansion row are gone; lyrics is available from
  the drawer's Sound & system group, and search, artists, playlists, settings, the library
  categories and the fixed queue destination remain reachable from the drawer." with:
  "The last primary destination is More: it expands the secondary row above the ribbon (search,
  artists, playlists, lyrics, library and settings) and a floating glass action menu anchored above
  that row (Equalizer, Sleep timer, Scan, Settings, Help and info and Close app) at the same time.
  The menu is 238 dp wide with 16 dp corners, a hairline border and icon-and-label rows; Close app
  is red and stops playback, removes the notification and finishes the task. A scrim, tapping More
  again, Back or choosing an item closes both surfaces, the More item shows its active state while
  open, the mini player slides up with the expanded navigation height, and the menu fades in/out
  with a slight translate and scale. Lyrics is also available from the drawer's Sound & system
  group, and search, artists, playlists, settings, the library categories and the fixed queue
  destination remain reachable from the drawer."

### §9 UI, Themes & System — update the **Navigation customization** bullet

- Change "reorder and hide the Aurora top bar entries, the Aurora library-drawer groups (Library,
  Discover and Sound & system) and the legacy bottom tabs" to "reorder and hide the Aurora top bar
  entries, the Aurora More menu entries, the Aurora library-drawer groups (Library, Discover and
  Sound & system) and the legacy bottom tabs".
- Remove the sentence "Saved Aurora top-bar states that still contain the retired `more` token are
  migrated by dropping it when read." Saved states now receive the restored More entry at the end
  through the normal "new entries appended" rule.

## docs/MISSING_FEATURES.md

No changes: no listed gap is fully closed by this navigation refinement.

## docs/CODE_MAP.md

Update existing entries:

- `core/model/navigation/NavigationCustomization.kt` — Purpose: "Let users reorder/hide the Aurora
  top bar, More menu, drawer groups and legacy tabs." Responsibilities: "six-entry Aurora ribbon
  catalog including the trailing More entry, the More menu catalog (search, artists, playlists,
  lyrics, library, settings), drawer groups including the lyrics entry, an Aurora-bar editor page
  with the ribbon and More groups, ...".
- `ui/component/compose/aurora/AuroraNavigation.kt` — summary: "Six-destination ribbon, expandable
  secondary row, grouped library drawer and unavailable rows." Responsibilities: add "the More cell
  keeps its active state while the secondary row is expanded; the secondary row is restored from
  the Aurora More catalog and keeps the entry order/visibility chosen in the editor". Inputs: add
  the More expansion/toggle, library callback and More state. Notes: remove "The retired top-bar
  More row no longer exists." and note the ribbon divides the width by the enabled entry count
  (minimum five slots) so the restored six entries fit.
- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — responsibilities: add "More expansion that
  renders the secondary row plus the full-screen scrim/menu overlay in a dedicated ComposeView
  between the player sheet and the ribbon; the overlay closes on scrim tap, second More tap or
  Back, choosing an item closes both surfaces, the mini player lift uses the existing peek-height
  animation, and the shared scan dialog plus the notification-close Close app action live here".
- `ui/screen/MainActivity.kt` — Notes: the Scan media dialog moved to the shared
  `AbsSlidingMusicPanelActivity.scanAllPaths()` so the library menu and the Aurora More menu use
  the same flow; `MainActivity` inherits it unchanged for existing callers.
- `ui/component/preferences/dialog/NavigationCustomizationDialog.kt` — Purpose: "Edit the Aurora
  top bar and More menu, drawer groups and legacy tabs."
- `util/Preferences.kt` — remove the note sentence "`navigationCustomization` drops the retired
  `more`/`-more` Aurora ribbon tokens when read." from the Notes entry.
- Run-5 additions bullet (the `AuroraNavigation.kt` / `AuroraHomeActions.kt` / ... entry): change
  "five-destination Aurora ribbon, drawer-only library entry (Home header icon plus a 20 dp
  left-edge swipe on library top-level screens), retired More slot removed with preference
  migration," to "six-destination Aurora ribbon with the trailing More item (restored secondary
  row plus a floating glass action menu), drawer-only library entry (Home header icon plus a 20 dp
  left-edge swipe on library top-level screens),".

Add a new entry:

- `ui/component/compose/aurora/AuroraMoreMenu.kt` — Aurora More overlay and floating glass menu.
  - **Purpose:** Show the Musicolet-style overflow menu above the expanded secondary row.
  - **Responsibilities:** Full-screen scrim with a Close action; 238 dp glass surface with 16 dp
    corners, hairline border, shadow and icon+label rows for Equalizer, Sleep timer, Scan,
    Settings, Help and info and the red Close app; fade/translate/scale enter and exit; exposes
    `AuroraMoreAction` values.
  - **Inputs:** Visibility, dismiss and action callbacks.
  - **Outputs:** `AuroraMoreAction` callbacks.
  - **Dependencies:** Compose Foundation/Material 3, AuroraDesign, `ic_power_settings_new_24dp`.
  - **Consumed by:** `AbsSlidingMusicPanelActivity`.
  - **Related files:** `AuroraNavigation.kt`, `sliding_music_panel_layout.xml` (both orientations).

Add the drawable to the run-5 additions list:

- `res/drawable/ic_power_settings_new_24dp.xml` — red-tintable power glyph used by the Aurora More
  Close app row.

## AGENTS.md

Repository Code Map updates:

- In the `ui/component/compose/aurora/` bullet, change "five-destination navigation" to
  "six-destination navigation with the trailing More item expanding a secondary row and a floating
  glass action menu".
- In the `util/Preferences.kt` bullet, remove "(with retired `more` migration)".

## docs/agents/domain.md

No ADR was added and no count/reference changes are needed.

## Decisions

- **More stays in the customizable catalog.** The brief restores it "as the last bottom-nav item"
  and the editor has always allowed ordering/hiding, so the default catalog places More last and
  saved states receive it last through the existing appended-entry rule; users may still move or
  hide it in the navigation editor. Because home-nav erased both `more` and `-more` when it
  rewrote stored states, the restored entry defaults to enabled and last for every saved state;
  users who had hidden it can hide it again.
- **The secondary row is the exact pre-home-nav group.** Search, artists, playlists, lyrics,
  library and settings are restored with their previous icons, callbacks and ordering instead of
  introducing a new catalog. The library entry opens the existing drawer, which remains available
  from the Home header icon and the left-edge swipe.
- **Overlay layering.** A dedicated full-screen `ComposeView` (`auroraMoreOverlay`) sits between
  the player sheet and the ribbon in both layouts: it dims the content and anchors the menu above
  the expanded navigation height while the ribbon stays tappable, so a second More tap can close
  both surfaces.
- **Mini-player lift reuses the peek animation.** `navigationHeight` adds the 64 dp secondary row
  while More is expanded and `hideBottomSheet(animate = true)` animates the collapsed sheet, which
  slides the mini player up without touching the fragment.
- **Close app reuses the notification close path.** `Playback.CLOSE_NOTIFICATION` already pauses
  immediately, persists the paused snapshot, removes the notification and stops the service, so
  the Aurora action sends it and then calls `finishAndRemoveTask`.
- **Scan dialog moved to the shared shell activity.** The library overflow menu and the Aurora More
  menu now open the same dialog through `AbsSlidingMusicPanelActivity.scanAllPaths()`; MainActivity
  keeps the inherited public method for existing callers.
