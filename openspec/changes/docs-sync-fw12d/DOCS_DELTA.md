# DOCS_DELTA — docs-sync-fw12d (Run 12 fw12d final documentation pass)

This worker applied the reconciled fw12d documentation directly to the maintained docs (the
brief/FW12D_FINAL_SCOPE assign `docs/CODE_MAP.md`, `docs/FEATURES.md`, `AGENTS.md`,
`docs/agents/domain.md` and an ADR when warranted to this pass, overriding the usual
write-a-delta-for-a-later-agent rule). No feature source, version, metadata, README, contributor,
locale or test file was touched; no device or emulator was used. Room stays **v12**; all fw12c
fixes are preserved.

## Sources reconciled

- `queue-select-shape-fw12d` (DOCS_DELTA)
- `queue-order-switch-fw12d` (DOCS_DELTA + QA_REPORT), merged by `merger-queue-fw12d` (DOCS_DELTA)
- `np-cover-quality-fw12d` (DOCS_DELTA + QA_REPORT)
- `song-video-v2-fw12d` (DOCS_DELTA + QA_REPORT), merged by `merger-video-fw12d` (DOCS_DELTA)
- `artist-image-fw12d` (fifth source brief per `.orchestra/FW12D_FINAL_SCOPE.md`, DOCS_DELTA)

## Applied

- `docs/CODE_MAP.md`
  - New fw12d section `### 2026-12 run12 fw12d additions and integration updates` with:
    - new per-file entries for `core/model/video/SongVideoTransform.kt`,
      `ui/screen/player/video/SongVideoCropActivity.kt`/`SongVideoCropScreen.kt`,
      `coil/CoverArtworkRequests.kt` and `ui/component/menu/ArtistImageMenu.kt`;
    - updated entries for queue timeline binding/selection shape (`NamedQueueBrowserEntry`,
      `PlayerViewModel`, `PlaybackService`, `QueueScreen`, `rect_selector_strong.xml`,
      `strings.xml`), cover quality/cache isolation (`AudioCoverFetcher`, `CoilExtension`,
      `CoverProvider`, `CoilBitmapLoader`, `ImageFragment`, lock screen, Compose/bottom
      mini-player artwork, blurred backdrop, `PaletteProcessor`), song video v2 (store, actions,
      crop editor, `SongVideoView`, track selector, background host, scrim, Aurora/cover/lyrics
      surfaces, menu/backup/warm-up/manifest wiring) and artist images (manager, fetcher, keyer,
      menu, picker/feedback/change flow, adapters, detail/list refresh, backup restore, XML
      entries/strings);
    - verification/evidence summary with numeric QA measurements and honest limits.
  - In-place corrections of stale entries: `CoilBitmapLoader`, `CoilExtension`, `CoverProvider`
    (`.q2.` + crisp decode), `CustomArtistImageManager` (normalized index/signatures/change
    flow/restore), `ArtistImageFetcher`, `AudioCoverFetcher` (256 px threshold replaces 600 px),
    `KeyerStore`, `SongVideoStore`, `VideoOnlyTrackSelector`, `SongVideoView`,
    `SongVideoActions`, `SongVideoBackgroundHost`, `AuroraSongVideoScrim`, old `ImageFragment`
    sizing wording, `CoverPagerFragment` fullscreen-lyrics lifecycle, `AuroraPlayerScreen`
    per-song menu/scrim, `QueueScreen`/`NamedQueueBrowserEntry` `loadNamedQueueBrowser` naming
    and `NamedQueueBrowser` fields, and the fw12c `AudioCoverFetcher` threshold note.
- `docs/FEATURES.md`
  - Section 1: new **Atomic queue presentation** bullet (settled timeline, Loading queue…,
    unshuffled key-for-key bridge, single in-place special-shuffle command, playback order
    unchanged).
  - Section 4 Library: new **Custom artist images** bullet (reachable Set/Reset in shared
    artist detail overflow, artist list/grid popups, Home suggestions, genre artist lists,
    Search artist rows and single-artist selection menu; composers/empty/song-list rules;
    PickVisualMedia API 30+ vs permission-free GetContent fallback; 2048 px JPEG, normalized
    display-name identity, duplicate cleanup, canonical signature/Coil key invalidation and
    change/revision refresh across list/detail/home/search/genre/detail-list surfaces; feedback;
    backup compatibility).
  - Section 7 Now Playing: replaced **Song videos and GIFs** with per-song
    `song_video_config.json` (showVideo/display override/separate normalized In cover and
    Fullscreen transforms), byte-identical import, per-song display cycle, crop editor
    pinch/pan/double-tap/Reset/Done/Cancel and aspect rules, Show cover/video retaining clips,
    lyrics over fullscreen video scrims + legacy white/62 % alpha (in-cover still releases),
    max-resolution video track selection/decoded-size Surface/live TextureView/full-size GIF;
    replaced **Sharp covers** with bounded full-source ≥ 256 px policy, `crispCoverArtwork()`
    ARGB_8888 software/no crossfade, `songArtworkCacheIdentity` keys, lock-screen cover/256 px
    wallpaper, 96 dp Compose mini-player, bottom mini-player/ViewSizeResolver defaults,
    `.q2.` CoverProvider cache, explicit 1024 px `CoilBitmapLoader`, MediaStore thumbnail root
    cause and palette 64 px sample note.
  - Section 7 Queue screen: combined selection mode on shown non-active saved queue, uniform
    `AuroraDesign.cornerRadius` + 6/6/4 dp insets/no height jump, selected-current 2 dp stroke,
    rounded `rect_selector_strong`, pending-timeline gating, Loading queue…/bridge behavior,
    in-place single command and browsed-id reset.
  - Section 9 Backup/restore: Song videos `song_video_config.json` non-media bounded merge;
    artist-image live SharedPreferences XML restore with rollback/signature bump/change and UI
    recreation.
- `AGENTS.md` — condensed Repository Code Map updated for `SongVideoCropActivity` manifest
  entry, `SongVideoTransform`/`SongVideoConfig` and `NamedQueueBrowser`, `SongVideoStore`
  config, `MOVE_QUEUE_BLOCK` combined shuffle-state command, max-resolution
  `VideoOnlyTrackSelector`, `CoverArtworkRequests`/256 px fetcher/ViewSizeResolver/`.q2.`
  CoverProvider/explicit `CoilBitmapLoader`, artist-image manager/keyer/refresh, BackupHelper
  song-video config + artist-images live prefs restore, `App` warm-up, adapters/base/views,
  library/player/Aurora/lyrics/queue/settings details, resources/menus/strings/manifest, and
  ADR range 087.
- `docs/agents/domain.md` — ADR count 86 -> 87 and range ADR-001..ADR-087; ADR-080 summary
  amended for ADR-087; ADR-082 summary clarified for fw12d selection shape/atomic timeline
  presentation; remaining fw12d feature/quality changes noted in the closing summary.
- `docs/architecture/ADR-087-per-song-video-config-and-crop-editor.md` — new ADR (Accepted,
  run 12 fw12d) recording the file-backed per-song `song_video_config.json` model/sanitize/
  atomic-write/warm-up/reset rules, backup config entry and bounded merge, full-screen Compose
  crop editor (Done persists/Cancel discards, aspect and gesture rules, transform matrices only),
  layered per-song display override/Show cover behavior, fullscreen video behind lyrics
  scrims/lifecycle, full-resolution source/track/GIF rendering, consequences and measured
  evidence/limits.
- `docs/architecture/ADR-080-song-videos-and-edits-export.md` — Status amended by ADR-087;
  storage/lifecycle/backup decisions updated (file-backed per-song config, fullscreen video
  behind lyrics while in-cover still releases, config entry in Song videos backup); Related
  updated.
- `docs/architecture/ADR-082-queue-manual-order-and-browse.md` — Status clarified for run-12
  fw12d; `loadNamedQueueBrowser` naming; decision added for shown-saved-queue selection mode /
  rounded selected-row shape and atomic timeline presentation (`queueTimelineQueueIdFlow`,
  loading/bridge, browsed-id reset, single `MOVE_QUEUE_BLOCK` shuffle-off command); Related
  updated.
- `docs/MISSING_FEATURES.md` — unchanged (no listed gap implemented or removed; all source
  deltas also stated no change).

## Decisions and source-review observations

- **Fifth brief included.** Per `.orchestra/FW12D_FINAL_SCOPE.md`, the artist-image brief is
  part of this final docs pass; its reachable actions, identity keying, Coil signature
  propagation, Photo Picker fallback, feedback and backup restore compatibility are documented.
- **ADR created.** The song-video-v2 change materially extends ADR-080's persistence/lifecycle/
  backup decision (file-backed per-song config, crop editor, lyrics-over-fullscreen lifecycle,
  full-source render selection), so ADR-087 was added and ADR-080 amended. ADR-082 was
  clarified for selection shape/atomic timeline presentation; no other ADR.
- **No artist-image surface in the Aurora drawer.** Source inspection found the Aurora drawer
  has only navigation rows and the local profile avatar; no artist-image view or refresh hook
  exists there. Docs describe the actual refresh surfaces (artist list/detail, Home artist
  suggestions/rail, Search, Genre detail, DetailList) instead of claiming drawer propagation;
  recorded as a scope/evidence limit.
- **Artist-image popup callback limit.** Source review found `ArtistDetailFragment` (similar
  artists) and `DetailListFragment` reuse `ArtistAdapter`, so `ArtistImageMenu` shows Set/Reset
  entries there, but their `IArtistCallback.artistMenuItemClick` implementations return `false`
  and do not launch picker/reset. Reachable launch paths documented are artist detail overflow,
  Artists/Album artists/Composers list popups and single-artist CAB, Home suggestions, genre
  detail artist lists, Search artist rows and the single-artist selection menu.
- **Per-song display cycle wording corrected from the worker delta.** Actual source
  (`SongVideoActions.cycleSongDisplayMode`) goes null/follow-global -> opposite of the current
  global mode (Fullscreen background when global is In cover; In cover when global is
  Fullscreen) -> In cover -> follow global, opening the editor only when Fullscreen background
  is selected. Docs describe the actual transition and labels.
- **Artist-image evidence is source/compile only.** No device/emulator QA exists for
  `artist-image-fw12d`; no runtime PASS for Photo Picker/refresh/backup is claimed.
- **Feature QA is measurement evidence with limits.** Cover-quality and song-video measurements
  came from debug-only probe APKs (probe code removed from final source) on silent
  `ssilencce-mcp`; queue-order traces and baseline restoration proofs are from their QA_REPORT.
  Limits recorded in CODE_MAP/ADR-087: single square 1400 APIC cover fixture; system media-card
  whole-frame metric nearly unchanged because the card renders small artwork; multi-track video
  fixture exposed one video selection format so the multi-candidate area/fps/bitrate comparator
  is source-reviewed; feature lyrics screenshots used "No lyrics found" placeholder (final QA
  separately requires a real lyric-text fixture); Replace/Merge and in-place special shuffle
  were not separately re-measured after baseline restore; queue selection-shape brief is
  source/compile only.
- **Expected playback_state drift.** Song-video QA REPORT's premeasurement
  `shared_prefs/playback_state.xml` difference was the app's own restore path dropping an
  orphan `shuffle_order` while `shuffle_state=off`; logical DB/queues/prefs remained intact and
  baseline was restored raw-exact.

## Verification

- `docs/CODE_MAP.md` source reconciliation: verified new paths/symbols against the working tree
  (`SongVideoTransform`, `SongVideoCropActivity`/`Screen`, `CoverArtworkRequests`,
  `ArtistImageMenu`, `queueTimelineQueueIdFlow`, `NamedQueueBrowser.shuffleEnabled`,
  `SongVideoStore.CONFIG_FILE_NAME`/`MAX_CONFIG_BYTES`, `onArtistImagesRestored`,
  `parsePreferencesXml` restore path, `crispCoverArtwork`, `.q2.`, `MOVE_QUEUE_BLOCK` +
  `EXTRA_SHUFFLE_STATE`, `MaxResolutionVideoTrackSelectionFactory`, manifest
  `SongVideoCropActivity`, menu/strings resources). All five source workers/mergers report
  ktlint + three-flavor compile green in their STATUS records.
- One focused self-review of the working-tree diff vs `.orchestra/PATCH_BASE`
  (`a04040fed59b0d6fb6c8cb06a76a95dd1a1789f3`): only `AGENTS.md`, `docs/CODE_MAP.md`,
  `docs/FEATURES.md`, `docs/agents/domain.md`, `docs/architecture/ADR-080-...md`,
  `docs/architecture/ADR-082-...md`, new `docs/architecture/ADR-087-...md` and the new
  `openspec/changes/docs-sync-fw12d/` files changed; no source/resource/version/metadata/
  README/contributor/locale/test edits; `git diff --check` clean.
- Three-flavor compile gate (docs-only; no Kotlin/KTS files touched):
  `.\.orchestra\build-gate.ps1 -Tasks ':app:compileGithubDebugKotlin',':app:compileFdroidDebugKotlin',':app:compilePlaystoreDebugKotlin'`
  — **BUILD SUCCESSFUL, exit 0** in 11s (all three compile tasks reported; log
  `C:\Users\geode\Documents\Repos\ssilencce-orchestra\logs\docs-sync-fw12d.log`). No lint,
  assemble, formatter, emulator or device run.
