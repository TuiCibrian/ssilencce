# DOCS_DELTA — np-nav-contrast-r13

## docs/FEATURES.md
In the **Song videos and GIFs** bullet, replace the phrase:

`A stronger double text shadow (0/1.5 dp/4 dp 80 % plus 0/2.5 dp/26 dp 65 % black) is applied to the line, translation and navigation list with no box, panel, stroke or full-panel scrim; the one-line lyric block is not clipped to its text bounds, so the wide 26 dp shadow fades smoothly on every side (translucency for translation lines, plain lines and non-current Navigation lines is applied in the text and shadow colors, never with a `graphicsLayer` alpha, so the 26 dp wide shadow is never clipped on any line).`

with:

`A stronger double text shadow (0/1.5 dp/4 dp 80 % plus 0/2.5 dp/26 dp 65 % black) is applied to the line, translation and navigation list with no box, panel, stroke or full-panel scrim; the one-line lyric block is not clipped to its text bounds, so the wide 26 dp shadow fades smoothly on every side (translucency for translation lines and plain lines is applied in the text and shadow colors, never with a `graphicsLayer` alpha, so the 26 dp wide shadow is never clipped on any line). In synced Navigation over video the current line stays 26 sp ExtraBold at 100 % with that base shadow, while non-current lines use a higher fill alpha (adjacent 86 %, farther 70 %; translation 80 % of the line alpha) and a dedicated full-strength local shadow (tight black 95 % / 4 dp blur plus wide black 82 % / 26 dp blur, the same offsets/radii, not attenuated by the fill alpha) so they stay readable over pure white or light grey video on API 31+ (host blur only smooths, never darkens) and below (the light radial vignette is unchanged); the one-line view, plain lyrics block/Navigation and in-cover or non-video lyrics keep their existing alphas and shadows.`

## docs/CODE_MAP.md
1. In the `ui/screen/lyrics/VideoOverlayLyrics.kt` entry (fw12e "New files" section), replace:

`stronger double shadow (`tight` black .80/1.5 dp offset/4 dp blur + `wide` black .65/2.5 dp offset/26 dp blur on two stacked `Text` layers) on line/translation/Navigation list; the one-line lyric block has no `clipToBounds()` so the wide shadow fades on all sides, and translucency goes into the text and shadow colors for every line (translation, plain and non-current Navigation; no `graphicsLayer` alpha), so the 26 dp wide shadow is never clipped on any line; no box, pill, stroke or full-panel scrim.`

and:

`full list (`LazyColumn`, top/bottom spacers, current 26 sp ExtraBold full alpha, adjacent non-current 60 %, farther 40 %, 14 sp translation, tap seeks `line.start - offset` clamped >=0, long-press selection/highlight; `anchorLineIndex` keeps the previous/next non-blank line only as scroll/highlight anchor during gaps)`

with:

`stronger double shadow (`tight` black .80/1.5 dp offset/4 dp blur + `wide` black .65/2.5 dp offset/26 dp blur on two stacked `Text` layers) on line/translation/Navigation list; the one-line lyric block has no `clipToBounds()` so the wide shadow fades on all sides, and translucency goes into the text and shadow colors for every line (translation, plain and non-current Navigation; no `graphicsLayer` alpha), so the 26 dp wide shadow is never clipped on any line; `VideoLyricLine` takes `shadowAlpha: Float = alpha` so non-current Navigation can keep a full-strength shadow while its fill is translucent; no box, pill, stroke or full-panel scrim.`

and:

`full list (`LazyColumn`, top/bottom spacers, current 26 sp ExtraBold full alpha, adjacent non-current 86 %, farther 70 %, 14 sp translation at 80 % of the line alpha, tap seeks `line.start - offset` clamped >=0, long-press selection/highlight; `anchorLineIndex` keeps the previous/next non-blank line only as scroll/highlight anchor during gaps); non-current synced Navigation lines use a dedicated full-strength soft local shadow (`NAV_SECONDARY_TIGHT_SHADOW_ALPHA = .95`, `NAV_SECONDARY_WIDE_SHADOW_ALPHA = .82`, same 1.5 dp/4 dp and 2.5 dp/26 dp offsets/radii) decoupled from the fill alpha via `shadowAlpha = 1f` (current line keeps the base `.80/.65` shadow and translation scaling), while plain Navigation, the plain block, one-line view and in-cover/non-video lyrics are unchanged`

2. In the fw12g `ui/screen/lyrics/VideoOverlayLyrics.kt` entry, after `NAVIGATION_TOP_FADE_HEIGHT = 32.dp`; add the constants and note:

`NAV_SIDE_ALPHA = .86f`, `NAV_FAR_ALPHA = .70f`, `VIDEO_TIGHT_SHADOW_ALPHA = .80f`, `VIDEO_WIDE_SHADOW_ALPHA = .65f`, `NAV_SECONDARY_TIGHT_SHADOW_ALPHA = .95f`, `NAV_SECONDARY_WIDE_SHADOW_ALPHA = .82f`; `rememberVideoLyricsShadows(tightAlpha, wideAlpha)` receives the dedicated non-current Navigation shadow in `SyncedNavigationLyrics` (run-13 contrast fix), and `VideoLyricLine` `shadowAlpha` keeps that shadow full strength while the one-line, plain and current-line paths keep the prior values.

3. In the fixer "H3 translucent-line shadow clipping" note, change:

`translucency is applied to text and shadow colors (wide shadow alpha multiplied by the line alpha) so translation, plain and non-current Navigation lines keep the full unclipped 26 dp shadow.`

with:

`translucency is applied to text and shadow colors (wide shadow alpha multiplied by the line alpha, or by `shadowAlpha` where a full-strength local shadow is needed) so translation, plain and non-current Navigation lines keep the full unclipped 26 dp shadow; non-current synced Navigation lines now pass `shadowAlpha = 1f` with the stronger `.95/.82` secondary shadow (`np-nav-contrast-r13`).`

## AGENTS.md
In the `lyrics/` bullet, replace `translucency applied in text/shadow colors for every line (no `graphicsLayer` alpha)` with `translucency applied in text/shadow colors for every line (no `graphicsLayer` alpha; non-current synced Navigation lines use 86 % adjacent / 70 % farther fill with a dedicated full-strength .95/.82 soft local shadow so they stay readable over very bright video, current line keeps .80/.65 and stays dominant)`. No other AGENTS.md changes.

## docs/MISSING_FEATURES.md
No change required.

## docs/agents/domain.md
No change required.

## ADR
No architectural decision; no new ADR. Optional: `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` may append that non-current synced Navigation lines use the higher fill alphas and dedicated `.95/.82` local shadow decoupled from fill alpha, still with no box/panel/stroke/scrim.

## Decisions
- Kept white text and the existing two-layer soft shadow (same offsets/blur radii) because boxes, panels, strokes and a uniform full-panel scrim are rejected; over pure white/light grey the useful contrast comes from the local shadow halo, so shadow strength is decoupled from the low fill alpha instead of adding new drawing layers.
- Chose adjacent 86 % / farther 70 % and secondary shadow .95/.82: the current line remains 26 sp ExtraBold at 100 % with its base .80/.65 shadow (larger, bolder, brighter), while non-current lines improve local contrast substantially over both pure white and light grey.
- Plain lyrics (block and plain Navigation), the one-line view, synced current line, in-cover and non-video lyrics are untouched.
- No emulator used: no `DEVICE_LEASE.md` was granted at the time of work; contrast was reported with an off-device Pillow/numpy compositing model (`contrast_report.py`) reproducing the two stacked Compose Text layers, Android shadow radius-to-sigma conversion and WCAG 2.1 luminance.
