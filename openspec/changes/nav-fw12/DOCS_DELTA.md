# nav-fw12 — DOCS_DELTA

## Decisions

- `downloads` stays in the `AuroraRibbon` catalog as an **opt-in** entry
  (`NavigationCustomizationItem.isDefault = false`): it is excluded from
  `default()` and from the entries auto-appended when parsing older saved
  states, but the navigation editor can still promote it deliberately. This
  restores the six-entry default bar (home, queue, player, folders, albums,
  more) while keeping the brief's "keep their choice" clause satisfiable.
- Migration is one-time and marker-gated (`navigation_ribbon_downloads_migrated`)
  inside `Preferences.migrateLegacyPlaybackPreferences()`: only a saved ribbon
  state that still equals the untouched run-12 default sequence
  (home, queue, player, folders, albums, downloads, more — all enabled) is
  migrated — downloads becomes hidden in the ribbon (kept in order, unchecked
  in the editor) and enabled in the More row (inserted before settings when
  absent). Any other saved state is treated as deliberate and left untouched;
  the marker prevents later deliberate re-enables from being undone.
- "More must always remain reachable" is enforced at three layers: parsing a
  ribbon state forces `more` enabled, the navigation editor refuses to hide
  it, and `orderedItems` repositions `more` into the first 6 visible slots
  (`AURORA_RIBBON_MAX_VISIBLE_SLOTS`, shared with `AuroraNavigation`'s
  `MAX_FIXED_NAVIGATION_SLOTS`) when a deliberate customization orders it
  beyond them. The persisted order itself is not rewritten.
- `withEnabled(key, true)` now appends the key to `order` when absent, so the
  editor can actually promote the opt-in downloads entry (previously a saved
  state without it would have persisted a token still omitting it). The
  editor also treats entries absent from the saved order as not shown.
- No new strings, no Room/schema change, drawer entry and playstore
  `downloadsOnly` hiding unchanged.

## Code changes

- `core/model/navigation/NavigationCustomization.kt` — `isDefault` flag on
  `NavigationCustomizationItem`; ribbon `downloads` is opt-in; `default()` and
  `fromPreference()` honor it; ribbon parse forces `more` enabled;
  `orderedItems` keeps `more` within the first 6 visible ribbon slots and its
  empty-state fallback excludes opt-in entries; new
  `AURORA_RIBBON_MAX_VISIBLE_SLOTS` / `AURORA_RIBBON_MORE_KEY` constants.
- `util/Preferences.kt` — one-time marker-gated migration described above in
  `migrateLegacyPlaybackPreferences()`; new
  `NAVIGATION_RIBBON_DOWNLOADS_MIGRATED` key.
- `ui/component/compose/aurora/AuroraNavigation.kt` —
  `MAX_FIXED_NAVIGATION_SLOTS` now references `AURORA_RIBBON_MAX_VISIBLE_SLOTS`.
- `ui/component/preferences/dialog/NavigationCustomizationDialog.kt` — editor
  cannot hide the ribbon `more` entry; opt-in entries absent from the saved
  order render unchecked and are excluded from the visible count.

## docs/CODE_MAP.md

- Update the `core/model/navigation/NavigationCustomization.kt` entry
  (Responsibilities): the Aurora ribbon catalog now has six default entries
  (home, queue, player, folders, albums, more) plus the opt-in `downloads`
  entry (`isDefault = false`, promotable from the navigation editor, not
  auto-appended to older saved states); parsing a ribbon state forces `more`
  enabled and `orderedItems` keeps `more` within the first six visible slots,
  so the More row is always reachable. Add to the `util/Preferences.kt` entry:
  `migrateLegacyPlaybackPreferences()` also runs the one-time, marker-gated
  (`navigation_ribbon_downloads_migrated`) migration that hides downloads in
  an untouched run-12 default ribbon state and enables it in the More row.

- Replace the run-12 downloads bullet (line ~10022):
  `- core/model/navigation/NavigationCustomization.kt - NavigationCustomizationItem.downloadsOnly gating ... with Downloads entries (downloads/drawer_downloads, ic_download_24dp) in the ribbon (opt-in, not a default entry), More and the drawer Discover group; ...` — i.e. append "(opt-in, not a default entry)" after "in the ribbon" (wording at docs-sync's discretion).

## docs/FEATURES.md

- In-app downloads bullet: change "Download songs into the configured library
  folder from the Downloads destination (drawer + More; promotable to the main
  row with the navigation editor)" to "... (drawer + More row by default;
  promotable to the main row with the navigation editor)".
- Aurora navigation bullet (the long ribbon/More paragraph): after "only a row
  with more than six entries scrolls horizontally" add that the default ribbon
  is the six entries home, queue, player, folders, albums, more and that More
  always stays within the six visible slots even under a seven-entry
  customization; the default More row on builds with downloads is search,
  artists, playlists, downloads, settings.

## docs/MISSING_FEATURES.md

- No change.

## AGENTS.md

- Repository Code Map, `core/model/navigation/`: mention the opt-in ribbon
  downloads entry and six-entry ribbon default alongside the existing
  customization catalog/state description.

## ADR

- None. No architectural decision changes (ADR-085 navigation entries remain;
  only the ribbon default composition changed).
