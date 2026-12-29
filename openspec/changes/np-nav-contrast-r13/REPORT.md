# np-nav-contrast-r13 report — Non-current over-video Navigation contrast

## Change
`app/src/main/java/com/ssilencce/ui/screen/lyrics/VideoOverlayLyrics.kt`
- `NAV_SIDE_ALPHA`: `.60f` -> `.86f` (adjacent synced Navigation line)
- `NAV_FAR_ALPHA`: `.40f` -> `.70f` (farther synced Navigation lines)
- Added `VIDEO_TIGHT_SHADOW_ALPHA`/`VIDEO_WIDE_SHADOW_ALPHA` constants for the existing
  `.80/.65` base shadow and `NAV_SECONDARY_TIGHT_SHADOW_ALPHA = .95f` /
  `NAV_SECONDARY_WIDE_SHADOW_ALPHA = .82f` for non-current synced Navigation lines.
- `rememberVideoLyricsShadows(tightAlpha, wideAlpha)` takes optional alphas (defaults keep the
  exact previous `.80/.65` shadows).
- `VideoLyricLine` takes `shadowAlpha: Float = alpha`; only non-current synced Navigation lines
  (and their translations) pass the dedicated `.95/.82` shadow with `shadowAlpha = 1f` so the
  soft shadow is not attenuated by the translucent fill. Same 1.5 dp/4 dp and 2.5 dp/26 dp
  offsets/radii, same two Text layers, no box/panel/stroke/scrim and no extra draw layer.
- Current line stays 26 sp ExtraBold at 100 % with the `.80/.65` shadow; its translation keeps
  the prior alpha scaling. One-line view, plain lyrics block and plain Navigation, in-cover
  and non-video lyrics are unchanged.

## Contrast report
Method: `contrast_report.py` (run with `python openspec/changes/np-nav-contrast-r13/contrast_report.py`)
models the exact two stacked Compose `Text` layers per line (wide shadow black blur 26 dp /
dy 2.5 dp + white fill alpha; tight shadow black blur 4 dp / dy 1.5 dp + white fill alpha),
using Skia's radius-to-sigma shadow conversion (`sigma = radius * 0.57735 + 0.5 px`), a
SemiBold-weight glyph mask at 3x density (Segoe UI Bold stand-in), sRGB alpha compositing and
WCAG 2.1 relative luminance. The reported **local contrast ratio** is the contrast between the
median rendered stroke-centre pixel (glyph coverage >= 98 %) and the median surrounding
non-glyph halo pixel within 6 px of the strokes — the local backdrop the soft shadow creates,
which is what makes white text legible over bright video. (A fill-only comparison against the
nominal background is not meaningful for white-on-white: even the opaque current line is
1.00:1 against pure white before its shadow halo.)

| Line | Before (alpha, shadow) | After (alpha, shadow) | Pure white #FFFFFF before -> after | Light grey #CCCCCC before -> after |
| --- | --- | --- | --- | --- |
| Adjacent non-current (17 sp SemiBold) | 60 %, tight .48 / wide .39 | 86 %, tight .95 / wide .82 | **1.19:1 -> 1.95:1** | **1.78:1 -> 2.97:1** |
| Farther non-current (17 sp SemiBold) | 40 %, tight .32 / wide .26 | 70 %, tight .95 / wide .82 | **1.04:1 -> 1.65:1** | **1.42:1 -> 2.46:1** |
| Current line reference (26 sp ExtraBold, unchanged) | 100 %, tight .80 / wide .65 | same | 2.31:1 (unchanged) | 3.53:1 (unchanged) |

Median rendered pixel values (stroke / halo) from the model:
- Side before white: (232 / 213); after white: (239 / 173). Side before #CCC: (225 / 170);
  after #CCC: (239 / 139).
- Far before white: (231 / 227); after white: (221 / 173). Far before #CCC: (215 / 181);
  after #CCC: (219 / 139).
- Current white: (255 / 170); current #CCC: (255 / 136).

Current line stays clearly dominant: 26 sp ExtraBold at 100 % fill vs 17 sp SemiBold at 86 % /
70 %, and the model keeps the current line's local contrast above both non-current tiers on
both backgrounds.

API 31+ vs below: host blur (RenderEffect ~10 dp on API 31+) smooths the video but does not
darken a uniform bright frame, so the pure white/light grey model is the API 31+ worst case;
on API < 31 the existing light 10-28 % radial black vignette only darkens the backdrop further
and is unchanged. No device/emulator was used because no `DEVICE_LEASE.md` was granted; build
verification is recorded below.

## Build
Three serial one-slot compile gates through `.orchestra/build-gate.ps1` passed:
- `:app:compileGithubDebugKotlin` — `BUILD SUCCESSFUL in 5m 26s` (exit 0)
- `:app:compileFdroidDebugKotlin` — `BUILD SUCCESSFUL in 5m 5s` (exit 0)
- `:app:compilePlaystoreDebugKotlin` — `BUILD SUCCESSFUL in 4m 52s` (exit 0)

Touched Kotlin formatted with `scripts/ktlint.ps1 format` (project ktlint 1.8.0). No device
or emulator was used (no `DEVICE_LEASE.md` granted); no strings, preferences, dependencies,
schema, version or tests were touched. Self-review confirmed the delta vs `.orchestra/PATCH_BASE`
is limited to `VideoOverlayLyrics.kt` plus this change's `openspec/changes/np-nav-contrast-r13/`
notes (inherited `es-1-r13` files untouched).
