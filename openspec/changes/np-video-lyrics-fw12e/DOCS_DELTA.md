# DOCS_DELTA — np-video-lyrics-fw12e

## docs/FEATURES.md — replace the dark-scrim/lyrics portion of the "Song videos and GIFs" bullet

Replace the sentence starting "The clip plays only while the Now Playing panel is expanded..."
through "...while fullscreen video is behind them." with:

> The clip plays only while the Now Playing panel is expanded, the page is resumed, the screen is
> on and no edit overlay covers it; in Fullscreen background mode it keeps playing behind inline
> and fullscreen lyrics. The video UI is light: no uniform panel scrim — Aurora draws soft black
> gradients only under the top header/status strip and the bottom metadata/progress/transport
> block (portrait 0.82 at top fading clear by 20 %, bottom transparent until ~44 % and reaching
> 0.82–0.94 by the metadata row; landscape right-side gradient; compact Peek/Plain ramps) plus
> text shadows and soft icon halo shadows; legacy styles draw soft surface-colour top (22 %,
> 0.93→0) and bottom (from 36 %, 0→0.80 by ~53 %/0.88–0.95) gradients plus text shadows, and
> hide the Full cover/Gradient surface masks while the backdrop clip is active. Over lyrics
> (inline and the fullscreen lyrics overlay) use a compact three-line view over an active
> Fullscreen background clip: one large centred current line in a tight dark rounded pill with a
> shadow, previous/next non-blank lines small and dim (white 74 %, tight dark pills) above/below
> (synced follows playback with the saved offset; unsynced lyrics show a short scrollable block
> up to 220 dp high in the same pill treatment; current-line translation shown under it when
> enabled). Tapping expands the full lyrics list for ~4 s over a local rounded dark backdrop
> (black 0.84, inset from the edges with the existing 72 dp top-controls clearance) then
> auto-collapses; any pointer interaction/scroll/selection restarts the timer, selection mode
> keeps it expanded until selection closes, Back collapses the expanded list first. TalkBack
> reads the current line (live region, current line plus translation) and exposes expand/collapse
> action labels and collapsed/expanded state descriptions; reduce-motion (system animator scale,
> battery saver, Animate player controls / Aurora motion) disables the expand/collapse crossfade
> and smooth-progress frame loop. The fullscreen lyrics overlay is transparent over the clip
> while its underlying player chrome is hidden (only the video host and overlay remain visible)
> and draws its own soft top/bottom gradients behind the top controls and transport. Normal
> lyrics UI with no video or in In cover mode is unchanged. In Cover mode the existing rule
> stays: the clip is released while inline/fullscreen lyrics cover it. It pauses with the music
> when **Pause video with music** is on and releases the player when the panel/page/screen is
> hidden. Appearance adds a **Song videos** master switch (on by default; turning it off shows
> covers only), the **Pause video with music** switch next to it (default on) and the
> display-mode list.

## docs/CODE_MAP.md

- Add entry:

```
- `ui/screen/lyrics/VideoOverlayLyrics.kt` - Compact three-line lyrics over fullscreen background video.
  - **Purpose:** Show lyrics legibly over an active Fullscreen background clip without a full-screen darkening (decision 2C).
  - **Responsibilities:** Collapsed synced view (one large centred current line in a tight dark pill + shadow; previous/next non-blank lines small/dim in tight pills; follows `LyricsViewState`/progress with optional current-line translation and blank-line skipping); collapsed unsynced short scrollable block (max height 220 dp, max width 340 dp, dark pill); tap-to-expand full `InlineLyricsContent` over a local rounded dark backdrop (black 0.84, inset, existing top-controls clearance); ~4 s auto-collapse restarted by throttled pointer events, scroll/tap, or selection (selection keeps expanded); Back collapses expanded; TalkBack current-line contentDescription + polite live region, expand/collapse onClick labels, role/stateDescription; reduce-motion via `rememberAuroraMotionScale(…, ANIMATE_PLAYER_CONTROL)` disables Crossfade (180 ms otherwise) and smooth-progress frame updates; Empty/Loading/Instrumental/blank-line states in a local dark pill with white text/EQ indicator.
  - **Inputs:** `PlayerViewModel`, `LyricsUiState`, `LyricsViewSettings`, translations, top inset, colors, playback/power/animation flags, selection state and callbacks, seek callback.
  - **Outputs:** Rendered over-video lyrics overlay and expand/collapse actions.
  - **Dependencies:** `InlineLyricsContent`, `LyricsViewState`, `rememberSmoothPlaybackPosition`, `rememberAuroraMotionScale`, `AnimatedEqBars`.
  - **Consumed by:** `ui/screen/lyrics/InlineLyrics.kt`.
  - **Related files:** InlineLyrics.kt, InlineLyricsContent.kt, InlineLyricsFullscreen.kt, `res/values/strings.xml` (`lyrics_video_expand`/`_collapse`/`_state_three_lines`/`_state_full`).
```

- Update existing entries (replace the responsibility text / add bullets):
  - `ui/screen/lyrics/InlineLyrics.kt`: `InlineLyricsLayer` gains `videoLyrics: Boolean = false`; when true it renders `VideoOverlayLyrics` with `expandedTopInset = contentPadding.calculateTopPadding()` instead of `InlineLyricsContent`; `CoverLyricsScreen` passes the existing fullscreen-video detection as `videoLyrics`; normal (no video / In cover) path unchanged. Precomputes padding/fading edges and one seek callback shared by both branches.
  - `ui/screen/lyrics/InlineLyricsFullscreen.kt`: `PlayerLyricsFullscreenOverlay`/`FullscreenLyricsSurface` gain `videoBackdropExclusive`; passes `videoLyrics = fullscreenVideo` to `InlineLyricsLayer`; when `fullscreenVideo && videoBackdropExclusive` the surface is transparent (no full-panel scrim/backdrop) and draws only soft top (148 dp, black 0.82→0) and bottom (196 dp, 0→0.90) gradients; `rememberLyricsVideoScrim()` remains only as fallback if the video host is unavailable; transport/top controls get `iconShadow`.
  - `ui/screen/lyrics/LyricsTopControls.kt`: `LyricsTopControls`/`InlineLyricsControls`/`SubtleOverlayButton` accept `iconShadow: Boolean = false` and apply `Modifier.songVideoIconShadow()` to control icons while over a fullscreen clip.
  - `ui/screen/player/aurora/AuroraSongVideoScrim.kt`: no longer a composable scrim; exports `Modifier.songVideoBackdrop(landscape, compact)` (drawn behind the player's padded content, covering the full panel) with soft black top/bottom gradients and transparent centre (portrait/compact/landscape ramps, 0.82–0.94 where controls sit), `LocalSongVideoBackdrop` composition local and `Modifier.songVideoIconShadow()` layer halo; removes the old full-panel `lyrics = true` 0.84–0.94 scrim.
  - `ui/screen/player/aurora/AuroraPlayerScreen.kt`: uses `Modifier.songVideoBackdrop` instead of the scrim child; provides `LocalTextStyle` shadow (black 0.9, offset 2 px, blur 6) and `LocalSongVideoBackdrop` while `videoBackdrop`; `PlayerAction`/`PlayPauseButton` icons get `songVideoIconShadow`; removes `lyricsVisible` from the scrim call.
  - `ui/screen/player/video/SongVideoBackgroundHost.kt`: legacy scrim draws only soft surface-colour top (top 22 %, 0.93/0.80/0) and bottom (from 36 %, 0/0.12/0.42/0.68/0.80/0.88/0.92/0.95) gradients with a transparent centre; removes `setLyricsMode`; adds `visibleHostView()`; `show()` applies legacy TextView shadows (radius 3 dp, dy 1.5 dp, black 82 %) and `releaseAndHide()` clears them (setShadowLayer 0).
  - `ui/screen/player/cover/CoverPagerFragment.kt`: adds `backgroundVideoHostView()` and notifies `Callbacks.onVideoBackdropChanged(active)` when the fullscreen host becomes shown/released (onPause/destroy/release notify false); removes the `setLyricsMode` call.
  - `ui/component/base/AbsPlayerFragment.kt`: implements `onVideoBackdropChanged`; while `lyricsFullscreen` and a fullscreen video host is visible, hides every other sibling along the path from the fragment root to the host container (INVISIBLE, saved/restored) leaving only the host and fullscreen lyrics ComposeView visible, so the transparent fullscreen lyrics overlay shows the clip without underlying player chrome; restores on close/toggle/destroy; passes `videoBackdropExclusive = lyricsVideoBackdropExclusive` to `PlayerLyricsFullscreenOverlay`.
  - `ui/screen/player/styles/gradientstyle/GradientPlayerFragment.kt`: tracks `lyricsVisible` and `videoBackdropActive`; fades the cover mask to alpha 0 while fullscreen video is active (or lyrics visible) and restores 1 otherwise (including the `onLyricsVisibilityChange` animator).
  - `ui/screen/player/styles/fullcoverstyle/FullCoverPlayerFragment.kt`: implements `onVideoBackdropChanged`; sets `mask` and `top_mask` alpha 0 while a fullscreen background clip is active and 1 otherwise (re-applied after binding).
  - `res/values/strings.xml`: adds `lyrics_video_expand` ("Show full lyrics"), `lyrics_video_collapse` ("Collapse lyrics"), `lyrics_video_state_three_lines` ("Three-line view"), `lyrics_video_state_full` ("Full lyrics") next to `lyrics_select_lines`.

## AGENTS.md

- Player/aurora code-map bullet: replace "a readable `AuroraSongVideoScrim` ..." wording with: "`Modifier.songVideoBackdrop` soft top/bottom black gradients (no uniform panel scrim, no lyrics scrim branch) plus `LocalTextStyle`/icon halo shadows while a fullscreen background song video plays".
- `ui/screen/lyrics/` code-map bullet: add that inline/fullscreen lyrics over an active Fullscreen background video render `VideoOverlayLyrics` (three-line current/prev/next with tight dark pills + shadow, unsynced short scrollable blocked, tap expands the full list for ~4 s over a local rounded dark backdrop, interaction/scroll/selection restarts, TalkBack current-line/live-region + expand/collapse labels/state, reduce-motion disables crossfade/smooth progress), that the fullscreen overlay is transparent with underlying player chrome hidden and soft top/bottom gradients for controls/transport, and that normal lyrics UI (no video / In cover) is unchanged.
- `ui/component/base/AbsPlayerFragment.kt` code-map bullet: add the exclusive fullscreen-video lyrics backdrop (hides/restores siblings except host container and overlay), icon shadow hand-off, and legacy style mask callback.
- `player/video/` code-map bullet: update `SongVideoBackgroundHost` description (soft top/bottom surface-colour gradients, TextView shadows, `visibleHostView()`, no `setLyricsMode`) and `AuroraSongVideoScrim.kt` description (Modifier backdrop, `LocalSongVideoBackdrop`, `songVideoIconShadow()`).

## docs/MISSING_FEATURES.md

No change (no listed missing feature implemented or removed).

## docs/agents/domain.md

No change (no new ADR; architectural decision stays within ADR-080/ADR-087, count unchanged).

## docs/architecture/ADR-080-song-videos-and-edits-export.md

Replace line 52 sentence "in **Fullscreen background** mode (ADR-087) the clip keeps playing behind
transparent lyrics over a dark scrim." with:

> in **Fullscreen background** mode (ADR-087) the clip keeps playing behind compact three-line
> lyrics (inline and fullscreen overlay) over a light UI of soft top/bottom gradients and
> shadows, with the fullscreen overlay transparent over the clip and its underlying player chrome
> hidden.

## docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md

Replace the Decision bullet "Fullscreen background video continues behind lyrics." (lines
107-116) with:

> - **Fullscreen background video continues behind light, compact lyrics.** When the effective
>   mode is Fullscreen background and the clip is visible, the clip keeps playing behind inline
>   lyrics and the fullscreen lyrics overlay. The video UI is lighter (no uniform full-panel
>   scrim): Aurora draws soft top/bottom black gradients with transparent centre plus text
>   shadows and soft icon halo shadows; legacy styles draw soft top/bottom surface-colour
>   gradients plus TextView shadows and hide the Full cover/Gradient masks while the clip is
>   active. During lyrics (decision 2C) a compact three-line view shows the current line large
>   and centred in a tight dark pill with shadow, previous/next lines small and dim in tight
>   pills (synced follows time; unsynced is a short scrollable block); tapping expands the full
>   list for ~4 s over a local rounded dark backdrop (interaction/scroll/selection restarts the
>   timer; Back collapses; selection keeps it open). TalkBack reads the current line and exposes
>   expand/collapse actions/state; reduce-motion disables the crossfade and smooth-progress
>   animation. The fullscreen lyrics overlay is transparent over the clip, hides the underlying
>   player chrome, and draws its own soft top/bottom gradients behind top controls and
>   transport. In cover mode the previous rule remains: lyrics or an edit overlay release the
>   clip. Fullscreen clips release on panel collapse, screen off, app hidden. The old
>   `setLyricsMode`/`lyrics = true` full-panel 0.84-0.94 scrims are removed (they double-darkened
>   the clip and were the reported usability problem).

Replace consequences bullet lines 160-161 ("Fullscreen lyrics over video need dark scrims ...")
with: "Lyrics over video use local pills/shadows on the three-line view and a local rounded dark
backdrop for the expanded list; the fullscreen overlay hides underlying chrome and draws only
soft top/bottom gradients, so the video stays clearly visible in the centre while WCAG AA holds
over a worst-case white frame (see QA_REPORT analytic contrast)."

## Decisions

- **"Top area is not special-cased anymore":** interpreted as (a) no transparent-top-only scrim
  branch: both top and bottom get soft gradients and shadows, (b) the collapsed three-line video
  lyrics are centred in the full lyrics layer without a reserved top-controls padding; the
  expanded full list still keeps the existing 72 dp top-controls clearance so controls never
  overlap the card. Normal lyrics UI (no video/In cover) untouched.
- **Local backdrop vs full-screen darkening:** expanded video lyrics draw a rounded black 0.84
  card inset from the layer edges (top inset = existing top-controls clearance; 8 dp sides/bottom)
  rather than tinting the whole video; collapsed lines use tight black 0.68 pills with white
  (current) and white 74 % (prev/next) + text shadow.
- **Legacy masks:** Full cover/Gradient surface masks are hidden while a fullscreen clip is
  active (not deleted) and return for normal cover display; normal lyrics/cover behavior
  unchanged.
- **Background unavailable fallback:** if fullscreen video is marked active but the video host
  view is not attached, the fullscreen lyrics overlay falls back to the previous dark scrim so
  white text remains readable rather than showing the player chrome through a transparent layer.
- **Focused diff baseline:** inherited tree 5e589e39; Room stays v12; no version/test/README/
  metadata/contributor/locale edits. New strings are English-only in values/strings.xml.
- **Device measurements:** `.orchestra/DEVICE_LEASE.md` was NOT GRANTED; before/after screenshots
  and on-device white/busy frame contrast are deferred to the assigned QA/final integration APK.
  Analytic white-frame contrast is recorded in QA_REPORT.md and is not claimed as a device PASS.
