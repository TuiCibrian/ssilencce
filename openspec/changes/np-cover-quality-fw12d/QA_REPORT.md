# np-cover-quality-fw12d — QA / measurement report

## Status

- Source fix: implemented; temporary `CoverQualityProbe` instrumentation removed from source;
  ktlint passed on all 10 touched Kotlin files; three-flavor compile gate passed
  (`:app:compileGithubDebugKotlin`, `:app:compileFdroidDebugKotlin`,
  `:app:compilePlaystoreDebugKotlin`).
- Device measurement (`ssilencce-mcp`, sole silent lease): **completed** (before/after
  instrumentation logs and 720x1640 screenshots under
  `runtime/verify/results/run12-fw12d/cover-quality/`).
- QA baseline recovery: **completed and proven** (see "Recovery proof" below).
- Device cleanup/release: baseline raw-exact restored after use, fixture removed, MediaStore
  count 58, guest `sync`, graceful `mcp-emulator.ps1 stop -KillEmulator`, actual
  `emulator.exe` + `qemu-system-x86_64.exe` exit verified after 21.5 s (proof:
  `evidence/recovery/device-release-proof.txt`).

## Recovery proof (user STOP killed emulator during previous restore attempt)

1. **Pre-recovery undo archive (before any recovery mutation):** after the emulator booted,
   audio stream 3 was set to 0 and muted; the running app was force-stopped and the complete
   interrupted app data (`shared_prefs` + `databases` + `files`) was captured raw:
   - `evidence/recovery/interrupted-current-app-data.tar` — **1,634,816 B**, SHA256
     `2615943ead6768c96a80e946d22d7ca2e0440def265e0f28c5db1749591dab96`
   - Mutated measurement state confirmed (not baseline): History 57, NamedQueue 12,
     NamedQueueItem 79, PlayCount 53, PlayEvent 221, Playlist 2, Queue 2, prefs 206 keys,
     `aurora_appearance=false`. Tree/file hashes/logical dump saved next to the archive.
2. **Selected baseline:** own latest premeasurement baseline
   `evidence/baseline-app-data.tar` (captured 2026-12-16 22:05 before any fixture install or
   source measurement):
   - **1,250,304 B**, SHA256 **`3d7d8fb0626cf7bf562e5e61cd2222d637435d1c3b61b6c4cd618dbe1a08da18`**
   - Verified complete populated original data: `NamedQueueEntity=11`,
     `NamedQueueItemEntity=129`, `PlaylistEntity=2`, `HistoryEntity=56`, `PlayCountEntity=52`,
     `PlayEventEntity=220`, `SongEntity=4`, `QueueEntity=3`, `InclExclEntity=3`, derived files
     (extra tags index, extra formats, datastore, playback_state), 58 MediaStore audio rows,
     `setup_wizard_completed=true`, `active_named_queue_id=d33148b5-3fd8-4745-b7eb-9e60f7aa3116`,
     prefs 204 keys / 14,729 B SHA256 `04cabf5b...` (same prefs hash as the queue-order
     verified baseline).
   - Cross-check with `queue-order-switch-fw12d` fallback baseline
     `2cbaf0ab93425476dfe626e3d47423bbacc0f8c76fdf127fac76afad1a2ff178`: same DB main file
     hash `0f9bb0f6...`, same prefs/derived files, identical logical rows/counts except two
     premeasurement timestamp fields (`HistoryEntity` 337 and `NamedQueueEntity Sub Two`
     updated at 22:03 before the own baseline capture) and WAL/SHM/`playback_state.xml`
     representation. Own newer complete baseline was therefore used; fallback was not needed.
3. **Restore procedure and verification** (`tools/recovery_capture.py restore-baseline`):
   app force-stopped (`pidof` empty), pushed tar, `run-as com.ssilencce.debug rm -rf
   shared_prefs databases files`, `run-as ... tar xf`, remote tar removed, guest `sync`:
   - Pre-SQLite raw re-extract: **raw tar SHA256 `3d7d8fb0...` equal**, 29/29 raw file
     hashes equal, tree equal, table counts equal, ordered logical dump equal
     (logical SHA256 `4405379f7c9b9ccdf6504f293ea8f06c35233847f478f4032f268ab00ecb9dfd`).
   - Re-extracted the raw baseline a second time after verification, guest `sync`, final
     raw capture: **raw tar SHA256 `3d7d8fb0...` equal**, tree/hashes/counts/logical equal.
   - Final pre-release verification (`tools/recovery_capture.py verify-device final-restored`):
     raw tar still `3d7d8fb0626cf7bf562e5e61cd2222d637435d1c3b61b6c4cd618dbe1a08da18`,
     logical SHA `4405379f...`, 58 MediaStore audio rows, fixture folder
     `/sdcard/Music/QA/CoverFw12d` absent, display overrides back to baseline
     `540x1200` / `210` (physical `1080x2400` / `420`).
   - Evidence: `evidence/recovery/{interrupted-current-*,restored-pre-sqlite-*,restored-final-*,
     final-restored-*,baseline-restore-summary.txt,restored-device-info.txt,
     device-release-proof.txt}`.
4. **Release:** guest `sync` (exit 0), helper stop log `Emulator stopped`, waited polled until
   actual process exit: `emulator.exe`/`qemu-system-x86_64.exe` gone and `adb devices` empty
   at 21.5 s; result `STOPPED (actual emulator/qemu exit verified)`. `.orchestra/DEVICE_RELEASED`
   written; no further device use.

## Measurement environment and artefacts

- AVD `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36, x86_64, launched with
  `-avd ssilencce-mcp -no-snapshot -no-boot-anim -no-audio` (default GPU), audio stream 3
  volume 0 + muted. Measurement window 720x1640 density 2.0 (320 dpi), matching the POCO C75
  resolution; baseline display override 540x1200/210 restored at cleanup.
- Fixture: `/storage/emulated/0/Music/QA/CoverFw12d/QACoverQuality1400.mp3` (20.0 s 128 kbps
  MP3, embedded ID3v2.3 APIC `image/jpeg` **1400x1400**, 820,968 B). MediaStore
  `audio/albumart/<albumId>` returned a downscaled **280x280 JPEG, 35,447 B**.
- Measurement APKs (debug-only probe build; probe removed from source):
  before `apks/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`
  SHA256 `CDD183D89BF11ED730039FA67FEB7080701862068D840CC6479B8029B8F94EBA`;
  after `apks/after/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`
  SHA256 `CC7AFA003432D09D8CAC467C3A2B8047AF5F5097BF909761A7D551F0FD39A417`.
- Raw logcat: `evidence/before-*.log`, `evidence/after-*.log`; `CoverQuality` line extracts:
  `evidence/extracts/*.coverquality.txt`; screenshots: `screenshots/before-*.png` and
  `screenshots/after-*.png` (720x1640).

## Before/after numeric instrumentation (same fixture and UI states)

| Surface / role | Before (probe log) | After (probe log) |
|---|---|---|
| **Now Playing cover — Aurora** (view 608x608) | request 608x608, Precision EXACT, Scale FIT, request-start `bitmapConfig=HARDWARE crossfade=200 allowHardware=false allowRgb565=false memoryCacheKey=nowplaying:song:1803:Pixels(px=608)...` (no policy identity), placeholder `PlaceholderDrawable` (icon), `transformations=[]`; source `fetcher-local source=mediastore bytes=35447 sourceBitmap=280x280` → decoded **608x608 ARGB_8888 sampled=true** from upscaled 280 px thumbnail | request 608x608 EXACT **FILL**, `allowHardware=false allowRgb565=false bitmapConfig=ARGB_8888 crossfade=0`, placeholder icon, `transformations=[]`, `memoryCacheKey=nowplaying:song:Pixels(px=608)xPixels(px=608):id=1803:modified=...:album=...:path=...:folder=false:ignore=false:art=true`; source `source=embedded bytes=820968 sourceBitmap=1400x1400` → decoded **608x608 ARGB_8888 sampled=true** |
| **Aurora backdrop** | palette gradient from cover bitmap: `palette-input bitmap=608x608 config=ARGB_8888 sampleSize=64`; `palette-output backgroundColor=#ff6c3410 primaryColor=#ffd86820` (from upscaled 280 px thumbnail) | same palette path (no extra Coil request; 64 px sample copy): `palette-input bitmap=608x608 config=ARGB_8888 sampleSize=64`; `palette-output backgroundColor=#ff60400e primaryColor=#ffe09828`; legacy Default `#ff5e400d/#ffe09820`; FullCover `#ff64440a/#ffe8a020` |
| **Now Playing cover — legacy Default** (view 656x656) | request 656x656 EXACT **FIT**, crossfade 0, memory key `nowplaying:song:1803:Pixels(px=656)...`; source MediaStore **280x280** → decoded **656x656 ARGB_8888** upscaled | request 656x656 EXACT **FILL**, ARGB_8888/crossfade 0, identity+size key; source embedded **1400x1400** → decoded **656x656 ARGB_8888** |
| **Now Playing cover — legacy FullCover** (view 720x1640) | requestedSide 1640, EXACT FIT; source MediaStore **280x280** → decoded **1640x1640 ARGB_8888** | requestedSide 1640 (screen side cap), EXACT **FILL**, ARGB_8888/crossfade 0; source embedded **1400x1400** → decoded **1640x1640 ARGB_8888** (bounded display-size decode, never ORIGINAL) |
| **Lock-screen cover** (view 608x608, 304 dp @2.0) | `sizeResolver=ConstraintsSizeResolver`/`RealViewSizeResolver`, Precision INEXACT, Scale FILL, request-size `Undefined` then target cached check `4096x4096`; `Memory cached image's size (300,300) smaller than target`; shared default key; source MediaStore **280x280** → `lockscreen-cover-success view=608x608 bitmap=280x280 config=ARGB_8888` | explicit request **608x608**, EXACT FILL, ARGB_8888 software/crossfade 0, key `lockscreen:cover:608:id=1803:...`; source embedded **1400x1400** → `lockscreen-cover-success view=608x608 bitmap=608x608 config=ARGB_8888 sampled=true` |
| **Lock-screen blurred wallpaper** | `lockscreen-wallpaper composable=720x1640`; request **720x1640** FIT INEXACT; source MediaStore **280x280** → decoded **280x280 ARGB_8888** | bounded request **256x256**, EXACT FILL, ARGB_8888 software/crossfade 0, key `lockscreen:wallpaper:256:id=1803:...`; source embedded **1400x1400** → decoded **256x256 ARGB_8888** |
| **Notification / system media-card artwork** (`CoilBitmapLoader` + `CoverProvider`) | `request-start data=Uri(content://...cover/song/1803)` size 1024x1024 EXACT FIT, **bitmapConfig=HARDWARE crossfade=200** memoryCacheKey=null; CoverProvider old cache file `1_1803.jpg` (1024x1024, 559,561 B, Laplacian var 3,127.12, generated from 280x280 MediaStore) → `bitmaploader-success bitmap=1024x1024 ARGB_8888` | `bitmaploader-request size=1024x1024 EXACT FIT allowHardware=false allowRgb565=false bitmapConfig=ARGB_8888 crossfade=false memoryCachePolicy=DISABLED`; `coverprovider-request match=1 id=1803 size=1024 cachedFile=1_1803.q2.jpg`; source embedded **1400x1400** → `coverprovider-bitmap bitmap=1024x1024 ARGB_8888 target=1024`; new cached file `1_1803.q2.jpg` 1024x1024, 817,117 B, Laplacian var 36,350.50 (mean gradient 112.26 vs 81.11) |
| **Bottom mini player** (legacy `MiniPlayerFragment`) | view 84x84 / 100x100, default key null; resolved request 84/100 but reused **300x300 MEMORY_CACHE** bitmap from shared `song::...` key (queue row) | explicit 84x84 / 100x100, EXACT FILL, ARGB_8888 software/crossfade 0, key `miniplayer:bar:84:id=1803:...` / `miniplayer:bar:100:id=1803:...`; decoded **84x84 / 100x100 ARGB_8888** (source MediaStore 280x280 for 100 px, still ≥ display size; 84 px fast thumbnail path) |
| **Compose mini-player popup** (192x192) | `sizeResolver=ConstraintsSizeResolver`, INEXACT, `bitmapConfig=HARDWARE crossfade=200`, default resultKey `content://com.ssilencce.debug.cover/song/1803`; decoded 192x192 ARGB_8888 from old low-res CoverProvider cache | `sizeResolver=RealSizeResolver(192x192)` EXACT FILL, ARGB_8888 software/crossfade 0, key `miniplayer:artwork:192:song:id=1803:...`; cache hit on `q2` file generated from embedded 1400 source → decoded 192x192 ARGB_8888 |
| **Widget artwork (300 px, extra role)** | request 300x300 EXACT FILL, source MediaStore **280x280** → decoded 300x300 ARGB_8888 | request 300x300 EXACT FILL, ARGB_8888, source embedded **1400x1400** → decoded 300x300 ARGB_8888 |
| **Small list/queue thumbnails (96 px)** | fast MediaStore path | unchanged fast MediaStore path (`fetcher-request requestedSidePx=96`; `< 256` threshold) |
| **Cache roles** | old cache filename `1_1803.jpg`; default shared memory key across surfaces; legacy `Size.ORIGINAL` ImageView defaults | `q2` schema filename `1_1803.q2.jpg`; old-schema files ignored/deleted at prune; per-surface size+artwork identity keys; every `ImageView.songImage/albumImage/artistImage/playlistImage` defaults to `ViewSizeResolver` |

### Screenshot sharpness metrics (whole 720x1640 frame, `tools/analyze_sharpness.py`)

| Before → After screenshot | Laplacian variance | Mean gradient | p99 gradient | Mean abs diff |
|---|---|---|---|---|
| `before-aurora-nowplaying.png` → `after-aurora-nowplaying.png` | 9,442.86 → **17,782.53 (+8,339.67)** | 51.05 → 60.48 | 579.04 → 637.00 | 8.29 |
| `before-legacy-default-nowplaying.png` → `after-legacy-default-nowplaying.png` | 10,043.80 → **18,784.39 (+8,740.59)** | 55.91 → 66.33 | 596.00 → 633.06 | 6.70 |
| `before-legacy-fullcover-nowplaying.png` → `after-legacy-fullcover-nowplaying.png` | 3,129.20 → **10,978.36 (+7,849.15)** | 47.91 → 68.06 | 339.64 → 512.02 | 17.70 |
| `before-lockscreen.png` → `after-lockscreen.png` | 9,070.40 → **20,529.63 (+11,459.24)** | 52.08 → 65.35 | 546.00 → 692.00 | 38.77 |
| `before-mini-popup.png` → `after-mini-popup.png` | 10,921.72 → 12,464.34 (+1,542.61) | 32.23 → 32.72 | 649.28 → 648.20 | 0.58 |
| `before-system-media-card.png` → `after-system-media-card.png` | 11,336.22 → 11,203.29 (−132.92) | 24.65 → 24.15 | 811.95 → 811.95 | 0.23 |

The system media card renders the cover at a small card size, so the 720x1640 frame metric is
nearly unchanged; the underlying logged/cached artwork is 1024x1024 regenerated from the
1400x1400 APIC (q2 cache, Laplacian 3,127 → 36,350). Mini-player popup/bottom bar difference
is localised to the small artwork area, so whole-frame mean diff is small; both screenshots
show the bottom mini-player bar as well.

## Root cause confirmed by logs

- Default `ignore_media_store=false` routed every local request, including 608/656/1640 px
  Now Playing and lock-screen requests, through `content://media/external/audio/albumart`,
  which returned a 280x280 JPEG (35,447 B) that Coil then upscaled to 608/656/1640/1024.
  `AudioCoverFetcher` now uses the embedded APIC (TagLib) for requests ≥ 256 px (or folder
  cover when `use_folder_art=true`), with MediaStore only as fallback; logs after fix show
  `source=embedded bytes=820968 sourceBitmap=1400x1400` for every large surface.
- Legacy ImageView requests had no view size resolver (`Size.ORIGINAL`) and shared the default
  `AudioCoverKeyer` memory key; the bottom bar reused the queue row's 300x300 bitmap. They
  now default to `ViewSizeResolver` and explicit surface requests use dedicated size+identity
  keys. All visible covers pin ARGB_8888, software bitmaps, RGB_565 off, crossfade off.
- Lock-screen cover requested Undefined/4096 with the shared key and wallpaper decoded
  720x1640 for a 42 dp blur; fixed with measured 608 px cover and bounded 256 px wallpaper.
- CoverProvider's old cache file persisted a low-resolution 1024 upscale; `q2` schema
  invalidates/prunes it, and new cache is generated from the full embedded APIC.
- Palette sampling was never a smaller cover source: it receives the full decoded cover
  bitmap and copies a 64 px sample internally; output colors now derive from full APIC pixels.

## USER CHECKS ON POCO (720x1640, release APK)

Compare `screenshots/before-*.png` vs `after-*.png` at 720x1640:
1. **Aurora Now Playing** — cover grid/detail should look crisp (Laplacian variance roughly
   doubled from 9.4k to 17.8k) and backdrop tint now comes from the 1400 px APIC; recovered
   colors `#60400E` / `#E09828` vs old `#6C3410` / `#D86820`.
2. **Legacy Default and FullCover Now Playing** — no soft 280 px upscale; FullCover fills
   720x1640 from the embedded image at bounded 1640 px decode; p99 gradient rises 340→512;
   no placeholder/crossfade lingering (crossfade 0, icon placeholder only).
3. **Lock screen** — cover decoded 608x608 from embedded APIC (was 280x280); blurred
   wallpaper is a bounded 256 px embedded decode.
4. **Notification / system media card** — after installing the fixed build, old
   `1_1803.jpg` cache is ignored/pruned and new `q2` artwork is generated 1024x1024 from the
   full APIC (cache sharpness 3.1k→36.4k).
5. **Bottom mini player and mini-player popup** — 84/100/192 px artwork uses its own
   key/decoded size, no 300 px queue-row cache reuse or shared key; small list thumbnails
   remain on the fast MediaStore path.

## Limitations / observations

- The probe logged `Unable to create a fetcher` for adjacent library songs (`id=19/20`) whose
  files are absent in the emulator fixture set; the fixture song (id 1803) itself loaded
  successfully before and after.
- `before-notification.png` captured the notification shade before the media card expanded;
  `before-system-media-card.png` / `after-system-media-card.png` are the matching system
  media-card screenshots.
- No source fixes were made during QA; temporary instrumentation exists only in the saved
  measurement APKs under `runtime/verify/results/run12-fw12d/cover-quality/apks/`.
