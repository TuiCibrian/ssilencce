# ADR-087: Per-Song Song-Video Config, Crop Editor and Fullscreen-Lyrics Lifecycle

## Status

Accepted (run 12 fw12d, 2026-12). Amends ADR-080 (song videos and edits export). Related
decisions: ADR-003 (flavors), ADR-008 (Room derived data), ADR-025 (cover-art hierarchy),
ADR-043/ADR-048 (scheduled and selective backup), ADR-047 (live SharedPreferences restore),
ADR-074 (inline fullscreen lyrics), ADR-084 (Aurora feedback). Room stays **v12**; no schema,
preference key, permission or dependency is added. Factual sync after review-fw12d fixers
(GIF preflight, accessible editor controls, reliable Done save, symmetric config cap,
non-blocking snapshot/revision) and rereview-fw12d fixer (decoder-retention/extension GIF
budgets, loaded-config display actions and menu labels): no new architectural decision.
Run 12 fw12e moved fullscreen-video lyrics to the light UI (no full-panel dark scrim).
Run 12 fw12f adds 4 s auto-hiding chrome over an active Fullscreen background clip only
(200 ms or instant fade, tap-to-reveal, blocked by menus/sheets/dialogs/seek drag/pointer
hold/lyrics Navigation/touch exploration). Run 12 fw12g replaces the over-video lyric layout
with one always-identical one-line synced view (real active line only; blank lines and the
intro draw nothing; 30 sp ExtraBold + translation, stronger double shadow, no box/panel/scrim)
centered in the measured free band above visible controls or at screen center when chrome is
hidden (250 ms animation, instant at motion scale 0), a lyric-area >=160 dp tap opening
Navigation without revealing chrome, shared top-right `LyricsTopControls` in Navigation
(three dots + close, no fullscreen button), a persistent top-right show/hide-lyrics button,
plain lyrics as a scrollable block, and removes the separate fullscreen-video lyrics surface.
The second fw12g feature (`np-video-pause-fw12g`) unclips the one-line lyric shadow (fades on
all sides), starts navigation lists below the top controls with a safe top inset and 32 dp
top fade (compensated active-line anchor), and adds a persistent hidden-state bottom-left
play/pause button shared with the Navigation bottom bar (title only when lyrics are off,
first-tap toggle without revealing chrome or opening Navigation, rendered once in the shared
Aurora/legacy overlay with safe/nav insets and the same 200 ms/instant fade). The fw12g
fixer wave (`fixer-high-fw12g`) adds geometry-based legacy landscape free-area classification
with tap-layer confinement to the free band, white over-video Navigation controls, translucent
shadows with alpha in colors, the padded Expressive landscape overlay host and its
MaterialButtonGroup rotation-crash layout fix, a sheet drag lock scoped to scrollable lyrics
and re-applied on panel expand, and plain-block bottom-inset/short-text centering.
Run 13 (`np-nav-contrast-r13`) raises non-current synced Navigation over-video line fill to
86 % adjacent / 70 % farther (translation 80 % of the line alpha) with a dedicated full-strength
soft local shadow (`NAV_SECONDARY_TIGHT_SHADOW_ALPHA = .95`, `NAV_SECONDARY_WIDE_SHADOW_ALPHA = .82`,
same offsets/radii, `shadowAlpha = 1f` decoupled from fill alpha) so non-current lines stay
readable over very white/light video while the current 26 sp ExtraBold line keeps .80/.65 and
stays dominant; plain lyrics, the one-line view, current line, in-cover and non-video lyrics
are unchanged, and there is still no box/panel/stroke/scrim. Run 13 (`np-video-seek-r13`) makes
the hidden/Navigation 2 dp progress line a shared `VideoThinSeekBar` (48 dp invisible touch
area right of play/pause clear of gesture insets, tap/horizontal drag preview with 5 dp line
and target-time pill, single seek on release via `PlayerViewModel.seekTo`, shared
release-to-cancel pill, consumed touches with no chrome/Navigation/sheet/swipe side effects,
sheet seek drag lock while seeking, TalkBack adjustable/time state, unknown duration not
seekable) while keeping the 2 dp rest look and 50 dp bar geometry; legacy chrome also holds
while any window pointer is down.

## Context

ADR-080 stored one optional clip per song as `files/song_media/<songId>.<mp4|webm|gif>` with
existence as the whole state and release-on-lyrics lifecycle for every display mode. Run-12
fw12d user feedback requires users to keep a clip while hiding it (**Show cover** / **Show
video**), choose a per-song display mode, adjust crop/scale separately for the **In cover** and
**Fullscreen background** aspects with a live editor, keep fullscreen video playing behind lyrics
with readable lyrics, and preserve full-resolution video/GIF rendering. A Room bump or global
preferences cannot express per-song values, and storing config inside the clip file would break
byte-identical import and backup validation.

## Decision

- **Per-song config lives next to the clips.** `files/song_media/song_video_config.json`
  stores a map of song id to `SongVideoConfig` (`kotlinx.serialization`):
  - `showVideo: Boolean = true` (per-song Show cover/Show video; the clip file is kept);
  - `displayMode: String?` (null = follow the global `song_video_display_mode` preference;
    otherwise `FullscreenBackground` or `InCover`);
  - `inCover` and `fullscreen` `SongVideoTransform(scale, offsetX, offsetY)` where `scale` is
    clamped to 1x–4x and `offsetX`/`offsetY` are clamped to `-1..1` as center offsets
    normalized to the maximum pan range at the current zoom (survives rotation/view-size
    differences and matches between editor and host).
  Default entries are omitted; reads are sanitized; writes go through a temporary file and
  rename on `Dispatchers.IO`, with a symmetric **512 KiB UTF-8 budget** enforced on write
  before temp creation as well as on read, restore and backup-payload encoding: an over-budget
  mutation returns `false` with the prior file and in-memory snapshot intact (no eviction or
  defaulting), and callers show failure feedback. The cache is an immutable `@Volatile`
  snapshot loaded once at app start on the IO application scope (`SongVideoStore.warmUp`) and
  published with a `revision` bump; `config()` never locks or reads disk (it returns
  `SongVideoConfig.Default` until loaded), while `configLoaded`/`transformForLoaded` load on IO
  for cold-start actions/editor (`SongVideoActions.openAdjustIfFullscreenActive` awaits
  `configLoaded` on IO when the snapshot is not loaded before deciding to open the crop editor
  for the global display-mode actions) and IO mutations load under the store monitor before
  mutating, returning `Boolean` results
  (`setShowVideo`/`setDisplayMode`/`setTransform`/`resetConfig`; `delete`/`import`/`restoreConfig`
  report failure). Song, Now Playing and Tags menu Show cover/Show video (and per-song display)
  titles are only set when `isConfigLoaded()`. Importing a new clip or deleting a clip resets
  that song's config. No Room row and no SharedPreferences key is added.
- **Backup carries the config in the Song videos entry.** `BackupHelper` writes
  `songVideos/song_video_config.json` as a non-media `fileContent` entry alongside the clip
  entries when the `SongVideos` extra is selected; the 20 MiB per-media backup-writing guard
  applies only to other media while song-video clips use `SongVideoStore.MAX_BYTES` (50 MiB) on
  backup creation and restore (run 13, `backup-big-videos-r13`), written as streaming
  STORED entries with separate 32 GiB/1000-entry restore bounds, atomic replacement and
  free-space checks (`StorageSpaceGuard`). Restore routes config and clip entries through
  `SongVideoStore.restore`: config payload writing, restore parsing and merged writing all use
  the same 512 KiB UTF-8 bound; config is decoded with unknown keys ignored, sanitized per
  entry (positive song ids only), merged over existing values and omitted when default;
  malformed/oversized config or an over-cap merge is rejected as an entry failure with the
  existing settings intact (`configBackupJson` returns null when empty or over cap). Clip
  entries keep the `<songId>.<ext>` name, magic-byte validation, 50 MiB store cap and (for
  GIFs) the `GifPreflight` budget check below, failing that entry without replacing the old
  clip; archives without config restore unchanged.
- **Crop editor is a full-screen Compose activity.** `SongVideoCropActivity` (registered in
  the manifest as `exported=false`, `excludeFromRecents=true`, `Theme.Ssilencce.Dialog.Fullscreen`)
  hosts `SongVideoCropScreen` with a live `SongVideoView` preview. The preview aspect matches
  the target: the Now Playing panel aspect for Fullscreen background, or the actual cover view
  bounds for In cover (fallbacks: player container/display metrics, or 1:1). Pinch zooms
  1x–4x around the gesture centroid, drag pans clamped to `maxPanPx` at the current scale,
  double-tap and the Reset button restore 1x/identity. The same saveable draft state is
  reachable non-gesturally through six 48 dp zoom/pan `IconButton`s (zoom out/in, pan
  left/up/down/right with localized descriptions, disabled at their bounds), preview custom
  actions (zoom ×1.25 step, 0.2 normalized pan steps, reset) and a polite live
  `stateDescription` reporting zoom and normalized horizontal/vertical pan percentages, so
  TalkBack/Switch Access/keyboard users can edit without pointer gestures. **Done** persists
  the transform for that song/mode through `SongVideoStore.setTransform` in an
  application-lifetime `CoroutineScope(SupervisorJob() + Dispatchers.IO)` so the write
  survives activity destruction/configuration change, awaits the Boolean result and finishes
  only on success; failure keeps the editor open with `song_video_save_failed` and never
  reports success; duplicate Done taps are single-flight, Cancel is ignored while saving, and
  `onSaveInstanceState` stores a pending save that a recreated activity resumes (cold-start
  editor waits for `transformForLoaded` on IO before showing the preview). **Cancel**
  otherwise finishes without writing. Entry points: the Now Playing/song overflow **Adjust
  video** (current effective mode), the per-song display cycle when it selects Fullscreen
  background, the global Now Playing display toggle when switching to Fullscreen background
  with a visible current clip, and Settings > Appearance > Song video display changing to
  Fullscreen background under the same visibility condition (both global display-mode actions
  await the loaded config snapshot on IO when needed, never deciding from the cold-start
  default). Failed visibility/display-cycle
  writes show `song_video_settings_failed` (cycle does not open the editor) and failed remove
  shows `song_video_remove_failed`. Transforms are applied only through
  `SongVideoView`'s TextureView matrix and equivalent GIF image matrix; the view itself is
  never resized.
- **Per-song display override and Show cover are layered on the global defaults.** The global
  **Song videos** master switch and global display-mode preference stay authoritative
  defaults. The per-song display cycle in the Now Playing overflow advances follow global ->
  the opposite of the current global mode (Fullscreen background opens the editor when global
  is In cover; In cover when global is Fullscreen) -> In cover -> follow global, with labels
  **Use fullscreen background for this song**, **Show video in cover for this song** and
  **Use default display for this song**. The Now Playing overflow and song overflow (song
  rows, file browser, search, Tags and folder menus) expose **Show cover** / **Show video**
  only when a clip exists; the Show cover/Show video (and per-song display) titles are only
  set from a loaded config snapshot (`isConfigLoaded()`), and toggling updates `showVideo` and
  keeps the stored clip file untouched.
  `effectiveShowVideo`/`isFullscreenVideoActive`/`isInCoverVideoActive` combine the master
  switch, config and global mode for every binding surface.
- **Fullscreen background video auto-hides the chrome and uses one-line/Navigation over-video
  lyrics.** When the effective mode is Fullscreen background and the clip is visible, the clip
  keeps playing behind the hosted inline over-video lyrics. The video UI stays light (no
  uniform full-panel scrim): Aurora draws soft gradients only under the top status strip and
  the measured actual control column (transparent centre) plus text shadows and soft icon halo
  shadows; legacy styles draw soft top/bottom surface-colour gradients anchored to the controls
  block plus TextView shadows and hide the Full cover/Gradient masks while the clip is active.
  The player chrome auto-hides after 4 s without interaction: shown on entering Now Playing, on
  song/panel changes and on any tap or interaction (buttons, seek drags, gestures, pointer
  down, overflow/repeat/Play-again menus and dialogs, other overlay interaction). It fades in
  200 ms (instant when system animations are disabled or animator scale is 0) and never hides
  while a menu, sheet, dialog or other window takes focus, during a seek drag or pointer hold,
  while lyrics Navigation is open, while the panel is not shown, or while TalkBack/touch
  exploration is enabled; interactions restart the 4 s timer. The hidden state hides the
  player chrome and renders a 2 dp thin progress line plus a persistent bottom-left 48 dp
  play/pause button (shared `VideoPlaybackToggleButton` from `VideoHiddenControls.kt`: 28 dp
  shadowed icon, real `isPlayingFlow` icon state, existing `action_play`/`action_pause` labels,
  same geometry as the lyrics Navigation bottom bar at 8 dp start above the progress line) and
  the small one-line "Title - Artist" (13 sp SemiBold, soft shadow) only when lyrics are not
  shown (button + progress line only while over-video lyrics are visible); over-video lyrics
  remain in the one-line style below. The hidden bottom bar is rendered once in the shared
  topmost `AbsPlayerFragment` over-video overlay for Aurora and all legacy players, gated on
  `videoActive && chromeHidden && !videoNavigation && !fullscreen`, respecting safe-drawing
  and navigation-ribbon insets, inside an `AnimatedVisibility` fade with `fadeMillis` (200 ms
  or instant when animations are disabled/reduced motion), above the tap catcher and lyric
  area so tapping the button toggles playback on the first tap without revealing chrome or
  opening lyrics Navigation (old Aurora/legacy hidden title/progress copies removed). A
  full-size consuming tap catcher on the hidden video reveals the controls without triggering
  a control; tapping visible video outside the lyric area hides the chrome (Aurora
  `requestVideoChromeHide()`, legacy `hideNow()`) without activating a control on that tap.
  Only the soft gradients are drawn, faded with chrome alpha.
  Synced over-video lyrics show only the current real active line (`LyricsViewState`)
  in one always-identical style — 30 sp ExtraBold white, -0.01em, centered, optional 16 sp
  SemiBold translation below when enabled — with blank active lines and the intro drawing no
  text at all (no previous/next fallback, note or dots, no empty TalkBack description). A
  stronger double shadow (black .80 at 1.5 dp offset/4 dp blur plus black .65 at 2.5 dp
  offset/26 dp blur on two stacked text layers) applies to the line, translation and
  Navigation list with the one-line lyric block unclipped (no `clipToBounds()`, so the wide
  shadow fades smoothly on all sides; translucency goes into the text and shadow colors for
  every line — translation, plain and non-current Navigation — and no `graphicsLayer` alpha
  is used, so the wide shadow is never clipped); there is no box, panel, stroke or full-panel
  scrim. Placement is measured:
  the block centers in the free band between the top-right button clearance and the visible
  controls top (`PlayerViewModel.videoLyricsControlsBounds` from Aurora `SongVideoScrimState`
  root/anchor bounds or legacy `LegacyVideoChromeController` measuring the real visible XML
  controls clamped to the root's padded content box), and at screen center when chrome is
  hidden; the move animates 250 ms via `rememberAuroraMotionScale` (instant at scale 0 /
  reduced motion). The visible band never collapses to 1 px: when the raw band is shorter
  than the 160 dp tap minimum, the decorative top-button clearance is dropped instead. The
  side column vs bottom block is chosen from geometry and published as
  `rightColumn`/`freeAreaOnly`; legacy Expressive landscape hosts the controller/overlays in
  its padded `insetsConsumer`, so its coordinates also respect system bars, cutout and
  navigation ribbon. Landscape centers in the free area beside the side controls column or
  above the bottom controls block; bounded height/clip keeps long lines/translations clear of
  the controls and corner button.
  Plain lyrics keep a scrollable 20 sp SemiBold 88 % block with the new shadow and free-band
  height, reserve the safe bottom inset, navigation-ribbon inset and 50 dp hidden bottom bar
  when chrome is hidden, stay above the bottom inset in landscape side columns, and
  vertically center short plain text inside a 160 dp viewport; tapping opens Navigation and
  dragging scrolls only. The >=160 dp (`LYRIC_TAP_MIN_HEIGHT`) centered reserved tap layer
  over the lyric (also during gaps and with chrome hidden) opens Navigation without revealing
  chrome; portrait/Aurora keep the full-width layer while legacy side columns confine it
  horizontally (`tapLeftPx`/`tapWidthDp`) to the free band so it never covers the XML controls
  column.
  Navigation uses the shared top-right `LyricsTopControls` (three dots then close; no
  fullscreen button; close label `lyrics_video_close_navigation`; all menu entries — editor,
  Sync, Translation…, Hide/Show translation, lyrics source and Select lyrics — work and hold
  auto-hide); `VideoNavigationLayout` passes `overVideo = true`, so the legacy over-video
  Navigation three-dots/close icons use the white `AuroraDesign.foreground` tint at 60 % alpha
  with the icon shadow in both light and dark themes, while no-video controls keep the theme
  `onSurface` color; the scrolling navigation list starts below those controls with a top inset of
  `topClearance + floatingCircleSize + 8 dp` (`videoNavigationListTopPadding`) and a 32 dp top
  `DstIn` alpha fade (`videoNavigationListFade()`) on both synced and plain lists, so scrolled
  lines fade out before reaching the three-dots/close row and are never cut hard at the status
  bar, while the synced active-line scroll target is compensated by the same inset so the
  current line keeps its vertical position (and the plain top spacer shrinks accordingly);
  the bottom bar uses the shared `VideoPlaybackToggleButton` play/pause + title + 2 dp progress
  bar, a "Back to current line" pill when scrolled away, follow-current until dragged, line
  seek (`line.start - offset`, clamped at 0), long-press selection/highlight, light local top
  120 dp/bottom 180 dp gradients and a consuming full-size touch blocker behind the content.
  `anchorLineIndex` keeps a previous or next non-blank line only as the scroll/highlight anchor
  during gaps. The navigation viewport is clipped 52 dp above its bottom bar; the video behind is softly blurred via `RenderEffect`
  (~10 dp) on API 31+ (cleared on close/release) or, on API < 31, covered by a light radial
  black vignette 10→14→28 % (never opaque or near-black). Back/close returns to the one-line
  view and restores the previous chrome visibility; hidden/inactive chrome is inert to touch
  and TalkBack (Aurora `clearAndSetSemantics {}` + consuming pointer input; legacy
  `View.INVISIBLE` + `IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS`). While over-video lyrics
  are active and scrollable (Navigation or plain block),
  `AbsSlidingMusicPanelActivity.setVideoLyricsSheetDragLock(true)` disables the Now Playing
  bottom-sheet drag so Navigation/plain list drags and flings starting over the former
  player-controls area scroll the list to the bottom bar; `onPanelExpanded` re-applies the
  lock after panel collapse/expand, and normal sheet dragging remains available without video
  lyrics and in the synced one-line view.
  Inline over-video lyrics (one-line synced/plain and Navigation) are hosted full-screen by
  `AbsPlayerFragment` for Aurora and legacy (`InlineLyricsLayer(videoLyrics = true)` ->
  `VideoOverlayLyrics`; `CoverLyricsScreen` renders nothing while a fullscreen clip is active).
  With fullscreen video and lyrics not shown, a persistent top-right
  `VideoLyricsVisibilityButton` (48 dp/floating size, icon shadow, safe insets, same corner as
  the lyrics top controls, below a legacy toolbar/quick-access row) stays visible even while
  chrome is auto-hidden and works on the first tap; when lyrics are shown a hide-lyrics button
  in the same spot fades with the chrome. It is hidden when the current song has no displayable
  lyrics (`hasDisplayableLyrics()` matching the current song id: nothing found, instrumental,
  loading or empty plain/synced lines) and reacts to song/lyrics changes; the action
  row/overflow lyrics action stays in sync through `lyricsShownForUi`, and the one-line view
  shows no three-dots/fullscreen/close row. There is no separate fullscreen-video lyrics
  surface: `FullscreenVideoLyricsSurface`/`videoBackdropExclusive` and their plumbing are
  removed, `InlineLyricsFullscreen` covers non-video fullscreen lyrics only, fullscreen-video
  lyrics entry points show the inline one-line view or Navigation, and activating a fullscreen
  video while non-video fullscreen lyrics are open clears fullscreen and shows the inline
  one-line view. Non-video lyrics and In cover mode are unchanged; In cover mode keeps the
  existing rule that lyrics or an edit overlay release the clip, and fullscreen clips release
  on panel collapse, screen off and app hidden. The dead fw12e English strings
  `lyrics_video_expand`, `lyrics_video_collapse`, `lyrics_video_state_three_lines` and
  `lyrics_video_state_full` are removed. The old `setLyricsMode`/`lyrics = true` full-panel
  0.84-0.94 scrims and `rememberLyricsVideoScrim` fallback remain removed.
- **Full-resolution source rendering.** Import still copies the picked bytes unchanged (no
  transcode, downscale or re-encode; 50 MiB cap and container signature checks).
  `VideoOnlyTrackSelector` uses a fixed-selection `MaxResolutionVideoTrackSelectionFactory`
  that picks the largest decoded area, then highest frame rate, then highest bitrate with
  video-size/viewport constraints cleared and tunneling disabled. `SongVideoView` owns an
  ExoPlayer `Surface` from the TextureView `SurfaceTexture`, sets the Surface buffer to the
  decoded frame size (never the view size), renders live without a snapshot or RGB_565 path,
  and decodes GIFs at full source size (`ImageDecoder.decodeDrawable` with no target size) or
  `Movie` with `FILTER_BITMAP_FLAG` on API 26–27, scaling only through matrices/paint.
  Temporary measurement probes were removed from final source; production source has no clip
  geometry logging. Before any GIF decode, import or restore, `GifPreflight` walks the GIF
  structure streamingly on IO (16 KiB buffer, 32-entry path/length/mtime cache) and rejects
  clips exceeding 4096 px logical-screen/frame side, 4,194,304 frame pixels (16 MiB
  ARGB_8888; 1920x1080 and 2560x1440 fit), 600 frames, 33,554,432 cumulative frame pixels
  counted as `max(logical screen, frame)` per frame (32M pixels = 32 MiB of legacy
  `DGifSlurp` 1-byte-per-pixel rasters plus at most 32 MiB for the two logical-screen N32
  bitmaps on API 26-27, and at most 48 MiB for API 28+ `AnimatedImageDrawable`'s three
  retained N32 frame bitmaps at the 16 MiB frame cap), or extension streams over 1024
  extension records, 1024 extension sub-blocks or 1 MiB of extension payload (preventing
  giflib per-sub-block allocation/quadratic realloc amplification), as well as
  malformed/truncated frames, frame rectangles outside the logical screen and invalid LZW
  code size; import returns `SongVideoImportResult.UnsafeGif` (`song_video_unsafe_gif`),
  restore fails the entry, legacy clips are rechecked at bind, and the API 28+
  `OnHeaderDecodedListener` also guards the actual header side/pixels. Rejected GIFs are
  hidden, never decoded or downsampled; valid GIFs (including 1920x1080 with a realistic
  frame count up to 16 frames) still decode at full source size.

## Consequences

- Per-song video settings survive process restarts and backup/restore without a database
  migration or preference keys; deleting app storage still removes all clips and config.
  Config can outlive a clip during partial restores, which is harmless because visibility
  checks require an existing clip file.
- The config file is small and written only on explicit user actions; app-start warm-up loads
  the immutable snapshot off the main thread, UI `config()` reads never lock or touch disk,
  and the same 512 KiB bound applies to reads, writes, restore and backup so an over-cap
  mutation is refused instead of producing an unreadable file. A future format change can
  extend `SongVideoConfig` with defaulted fields and sanitize unknown values on read.
- The crop editor is a separate full-screen activity with its own preview player; it shares
  the same transform math as Now Playing so the preview matches the host aspect.
- Lyrics over video use no pills or panel scrim: one always-identical one-line synced view
  with the real active line (blank lines and the intro draw nothing), stronger double shadow
  with an unclipped one-line block (shadow fades smoothly on all sides) and measured
  free-band/screen-center placement; hidden chrome shows the 2 dp progress line plus the
  persistent bottom-left play/pause button (shared 48 dp `VideoPlaybackToggleButton`, real
  playback state, title hidden while lyrics are shown; tapping toggles playback without
  revealing chrome or opening Navigation). A lyric-area >=160 dp tap (full width in
  portrait/Aurora, confined to the free band in legacy side columns) opens Navigation with
  shared top-right controls (three dots + close, white `overVideo` tint in legacy light/dark
  themes, no fullscreen button), the list starting below those controls with a safe top
  inset and 32 dp top fade (compensated active-line anchor), bottom bar play/pause (same
  shared button) + title + progress, Back to current line, light local gradients, API 31+
  host blur or API <31 light radial vignette; plain lyrics stay scrollable and reserve the
  hidden bottom bar/navigation-ribbon inset while vertically centering short text. A persistent top-right show/hide-lyrics button covers fullscreen
  video with lyrics hidden/shown and is hidden when the song has no displayable lyrics. There
  is no separate fullscreen-video lyrics surface (`InlineLyricsFullscreen` covers non-video
  fullscreen lyrics only). In cover mode and for normal lyrics UI with no video, behavior is
  unchanged. If fullscreen video is marked active but the host view is not attached, no video
  backdrop is active and the normal lyrics UI applies. Device evidence (run-12 fw12g `np-video-lyrics-v2-fw12g/QA_REPORT.md` on silent
  `ssilencce-mcp`, API 36 x86_64, 540×1200 @210 dpi, default GPU `-no-audio`, stream 3 volume 0
  + mute, own Debug APK x86_64 SHA-256 `623D376C…FA00` / universal `2A4BA955…A9A3`): original
  populated baseline (11 named queues/129 items/2 playlists/56 history/52 playcounts/220 play
  events/58 MediaStore rows/setup complete, raw tar SHA-256 `7960f2e0…`) captured and restored
  byte-identically with emulator stopped per that report. Aurora visible-chrome block center
  376 px vs 373.5 px free-band center (controls top 747), single-line center 375.5; hidden
  chrome line center 602.5 vs screen center 600 with the same 30 sp ExtraBold style; a blank
  active line at 7.448 s pixel-scanned no white lyric rows while hide button/controls stayed
  visible; a hidden-gap tap opened Navigation; swipes starting at y=950 and y=880 over the
  former controls area scrolled Navigation 308 px with `Back to current line` shown and the
  reverse swipe restored the exact pre-scroll frame; Navigation showed top-right three-dots +
  close only (no fullscreen button, no top-left close), bottom play/pause + title + 2 dp
  progress, line seek, menu open held auto-hide and show/hide lyrics buttons at the shared
  corner. Legacy Default visible center 355 px vs 352 px free-band center (controls top 638,
  content top 66), hidden center 620 vs 617, Navigation swipe 308 px, hide on first tap and
  close restored previous chrome visibility (visible→visible, hidden→hidden). Limits: Aurora
  screenshots predate the legacy-only padding fix (Aurora path unaffected); plain lyrics
  block drag/tap and the no-displayable-lyrics hidden-button condition were code-reviewed
  only (fixtures installed but not captured); TalkBack announcement content verified by
  semantics inspection/UI dump with no speech session; API < 31 light-vignette path was not
  device-tested (emulator is API 36; API 31+ blur verified); no physical POCO validation was
  performed (visual feel remains a user POCO check). The second fw12g feature evidence (run-12
  fw12g `np-video-pause-fw12g/QA_REPORT.md`, same silent `ssilencce-mcp` API 36 x86_64
  540×1200 @210 dpi setup; own all3 flavor compiles + `assembleGithubDebug` succeeded; own
  populated baseline raw tar SHA-256 `87c12162…17d3` captured/restored byte-identically with
  30/30 file hashes, logical equality and actual qemu exit `2026-12-22 10:31:50.959`): Aurora
  and legacy Default hidden paused/playing states with lyrics on/off toggled
  `PAUSED→PLAYING→PAUSED` first-tap without revealing chrome or opening Navigation (Aurora
  button at (42,1038), legacy at (42,1133); title hidden with lyrics on, shown next to the
  button with lyrics off), outside tap revealed with playback unchanged, Navigation bottom-bar
  vs hidden button y centre identical (1038.0 Aurora / 1133.0 legacy); shadow pairs showed
  smooth fade with no rectangular edge; Navigation open/scroll showed the active line
  preserved and the top fade below the controls with no status-bar hard cut; Aurora landscape
  hidden button centre (109.5,378.0) inside safe cutout/ribbon insets toggled playback;
  legacy landscape hidden bar node bounds `[77,442][140,505]` inside safe content with
  progress rows 505–508; paused hidden UI dump exposed a 48 dp clickable `Play` content-desc
  node (`action_pause` reused as Pause). Legacy Default landscape one-line lyric placement is
  resolved by the focused `fixer-high-fw12g` wave (run-12 fw12g `fixer-high-fw12g/QA_REPORT.md`,
  same silent `ssilencce-mcp` API 36 x86_64 540×1200 @210 dpi setup; own Debug APK x86_64
  SHA-256 `FDC198844AD5E5E996B221F625388C00BE4054765232814775C8B4F75A64B130`, serial shared
  gate all three flavor compiles + `assembleGithubDebug` successful, ktlint clean; own populated
  baseline raw tar SHA-256 `87c12162…17d3` / manifest `9414efe9…f04d` captured/restored
  byte-identically, logical ordered/full dump match, MediaStore 58 rows hash unchanged, guest
  sync, graceful stop actual qemu exit `2026-12-22 12:34:37.861`, `.orchestra/DEVICE_RELEASED`):
  legacy Default landscape visible lyric beside the right controls column
  (`[66,168][495,378]`), hidden centered lyric, lyric tap opens Navigation, control tap opens
  Repeat options instead of Navigation; legacy light-theme Navigation icons/hidden bar white
  and no-video lyrics keep theme colors; translation/scrolled Navigation shadows without
  rectangles; legacy Expressive landscape renders without the `MaterialButtonGroup` crash
  (landscape `insetsConsumer` constrained to the parent and landscape `actionGroup` without
  `overflowMode="wrap"`; portrait untouched) with corner show-lyrics `[1121,112][1195,186]` and hidden play
  bar `[77,442][140,505]` inside safe content; one-line sheet drag collapses normally and
  Navigation scroll works after collapse/expand; plain hidden block bottom `1102` equals hidden
  bar top and short plain text is centered in the 160 dp viewport. Remaining limits: Expressive
  landscape lyric placement is covered by the shared padded-host geometry plus the Default
  landscape proof rather than a separate Expressive lyric screenshot; plain fixtures used
  `LyricsEntity` stored plain text; reduced-motion instant fade verified via source path
  (`rememberAnimationsEnabled` → 0 ms), not emulator setting mutation; playing-state UI dump
  unavailable (`uiautomator` idle-state error); no physical POCO validation (visual feel
  remains a user POCO check). The shared static-image picker fix
  (`avatar-crop-load-fw12f`) was verified on the emulator for four system Photo Picker entry
  points with exact baseline restore; its `GetContent`/`OpenDocument` fallbacks and
  undecodable-file path are source-reviewed only.
- Older archives restore clips as before and new archives carry config in the same Song videos
  restore kind. Run 13 (`backup-big-videos-r13`) replaces the old universal 20 MiB clip cap:
  song-video clips now use the 50 MiB import limit on backup creation and restore with separate
  32 GiB/1000-entry restore bounds (clips written uncompressed STORED, restored atomically with
  free-space checks), while other media entries over 20 MiB are still skipped/reported and
  config is not subject to the media cap. New archives carrying clips over 20 MiB fail on older
  app versions that still enforce the old 20 MiB media guard; sharing keeps its 256 MiB cap and
  explains when a saved backup is too large to share.
- Measured evidence (run-12 fw12d QA_REPORT on silent `ssilencce-mcp`, API 36 x86_64,
  540×1200): a 1920×1080 MP4 fixture imported byte-identically decoded with Surface buffer
  1920×1080; In cover view 466×466 applied base matrix 1.7778/1.0 (saved scale 2.0 ->
  3.5556/2.0) and Fullscreen view 540×1200 applied base 3.9506/1.0 (saved scale 1.5 ->
  5.9259/1.5) with unchanged view dimensions; crop preview measured 406×902 Fullscreen /
  498×498 In cover; a 1920×1080 GIF decoded at intrinsic 1920×1080; Done persisted the JSON
  transform while Cancel left it unchanged; Show cover kept the 4,780,202 B clip hash;
  fullscreen lyrics stayed over a playing host and the clip released on collapse/screen
  off/Home. Limits: the multi-track fixture exposed a single video selection format on the
  emulator, so the multi-candidate area/fps/bitrate comparator is verified by source review;
  the lyrics fixture had no lyric text ("No lyrics found" placeholder; final QA requires a
  real lyric-text fixture separately); a premeasurement `playback_state.xml` orphan
  `shuffle_order` rewrite was the app's expected restore path with logical DB/queues intact.
  Review-fw12d closure in this ADR's area (GIF preflight B2, accessible editor B3,
  application-lifetime Done save F3, symmetric 512 KiB config bound F4, lock-free
  snapshot/first-load revision F6) is source/compile only with no device measurements; the
  measured evidence above predates those fixes, and final-QA verification on the integrated
  APKs remains (GIF budget rejection and legacy hidden clip, TalkBack/keyboard editor
  controls, Done during rotation/write failure, config cap refusal and backup merge,
  cold-start saved visibility/transform with no main-thread wait). Rereview-fw12d closure
  (fixer-gif-budget-fw12d): `GifPreflight` budgets are decoder-retention and extension
  bounded as above (1920x1080 full-size GIF accepted up to 16 frames, reject never
  downsample), and global display-mode actions plus Show cover/Show video/per-song display
  menu labels await or require the loaded config snapshot; source/compile only with no
  device measurements.

## Related

- `openspec/changes/song-video-v2-fw12d/`, `openspec/changes/merger-video-fw12d/`,
  `openspec/changes/fixer-video-review-fw12d/`, `openspec/changes/docs-review-fw12d/`,
  `openspec/changes/np-video-lyrics-fw12e/`, `openspec/changes/feedback-placement-fw12e/`,
  `openspec/changes/np-video-autohide-fw12f/`, `openspec/changes/avatar-crop-load-fw12f/`,
  `openspec/changes/np-video-lyrics-v2-fw12g/`, `openspec/changes/np-video-pause-fw12g/`,
  `openspec/changes/fixer-high-fw12g/`, `openspec/changes/np-nav-contrast-r13/`,
  `openspec/changes/np-video-seek-r13/`, `openspec/changes/backup-big-videos-r13/`.
- ADR-080, ADR-074, ADR-048, ADR-084.
- `docs/FEATURES.md` section 7, section 9 backup; `docs/CODE_MAP.md` song-video entries.
