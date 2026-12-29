# Docs delta — lyrics-inline

## docs/FEATURES.md

### Add (lyrics section)

- Lyrics in Now Playing are drawn directly over the cover-tinted player backdrop (soft top/bottom fades,
  muted inactive lines and a full-white, slightly larger and bolder active line), with no card or
  background rectangle behind them.
- The inline lyrics layer has a top-end row of small translucent circular glass buttons: overflow,
  expand/collapse fullscreen and close. All have 48 dp touch targets and content descriptions.
- Lyrics fullscreen expands inside Now Playing: the cover area and player chrome are covered by the
  fullscreen lyrics surface while playback progress and transport stay reachable at the bottom. System
  back or the collapse button returns to the normal player; nothing navigates to a separate lyrics screen.
- The inline lyrics overflow exposes the lyrics editor, the per-song lyrics source picker (including
  LRC/TTML file selection) and select-lines copy/share. Manual LRC sync and lyrics search remain in the
  lyrics editor, reachable from the same overflow and from the Now Playing menu ("Lyrics editor").
- Aurora More/drawer "Lyrics" entries and the Now Playing "Show lyrics" action open inline lyrics
  (fullscreen for player styles without cover lyrics) instead of a standalone lyrics destination.

### Remove

- Anything that describes a separate full-screen lyrics destination/screen or a lyrics navigation entry
  that opens it. Keep the lyrics editor.

## docs/MISSING_FEATURES.md

- No specific missing-feature entry is known to be resolved by this change. If an entry mentions
  "lyrics full screen", "separate lyrics view" or "opaque lyrics overlay", remove it; otherwise leave the
  file unchanged.

## docs/CODE_MAP.md

### Add

- `ui/screen/lyrics/InlineLyrics.kt` — Inline lyrics layer (shared by the player cover overlay and the
  fullscreen surface): top-end glass controls, overflow with lyrics editor/source picker/select-lines,
  per-song source dialog and the compact `CoverLyricsScreen` wrapper.
- `ui/screen/lyrics/InlineLyricsContent.kt` — Lyrics state rendering shared by inline and fullscreen
  (empty/loading/instrumental/plain/synced, seek, selection and A-B repeat line sheet). Renders over the
  caller's backdrop; no backplate.
- `ui/screen/lyrics/InlineLyricsFullscreen.kt` — Fullscreen lyrics hosted inside the player fragment:
  cover-tinted backdrop, `InlineLyricsLayer` in fullscreen layout, progress/transport bar and the
  `PlayerLyricsFullscreenOverlay` entry point.
- `ui/screen/lyrics/LyricsUiState.kt` — `LyricsUiState`, selectable-line helpers and
  `rememberSmoothPlaybackPosition` (moved out of the deleted standalone screen).
- `res/drawable/ic_close_fullscreen_24dp.xml` — Collapse-fullscreen icon.

### Update

- `ui/component/base/AbsPlayerFragment.kt` — hosts the inline fullscreen lyrics overlay inside the player
  view, handles back to collapse it, adds the "Lyrics editor" menu action and drives
  `NowPlayingAction.Lyrics` through inline cover lyrics/fullscreen instead of a navigation destination.
- `ui/screen/player/PlayerViewModel.kt` — `lyricsFullscreen` state for the inline fullscreen lyrics.
- `ui/screen/player/cover/CoverLyricsFragment.kt` — opens inline fullscreen from the expand button and
  launches the lyrics editor from the inline overflow.
- `ui/screen/lyrics/LyricsViewModel.kt` — no background-effect setting; blur/shadow are independent
  opt-ins; full-view font settings feed the fullscreen lyrics surface.
- `core/model/lyrics/LyricsViewSettings.kt` — removed the full-screen background effect model/key.
- `ui/component/compose/lyrics/LyricsView.kt` — active line is semi-bold; advanced effects no longer
  depend on a background effect.
- `ui/component/compose/lyrics/LyricsSelectionBar.kt` — optional modifier and window insets.
- `ui/component/base/AbsSlidingMusicPanelActivity.kt` — `nav_lyrics` is dispatched as an inline lyrics
  action (expands the panel and requests fullscreen lyrics); no separate destination.
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` — adds the "Lyrics editor" entry to the Aurora overflow.
- `ui/screen/settings/PreferencesScreenFragment.kt` — removed the background-effect preference plumbing.
- `res/navigation/graph_main.xml` — removed the `nav_lyrics` destination; `nav_lyrics_editor` remains.
- `res/values/ids.xml` — keeps `nav_lyrics` as a stable action token (no destination).
- `res/menu/menu_now_playing.xml` — adds the "Lyrics editor" action.
- `res/xml/preferences_screen_lyrics.xml`, `res/values/arrays.xml`, `res/values/strings.xml` — removed
  the background effect setting/arrays/strings; added fullscreen expand/collapse labels; fixed the
  preferred lyrics file format entry values to `pref_lyrics_file_format_values`.

### Remove

- `ui/screen/lyrics/LyricsScreen.kt` (deleted).
- `ui/screen/lyrics/LyricsFragment.kt` (deleted).
- `res/navigation/graph_main.xml` `nav_lyrics` fragment destination (deleted).

### Apply in place

- In the `ui/screen/player/cover/CoverLyricsFragment.kt` entry: replace "expand-to-full-lyrics
  action" / "onExpandClick navigating to nav_lyrics or collapsing panel" with "onExpandClick requests
  the player's inline fullscreen lyrics; the inline overflow launches the lyrics editor".
  Update related files to `InlineLyrics.kt`, `InlineLyricsFullscreen.kt` and remove `LyricsFragment`
  and `LyricsScreen`.
- Delete the `ui/screen/lyrics/LyricsFragment.kt` and `ui/screen/lyrics/LyricsScreen.kt` entries.
- In the `ui/screen/lyrics/LyricsViewModel.kt` entry: remove the background-effect setting from the
  notes; full-view font settings now seed the fullscreen inline surface. Remove `LyricsScreen.kt` from
  related files and add `InlineLyricsContent.kt`/`InlineLyricsFullscreen.kt`.
- In the `ui/component/compose/lyrics/LyricsView.kt` entry: note the active line is semi-bold and that
  advanced effects no longer require a background effect; remove the deleted-screen reference.
- In the `ui/component/compose/lyrics/LyricsSelectionBar.kt` entry: note optional `modifier` and
  `windowInsets` so it can be overlaid on the player without extra insets.
- In the `ui/component/base/AbsPlayerFragment.kt` entry: note it hosts the inline fullscreen lyrics
  overlay, owns back-to-collapse, updates the lyrics menu state, and exposes
  `showInlineLyricsFullscreen()`.
- In the `ui/component/base/AbsSlidingMusicPanelActivity.kt` entry: note `nav_lyrics` is an action
  token that expands the panel and requests inline fullscreen lyrics (no destination).
- In the `ui/screen/player/PlayerViewModel.kt` entry: note the `lyricsFullscreen` flow and setter.
- In the `ui/screen/player/aurora/AuroraPlayerScreen.kt` entry: note the added Lyrics editor overflow
  action.

## AGENTS.md

- Repository Code Map, `ui/screen/lyrics/` entry: replace the description of the standalone full-screen
  lyrics fragment/screen with the inline lyrics layer (`InlineLyrics.kt`, `InlineLyricsContent.kt`,
  `InlineLyricsFullscreen.kt`, `LyricsUiState.kt`) and note that fullscreen lyrics live inside the player
  fragment, while the lyrics editor remains a destination.
- Repository Code Map, `ui/screen/player/` entry: mention that `AbsPlayerFragment` hosts the inline
  fullscreen lyrics overlay and that `PlayerViewModel` carries the `lyricsFullscreen` state.

## ADR draft (next free number)

Title: Inline fullscreen lyrics inside the player view

Status: Accepted

Context: Lyrics had two presentations: a compact overlay on the player cover and a standalone
full-screen destination reached from the overlay, the player menu and Aurora navigation. Maintaining a
second route duplicated lyrics tools (editor, source picker, selection) and pulled users out of Now
Playing.

Decision: The standalone lyrics destination is removed. The player fragment hosts a full-size Compose
lyrics surface as an overlay child of its own root view, driven by a player-scoped `lyricsFullscreen`
state. The overlay covers the cover area and player chrome, keeps progress/transport at the bottom and
handles system back. Player styles without cover lyrics open the same overlay from the lyrics action;
styles with cover lyrics keep the compact layer and expand it on demand. `nav_lyrics` survives only as a
stable ID token that the music-panel activity dispatches to the inline action. Lyrics tools moved to the
inline lyrics overflow; the lyrics editor destination (with sync and search) is retained.

Consequences: No separate lyrics route to maintain; back handling and keep-screen-on are owned by the
player fragment. All lyrics surfaces share `LyricsView`/`InlineLyricsContent`. The full-screen-only
background effect setting was removed; full-view font-size settings now apply to fullscreen lyrics.

## Decisions

- Fullscreen lyrics use the existing "full view" font-size settings; the player ("player") font sizes
  continue to apply to the compact cover lyrics.
- The full-screen background effect (gradient/blur) was removed instead of being carried into the inline
  fullscreen surface, because lyrics must stay on the player's cover-tinted backdrop with no additional
  background rectangle. Blur/shadow text effects remain as independent opt-ins.
- `nav_lyrics` is kept as an ID token in `res/values/ids.xml` so existing Aurora More/drawer actions and
  saved customizations keep compiling and dispatch to the inline action without editing the shell.
- Inactive lyric alpha in Aurora is muted (0.62); the legacy player color schemes keep their previous
  inactive alpha.
- The fullscreen overlay is hosted by `AbsPlayerFragment` rather than a new activity/dialog so the
  player-scoped state, insets and navigation height remain authoritative, and it works for every player
  style (including those without cover lyrics).
- The activity hook ignores the lyrics action when the queue is empty, matching the disabled More entry.
- The preferred lyrics file format preference now points at its own `pref_lyrics_file_format_values` array;
  it previously reused the background-effect values array, so choosing TTML/LRC stored
  `gradient`/`blur` and was ignored when picking between lyric files. Removing the background-effect
  array required fixing the reference.

## Correction (lint checkpoint 4)

- The three label strings of the removed background-effect setting
  (`lyrics_background_effect_title`, `lyrics_background_gradient`, `lyrics_background_blur`) are retained
  in `res/values/strings.xml` as default English fallbacks, verbatim from base. Existing translated
  locales still define these keys, so dropping the defaults produced `ExtraTranslation` lint errors;
  keeping them preserves the established translation contract without restoring the setting, its arrays
  or any control.
