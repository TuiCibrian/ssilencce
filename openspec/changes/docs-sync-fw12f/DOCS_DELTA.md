# DOCS_DELTA - docs-sync-fw12f

Final documentation sync for `avatar-crop-load-fw12f` and `np-video-autohide-fw12f`, reconciled
against the integrated source tree and their `DOCS_DELTA.md`/`QA_REPORT.md`. Docs-only role: no
app source, resource, configuration, version, test, README, metadata, contributor, translation
or history file was touched, and no device/emulator or build was run (parent runs full5gate).

## Applied

- `docs/FEATURES.md`
  - **Song videos and GIFs** (section 7): documented fullscreen-video-only option-C auto-hide
    (shown on enter/song/panel/tap/interaction; 4 s timer; 200 ms fade or instant at animator
    scale 0; blocked by menus/sheets/dialogs/window unfocus, seek drag, pointer hold, lyrics
    Navigation mode and TalkBack/touch exploration; hidden state Title - Artist unless lyrics
    visible plus 2 dp progress line; consuming tap catcher reveals without triggering a
    control); scrim-free reading/karaoke/navigation restyle (26 sp ExtraBold current, 17 sp
    SemiBold 60 % neighbours, -0.01em, double soft shadow via stacked layers, no pills/box;
    30 sp karaoke current line when chrome hidden; tap opens persistent Navigation mode with
    full list/adjacent 60 %/farther 40 %, seek-on-tap, selection, close, minimal bottom bar,
    Back to current line pill; API 31+ RenderEffect ~10 dp blur or API <31 light 10–28 %
    radial vignette; full-screen hosted inline over-video lyrics for Aurora/legacy; transparent
    fullscreen overlay with hidden chrome; host-unavailable fallback normal cover-tinted
    backdrop with controls visible and no auto-hide; non-video/In-cover unchanged). Replaced
    only the stale fw12e compact-three-line/dark-pill/~4 s-expand wording.
  - **Shared image crop/adjust editor** (section 9): documented intent/data/ClipData read-grant
    forwarding with legacy extra fallback, off-main bounded decode working side
    `max(maxDimension, 1024)` capped 2048, API 28+ software `ImageDecoder` with target sample
    size from `ImageInfo.size` and sampled `BitmapFactory` + full EXIF fallback (bounds null no
    longer treated as open failure), genuine undecodable sources closing with
    `image_crop_load_failed`/logged under `ImageCropProcessor`, export failure
    `image_crop_save_failed` keeping the editor open, and unchanged Cancel/failure behavior.

- `docs/CODE_MAP.md`
  - Amended canonical entries in place: `InlineLyrics.kt`, `LyricsTopControls.kt`,
    `InlineLyricsFullscreen.kt`, `SongVideoBackgroundHost.kt`, `AuroraSongVideoScrim.kt`,
    `CoverPagerFragment.kt`, `AuroraPlayerScreen.kt`; fw12d/updated-light-video entries;
    `VideoOverlayLyrics.kt`; `ImageCropActivity.kt`, `ImageCropProcessing.kt`,
    `ImageCropModels.kt`, `ImageCropLaunchers.kt`; `res/values/strings.xml`.
  - Added new section `### 2026-12 run12 fw12f additions and updates` with the new
    `ui/screen/player/video/VideoChromeAutoHide.kt` entry, remaining updated entries
    (`PlayerViewModel`, `AbsPlayerFragment`, `AbsPlayerControlsFragment`,
    `AuroraPlayerFragment`, lyrics/video files, strings, imagecrop files) and
    source/evidence verification (including inherited emulator QA limits).

- `AGENTS.md` - Updated player/, player/aurora/, lyrics/, imagecrop/ and res/values/ condensed
  code-map bullets (VideoChromeAutoHide/legacy controller, fullscreen-video auto-hide rules,
  scrim-free video lyrics + blur/vignette, crop URI grant/decode/error paths, new fw12f
  strings and legacy fw12e keys kept for translated-locale coverage).

- `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` - Status/Decision/
  Consequences/Related amended for fw12f: fullscreen-video-only auto-hide contract and holds,
  restyled reading/karaoke/navigation lyrics, API 31+ blur vs API <31 light vignette,
  full-screen hosted inline over-video lyrics, transparent fullscreen overlay, host-unavailable
  fallback, unchanged non-video/In-cover behavior, and honest emulator evidence/limits
  (no physical POCO validation).

- `docs/architecture/ADR-080-song-videos-and-edits-export.md` - Status and lifecycle decision
  updated from compact-three-line lyrics to the fw12f auto-hide + scrim-free restyle wording
  (points to ADR-087).

- `docs/agents/domain.md` - ADR-087 summary updated and a final sentence added for the fw12f
  fixes; ADR list count remains 89 (no new ADR, ADR-001 through ADR-089).

## Decisions / corrections

- No new ADR: `avatar-crop-load-fw12f` is an ordinary bug fix in the shared crop editor path
  (not an architectural change) and `np-video-autohide-fw12f` extends the existing ADR-080/
  ADR-087 fullscreen-video lifecycle/light-UI decisions. ADR count and `docs/agents/domain.md`
  list remain 89.
- Corrected stale fw12e wording only where fullscreen video replaced it (compact three-line
  pills, dark 0.84 backdrop, ~4 s expand, `rememberLyricsVideoScrim` fallback). General
  non-video/In-cover inline lyrics controls and fullscreen expand/collapse descriptions were
  kept accurate. The old fw12e `lyrics_video_expand`/`_collapse`/`_state_three_lines`/
  `_state_full` keys are documented as kept only for existing translated-locale coverage with
  no source references; the four new English fw12f navigation strings are listed.
- Evidence wording was tempered per brief: no physical POCO/HyperOS validation is claimed;
  picker QA is reported only for the emulator system Photo Picker entries actually exercised
  (avatar, playlist cover create/edit, artist image); `GetContent`/`OpenDocument`, corrupt
  files and rotation/gesture QA were not separately device-exercised. Video QA is inherited
  from the silent API 36 emulator (six screenshots, menu 5.5 s hold, TalkBack >6 s hold, legacy
  Default smoke test); API <31 vignette, other legacy styles, legacy navigation/selection and
  system Back closing navigation are recorded as not separately device-tested; no physical
  POCO feel validation.
- Source-review correction: the inherited source's `AuroraSongVideoScrim`/`SongVideoBackgroundHost`
  use measured control-anchored gradients (not the older fixed portrait/landscape ramps
  quoted in earlier docs); updated entries describe the actual measured behavior. The
  source also contains no `rememberLyricsVideoScrim`/`setLyricsMode` or references to the old
  fw12e lyric keys, matching the fw12f replacement.
- Shared picker evidence limitations recorded in CODE_MAP/ADR-087 consequences only; no false
  universal picker claim in `docs/FEATURES.md`.

## Verification

- Diff scope: only `AGENTS.md`, `docs/CODE_MAP.md`, `docs/FEATURES.md`,
  `docs/agents/domain.md`, `docs/architecture/ADR-080-song-videos-and-edits-export.md`,
  `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` and
  `openspec/changes/docs-sync-fw12f/`.
- Checked source symbols: `ImageCropActivity.intent`/`onCreate` (Intent.data/ClipData/read
  grant + extra fallback; load-failed result; `showToast`), `ImageCropScreen` IO decode/export
  and working side, `ImageCropProcessor.decodeBounded`/`decodeWithImageDecoder`/`decodeSampled`/
  `export`/`writeCacheFile`, `ImageCropContract`/`ImageCropResult`, `ImageCropLaunchers`;
  `VideoChromeAutoHide` (`VIDEO_CHROME_AUTO_HIDE_MS=4000`, `VIDEO_CHROME_FADE_MS=200`,
  animations/touch exploration helpers, tap catcher, `LegacyVideoChromeController`),
  `VideoOverlayLyrics` (reading/karaoke/navigation, vignette, labels), `AuroraPlayerScreen`
  (timer/blocked conditions/alpha/hidden overlay), `InlineLyricsFullscreen`
  (`FullscreenVideoLyricsSurface`), `InlineLyrics`/`CoverLyricsScreen`,
  `AbsPlayerFragment`/`AbsPlayerControlsFragment`/`AuroraPlayerFragment`,
  `SongVideoBackgroundHost.setChromeVisible`/`setSoftBlur`, `AuroraSongVideoScrim`,
  `CoverPagerFragment.applyVideoHostChromeState`, `PlayerViewModel` flows, strings.
- Released docs built/compiled? No build was run by this docs-only role per brief; parent runs
  full5gate after report/source-doc harvest. Whitespace/encoding check performed on edited files.
