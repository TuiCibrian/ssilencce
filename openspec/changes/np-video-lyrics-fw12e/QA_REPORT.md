# QA_REPORT — np-video-lyrics-fw12e

## Status

Source implemented off-device. `.orchestra/DEVICE_LEASE.md` was **NOT GRANTED** (and the
coordination update confirms queue-persist retains the sole silent lease, then play-from-list,
drag, NP), so no emulator/device command, screenshot or on-device measurement was executed.
Pending device work for final QA on the assigned APK: before/after screenshots of Aurora and
legacy fullscreen video (default and lyrics), white + busy fixture frame contrast measurement,
compact/landscape/Peek layouts, inline + fullscreen lyrics 3-line/expand/collapse timing and
TalkBack/reduce-motion checks, and In cover/no-video regression screenshots.

## Implemented

1. **Lighter UI (decision 3A)**
   - Aurora: `Modifier.songVideoBackdrop` replaces `SongVideoBackdropScrim`/uniform scrims.
     Soft black vertical top/bottom gradients on the full-panel bounds (drawn behind padded
     content) with transparent centre; portrait, landscape (right-side controls) and compact
     (Peek/Plain) ramps. `LocalTextStyle` shadow and `LocalSongVideoBackdrop` icon halo shadows
     on player texts/icons while the fullscreen backdrop is active; no `lyrics` scrim branch.
   - Legacy: `SongVideoScrimView` now draws only soft surface-colour top (22 %) and bottom
     (from 36 %) gradients with transparent centre; `show()`/`releaseAndHide()` apply/clear
     TextView shadows; Full cover/Gradient masks are hidden while the fullscreen clip is
     active.
2. **Lyrics over video (decision 2C)**
   - New `VideoOverlayLyrics.kt` used by both inline lyrics and the fullscreen lyrics overlay
     only when fullscreen video is active: collapsed 3-line synced view (current large centred
     in tight dark 0.68 pill + shadow, prev/next small/dim 74 % white in tight pills, blank
     lines skipped, current-line translation shown when enabled), unsynced short scrollable
     block (max 340x220 dp dark pill), tap expands full list over local rounded dark 0.84
     backdrop (top inset = existing 72 dp clearance, 8 dp sides/bottom), ~4 s collapse timer
     restarted by any pointer event/scroll (450 ms throttle) or selection, Back collapses,
     selection keeps expanded.
   - Accessibility: collapsed composable exposes current line (with translation) as
     contentDescription + polite live region, role Button, stateDescription "Three-line view",
     expand onClick label "Show full lyrics"; expanded wrapper exposes stateDescription "Full
     lyrics" and collapse onClick action "Collapse lyrics". Reduce-motion
     (`rememberAuroraMotionScale(true, ANIMATE_PLAYER_CONTROL)`) disables the Crossfade and
     smooth-progress frame loop.
   - Fullscreen lyrics overlay becomes transparent while the clip plays; `AbsPlayerFragment`
     hides all siblings except the video host container and the overlay (restored on close), and
     the overlay draws soft top (148 dp, 0.82→0) and bottom (196 dp, 0→0.90) gradients behind
     the top controls/transport.
   - Normal lyrics UI (no video or In cover mode) path is unchanged.
3. Strings only in `app/src/main/res/values/strings.xml`:
   `lyrics_video_expand`, `lyrics_video_collapse`, `lyrics_video_state_three_lines`,
   `lyrics_video_state_full`.

## Verification actually performed (off-device)

- Formatting: `scripts/ktlint.ps1 check` on all 11 touched Kotlin files + new
  `VideoOverlayLyrics.kt` — OK (exit 0 each).
- Analytic worst-case white-frame contrast (sRGB compositing, WCAG 2.x relative luminance):
  - Aurora muted `#A5A5A5` (L≈0.376) needs background L ≤ 0.0447 for 4.5:1 (black alpha ≥ 0.77
    over white). Portrait bottom ramp reaches alpha 0.82 at 0.61 h / 0.88 at 0.68 h (default
    metadata starts ~0.70 h of content: contrast ≈ 5.1–8.9:1), top strip 0.82 at 0 h.
  - Legacy bottom ramp reaches 0.80 at ~0.53 h and 0.88 at ~0.58 h; over a white frame black
    surface at 0.81 gives bg L≈0.049; white primary content ≈ 5.1:1+, dark-on-light themes
    gain contrast from the light surface fade.
  - Collapsed lyric pills: black 0.68 over white gives bg value 0.32 (L≈0.083); white current
    line 8.5:1; white 74 % prev/next composited ≈ 5.1:1; expanded local backdrop 0.84: white
    ≈ 9.1:1, white 62 % inactive ≈ 6.5:1. These are calculations, not device pixels.
- Compile gate (all three flavors, shared two-slot `build-gate.ps1`
  `:app:compileGithubDebugKotlin :app:compileFdroidDebugKotlin :app:compilePlaystoreDebugKotlin`):
  **BUILD SUCCESSFUL, exit 0** (log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\np-video-lyrics-fw12e.log`:
  github/fdroid UP-TO-DATE from the same final inputs, playstore executed; no `e:` errors).
  Earlier failures were (a) two fixed Kotlin API errors (`clearShadowLayer` ->
  `setShadowLayer(0...)`; mixed Color/Brush background overload), and (b) external daemon-stop
  interruptions plus unrelated `ReplayGainScanActivity`/`ScheduledRepeatChip` backend OOM during
  the shared multi-worker period; retried after memory freed. `./gradlew --stop` run after the
  green gate (2 daemons stopped).
- No Room/schema, version, test, README, metadata, contributor, locale or maintained-doc edits.
- Focused diff vs `.orchestra/PATCH_BASE` (tree 5e589e39): 11 modified tracked files + new
  `VideoOverlayLyrics.kt` + openspec notes; no debug code.

## Device / final-QA pending (not PASS)

- Before/after screenshots (Aurora + legacy, default / lyrics collapsed / expanded / In cover).
- White + busy fixture frame pixel contrast and centre video visibility.
- Real gesture timing of 3-line tap-expand (~4 s), interaction restart, Back/selection,
  TalkBack focus/announcements, reduce-motion (animator scale 0 / Animate controls off).
- Legacy mask hide/restore on Gradient/FullCover, hidden-chrome fullscreen overlay, resume/hide
  lifecycle, and no-video/In-cover normal lyrics regression.
- Data preservation/restore and device stop belong to the assigned QA lease; not performed here.
