# DOCS_DELTA — np-video-autohide-fw12f

## docs/FEATURES.md — "Song videos and GIFs" bullet

Replace the sentence block about over-video lyrics (from "Over lyrics (inline and the fullscreen
lyrics overlay) use a compact three-line view..." through "...Normal lyrics UI with no video or
in In cover mode is unchanged.") with:

> Over a Fullscreen background clip the player chrome (top buttons, title block, seek row,
> transport, action row; for the fullscreen lyrics surface its top controls and transport)
> auto-hides (option C): shown on entering and on any tap/interaction, it fades out (200 ms;
> instant at animator scale 0) after 4 s without interaction. Any button, seek drag, drag gesture,
> menu/sheet/dialog or other overlay interaction restarts the timer; it never hides while a
> menu, sheet, dialog, seek drag or the lyrics navigation is open, or while TalkBack/touch
> exploration is enabled. Hidden state shows only a small one-line "Title - Artist" (13sp
> SemiBold, text shadow) and a 2 dp thin progress line at the bottom; with lyrics visible it shows
> only the karaoke current line (30sp ExtraBold) plus the thin progress line. Tapping the video
> reveals the controls without triggering a control. Only the fw12e light top/bottom gradients
> are drawn (no global scrim), faded with the chrome. Lyrics over video are restyled: no dark
> pills/panels and no 0.84–0.94 full-panel scrim. Reading mode is centered: current line 26sp
> ExtraBold white, previous/next lines 17sp SemiBold white 60 %, letter-spacing -0.01em, soft
> double text shadow (0 1dp 2dp 55 % + 0 2dp 18dp 45 % black), no box. Tapping the lyric opens
> Navigation mode (replaces the old 4 s expand): the full lyric list with the same typography,
> alignment and shadow (current 26sp ExtraBold full alpha, adjacent non-current lines 60 %,
> farther 40 %), the video behind softly blurred (RenderEffect ~10 dp on API 31+; otherwise a
> light 10–28 % radial vignette — never an opaque/near-black layer), a close button top-left, a
> minimal bottom bar (play/pause + title + thin progress), and a "Back to current line" pill when
> scrolled away from the active line; tap a line to seek (long-press selection still works),
> close/Back returns to reading mode. Inline over-video lyrics are hosted full-screen for both
> Aurora and legacy players; the fullscreen lyrics overlay is transparent over the clip with the
> underlying chrome hidden. Non-video lyrics (and In cover mode) are unchanged.

## docs/CODE_MAP.md

- Add entry:

```
- `ui/screen/player/video/VideoChromeAutoHide.kt` - Auto-hiding video chrome helpers + legacy controller.
  - **Purpose:** Shared option-C auto-hide primitives for Now Playing over a Fullscreen background clip and the legacy XML player controller.
  - **Responsibilities:** `VIDEO_CHROME_AUTO_HIDE_MS` (4000) / `VIDEO_CHROME_FADE_MS` (200); `areAnimationsEnabled(context)` / `rememberAnimationsEnabled()` (Settings.Global animator scale + ContentObserver); `isTouchExplorationEnabled` / `rememberTouchExplorationEnabled` (AccessibilityManager state + touch-exploration listeners); `Modifier.videoChromeTouchObserver` (Initial-pass down/up edges, pressed state); `VideoThinProgressLine` (2 dp white progress line); `VideoHiddenTitle` (13sp SemiBold shadowed "Title - Artist"); `VideoHiddenTapCatcher` (full-size consuming tap-to-reveal layer); `LegacyVideoChromeController` (4 s timer; fades all legacy root views outside cover/video host/owned overlays via `fadeChromeOut/In`; revealing on hidden-overlay tap; blocked by seek drag, lyrics navigation, lyrics fullscreen, window focus loss for menus/popups/dialogs/sheets, TalkBack; touch observation through a delegating Window.Callback dynamic proxy; publishes `PlayerViewModel.videoChromeHidden`).
  - **Inputs:** root `ViewGroup`, `PlayerViewModel`, fragment callbacks for keep-alive/anchor views and hidden-state changes, Activity window callback.
  - **Outputs:** Compose modifiers/composables and legacy chrome fade state.
  - **Dependencies:** Compose runtime/UI, `AccessibilityManager`, `Window.Callback` proxy, `PlayerViewModel`.
  - **Consumed by:** `AuroraPlayerScreen.kt`, `InlineLyricsFullscreen.kt`, `AbsPlayerFragment.kt`.
  - **Related files:** `SongVideoBackgroundHost.kt`, `AuroraSongVideoScrim.kt`, `VideoOverlayLyrics.kt`.
```

- Update `ui/screen/lyrics/VideoOverlayLyrics.kt` entry:

```
- `ui/screen/lyrics/VideoOverlayLyrics.kt` - Over-video lyrics (reading / karaoke / navigation).
  - **Purpose:** Render lyrics over an active Fullscreen background clip with the fw12f light restyle and persistent Navigation mode.
  - **Responsibilities:** Reading mode (centered current 26sp ExtraBold white, previous/next 17sp SemiBold white 60 %, letter-spacing -0.01em, double soft shadow via two stacked Text layers, no box/pill); karaoke mode when `controlsHidden` (only current line 30sp ExtraBold + optional translation); no dark scrim/pills for status/loading/instrumental. Tapping the lyric enters Navigation mode: full list (`LazyColumn` with top/bottom spacers + follow-current scrolling, current 26sp ExtraBold full alpha, adjacent non-current 60 %, farther 40 %, same alignment/shadow; tap line seeks `line.start - offset`, long-press selection and selection highlight); API < 31 light radial vignette 10→28 % (API 31+ host blur); light top/bottom local gradients; close button top-left; minimal bottom bar (play/pause, title, 2 dp progress); "Back to current line" pill when the active line is not fully visible and user scrolled away; Back closes navigation; publishes `PlayerViewModel.videoLyricsNavigation` (blur/chrome suppression) and emits `noteVideoChromeInteraction()` on interactions; accessibility contentDescription/live region/labels/state; reduce-motion (`rememberAuroraMotionScale`) disables smooth progress and scroll animation/crossfade.
  - **Inputs:** `PlayerViewModel`, `LyricsUiState`, `LyricsViewSettings`, translations, `controlsHidden`, selection state and callbacks, `onSeekTo`, `applyWindowInsets`, `bottomInset`, `modifier`.
  - **Outputs:** Rendered over-video lyrics and lyrics-navigation chrome.
  - **Dependencies:** Compose foundation/lazy/material3, `LyricsViewState`, `rememberSmoothPlaybackPosition`, `rememberAuroraMotionScale`, `VideoThinProgressLine`, `songVideoIconShadow`, `lyricsSelectionHighlight`.
  - **Consumed by:** `ui/screen/lyrics/InlineLyrics.kt`, `ui/screen/lyrics/InlineLyricsFullscreen.kt`, `ui/component/base/AbsPlayerFragment.kt`.
  - **Related files:** InlineLyrics.kt, InlineLyricsFullscreen.kt, SongVideoBackgroundHost.kt, `res/values/strings.xml` (`lyrics_video_navigation_open`, `lyrics_video_navigation_state`, `lyrics_video_back_to_current`, `lyrics_video_close_navigation`).
```

- Update existing entries:
  - `ui/screen/lyrics/InlineLyrics.kt`: `InlineLyricsLayer` gains `videoControlsHidden`, `videoApplyWindowInsets`, `videoBottomInset` forwarded to `VideoOverlayLyrics`; `CoverLyricsScreen` renders nothing over a fullscreen video because `AbsPlayerFragment` hosts the over-video inline lyrics full-screen (non-video inline lyrics unchanged).
  - `ui/screen/lyrics/InlineLyricsFullscreen.kt`: `FullscreenVideoLyricsSurface` renders video lyrics full-screen over the clip with auto-hiding chrome (top controls + transport wrapped in 200 ms AnimatedVisibility, 4 s timer reset by touch observer/transport seek hook/window focus, blocked by navigation/seek/pointer down/touch exploration; hidden state = karaoke line + 2 dp progress (+ title only when no line lyrics) + tap catcher; gradients fade with chrome); fallback when the host is unavailable uses the normal cover-tinted backdrop (removed `rememberLyricsVideoScrim` 0.84–0.94 black scrim); `FullscreenLyricsTransport` gains `onSeekingChanged`; non-video path unchanged.
  - `ui/screen/lyrics/LyricsTopControls.kt`: button/menu interactions call `playerViewModel.noteVideoChromeInteraction()` so its separate ComposeView resets the Aurora auto-hide timer.
  - `ui/screen/player/aurora/AuroraSongVideoScrim.kt`: `songVideoBackdrop(state, alpha)` fades all gradient alphas with the chrome alpha.
  - `ui/screen/player/aurora/AuroraPlayerScreen.kt`: auto-hide state/effects (4 s timer; shown on enter/song/panel; blocked by window focus loss, seek drag, pointer down, overflow menu, repeat/play-again modals, lyrics navigation, TalkBack); publishes `videoChromeHidden`; hides chrome when `videoLyricsNavigation`; `graphicsLayer` alpha fade 200 ms/instant at scale 0; hidden state `VideoHiddenTitle` (unless lyrics visible) + `VideoThinProgressLine` + `VideoHiddenTapCatcher`; `videoChromeTouchObserver` + gesture/feature interaction resets; overflow menu state hoisted; `PlayerProgress` `onSeekingChanged` hook for Slider/MusicSlider; backdrop alpha lambda.
  - `ui/screen/player/video/SongVideoBackgroundHost.kt`: `setChromeVisible(visible, animate)` fades the legacy scrim view 200 ms/instant; `setSoftBlur(active)` sets `RenderEffect.createBlurEffect(10dp)` on API 31+ and clears it on release.
  - `ui/screen/player/cover/CoverPagerFragment.kt`: collects `videoChromeHidden`/`videoLyricsNavigation`/`lyricsFullscreen` and applies host scrim visibility + soft blur (`applyVideoHostChromeState`), reapplied after `host.show`.
  - `ui/component/base/AbsPlayerFragment.kt`: adds full-screen `videoLyricsOverlay` (InlineLyricsLayer video style over clip when `videoBackdropActive && lyricsVisible && !lyricsFullscreen`, resolving insets/nav height per style), legacy `legacyHiddenOverlay` (title when no lyrics + 2 dp progress + tap catcher), `LegacyVideoChromeController` lifecycle, flow collectors (navigation → controller/host/lyrics top controls), `onVideoBackdropChanged` video state, `onSeekInteraction`, `openLyricsEditor`, existing fullscreen overlay reorder to topmost.
  - `ui/component/base/AbsPlayerControlsFragment.kt`: `MusicSlider.Listener` start/stop/cancel tracking calls `AbsPlayerFragment.onSeekInteraction`.
  - `ui/screen/player/aurora/AuroraPlayerFragment.kt`: `handlesVideoChromeInCompose = true`.
  - `ui/screen/player/PlayerViewModel.kt`: adds `videoChromeHidden`, `videoLyricsNavigation`, `videoChromeInteraction` flows + setters/emitter.
  - `res/values/strings.xml`: adds `lyrics_video_navigation_open`, `lyrics_video_navigation_state`, `lyrics_video_back_to_current`, `lyrics_video_close_navigation` next to the old keys (old keys kept so translated locales do not gain ExtraTranslation errors).

## AGENTS.md (Repository Code Map)

- `player/aurora/` bullet: mention auto-hiding video chrome (`AuroraPlayerScreen` 4 s auto-hide, hidden Title - Artist + 2 dp progress, tap-to-reveal, seek/menu/dialog/navigation/TalkBack blocks) and `Modifier.songVideoBackdrop` now fading with the chrome alpha; `SongVideoBackgroundHost` soft blur on API 31+.
- `lyrics/` bullet: replace the old compact-three-line/expand description with reading/karaoke/navigation restyle (no pills/dark scrim, 26sp ExtraBold current, 17sp SemiBold 60 % neighbours, double soft shadow, karaoke 30sp, navigation list + blur/vignette + close + play/pause/title/progress bar + Back to current line pin, full-screen inline over-video overlay + fullscreen surface auto-hide, non-video unchanged).
- `player/video/` bullet: add `VideoChromeAutoHide.kt` (shared helpers + `LegacyVideoChromeController`), host scrim fade + soft blur, legacy auto-hide in `AbsPlayerFragment`/`AbsPlayerControlsFragment`.

## docs/MISSING_FEATURES.md

No change.

## docs/agents/domain.md

No new ADR; architecture decision stays within ADR-080 / ADR-087 (count unchanged).

## docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md

Replace the "Fullscreen background video continues behind light, compact lyrics." decision bullet
with:

> - **Fullscreen background video auto-hides the chrome and uses a restyled lyric surface.**
>   The player chrome (Aurora and legacy) auto-hides after 4 s without interaction over a
>   Fullscreen background clip, resets on any interaction, and never hides while a menu, sheet,
>   dialog, seek drag or the lyrics navigation is open or while touch exploration is enabled.
>   Hidden state shows only a small "Title - Artist" (13sp SemiBold, shadow) and a 2 dp progress
>   line (karaoke: current line 30sp + thin progress). A tap on the video reveals the controls
>   without triggering a control; the fade is 200 ms (instant at animator scale 0); only the
>   soft fw12e top/bottom gradients remain, faded with the chrome. Lyrics over the clip drop all
>   dark pills/panels and the 0.84–0.94 full-panel scrim: reading mode is centered 26sp
>   ExtraBold current / 17sp SemiBold 60 % neighbours, letter-spacing -0.01em, double soft
>   shadow, no box; tapping the lyric opens a persistent Navigation mode (full list with the same
>   typography and shadow, current 26sp ExtraBold full alpha, adjacent 60 %, farther 40 %,
>   RenderEffect ~10dp blur on API 31+ or a light 10–28 % radial vignette below, close top-left,
>   minimal bottom bar with play/pause + title + 2 dp progress, Back to current line pill, tap a
>   line to seek, close/Back returns to reading). Applies to inline (hosted full-screen over the
>   video) and fullscreen lyrics surfaces; non-video lyrics stay unchanged.

## Decisions

- **Karaoke hidden state:** with lyrics visible and controls hidden only the current line (30sp)
  and thin progress line are shown (no Title - Artist line); without lyrics the hidden state is
  Title - Artist (13sp semibold, text shadow) + thin progress line.
- **Hidden tap:** while controls are hidden the tap catcher consumes the down event and reveals
  the controls; it never enters lyrics navigation and never triggers an underlying control.
  Entering navigation requires the controls to be visible and a tap on the lyric block.
- **Navigation vs player chrome:** opening navigation suspends the auto-hide timer and suppresses
  the player chrome (Aurora alpha fade, legacy XML chrome fade, fullscreen lyrics surface hides
  its transport/top controls); navigation provides its own close button, bottom bar and Back to
  current pill. Closing navigation restores the player chrome and restarts the 4 s timer.
- **Full list typography:** non-current lines reuse reading mode's 17sp SemiBold with alpha 60 %
  for lines adjacent to the active line and 40 % for farther lines; the active line is 26sp
  ExtraBold full alpha; all lines use the same alignment, -0.01em letter spacing and double soft
  shadow as reading mode.
- **Inline video lyrics hosting:** while a fullscreen background video is active, inline lyrics
  are hosted by a full-screen Compose overlay in `AbsPlayerFragment` (Aurora and legacy) instead
  of the cover-area `CoverLyricsScreen`; the cover-area host renders nothing then. Non-video
  inline lyrics keep the original cover-area host.
- **Fallback when the video host is unavailable:** the fullscreen lyrics surface uses the normal
  cover-tinted lyrics backdrop (no black scrim); controls remain visible (no auto-hide) because
  no video is visible.
- **Legacy interaction detection:** a delegating `Window.Callback` dynamic proxy observes touch
  downs in the activity window (all chrome, video area and Compose overlays); menus/popups/
  dialogs/sheets are separate windows and block through window-focus loss; slider drags block
  through the `AbsPlayerControlsFragment` seek hook; gestures reset via `gestureDetected`.
- **Legacy chrome discovery:** every visible root view outside the cover/lyrics host, the video
  host container and the player's own overlays is faded; containers holding an anchor (Peek cover
  row, Gradient `colorBackground`) are recursed so their sibling chrome fades while the anchor
  subtree stays untouched.
- **API < 31 navigation backdrop:** light radial vignette from black 10 % at the centre to 28 % at
  the edges (never opaque/near-black); API 31+ uses `RenderEffect` 10dp blur on the video view.
- **Device screenshots:** six required screenshots captured on the owned Debug APK under
  `runtime/verify/results/run12-fw12f/np-video-autohide-fw12f/screenshots/` (controls shown,
  auto-hidden, reading, karaoke hidden, navigation with blurred video, Back to current line pill);
  exact raw+logical baseline restored, external fixtures removed, guest sync and graceful
  emulator/qemu exit confirmed; proof in `QA_REPORT.md` and `.orchestra/DEVICE_RELEASED`.
- **Navigation list clip:** the navigation list viewport is clipped 52 dp above the bottom so
  scrolled lines never draw behind the minimal bottom bar (bottom spacer still allows centering
  the last lines).
