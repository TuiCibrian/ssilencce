# Documentation delta — drawer-edit

## Decisions

- Inline drawer edit mode (D1): long-press a drawer row (or the header) enters edit mode; red remove
  button at the start, drag handle at the end, Done in the header, `+ Add section` restores hidden
  sections grouped by category. Back/scrim tap exits edit mode before dismissing the drawer.
- No new preference keys; order and visibility use the existing
  `NAVIGATION_CUSTOMIZATION_AURORA_DRAWER_LIBRARY/_DISCOVER/_SYSTEM` strings.
- Drawer groups use `minVisible = 0` and disappear with their header when fully hidden; the top bar,
  More menu and legacy tabs keep `minVisible = 1`. `orderedItems` returns an empty list for a fully
  hidden drawer group.
- Drag reorder is within one category, animated, and persisted immediately through `movedTo`
  (crosses hidden entries). No cross-category drag and no drag auto-scroll; the Settings editor's
  arrows cover long moves. Header long-press is the recovery path when the drawer is empty.
- Full lyrics leaves navigation: `lyrics` entries are gone from `AuroraMore`, `AuroraDrawerSystem`
  and all editor lists; `nav_lyrics` is no longer dispatched. Old saved strings containing `lyrics`
  are ignored by the existing parser. Full lyrics remains Now Playing inline lyrics → fullscreen.
- No ADR, Room schema or version change.

## docs/FEATURES.md

- Replace the **Inline lyrics entry points** bullet: only the Now Playing "Show lyrics" action opens
  inline lyrics; there are no More-row or drawer lyrics entries.
- **Aurora appearance**: More secondary row is `(search, artists, playlists and settings)`; drop
  "Lyrics is also available from the drawer's Sound & system group".
- **Aurora drawer order and header**: Sound & system is `(Equalizer, Settings)`.
- **Navigation customization**: drawer groups may be hidden entirely; the top bar, More menu and
  legacy tabs keep at least one entry.
- Add an **Aurora drawer inline editing** bullet describing long-press edit mode, remove/drag/Done/
  add-section restore, empty-category hiding, and immediate persistence shared with Settings.

## docs/CODE_MAP.md

- `AbsSlidingMusicPanelActivity.kt`: remove the two `nav_lyrics` action-token sentences; note that
  drawer edits persist through `onAuroraDrawerCustomizationChange` into the existing drawer
  preferences.
- `AuroraNavigation.kt`: Purpose adds inline drawer editing; Responsibilities replace the lyrics
  entry with edit mode, More row without lyrics, Sound & system without lyrics; Inputs add the
  customization-change callback; Notes mention drag scrolling lock, category clamp and immediate
  persistence, and the header-only empty drawer.
- `NavigationCustomization.kt`: More catalog without lyrics, System group without lyrics, add
  `minVisible`, `movedTo` and empty drawer-group results; Notes say drawer groups may be fully
  hidden and old `lyrics` entries are ignored.
- `NavigationCustomizationDialog.kt`: Responsibilities use per-group minimum rules (drawer groups
  may hide every entry).
- Run-4 fallback summary: only non-drawer groups fall back to the default list; a fully hidden
  drawer group renders no rows/header.
- Run-6 inline-lyrics bullet: note that run 7 removed the `nav_lyrics` action and the More/drawer
  lyrics entries.
- Add a run-7 bullet for the new drawer edit mode, empty categories, Settings parity and lyrics
  removal (files: `AuroraNavigation.kt`, `NavigationCustomization.kt`,
  `NavigationCustomizationDialog.kt`, `AbsSlidingMusicPanelActivity.kt`, `strings.xml`,
  `ic_drawer_drag_handle_24dp.xml`).

## docs/MISSING_FEATURES.md

No change.

## AGENTS.md

In the `ui/component/compose/aurora/` code-map bullet, change Sound & system to
`Equalizer → Settings` and append that the drawer supports inline edit mode (long-press a row or
header; remove, drag-reorder, Done, grouped add-section restore; empty categories hidden).

## docs/architecture/ADR-074-inline-fullscreen-lyrics.md

Add under **Consequences**: run 7 removed the `nav_lyrics` dispatch and the More/drawer lyrics
entries; full lyrics is reachable only from Now Playing, and the stable `nav_lyrics` ID remains
declared with no navigation action.

## docs/agents/domain.md

No change (no ADR added; ADR count unchanged).
