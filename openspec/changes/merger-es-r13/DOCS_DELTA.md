# DOCS_DELTA — merger-es-r13 (merge notes only)

This is a merge-only integration; it adds no feature, refactor, dependency, schema or version
change. No maintained docs were edited by this worker.

## Source slugs and merged patches

- `es-merge-r13` — `patches/es-merge-r13.patch` (filtered worker result
  `4e3cc37da7b3ef9ba8cbcfeeb5564b0f5a17dcfc`, base tree
  `5568bc0f3a45fb809ae42d788ddf4e93981b861c`): merged neutral Spanish overlay, removed the four
  temporary part XMLs, 11 hardcoded-English fixes, Spanish picker entries.
- `np-video-seek-r13` — coordinator-supplied completed `patches/np-video-seek-r13.patch`:
  seekable thin progress bar in the hidden video bar / lyrics Navigation, legacy chrome pointer
  hold, seek sheet-drag lock.
- Both were merged onto parent tree `30e5a39780b92c1b4bcf65105eeaa66c196701cf` (which already
  includes `queue-block-drag-r13`, `backup-big-videos-r13`, `np-nav-contrast-r13` and es-1..4).

## Documentation to apply

Apply both source documentation deltas together:

- `openspec/changes/es-merge-r13/DOCS_DELTA.md`
- `openspec/changes/np-video-seek-r13/DOCS_DELTA.md`

No additional bullet is required from this merge. Both source reports/DOCS_DELTA files are kept
in tree.

## Resolved/preserved paths

- `app/src/main/java/com/ssilencce/ui/screen/lyrics/VideoOverlayLyrics.kt` — shared overlap:
  keeps all `np-nav-contrast-r13` Navigation contrast changes (`NAV_SIDE_ALPHA = .86f`,
  `NAV_FAR_ALPHA = .70f`, secondary shadow constants `.95f/.82f`, `rememberVideoLyricsShadows`
  parameters and `shadowAlpha` on dimmed lines) and `np-video-seek-r13`'s `VideoThinSeekBar`
  bottom bar / `VideoNavigationLayout` `Box` layout.
- `app/src/main/res/values/strings.xml` — keeps `backup-big-videos-r13` changes and adds the 11
  `es-merge-r13` base keys; `app/src/main/res/values/arrays.xml` keeps the third Spanish picker
  entry; `app/src/main/res/values-es/strings.xml` is the merged neutral Spanish file (2150
  resources) and `strings_part1..4.xml` are removed.
- Queue block-drag paths were not present in either incoming patch and remain untouched:
  `ui/screen/queue/QueueBlockDragOverlay.kt`, `QueueReorderDrag.kt`, `QueueScreen.kt` (stable
  list-level pointer owner, `rememberUpdatedState(QueueBlockDragHost)`, `blockDragHandleBounds`
  window-coordinate registry, floating overlay rendering, drop/index remaps preserved).
- `es-merge-r13` Kotlin string-localization paths: `core/appwidgets/CardWidget.kt`,
  `FullWidget.kt`, `SsilencceGlanceWidget.kt`, `WidgetComponent.kt`, `extensions/ContextExt.kt`,
  `extensions/IntentExt.kt`, `ui/component/compose/TipView.kt`,
  `ui/screen/equalizer/EqualizerScreen.kt`, `ui/screen/error/ErrorActivity.kt`,
  `ui/screen/scrobbling/ScrobblingServiceLoginFragment.kt`,
  `ui/screen/tageditor/SongTagEditorActivity.kt`.
- `np-video-seek-r13` Kotlin paths: `ui/component/base/AbsPlayerFragment.kt`,
  `AbsSlidingMusicPanelActivity.kt`, `ui/component/compose/SeekCancelPill.kt`,
  `ui/screen/player/video/VideoChromeAutoHide.kt`, `VideoHiddenControls.kt`,
  `VideoThinSeekBar.kt`.

## Decisions

- No Spanish additions were needed for `np-video-seek-r13`: its DOCS_DELTA and patch reuse only
  existing English resources (`mini_player_seek_position`, `seek_release_to_cancel`,
  `seek_cancelled`) and add no new/changed strings. Coverage remains 2150 `values-es` resources
  and 147 justified skips.
- `values-es-rES` and `values-es-rUS` remain byte-identical; only `values-es` and the two base
  `values/` files changed for strings/arrays.
- Both `git apply --3way` applications were clean; no conflict markers or manual conflict edits.
