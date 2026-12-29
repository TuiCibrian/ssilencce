# np-cover-seek-fw12c — root causes, decisions and doc deltas

## Root causes

### 1. Now Playing cover blurry / low-res

- `ImageFragment.requestedCoverSize()` asked Coil for a fixed `Size(displayMetrics.widthPixels,
  displayMetrics.widthPixels)` square with `Precision.EXACT`, regardless of the cover view's
  real measured size. Square pages (Default/Plain/M3/Expressive/Peek) were over/under-sized, and
  full-bleed styles (`FullCover`, `Gradient`) use a match-parent `player_image` whose height is
  larger than the screen width in portrait (and whose width is larger in landscape); a
  width-sized square decoded bitmap was then scaled up by `centerCrop` to fill the view,
  visibly blurring it. Small pages (Peek 80 dp) decoded a full-screen bitmap unnecessarily.
- When a song has no local/folder/embedded art, `AudioCoverFetcher` asked Deezer using the
  `preferred_image_size` preference (default `medium` -> `cover_medium` 250 px, and the model
  only exposed up to `cover_big` 500 px). Now Playing upscaled that thumbnail to full-screen.
- Verified not the cause: `CoverProvider`'s 512 px route is only used by external Android
  Auto/AAOS `getAutoArtUri` URIs (Now Playing loads the local `AudioCover`/`Song` stream directly);
  `ShareCardCovers`' 512 px preview uses Coil's default memory key (which includes the size
  extra) and never sets the Now Playing key; `PaletteProcessor` scales into its own 64 px copy
  and recycles only that copy; `allowHardware(false)` is kept because the palette reads software
  pixels (not a resolution loss); `ImageFragment` disables crossfade and uses a placeholder
  drawable, not a thumbnail; the `SongVideoView` overlay stays `GONE` when no clip exists.
  The legacy blurred backdrop (`AbsPlayerFragment.applyBlur`) is intentionally blurred at 256 px;
  its cache key was renamed to `nowplaying:blur:<id>:<radius>` so it cannot share a key prefix
  with the sharp cover key.

### 2. Seek-drag cancel X did nothing

- `MusicSlider` added the X as a sibling overlay button inside its `FrameLayout`. During a seek
  drag the inner `Material Slider`/`SeekBar` keeps the pointer target for the whole gesture, so
  the X never received a click/release; it also sat over the start of the track/time area.
- Aurora's non-squiggly Compose path had the same X: it was unreachable during the drag and its
  `onClick = { seek = null }` only cleared the preview; `onValueChangeFinished` still called
  `viewModel.seekTo(...)`.
- Lock screen and mini-player had the same dead X pattern.

## Fix summary

- **Cover sizing:** `ImageFragment` loads after the cover view is laid out and on size changes.
  The decode request is a square whose side is `max(view.width, view.height)`, capped to
  `max(screenWidth, screenHeight)` and `MAX_PLAYER_COVER_SIZE_PX = 2048` (bounded memory).
  Square pages decode 1:1 at display pixels; full-bleed `centerCrop` views get the larger side
  instead of a width-only square. The memory cache key still includes the requested size and
  artwork identity; request generations guard stale callbacks/palettes.
- **High-res offline fallback:** `AudioCoverFetcher` uses `ImageSize.LARGE` for requests whose
  requested pixel side is >= 600 px (Now Playing/detail headers) even when the preference is
  `medium`; `DeezerAlbum`/`DeezerTrack` parse optional `cover_xl` and prefer it over `cover_big`
  for `ImageSize.LARGE`.
- **Seek cancel pill:** new non-touchable window-level overlay (`SeekCancelPillOverlay`) for
  `MusicSlider` and Compose helper (`SeekCancelState` + `SeekCancelableSliderRow`) for Compose
  sliders. While dragging, a centered dark pill with X icon and text "Release here to cancel"
  appears just above the slider row: its bottom overlaps 10 dp of the row's empty top padding
  (above the thumb/track) and its top extends ~12 dp into the spacing above the row, centred
  between the time labels so it overlaps neither labels nor controls, portrait or landscape.
  Entering the pill highlights it (white); releasing there cancels:
  - `MusicSlider` restores `seekStartValue`, sends a synthetic `ACTION_CANCEL` to the inner
    widget (so `onStopTrackingTouch` does not commit), fires `onSeekCancelled`, haptic
    (`CONFIRM` API 30+, `LONG_PRESS` fallback) and `announceForAccessibility("Seek cancelled")`.
  - Compose rows set a pending-cancel flag during the pointer UP in the initial pass so
    `onValueChangeFinished` calls `consumeCancel()` and skips `seekTo`; haptic and a11y
    announcement are performed there.
  - Old X buttons are removed from `MusicSlider`, Aurora non-squiggly, lock-screen and
    mini-player. Tapping/holding without entering the pill still commits as before.

## Decisions

- Cover decode cap: `max(view.width, view.height)` bounded by the screen's longest side and
  2048 px. This can exceed the screen width only for tall/landscape full-bleed styles where a
  width-only square is the blur source; the hard 2048 px cap keeps every page bounded.
- Legacy lyrics/queue code untouched. Lock-screen and mini-player were included in the shared
  Compose seek-cancel helper because they exposed the same dead X button.
- No Room change, no new preferences, no ADR (bug fix + resource/quality correction).
- `cancel_seek_target` remains in `values/strings.xml` (still translated elsewhere); new English
  keys `seek_release_to_cancel` and `seek_cancelled` were inserted next to it.
- Build gate: all three flavor compile tasks passed; because Gradle ran the three Kotlin
  compilations in parallel and OOM'd the shared 4 GB Kotlin daemon (`Not enough memory to run
  compilation`), the gate was run with `GRADLE_OPTS=-Dorg.gradle.parallel=false` (no project
  config change).

## Doc deltas for the docs agent

### `docs/CODE_MAP.md`

Add new file entry:

- `ui/component/compose/SeekCancelPill.kt` — **Purpose:** Shared Compose seek-drag cancel
  affordance. **Responsibilities:** `SeekCancelState` (visible/armed pill state, pending-cancel
  handshake between pointer observer and `onValueChangeFinished`, `consumeCancel`, `hide`);
  `rememberSeekCancelState`; `SeekCancelableSliderRow` observing pointer events in the initial
  pass, drawing the centered "Release here to cancel" pill above the slider row, setting pending
  cancel on release over the armed pill and performing haptic + "Seek cancelled" accessibility
  announcement. **Consumed by:** `AuroraPlayerScreen`, `LockScreenPlayerScreen`,
  `MiniPlayerScreen`. **Notes:** Pill is decorative (`clearAndSetSemantics`) and laid out
  over the row's top padding; cancellation is only armed after a move enters the pill so plain
  taps still seek.

Add new file entry:

- `ui/component/views/SeekCancelPillOverlay.kt` — **Purpose:** Window-level cancel pill overlay
  for `MusicSlider`. **Responsibilities:** Builds a non-clickable/non-focusable rounded
  "Release here to cancel" TextView with X icon, adds it to the activity content frame above the
  seek bar, positions it centered over the anchor with 10 dp row overlap clamped to the content
  bounds, exposes `containsScreenPoint` (hit-tested against `MotionEvent.rawX/rawY`) and
  `setTargeted` highlight/hide; `View.performSeekCancelFeedback()` haptic helper. **Consumed by:**
  `MusicSlider`, `SeekCancelPill`. **Notes:** Does not consume touches, so the active drag keeps
  receiving pointer events; hidden/removed on stop, cancel and view detach.

Add/update entries:

- `ui/component/views/MusicSlider.kt` — **Responsibilities:** replace the old overlay cancel
  button with `SeekCancelPillOverlay` shown on tracking start (anchored above the slider);
  `dispatchTouchEvent` watches moves for pill hover and intercepts release over the pill or
  `ACTION_CANCEL`, restoring the drag-start value, dispatching a synthetic cancel to the inner
  widget, firing `onSeekCancelled`, haptic + accessibility announcement; normal release still
  commits. **Notes:** `isTrackingTouch`/`seekCancelled` reset on detach and widget re-inflation.
- `ui/screen/player/cover/page/ImageFragment.kt` — replace the fixed `widthPixels` square with
  layout-aware decode: waits for `player_image` layout, requests exact `Size(side, side)` where
  `side = max(view.width, view.height)` capped at the screen's longest side and 2048 px, reloads
  on layout-size changes, retains the size+artwork-identity memory cache key, and ignores stale
  request callbacks via a generation counter. **Notes:** View-sized decode removes centerCrop
  upscaling on full-bleed `FullCover`/`Gradient` pages and stops decoding full-screen bitmaps
  for the small Peek page.
- `coil/fetcher/AudioCoverFetcher.kt` — when a local cover is absent and a large image is
  requested (`options.size` side >= 600 px), use `ImageSize.LARGE` for the Deezer fallback even
  if the preferred image size preference is smaller. **Notes:** large requests get `cover_xl`
  (1000 px) when the API returns it.
- `data/remote/deezer/model/DeezerAlbum.kt` / `DeezerTrack.kt` — parse optional `cover_xl` and
  prefer it for `ImageSize.LARGE` before `cover_big`.
- `ui/component/base/AbsPlayerFragment.kt` — blurred backdrop memory-cache key is
  `nowplaying:blur:<songId>:<blurRadius>` (distinct from the sharp cover key).
- `ui/screen/player/aurora/AuroraPlayerScreen.kt` — `PlayerProgress` wraps its slider row in
  `SeekCancelableSliderRow`; the non-squiggly Compose `Slider` updates `SeekCancelState` and
  skips `seekTo` when `consumeCancel()` is true; the old X `AuroraIconButton` is removed
  (squiggly `MusicSlider` supplies its own overlay).
- `ui/screen/lockscreen/LockScreenPlayerScreen.kt` / `ui/screen/miniplayer/MiniPlayerScreen.kt`
  — their Compose seek rows use `SeekCancelableSliderRow`/`SeekCancelState`; dead X buttons
  removed; release on the pill cancels without calling `onSeekTo`/`onSeek`.

### `docs/FEATURES.md`

Add to the Now Playing section:

- "**Sharp covers** — the Now Playing cover is decoded at the cover view's actual pixel size
  (capped at the screen and 2048 px, reloaded on resize), so full-bleed styles and landscape are
  not upscaled from a width-sized bitmap and the Peek thumbnail no longer decodes full-screen
  art; online Deezer covers use the largest available image (`cover_xl`) for large requests
  instead of the preferred thumbnail size."
- "**Cancel a seek drag** — while dragging the seek bar a centered 'Release here to cancel' pill
  appears just above the slider row; moving the finger onto it highlights it and releasing there
  cancels the seek (position unchanged) with haptic feedback and a 'Seek cancelled' accessibility
  announcement. Works in Aurora, all legacy player styles, landscape, lock screen and
  mini-player; releasing elsewhere seeks as usual."

### `docs/MISSING_FEATURES.md`

No change (neither cover sharpness nor seek-drag cancellation was listed as missing).

### `AGENTS.md` (condensed code map)

In the `ui/` sections mention the shared seek-cancel helpers:

- `ui/component/compose/` — add `SeekCancelableSliderRow`/`SeekCancelState` (centered "Release
  here to cancel" pill with pending-cancel handshake for Compose sliders) and
  `ui/component/views/SeekCancelPillOverlay` (non-touchable window overlay for `MusicSlider`).
- `ImageFragment` decode note: view-sized exact decode (≤ screen side, ≤ 2048 px), reload on
  layout resize; online Deezer fallback prefers `cover_xl` for large requests.

### `docs/agents/domain.md`

No change (ADR count unchanged; no new ADR).
