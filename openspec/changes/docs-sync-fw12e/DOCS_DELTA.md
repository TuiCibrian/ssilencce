# DOCS_DELTA - docs-sync-fw12e (Run 12 fw12e final documentation pass)

This worker applied the reconciled fw12e documentation directly to the maintained docs (the
brief assigns the maintained docs and ADRs to this pass, overriding the normal write-a-delta
rule). No source, resource, configuration, version, test, README, metadata, contributor or
locale file was touched; no device or emulator was used. Room stays **v12**.

## Sources reconciled

- `queue-persist-fw12e` (DOCS_DELTA, QA_REPORT, PROGRESS)
- `play-from-list-fw12e` (DOCS_DELTA, QA_REPORT)
- `queue-drag-start-fw12e` (DOCS_DELTA, QA_REPORT) + `fixer-drag-fw12e1` (DOCS_DELTA, QA_REPORT)
- `np-video-lyrics-fw12e` (DOCS_DELTA, QA_REPORT)
- `profile-artists-fw12e` (DOCS_DELTA, PROGRESS)
- `image-crop-fw12e` (DOCS_DELTA, QA_REPORT) + `fixer-crop-entry-fw12e` (DOCS_DELTA, QA_REPORT)
- `feedback-placement-fw12e` (DOCS_DELTA, QA_REPORT) + `merger-feedback-fw12e` (DOCS_DELTA)
- `fixer-lint-fw12e1` (lint-only opt-in, no behavior/doc delta)

## Applied

- `docs/CODE_MAP.md`
  - Added section `### 2026-12 run12 fw12e additions and integration updates` with new per-file
    entries for `ui/component/feedback/FeedbackPlacement.kt`,
    `ui/screen/lyrics/VideoOverlayLyrics.kt`,
    `data/local/profile/ProfileArtistResolver.kt` and the five `ui/screen/imagecrop/` files
    (`ImageCropActivity`, `ImageCropScreen`, `ImageCropProcessing`, `ImageCropModels`,
    `ImageCropLaunchers`).
  - Recorded updated entries for durable coalesced persistence (`PersistentStorage`,
    `PlaybackStateWriter`, `PlaybackService`, `PlayerViewModel`), single-song/saved-queue tap
    activation (`PlayerViewModel`, `QueueScreen`, `TagsFragment`), compact drag pickup geometry
    (`QueueReorderDrag`, `QueueScreen`), light video-lyrics UI (`VideoOverlayLyrics` plus
    `InlineLyrics`, `InlineLyricsFullscreen`, `LyricsTopControls`, `AuroraSongVideoScrim`,
    `AuroraPlayerScreen`, `SongVideoBackgroundHost`, `CoverPagerFragment`, `AbsPlayerFragment`,
    `FullCoverPlayerFragment`, `GradientPlayerFragment`, strings), profile current-song
    attribution/images (`PlayEventDao`, `PlayCountDao`, `ListeningInsightsStore`,
    `ProfileStatistics`, `ProfileViewModel`, `ProfileModels`, `ProfileCommonUi`, profile
    screens/recap/share card/editor, `RecapPeriod`, `ProfileShareCard`, `RecapCoverBitmaps`,
    `ImageEditCard`/`ImageEditorViewModel`/`ImageEditorScreen`, `MainModule`), shared crop editor
    and entry points (`ImageEditStore`, `ImageEditorScreen`, `ProfileEditSheet`,
    `SetupWizardScreen`, playlist dialogs, `AbsMainActivityFragment`, artist/single/batch tag
    editors, downloads review/YouTube form, lock-screen preferences, manifest) and feedback
    placement (`AuroraFeedback`, `FeedbackHostRegistry`, `AuroraSnackbar`,
    `AbsSlidingMusicPanelActivity`, anchor/modal/sheet/legacy-Toast call sites).
  - Corrected stale in-place entries contradicted by the implementation: `PersistentStorage`
    (removed 500 ms debounce wording, active named-queue restore, `queue_id` scoping),
    `PlaybackStateWriter` (prefs commit, one transaction, `runOrdered`),
    `PlaybackService` (durable command barriers), `PlayEventDao`/`ListeningInsightsStore`/
    `ProfileStatistics`/`ProfileModels`/`ProfileViewModel`/`ProfileCommonUi`/profile screens
    (current-library `ProfileArtistResolver` attribution, artist images), `ImageEditStore`/
    `ImageEditorScreen` (crop handoff, `EditBackground`), `SongVideoBackgroundHost`/
    `AuroraSongVideoScrim`/`AuroraPlayerScreen`/`CoverPagerFragment`/`InlineLyrics`/
    `InlineLyricsFullscreen` (removed `setLyricsMode`/dark scrim/lyrics gradient),
    `AbsSlidingMusicPanelActivity` (removed `feedbackBottomInsetPx` bridge), `AuroraFeedback`/
    `FeedbackHostRegistry`/`AuroraSnackbar`, tag editors/playlist dialogs/profile edit/setup/
    lock-screen entries, and `TagsFragment`/`DownloadsReviewEdit`/`DownloadsYouTubeForm`.
  - Verification note records source reconciliation, worker evidence limits (single-case drag
    retest; source-only items), corrections and flavor source-set verification.
- `docs/FEATURES.md`
  - Section 1: **State persistence** rewritten for per-main-loop-turn coalescing, one Room
    transaction + synchronous prefs commit with `queue_id` scope, authoritative active
    named-queue restore, switch/block-move durable barriers (ADR-088); **Smart shuffle modes**
    and **Queue behavior** clarify Remember Shuffle scope and single-song activation.
  - Section 1: **Unified named queues** separates bulk preserve/Replace-or-Merge from
    single-song row taps (viewed list in shown order, start at tapped song/position 0, playing,
    shuffle off, no Merge, no preserve-current; Play-only-this-song single song; Tags
    `songClickAction`).
  - Section 2: **Balance warning** uses Aurora feedback snackbar with Sound settings action.
  - Sections 4/5/7/9/10/12 entry points note shared crop editor presets: custom artist images,
    playlist covers, tag editors/batch editor, image-card background, Downloads Review & edit and
    YouTube form (`DownloadCover` + local cover preview precedence), lock-screen wallpaper
    (`files/lock_screen/wallpaper.jpg`), profile/setup avatars.
  - Section 7: **Song videos and GIFs** light video UI (soft top/bottom gradients, text/icon
    shadows, legacy masks hidden), `VideoOverlayLyrics` compact three-line/unsynced/tap-expand
    (~4 s), TalkBack/reduce-motion, transparent fullscreen overlay with hidden chrome and
    fallback scrim; removed dark-scrim/legacy-white-telemetry claim.
  - Section 7: **Queue screen** drag-start anchor scroll, viewport-coordinate/pre-slop compact
    compensation, live block target, post-compaction drops; shown saved-queue row tap forces
    stored order with shuffle off and key-for-key bridge while Resume/chain keep saved shuffle.
  - Section 9: **Action feedback** rewritten for window-anchored 8 dp placement above topmost
    bottom chrome, `FeedbackChromeAnchors`/`feedbackBottomChromeAnchor`/`attachViewFeedbackAnchor`,
    shell chrome/IME placement, Compose modal/sheet window hosts, Toast only for no resumed
    activity and the invisible video picker; added **Shared image crop/adjust editor** bullet.
  - Section 10: **Local profile** avatar pick routes through the crop editor; added **Profile
    artist attribution and images** bullet (current-library split, legacy `/`+`\` missing-song
    fallback only, never global separators, Artists-list Coil pipeline, live refresh); **Recap
    hub** notes artist images and `RecapArtistImageRef` in drafts.
- `AGENTS.md` - condensed Repository Code Map updated (flavor note default `src/playstore/java`
  stub, manifest `ImageCropActivity`, data/local crop handoff + `ProfileArtistResolver` and
  per-song attribution, room `PlayEventDao`, queue/persistence coalesced writer/ADR-088,
  `PlaybackService` durable command barriers, `MainModule` `CustomArtistImageManager`,
  base/compose/abs fragments crop/feedback/video changes, library/player/aurora/lyrics/queue/
  settings/tageditor/download/profile/edits/imagecrop screens, resources strings/manifest,
  ADR range 088).
- `docs/agents/domain.md` - ADR count 87 -> 88 (ADR-001..ADR-088); added ADR-088 summary and
  amendments to ADR-012/038/045/046, ADR-076/082 row-tap clarifications, ADR-077 profile
  attribution note, ADR-080/087 light video-lyrics UI, ADR-084 anchored feedback placement, and
  the remaining fw12e feature/quality changes note.
- `docs/architecture/ADR-088-durable-coalesced-queue-persistence.md` - new ADR (Accepted, run 12
  fw12e): coalesced next-main-loop-turn saves, serialized IO writer (one Room transaction +
  synchronous `SharedPreferences.commit` with `queue_id`), `runOrdered` direct mutations,
  authoritative active named-queue restore with queue-scoped shuffle prefs and legacy fallback,
  explicit command durability barriers, consequences and no schema change.
- Existing ADRs amended: ADR-012 (Status + restore bullet), ADR-038 (removed 500 ms debounce
  consequence), ADR-045 (Status, context, decision, consequences; removed debounce wording),
  ADR-046 (incoming durable snapshot before success), ADR-076 (single-song row tap contract),
  ADR-077 (current-library profile attribution/images relation), ADR-080 (light video lyrics),
  ADR-082 (saved-queue row tap stored order/shuffle off + bridge), ADR-084 (new feedback
  placement/Toast contract), ADR-087 (light UI/compact lyrics/transparent fullscreen overlay/
  hidden chrome). Related open-spec links updated.
- `docs/MISSING_FEATURES.md` - unchanged (no listed gap implemented or contradicted by fw12e).

## Source-review corrections and decisions

- **Queue persistence wording:** worker delta phrases "success only after committed order is
  durable" / "synchronous SharedPreferences.commit". Source shows the incoming named-queue write
  failure (in `switchNamedQueue`) and `MOVE_QUEUE_BLOCK` persist failure are logged while the
  command future still completes with success and the in-memory binding/order is kept; outgoing
  save failure still aborts the switch with `ERROR_UNKNOWN`. Docs say commands complete "after
  the durable writer finishes" and state the failure behavior explicitly. Queue restore applies
  prefs only when `queue_id` is absent (legacy) or matches the active queue, otherwise falls back
  to the queue's saved `shuffleEnabled`; legacy `QueueEntity`/global prefs are used only when no
  named queue is bound. Room stays v12; `playback_state` gains only the `queue_id` scope key.
- **Tap activation wording:** `openSongs(PlayOnlyThisSong)` passes `listOf(selectedSong)` (not the
  viewed list) to `openQueue` with `startAtRequested = true`; docs distinguish Play-whole-list
  from Play-only-this-song.
- **Drag geometry:** `fixer-drag-fw12e1` supersedes the initial `queue-drag-start-fw12e` text:
  compensation `graphicsLayer` wraps `clipToBounds()`/`animateContentSize`, item offsets are
  converted to viewport coordinates using the shared 8 dp `QueueListTopPadding`, and the anchor
  is `dragPressViewportY` (DOWN) + `LocalViewConfiguration.touchSlop`. The original worker QA
  was APP FAIL (+14 px, picked row absent while held); the fixer's single-case device retest
  (`after-nonactive-top`) measured 0.0 px error for 46 contiguous compact frames with no missing
  frames; other drag modes remain pending final QA. Recorded verbatim.
- **Video lyrics:** removed all claims of dark 0.84-0.94 scrims/`setLyricsMode`/lyrics gradient;
  actual source has `Modifier.songVideoBackdrop` soft gradients + `LocalSongVideoBackdrop`/
  `songVideoIconShadow`/`LocalTextStyle` shadow, `SongVideoBackgroundHost.visibleHostView()` with
  soft surface-colour gradients + TextView shadows, `VideoOverlayLyrics` compact three-line pills
  (black 0.68; previous/next white 74 %), expanded rounded backdrop black 0.84, ~4 s collapse
  timer, TalkBack live region/expand-collapse actions, reduce-motion gates, transparent
  fullscreen overlay with sibling hiding and `rememberLyricsVideoScrim()` only as fallback.
- **Shared crop editor:** `ImageCropScreen` decodes with working side
  `max(spec.maxDimension, 1024).coerceAtMost(2048)` (zoom 1x-8x) after EXIF-aware sampled decode
  and exports via one matrix pass to `maxDimension` (JPEG 92, avatar `<300 KiB` fallback
  qualities/downscales); `ImageCropActivity` is `exported=false`/`excludeFromRecents=true` and
  routes errors through `showToast` -> `AuroraFeedback` (not raw visible Toast). `ImageCropScreen`
  state (`zoom`/`panX`/`panY`/`rotation`/`aspectName`/`saving`) is `rememberSaveable`; saving is
  retried after process recreation once the bitmap reloads. `fixer-crop-entry-fw12e` routes the
  image-card background picker through `EditBackground` (Free/1600 px) and
  `ImageEditStore.importGalleryImage` copies a validated final crop byte-for-byte (cache-dir
  containment, JPEG SOI/EOI, <=1600 px) with atomic replace, keeping only
  `SongVideoPickerActivity` as the clip-only exception.
- **Feedback placement:** `FeedbackChromeAnchors` is weak-keyed per `LocalView.rootView` with
  snapshot-backed top edges; `FeedbackSink` dedupes identical pending texts and caps
  `MAX_PENDING = 5` except action messages. `AbsSlidingMusicPanelActivity`'s old
  `feedbackBottomInsetPx()` bridge was removed; `AuroraFeedbackHost` combines anchors, shell
  chrome metrics, window navigation-bar/IME baseline and a `FEEDBACK_GAP_DP = 8` gap.
  `ImageCropActivity` errors and legacy visible Snackbars route through `AuroraFeedback`.
- **Profile artist attribution:** `ProfileArtistResolver` splits current songs via
  `TagSplitResolver` (never adding `/` or `\` globally); stored strings use the local legacy
  fallback (configured separators + `/`, `\`) only for songs missing from the library, without
  touching the global split cache. Artist images use the Coil `Artist` pipeline in Compose
  (`ProfileArtistImage`, constraints-size resolver attached in every state) and bounded software
  bitmaps (`allowHardware(false)`, `Precision.INEXACT`, 320/256 px) for recap/share-card Canvas
  rendering; `ProfileRecapStory` also hosts `AuroraFeedbackWindowHost`.
- **Flavor source sets:** verified against `app/build.gradle.kts`: github adds
  `src/shared/java`, `src/cast/java`, `src/mlkit/java`, `src/downloads/java` and
  `src/github/AndroidManifest.xml`; fdroid adds `src/shared/java`, `src/nocast/java`,
  `src/nomlkit/java`, `src/downloads/java` and `src/downloads/AndroidManifest.xml`; playstore
  uses its default `src/playstore/java` stub plus `src/cast/java`, `src/mlkit/java`,
  `src/nodownloads/java` and `src/cast/AndroidManifest.xml`; NewPipeExtractor,
  `:lib-encoder-lame` and ML Kit dependencies stay restricted as documented. No fw12e flavor
  source-set change.
- **ADR count/decision:** ADR-088 added because the persistence model materially changes
  (timer-free coalescing, serialized prefs commit, authoritative named-queue restore, durable
  command barriers). Crop editor and profile attribution follow existing patterns and are
  recorded in FEATURES/CODE_MAP/AGENTS plus ADR-077 notes rather than new ADRs.

## Verification

- Source reconciliation against the integrated tree covered all seven briefs and the fixers
  (symbols and files listed in `docs/CODE_MAP.md`'s fw12e Verification section); no speculative
  behavior added. Worker STATUS/QA_REPORT evidence inherited with limits recorded (only
  `queue-persist-fw12e`, `play-from-list-fw12e` and the `fixer-drag-fw12e1` single
  `after-nonactive-top` case have device measurements; np-video-lyrics, profile-artists,
  image-crop, fixer-crop-entry, feedback-placement and fixer-lint are source/compile only).
- Formatting: all edited/added Markdown files are UTF-8 (no BOM), LF/CRLF as existing, trim
  trailing whitespace, final newline present; `git diff --check` clean.
- Compile gate: shared one-slot `build-gate.ps1` with
  `:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
  `:app:compilePlaystoreDebugKotlin` (docs-only pass; no Kotlin/KTS files touched) ->
  **BUILD SUCCESSFUL, exit 0** in 1m 54s, log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\docs-sync-fw12e.log`; the gate ran
  `gradlew --stop` under its own slot (no second manual stop, per fw12e build-policy override).
  An initial invocation with a raw `-File ... -Tasks 'a','b','c'` command line joined the task
  names and failed before compiling; the array invocation via `&` ran and passed.
- Focused self-review: `git diff --name-only` + untracked list shows only `AGENTS.md`,
  `docs/CODE_MAP.md`, `docs/FEATURES.md`, `docs/agents/domain.md`, ADR-012/038/045/046/076/077/
  080/082/084/087 modifications, new ADR-088 and `openspec/changes/docs-sync-fw12e/`; no source,
  config, version, test, README, metadata, contributor or non-English string edits.
