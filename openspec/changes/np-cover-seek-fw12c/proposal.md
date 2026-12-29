# Now Playing cover quality + seek-drag cancel target (run 12 fix wave 3)

## Why

- Now Playing covers looked blurry/low-res. `ImageFragment` asked Coil for a fixed
  `widthPixels` square with `Precision.EXACT` instead of the cover view's real measured pixel
  size: tall/landscape full-bleed styles (`FullCover`, `Gradient`) upscaled that square through
  `centerCrop`, while small pages (`Peek`) decoded a full-screen bitmap. When a song has no
  local artwork, the Deezer fallback also used the `preferred_image_size` preference (default
  `medium` = 250 px, max `cover_big` = 500 px), so full-screen covers were scaled up from a
  thumbnail.
- Dragging the seek bar showed an X button that could not cancel: the inner `Slider`/`SeekBar`
  owns the pointer stream for the whole drag, so the sibling button never received the release;
  the Aurora Compose X merely cleared the preview state and did not stop `onValueChangeFinished`
  from seeking.

## What Changes

- `ImageFragment` waits for the cover view layout, requests an exact square decode sized to the
  view's real pixel size (`max(width, height)`, capped at the screen's longest side and a
  2048 px memory bound), keys the memory cache by that size + artwork identity, and reloads when
  the view resizes (rotation, style/Aurora panel size change). Failed/older requests cannot
  apply a stale palette or cache entry. The legacy blurred backdrop uses its own
  `nowplaying:blur:id:radius` key.
- `AudioCoverFetcher` requests high-resolution online covers (Deezer `cover_xl` when available,
  then `cover_big`) for large image requests instead of the small preferred-size thumbnail;
  `DeezerAlbum`/`DeezerTrack` parse `cover_xl`.
- Seek cancellation:
  - A centered pill "Release here to cancel" (with X icon) appears just above the slider row
    while dragging, inside the row's top padding so it does not cover the time labels, track or
    thumb, and does not cover controls in either Aurora or legacy layouts, portrait or landscape.
  - Releasing the pointer on the pill cancels the seek: the preview/value snaps back to the
    drag-start value, playback position is unchanged, the inner widget's drag is cancelled
    without committing, and the app performs cancel haptic feedback plus a
    "Seek cancelled" accessibility announcement. Releasing anywhere else commits as before.
  - `MusicSlider` (all legacy XML player styles and Aurora's squiggly seek bar) owns a
    window-level non-touchable pill overlay and watches `dispatchTouchEvent` for pointer moves
    and release; Compose sliders (Aurora non-squiggly, lock-screen, mini-player) use the shared
    `SeekCancelableSliderRow` / `SeekCancelState` helper observing pointer events in the initial
    pass. The old X buttons are removed. Lockscreen and mini-player use the same helper so their
    identical dead X controls are fixed too.
- No Room schema change, no new preferences, English `values/strings.xml` only (new
  `seek_release_to_cancel` and `seek_cancelled` next to the preserved `cancel_seek_target`).
