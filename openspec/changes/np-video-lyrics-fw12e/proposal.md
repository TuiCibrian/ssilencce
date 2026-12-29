# np-video-lyrics-fw12e

## Why

Now Playing with a Fullscreen background song video still dims the whole panel with a
uniform dark scrim (black 0.84-0.94 over lyrics and a strong full-panel gradient otherwise),
including legacy styles; the clip is barely visible outside a small strip. Lyrics over the
video use the normal full list on top of that scrim instead of a compact readable overlay,
and the top area is special-cased by the previous scrim/clearance rules.

## What Changes

1. **Lighter video UI (decision 3A)** — remove the uniform full-panel scrim for both Aurora
   and legacy Now Playing styles. Draw only soft gradients at the top (header/controls) and
   bottom (title/seek/controls), with the centre/upper band transparent so the video stays
   clearly visible, and add text/icon shadows over video. Legacy Full cover/Gradient surface
   masks are hidden while the fullscreen backdrop plays so they do not double-darken the clip.
   Gradient alpha values keep controls at WCAG AA on a worst-case white frame (and remain
   readable on busy frames). The top area is no longer special-cased: the top gets the same
   soft gradient/shadow treatment as the bottom (no transparent-top-only branch).
2. **Lyrics over video (decision 2C)** — when lyrics are shown over an active Fullscreen
   background clip (inline lyrics and the fullscreen lyrics overlay), replace the full list
   with a compact three-line view: one large centred current line with a tight dark pill and
   shadow, previous/next lines small and dim above/below (synced follows time); unsynced
   lyrics show a short scrollable block with the same pill treatment. Tapping expands the
   full lyrics list for ~4 s over a local dark rounded backdrop, then collapses; any
   scroll/interaction/selection restarts the timer. TalkBack reads the current line and
   exposes expand/collapse actions and state; reduce-motion disables the expand/collapse and
   smooth-progress animations. The fullscreen lyrics overlay becomes transparent over the
   clip while hiding the underlying player chrome, and draws its own soft top/bottom
   gradients for the top controls and transport. Normal lyrics UI (no video or In cover
   mode) is unchanged.
3. Strings only in `app/src/main/res/values/strings.xml`; no Room, version, test or
   maintained-doc changes (recorded in DOCS_DELTA.md).
