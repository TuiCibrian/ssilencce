# Docs delta — now-playing-musicolet

Apply these edits to the docs; do not change code.

## docs/FEATURES.md — Section 7 (Now Playing Screen)

**Replace** the `7 player styles` bullet with:

- **7 player styles** — Default, FullCover, Gradient, Plain, Material 3, Expressive, Peek — retained View/controls fragments outside Aurora; Compose Aurora chrome reuses their shared cover pager and actions without adding a style. The Aurora player is cover-first like Musicolet: no top bar (collapse by swipe-down/back, or the player overflow), a large square cover with no Aurora frame border or halo, a soft vertical backdrop tinted from the cover palette and darkened for white-text contrast (cross-faded on song change), centered bold title/artist/album, one static action row, elapsed/total time at each end of the seek bar and a plain-icon transport. The action row is favorite, details, add to playlist, overflow, repeat and shuffle; the overflow includes Cast (when available), Share, Lyrics, Sleep timer, Equalizer-free actions, tag editor and Go to album/artist without duplicating the row, and the equalizer appears only in the transport row. The next-song/list-end line and the player bookmark shortcut are not shown.

**Update** the `Gestures` bullet:

- **Gestures** — Configurable single-tap (default: show/hide the in-place cover lyrics), double-tap (left/right/center), long-press on cover; swipe on cover, swipe anywhere, swipe-up for queue, swipe-down to dismiss. The in-place cover lyrics offer a close button that returns to the cover; the full lyrics screen remains reachable from the expand button and the overflow Lyrics item.

**Update** the `Color schemes` bullet:

- **Color schemes** — 5 modes (App theme, simple color, vibrant color, Material You, blur) with palette extraction from the cover. The Aurora player additionally paints its own cover-palette vertical backdrop, independent of the selected color scheme.

**Update** the `Display options` bullet (remove the now-playing next-song claim for Aurora):

- **Display options** — Small image, corner radius, player blur intensity, squiggly seek bar, scrolling text, remaining-time preference, album-artist name, album title, next song preview (legacy player styles; the Aurora layout omits "Next"/"List end"), extra metadata fields (bitrate, genre, year…) with draggable configuration; **Keep screen on** and **Touch only on thumb** live in the same section.

**Update** the `Quick-access row` bullet:

- **Quick-access row** — Optional user-selected shortcuts (lyrics, equalizer, sleep timer, tempo, queue, tag editor, add to playlist) render as a row in Now Playing. The default is empty (no visual change). Settings offer a checklist with up/down reordering; the Aurora screen places the row in its controls column and legacy styles use a Compose overlay at the top of the player. Because the Aurora transport already has the equalizer action, an Equalizer entry in the quick-access list is hidden on the Aurora player so it never appears twice; the legacy player overlay still shows the configured row unchanged.

**Add** after the `Color schemes` bullet:

- **Cover-art quality** — The now-playing cover requests an exact-size decode at the screen width (capped at 1600 px) instead of reusing a bitmap first decoded at a smaller size (peek/collapsed/transition), so the cover stays sharp; the memory-cache key includes the requested size.

## docs/MISSING_FEATURES.md

No line item needs removing: the file does not list the Aurora player anatomy, cover tap or cover resolution as missing. If a future entry mentions "the Aurora player still has a top bar / framed cover / small cover art", remove it, since this change implements the Musicolet-style layout.

## docs/CODE_MAP.md

**Add** a new entry under the Aurora player files:

- `ui/screen/player/aurora/AuroraPlayerBackdrop.kt` — Cover-palette now-playing backdrop.
  - **Purpose:** Paint a dark, readable backdrop derived from the current cover.
  - **Responsibilities:** Clamp the palette color's relative luminance (≤ .10) for white-text contrast, build a top-to-bottom vertical gradient, cross-fade the base color over 650 ms when the cover color changes.
  - **Inputs:** `PaletteColor?` from the cover pager callback.
  - **Outputs:** Compose `Brush` consumed by `AuroraPlayerScreen`.
  - **Dependencies:** Compose animation/graphics, PaletteColor.
  - **Consumed by:** `AuroraPlayerScreen`.
  - **Related files:** `ui/screen/player/aurora/AuroraPlayerScreen.kt`, `ui/screen/player/aurora/AuroraPlayerFragment.kt`, ACCENT palette pipeline.

**Update** the `AuroraPlayerFragment.kt` entry:
  - Responsibilities: add "cover palette state (`onColorChanged` → `coverColor`) feeding the Compose backdrop; no top-bar/cast/collapse callbacks are passed to the screen".
  - Responsibilities: the `onOverflowItem` wording stays; drop the reference to a header cast/lyrics icon if present.

**Replace** the `AuroraPlayerScreen.kt` entry:

- `ui/screen/player/aurora/AuroraPlayerScreen.kt` — Style-aware Compose metadata, actions, progress and transport.
  - **Purpose:** Musicolet-like cover-first chrome for all seven saved player variants.
  - **Responsibilities:** Native cover interoperability without a frame border or halo; cover-palette gradient backdrop; centered title/artist/album; a single static action row (favorite, details, add to playlist, overflow, repeat, shuffle); anchored Material3 overflow (cast/screencast/share/lyrics/sleep timer/queue/seek/song notes/pause-and-load-next/A-B repeat/sound/go-to/tag editor/web search/share-now-playing/delete) deduplicated against the row and without the equalizer or bookmark; elapsed/total seek bar with remaining-time toggle; plain-icon transport (volume, previous, play/pause, next, equalizer); compact Peek and landscape layouts; configured flings; reactive extra-info/album/quick-access settings; gated marquee and accessible controls. The old top bar, next-song/list-end line and cover halo are removed.
  - **Inputs:** PlayerViewModel, cover View, favorite/lyrics/visibility state, cover PaletteColor, shell navigation height and inherited action callbacks.
  - **Outputs:** Real playback commands, cover gestures and action/dialog callbacks.
  - **Dependencies:** Compose Foundation/Material 3, AndroidView, MusicSlider, shared motion gates, Preferences, `AuroraPlayerBackdrop`.
  - **Consumed by:** AuroraPlayerFragment.
  - **Related files:** `ui/screen/player/aurora/AuroraPlayerFragment.kt`, `AuroraPlayerBackdrop.kt`, `ui/screen/player/PlayerViewModel.kt`.
  - **Notes:** Progress collection is isolated and stops while collapsed; squiggly and marquee motion honor lifecycle/system/power/user gates. Platform safe-drawing insets protect landscape controls; the backdrop is drawn before inset padding so it also covers the status-bar area. Time labels expose remaining/total state.

**Update** the `ImageFragment.kt` entry:
  - Responsibilities: "exact-size (screen-width capped at 1600 px) Coil decode with `Precision.EXACT`; size-aware `nowplaying:song:{id}:{w}x{h}` memory-cache key".
  - Notes: replace `memoryCacheKey "nowplaying:song:{id}"` with the size-aware key; error still falls back to errorColor.

**Update** the `CoverLyricsFragment.kt` entry:
  - Responsibilities: add "close button callback hides the cover lyrics (`CoverPagerFragment.hideLyrics(true)`)".
  - Outputs: add "close returns to the cover; expand still opens the full lyrics screen".

**Update** `ui/screen/lyrics/LyricsScreen.kt` entry (CoverLyricsScreen):
  - Responsibilities: add "close (`ic_close_24dp`, `action_hide_lyrics`) and expand buttons in the cover lyrics view".

## AGENTS.md

No change required: the condensed code map already describes `player/aurora/` as Compose Aurora chrome for the seven saved styles with the native cover pager; no new architectural category was introduced.

## docs/agents/domain.md

No change: no ADR was added or superseded and the ADR count is unchanged.

## ADR

No ADR needed — the change is a UI composition/layout refactor inside the existing player pipeline (cover pager, palette callback and Coil request), not an architectural stack/layering/persistence decision.

## Decisions

- **Bookmarks** — The player's own bookmark button and the overflow "Add bookmark" entry are removed. The `Add bookmark` action remains in the configurable cover-gesture action list (a user can still bind it to a tap/double-tap/long-press if they want) and remains in the notes screen; the opt-in quick-access row is left untouched.
- **Equalizer once** — The equalizer lives only in the transport row; the Aurora overflow no longer offers it, and the Aurora quick-access row filters out a configured Equalizer shortcut so the chip cannot duplicate the transport action. Legacy player styles keep the configured quick-access row unchanged.
- **Cover shape** — The position is still governed by the saved album-cover template (corner radius, carousel, small image) so existing appearance preferences keep working; only the Aurora frame border and halo are removed.
- **Deezer fallback** — The online cover fallback in `AudioCoverFetcher` keeps using the existing `PREFERRED_IMAGE_SIZE` user preference; the player requests a large decode of whatever source is selected, and embedded full-resolution TagLib art is already preferred when `IGNORE_MEDIA_STORE` is on.
