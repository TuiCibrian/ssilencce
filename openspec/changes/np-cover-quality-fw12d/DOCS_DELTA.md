# np-cover-quality-fw12d — root causes, decisions and doc deltas

## Root causes found (static code analysis + probe plan)

1. **Default artwork route used MediaStore's album-art cache for full-screen requests.**
   `preferences_screen_library.xml` defaults `ignore_media_store` to `false` and
   `App.onCreate` writes that default into SharedPreferences. `SongMapper` therefore maps
   `AudioCover.isIgnoreMediaStore = false`, and `AudioCoverFetcher.openLocalCover()` returned
   only `openMediaStoreCover()` (`content://media/external/audio/albumart/<albumId>`) for
   every request, including Now Playing, lock screen, notification/async artwork and widget
   (300 px). MediaStore's `audio/albumart` URI can serve a downscaled album-art thumbnail
   instead of the song's 1000-1400 px embedded APIC, so the previous view-sized decode
   (`np-cover-seek-fw12c`) upscaled a thumbnail-sized source.
   The previous Deezer fallback also treated `Size.ORIGINAL` as side 0, choosing the small
   preferred image size instead of a large cover.

2. **Legacy ImageView cover requests defaulted to `Size.ORIGINAL` and shared the default
   key.** `ImageView.songImage/albumImage/artistImage/playlistImage` called Coil
   `ImageView.load` without a size resolver; Coil's request default is `Size.ORIGINAL`.
   The legacy bottom mini player (`MiniPlayerFragment`) and `LockScreenCover` thus decoded
   full-original bitmaps (or reused each other's cached bitmap because both used the default
   `AudioCoverKeyer` memory key, which has no size in the key when no transformations are
   set). Other legacy ImageView covers (album/artist headers, next-song art, search rows)
   decoded full originals too. The lock-screen cover also requested `Scale.FIT` and shared
   the default key with the bottom mini player.

3. **Lock-screen wallpaper decoded full-screen art for a blurred backdrop.**
   `LockScreenWallpaperBackground` passed `model = song` to `AsyncImage`; the Compose
   constraints size resolver requested a full-screen bitmap (EXACT can even upscale a
   square source to the tallest screen dimension) just to blur it.

4. **CoverProvider's 7-day cache could serve stale low-res JPEGs.**
   `CoverProvider.cacheFileName()` was keyed only by route/id/size (no cache schema
   version), so a JPEG generated from a downscaled source before the fetcher fix would
   remain cached and be served to Mini Player Preview, notifications, Android Auto and
   system lock-screen artwork until expiry (or 128 MB pruning). Its decode request did not
   explicitly pin ARGB_8888/software/RGB_565 policy.
   `CoilBitmapLoader` (notification/Media3 artwork) used `.size(1024)` with default
   precision/scale/config rather than an explicit 1024 square ARGB_8888 software request.
   (The 512 px CoverProvider thumbnail route is used only by Android Auto/Auto artwork via
   `getAutoArtUri`, not by Now Playing/lock screen.)

5. **Non-square embedded art was decoded with FIT for center-cropped views.**
   The Now Playing `ImageFragment` request used Coil's default `Scale.FIT` with a square
   request; a non-square APIC decoded one dimension below the square cover view and was
   then upscaled by `centerCrop`. Square 1400 px APICs were unaffected by this item but
   are covered by the switch to `Scale.FILL`.

Checked and confirmed not to be the cause: the Now Playing palette sample runs on a
private 64 px copy and recycles only that copy; `allowHardware(false)` is intentional for
palette sampling; `ImageFragment` already disables crossfade and uses an icon placeholder
(not a bitmap thumbnail) and keys its memory cache by size + artwork identity (the key now
also includes `ignore_media_store`); the legacy blurred backdrop uses a separate
`nowplaying:blur:<id>:<radius>` 256 px INEXACT key; `SongVideoView` stays hidden without a
clip. The Aurora backdrop is a palette-derived gradient (no Coil request); it consumes the
palette from the full-resolution Now Playing decode.

## Fix summary

- **`coil/CoverArtworkRequests.kt` (new):** shared `HIGH_RES_COVER_REQUEST_PX = 256`,
  `ImageRequest.Builder.crispCoverArtwork()` (`crossfade(false)`, `allowHardware(false)`,
  `allowRgb565(false)`, `bitmapConfig(ARGB_8888)`), and `songArtworkCacheIdentity()` (song id,
  modified time, album id, path, folder-art/ignore-MediaStore/art-enabled prefs).
- **`AudioCoverFetcher`:** computes requested pixel side (ORIGINAL/undefined treated as
  large); requests with side `>= 256 px` use the full embedded APIC via TagLib or the folder
  cover when `use_folder_art` is configured, with MediaStore album art only as a fallback
  when MediaStore covers are not ignored. Small list thumbnails keep the fast MediaStore path.
  The Deezer fallback uses `ImageSize.LARGE` (1000 px `cover_xl` when available) for all
  large requests (including `Size.ORIGINAL`).
- **`CoilExtension`:** every `ImageView.songImage/albumImage/artistImage/playlistImage`
  defaults to `size(ViewSizeResolver(this))` so legacy ImageViews decode at their actual
  laid-out pixel size instead of `Size.ORIGINAL`; callers can override `size()` afterwards.
- **Now Playing (`ImageFragment`):** view-sized square decode (`max(view.width, view.height)`,
  capped to screen side and 2048 px), `crispCoverArtwork()`, `Scale.FILL` + `Precision.EXACT`
  (crisp center-crop for non-square art), and the size + artwork-identity memory cache key
  (now including `ignore_media_store`).
- **Lock screen (`LockScreenPlayerScreen`):** cover uses the measured square panel side in
  px, `crispCoverArtwork()`, `Scale.FILL`, EXACT, and a dedicated
  `lockscreen:cover:<px>:<identity>` key (reloaded only when song/size/policy changes).
  The blurred wallpaper is a bounded `Size(256, 256)` FILL EXACT request with its own
  `lockscreen:wallpaper:256:<identity>` key, keeping memory tiny while still crisp enough
  for the 42 dp blur.
- **Compose mini player (`MiniPlayerScreen`):** explicit `96.dp` square px request against
  the CoverProvider URI with `crispCoverArtwork()`, EXACT FILL, and a dedicated
  `miniplayer:artwork:<px>:<identity>` key. **Bottom mini player (`MiniPlayerFragment`):**
  explicit layout-size px square request with the same policy and `miniplayer:bar` key.
- **`CoverProvider`:** cache filenames gain `.q2.` schema version (invalidates old
  low-resolution cached JPEGs; prune deletes obsolete names), and its decode uses
  `crispCoverArtwork()` + EXACT/FIT. Max cached dimension stays 1024 (bounded; enough for a
  720 px-wide display); the Android Auto 512 px route is unchanged.
- **`CoilBitmapLoader`:** explicit `Size(1024, 1024)`, EXACT/FIT, ARGB_8888, no
  hardware/RGB_565, crossfade off, memory cache disabled (notification/lock-screen system
  artwork path).
- **Legacy blurred backdrop (`AbsPlayerFragment.applyBlur`):** pins software ARGB_8888
  (no RGB_565) while keeping its 256 px INEXACT key/transform/crossfade.
- No Room change (stays v12), no new preferences, no new/changed strings, no version or
  test configuration changes. Room/DB untouched.

## Measurement proof (executed on silent `ssilencce-mcp`, 720x1640 @ density 2.0)

- Fixture: `runtime/verify/results/run12-fw12d/cover-quality/fixtures/QACoverQuality1400.mp3`
  (~20 s 128 kbps MP3, embedded 1400x1400 JPEG APIC, 820,968 B; MediaStore albumart route
  returned a 280x280 35,447 B thumbnail). Generator: `tools/make_fixture.py`.
- Debug-only probe (`CoverQualityProbe`, removed from final source; present only in the
  measurement DebugApks saved under `runtime/verify/results/run12-fw12d/cover-quality/apks/`)
  logged Coil request size/precision/scale/allowHardware/allowRgb565/bitmapConfig/crossfade/
  memoryCacheKey/placeholder/transformations, resolved size, decoded bitmap width/height/
  config/dataSource/isSampled, local source kind + source bitmap bounds, view/composable
  sizes, and palette input/output (Aurora backdrop).
- Before/after numeric results (full table and raw log paths in `QA_REPORT.md`):
  - Aurora Now Playing (view 608x608): before request EXACT/FIT, request-start HARDWARE/
    crossfade 200, source MediaStore **280x280**→decoded 608x608 ARGB_8888, palette output
    `#6C3410`/`#D86820`; after EXACT/FILL, ARGB_8888/crossfade 0, dedicated
    `nowplaying:song:Pixels(px=608)xPixels(px=608):id=1803:...` key, source embedded
    **1400x1400**→decoded 608x608 ARGB_8888, palette output `#60400E`/`#E09828`.
  - Legacy Default (view 656x656): 280x280→656x656 FIT before; embedded 1400x1400→656x656
    FILL/EXACT ARGB_8888 after.
  - Legacy FullCover (view 720x1640, requestedSide 1640 display cap): 280x280→1640x1640
    before; embedded 1400x1400→1640x1640 FILL/EXACT ARGB_8888 after.
  - Lock screen (view 608x608, 304 dp @2.0): before source 280x280→bitmap 280x280 (shared
    key, attempted target 4096, rejected 300x300 cache); after request 608x608 EXACT/FILL,
    embedded 1400x1400→bitmap 608x608 ARGB_8888, key `lockscreen:cover:608:...`.
    Wallpaper before request 720x1640→bitmap 280x280; after bounded request 256x256
    EXACT/FILL embedded→256x256 ARGB_8888, key `lockscreen:wallpaper:256:...`.
  - Notification/system artwork: before request-start 1024x1024 HARDWARE/crossfade 200 and
    old `CoverProvider` cache file `1_1803.jpg` (1024x1024, 559,561 B, MediaStore 280x280
    upscale, Laplacian 3,127.12); after `CoilBitmapLoader` explicit 1024x1024 EXACT/FIT
    ARGB_8888 software/crossfade off/memory cache disabled, new `1_1803.q2.jpg` (1024x1024,
    817,117 B, from embedded APIC, Laplacian 36,350.50).
  - Bottom mini player (84/100 px): before reused 300x300 MEMORY_CACHE from shared
    `song::...` queue-row key; after dedicated `miniplayer:bar:84:...` / `bar:100:...`
    EXACT/FILL ARGB_8888 (100 px fast MediaStore source 280x280 still ≥ view; 84 px thumbnail
    path). Compose mini-player popup 192 px: before ConstraintsSizeResolver INEXACT
    HARDWARE/crossfade 200 with default URI key; after RealSizeResolver 192x192 EXACT/FILL
    ARGB_8888 software/crossfade 0, key `miniplayer:artwork:192:...`, q2 cache hit.
  - Widget 300 px: 280x280→300x300 before; embedded 1400x1400→300x300 ARGB_8888 after.
    All visible covers use ARGB_8888 software bitmaps, no RGB_565, no crossfade; palette
    input is always the full decoded cover bitmap sampled to 64 px internally.
- Screenshot sharpness (720x1640 whole frame, before→after laplacian variance):
  Aurora 9,442.86→17,782.53; Legacy Default 10,043.80→18,784.39; Legacy FullCover
  3,129.20→10,978.36; Lock screen 9,070.40→20,529.63; mini popup 10,921.72→12,464.34
  (localised artwork change); system media card frame nearly unchanged (small card size;
  cached bitmap sharpness improved 3.1k→36.4k).
- Baseline recovery proof and device cleanup are in `QA_REPORT.md` ("Recovery proof"):
  interrupted current data preserved as undo archive SHA256 `2615943e...`; own premeasurement
  baseline tar SHA256 `3d7d8fb0...` restored raw-exact twice (29/29 file hashes, logical SHA
  `4405379f...`, counts 11/129/2/56/52/220, 58 MediaStore rows, setup complete), fixture
  removed, guest sync, graceful stop with actual qemu exit verified after 21.5 s.
- **USER CHECKS ON POCO:** compare the before/after screenshots for the Aurora Now Playing
  cover, legacy FullCover/Default cover, lock-screen cover, notification/system media card
  artwork and mini player/bottom bar at 720x1640; inspect the logged source-bitmap vs
  decoded-bitmap vs view px numbers in `QA_REPORT.md`.

## Decisions

- `HIGH_RES_COVER_REQUEST_PX = 256`: large surfaces (Now Playing, lock screen, CoverProvider
  1024 artwork, notification bitmap loader 1024, widgets 300, details) get the full embedded
  APIC or configured folder cover; small list thumbnails keep MediaStore for scroll speed.
- `use_folder_art=true` is honored as the configured source for large requests even when
  `ignore_media_store=false`; if the folder cover is absent, the embedded APIC is used next
  and MediaStore is the final local fallback when MediaStore covers are not ignored.
- Lock-screen blurred wallpaper is intentionally capped at 256 px (`Scale.FILL`, EXACT);
  it is scaled up and blurred so full-screen decode was wasted memory, not visible detail.
- Bumped the CoverProvider cache filename schema to `q2` instead of clearing the whole
  cache directory so existing cached files from other harmless entities age out/prune
  normally while all old-format cover files are ignored and deleted on prune.
- Debug-only probe logging was removed from final source; saved measurement APKs retain it
  for reproducible before/after evidence only.

## Doc deltas for the docs agent

### `docs/CODE_MAP.md`

Add new file entry:

- `coil/CoverArtworkRequests.kt` — **Purpose:** Shared cover-quality request policy and
  cache-key identity. **Responsibilities:** `HIGH_RES_COVER_REQUEST_PX` (256 px threshold for
  full embedded/folder artwork), `ImageRequest.Builder.crispCoverArtwork()` (crossfade off,
  `allowHardware(false)`, `allowRgb565(false)`, `bitmapConfig(ARGB_8888)`), and
  `songArtworkCacheIdentity(context, song)` (song id, modified time, album id, path,
  folder-art/ignore-MediaStore/art-enabled preferences). **Consumed by:** `ImageFragment`,
  `LockScreenPlayerScreen`, `MiniPlayerScreen`, `MiniPlayerFragment`, `CoverProvider`.
  **Notes:** keys keep explicit cover caches from mixing small queue/mini-player bitmaps
  with large cover bitmaps.

Add/update entries:

- `coil/fetcher/AudioCoverFetcher.kt` — **Responsibilities:** compute requested pixel side
  (ORIGINAL/undefined treated as large); for requests `>= 256 px` use the full embedded
  APIC (TagLib front cover) or the configured folder cover (`use_folder_art`), with MediaStore
  `audio/albumart` only as a fallback when MediaStore covers are not ignored; small
  thumbnails keep the fast MediaStore path; online Deezer fallback requests `ImageSize.LARGE`
  for large requests (including ORIGINAL). **Notes:** fixes full-screen covers being served
  MediaStore's downscaled album-art thumbnail under the default `ignore_media_store=false`.
- `coil/CoilExtension.kt` — **Responsibilities:** `ImageView.songImage/albumImage/
  artistImage/playlistImage` now default to `size(ViewSizeResolver(this))` so legacy
  ImageView requests decode at their laid-out pixel size instead of `Size.ORIGINAL`;
  callers may override `size()` in the builder.
- `coil/CoverProvider.kt` — **Responsibilities:** cache filenames include the `.q2.` cache
  schema version and pruning deletes entries from older schemas; decode requests use
  `crispCoverArtwork()` with EXACT/FIT sizing; max cached dimension remains 1024 px.
  **Notes:** invalidates previously cached low-resolution cover JPEGs and forces the
  high-resolution source path for regenerated 1024 px artwork.
- `coil/CoilBitmapLoader.kt` — **Responsibilities:** notification/Media3 artwork loader
  now uses an explicit `Size(1024, 1024)`, EXACT/FIT, ARGB_8888 software request with
  crossfade off and memory cache disabled.
- `core/palette/PaletteProcessor.kt` — **Notes:** unchanged sample behavior; operates on a
  private 64 px copy (not a cover source); Aurora backdrop/gradient consumes this palette.
- `ui/screen/player/cover/page/ImageFragment.kt` — **Responsibilities:** view-sized square
  decode (`max(view.width, view.height)` capped to screen side/2048 px) uses
  `crispCoverArtwork()`, `Scale.FILL` + `Precision.EXACT`, and the
  size + artwork-identity key from `songArtworkCacheIdentity` (includes
  `ignore_media_store`); stale callbacks guarded by generation; crossfade off/icon
  placeholder. **Notes:** non-square embedded covers no longer decode one dimension below
  the center-cropped view.
- `ui/screen/lockscreen/LockScreenPlayerScreen.kt` — **Responsibilities:** lock-screen cover
  uses the measured panel side in px with `crispCoverArtwork()`, EXACT/FILL and a dedicated
  `lockscreen:cover:<px>:<identity>` key; blurred wallpaper requests a bounded
  `Size(256, 256)` FILL/EXACT `crispCoverArtwork()` bitmap with its own
  `lockscreen:wallpaper:256:<identity>` key and only reloads when song/size/policy changes.
- `ui/screen/miniplayer/MiniPlayerScreen.kt` — **Responsibilities:** Compose popup mini
  player artwork uses an explicit `96.dp` px square `crispCoverArtwork()` EXACT/FILL request
  with a dedicated `miniplayer:artwork:<px>:<identity>` key (instead of unsized URI
  constraints).
- `ui/screen/other/MiniPlayerFragment.kt` — **Responsibilities:** bottom mini player
  artwork uses the ImageView layout pixel size with `crispCoverArtwork()` EXACT/FILL and a
  dedicated `miniplayer:bar:<px>:<identity>` key (no `Size.ORIGINAL`).
- `ui/component/base/AbsPlayerFragment.kt` — **Responsibilities:** legacy blurred backdrop
  request pins `allowHardware(false)`, `allowRgb565(false)`, ARGB_8888 in addition to its
  256 px INEXACT key/BlurTransformation/crossfade.

### `docs/FEATURES.md`

Add/update to the Now Playing section (replacing/expanding the existing "Sharp covers" bullet):

- "**Sharp covers** — the Now Playing cover is decoded at the cover view's actual pixel size
  (capped at the screen side and 2048 px, FILL/EXACT, reloaded on resize) in software
  ARGB_8888 with crossfade off. Large cover requests (Now Playing, lock screen,
  notifications, widgets, detail headers) read the full embedded APIC (or the configured
  folder cover when Use folder images is enabled), falling back to MediaStore album art
  only when needed; small list thumbnails keep the fast MediaStore path. Lock-screen cover
  uses its measured panel size and dedicated cache key; its blurred wallpaper is a bounded
  256 px request; mini-player artwork uses explicit size/keys; legacy ImageViews decode at
  their laid-out pixel size instead of `Size.ORIGINAL`; CoverProvider cache files carry a
  schema version so old downscaled JPEGs are invalidated; notification/Media3 artwork uses
  an explicit 1024 px ARGB_8888 loader; online Deezer fallback uses `cover_xl`/large images
  for large requests."

### `docs/MISSING_FEATURES.md`

No change.

### `AGENTS.md` (condensed code map)

- In `coil/` mention `CoverArtworkRequests.kt` (`HIGH_RES_COVER_REQUEST_PX = 256`,
  `crispCoverArtwork()`, `songArtworkCacheIdentity()`), the `AudioCoverFetcher` large-request
  full embedded/folder source rule with MediaStore fallback only, the `CoilExtension`
  `ViewSizeResolver` default, the `.q2.` CoverProvider cache schema, and the explicit 1024 px
  software ARGB_8888 `CoilBitmapLoader`.
- In `ui/` mention now-playing `ImageFragment` FILL/EXACT + `songArtworkCacheIdentity` key,
  lock-screen cover/wallpaper explicit sizes + dedicated keys, and mini-player explicit
  cover requests.
- In `docs/architecture/ADR-*`: no new ADR (bug/quality fix; Room/preferences/architecture
  unchanged).

### `docs/agents/domain.md`

No change (ADR count unchanged; no new ADR).
