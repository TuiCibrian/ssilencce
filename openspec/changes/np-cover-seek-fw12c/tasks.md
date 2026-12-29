# Tasks

- [x] Audit Now Playing cover loading: ImageFragment, CoverPagerFragment, Aurora player host/backdrop, CoverProvider, ShareCardCovers, PaletteProcessor, SongVideoView, blur backdrop, Deezer fallback.
- [x] Decode the Now Playing cover at the cover view's measured pixel size (square side = max dimension), capped at the screen side + 2048 px memory bound, and reload on view resize.
- [x] Keep size-aware artwork-identity memory cache key; guard stale request callbacks; separate blur backdrop cache key.
- [x] Request high-resolution Deezer covers (`cover_xl` / `cover_big`) for large image requests and parse `cover_xl` in album/track models.
- [x] Redesign seek cancel target as a centered "Release here to cancel" pill above the slider row that works during an active drag.
- [x] Make releasing on the pill cancel in MusicSlider (legacy styles + Aurora squiggly): restore drag-start value, stop inner widget without commit, `onSeekCancelled`, haptic + accessibility announcement.
- [x] Make releasing on the pill cancel for Compose sliders via shared `SeekCancelState` / `SeekCancelableSliderRow` (Aurora non-squiggly, lock screen, mini player); remove old X buttons.
- [x] Remove the old overlapping X button from MusicSlider and Aurora; add English strings next to related strings.
- [x] Format every touched Kotlin file with project ktlint.
- [x] Run the shared two-slot build gate for `:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin` (passed; sequential with `-Dorg.gradle.parallel=false` because parallel flavors OOM'd the 4 GB daemon).
- [x] Self-review diff and write proposal/tasks/DOCS_DELTA/STATUS.
