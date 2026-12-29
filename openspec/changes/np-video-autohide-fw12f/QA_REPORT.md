# QA_REPORT — np-video-autohide-fw12f

Date: 2026-12-21. Worker: np-video-autohide-fw12f (own worktree, own measurement APK).
Device lease: `DEVICE_LEASE.md` GRANTED at 12:05 after the coordinator accepted avatar's restore/exit;
released in `.orchestra/DEVICE_RELEASED` at 12:56.
All raw evidence and screenshots are under
`runtime/verify/results/run12-fw12f/np-video-autohide-fw12f/` (raw evidence excluded from patches).

## Implementation summary

### Part 1 — Auto-hide controls over a fullscreen background song video (In cover unchanged)

- Shared state `PlayerViewModel.videoChromeHidden`, `videoLyricsNavigation`,
  `videoChromeInteraction` + setter/emitter.
- New `ui/screen/player/video/VideoChromeAutoHide.kt`: animator-duration-scale + TalkBack/touch
  exploration observers, Initial-pass touch observer, 2 dp thin progress line, 13sp SemiBold
  shadowed "Title - Artist", consuming tap-to-reveal catcher (never triggers a control), and
  `LegacyVideoChromeController` (4 s timer, 200 ms fade, seek/navigation/fullscreen/TalkBack/
  window-focus blocks, delegating `Window.Callback` touch proxy, chrome view collection skipping
  cover/video-host/overlays, host scrim fade).
- Aurora (`AuroraPlayerScreen.kt`): controls shown on enter/song/panel and on any interaction
  (buttons, seeks, gesture flings, pointers, overflow/repeat/play-again modals, external overlay
  interaction flow); never hides while a menu/sheet/dialog/window unfocused, seek drag, pointer
  down, lyrics navigation or touch exploration; 200 ms fade (instant at animator scale 0); hidden
  state Title - Artist + thin progress, with only progress when lyrics visible (karaoke); tap
  catcher reveals without passing through; `songVideoBackdrop` gradients fade with chrome; top-right
  lyrics controls hidden with chrome; `PlayerProgress` seek hooks for Compose Slider and squiggly
  `MusicSlider`.
- Legacy (`AbsPlayerFragment.kt`, `AbsPlayerControlsFragment.kt`): XML chrome fades 200 ms to 0
  (all root views outside cover pager, video host and owned overlays; containers holding anchors
  recursed for Peek/Gradient); hidden Compose overlay (Title - Artist when no lyrics + 2 dp
  progress + tap catcher); seek hook from `AbsPlayerControlsFragment`; gesture resets; window
  focus blocks menus/sheets/dialogs; `destroy()` restores alphas and removes listeners.
- Host/cover: `SongVideoBackgroundHost.setChromeVisible` (scrim fade) and `setSoftBlur`
  (`RenderEffect` blur 10 dp on API 31+, cleared on release); `CoverPagerFragment` observes
  `videoChromeHidden` / `videoLyricsNavigation` / `lyricsFullscreen` and reapplies after show.

### Part 2 — Lyrics over video restyle + navigation mode

- `VideoOverlayLyrics.kt` rewritten: removed every dark pill/panel and the 0.84–0.94 full-panel
  scrim; reading mode centered current 26sp ExtraBold white, previous/next 17sp SemiBold white
  60 %, letter-spacing -0.01em, soft double shadow via two stacked text layers, no box; karaoke
  mode when controls hidden (only current line 30sp ExtraBold + optional translation; the host
  draws the thin progress); status states shadowed without boxes. Tap lyric -> persistent
  Navigation mode: full list with the same alignment/spacing/shadow (current 26sp ExtraBold full
  alpha, adjacent non-current 60 %, farther 40 %), tap line seeks (`line.start - offset`),
  long-press selection/highlight, follow-current until dragged, light radial vignette 10–28 % on
  API < 31 (host blur on API 31+), light local top/bottom gradients, close button top-left,
  minimal bottom bar (play/pause + title + 2 dp progress), "Back to current line" pill when the
  active line is not fully visible, Back closes navigation, accessibility labels/live region,
  reduce-motion gating, list viewport clipped above the bottom bar.
- Full-screen inline over-video lyrics overlay in `AbsPlayerFragment` for Aurora and legacy
  (`videoLyricsOverlay`); `CoverLyricsScreen` suppresses its cover-area video layer; non-video
  inline/fullscreen lyrics unchanged. `InlineLyricsFullscreen.kt` video surface transparent over
  the clip with auto-hiding top controls + transport, hidden karaoke + 2 dp progress (+ title only
  when no line lyrics) + tap catcher, gradients fading with chrome; removed the 0.84–0.94
  fallback black scrim (fallback now uses the normal cover-tinted lyrics backdrop, controls
  visible).
- `LyricsTopControls.kt` button/menu interactions notify the auto-hide timer.
- New English strings only in `values/strings.xml` (old `lyrics_video_*` keys kept for
  translation coverage): `lyrics_video_navigation_open`, `lyrics_video_navigation_state`,
  `lyrics_video_back_to_current`, `lyrics_video_close_navigation`.
- No Room/schema/version/test/README/metadata/contributor/translated-string/maintained-doc edits.

## Build / compile receipts (shared one-slot gate, all three flavors)

Combined 3-flavor run OOM'd (Kotlin daemon 4.7 GiB) and exposed a fixed
`setHidden` property-setter clash (renamed `updateHidden`). Per coordinator instruction each flavor
was then compiled separately through the shared gate:
- First green set: `:app:compileGithubDebugKotlin` BUILD SUCCESSFUL 2m40s exit 0;
  `:app:compileFdroidDebugKotlin` 2m35s exit 0; `:app:compilePlaystoreDebugKotlin` 2m23s exit 0;
  `:app:assembleGithubDebug` 1m02s exit 0 — APK
  `ssilencce-1.4.0-beta.3.debug-github-x86_64.apk` sha256
  `bf37d7c8a9683c696957991c84874e1fd3a23afb3ab6f2397e1fe1a312152309`.
- Device-found polish: navigation list clipped above the minimal bottom bar
  (`VideoOverlayLyrics.kt` 52 dp bottom padding). Re-ran all gates:
  `:app:compileGithubDebugKotlin` 20s, `:app:compileFdroidDebugKotlin` 38s,
  `:app:compilePlaystoreDebugKotlin` 37s, `:app:assembleGithubDebug` 25s — all BUILD SUCCESSFUL
  exit 0.
- Final installed APK: `ssilencce-1.4.0-beta.3.debug-github-x86_64.apk` sha256
  `94ce8309cd2786d5810f77aa71a97084d8c202fe09ecb26887f5288f16628e87` (72,802,194 bytes,
  2026-12-21 12:41:16). Installed with `adb install -r` only.
- ktlint 1.8.0: clean on all touched Kotlin files (format/check); focused diff self-review done.

## Device environment and baseline

- AVD `ssilencce-mcp`, serial `emulator-5554` (every adb call used `-s emulator-5554`), Android 16
  (API 36) x86_64, 540x1200 override; started with own copied helper
  (`-avd ssilencce-mcp -no-snapshot -no-boot-anim -no-audio`, default GPU/window); NO SOUND:
  `cmd audio set-volume 3 0` + `cmd audio adj-mute 3` before playback and after every launch.
- Complete populated baseline captured before any mutation:
  - `evidence/original-baseline-app-data.tar` sha256
    `7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799` (1,362,944 bytes, 30 files,
    6 dirs); manifest `evidence/original-baseline-tree-manifest.txt` sha256
    `d504f9338a4d09775b745ecfbc234487e954a86d8ab23378975e2f6e3eef8b12`.
  - Counts: NamedQueueEntity=11, NamedQueueItemEntity=129, PlaylistEntity=2, HistoryEntity=56,
    PlayCountEntity=52, PlayEventEntity=220, SongEntity=4; MediaStore audio rows 58, images 149;
    `setup_wizard_completed=true`.
  - Logical: ordered rows sha256
    `c1fc398a94eb4f887ed7a01cff563861f0d4642911c943d1f4d1f3f7be17760d`; full dump sha256
    `992c938e81f25b96268bc3d653f316681e48402f604bcb1ce87e26aef522d8a8`.
- Owned disposable fixtures: FFmpeg-generated `fixtures/np_video_bg.mp4` + sharper
  `fixtures/np_video_sharp.mp4` copied as app-private `files/song_media/334.mp4` and `345.mp4`;
  `fixtures/np_alpha_long.lrc` (14 synced lines) pushed to `/sdcard/Download/np_alpha_long.lrc`
  and loaded for Alpha One (media id 345) through the app's **Lyrics source -> File** SAF picker;
  global display mode switched to FullscreenBackground through the Now Playing overflow menu.

## Device verification actually performed

- Fullscreen Background video visible behind Aurora Now Playing; soft top/bottom gradients only.
- Controls shown on entering; after 4 s without interaction controls fade (200 ms) -> hidden state
  shows only "Alpha One - Alpha Artist" (13sp SemiBold, shadow) + 2 dp progress line.
- Tap on hidden video revealed controls and left playback PAUSED (tap did not trigger any control).
- Reading mode over video (sharp grid fixture): prev/next dim 17sp, current 26sp ExtraBold,
  centered, soft shadow, no boxes/pills/scrim; controls + top-right lyrics controls visible.
- Auto-hide with lyrics visible -> karaoke hidden: only current line 30sp ExtraBold + thin progress.
- Tap lyric (with controls visible) -> Navigation mode: full 14-line list, current full alpha,
  adjacent 60 %, farther 40 %, close top-left, play/pause + "Alpha One" + thin progress bottom bar,
  light gradients; video visibly blurred (RenderEffect on API 36; grid lines soft) — no opaque or
  near-black layer.
- Scrolled away after tapping a later line -> "Back to current line" pill appeared; tapping the
  pill centered the active line and hid the pill; close button returned to reading mode with
  controls restored and timer restarted.
- Menu open for 5.5 s (lyrics overflow) -> controls stayed visible (window-focus/dialog block).
- TalkBack/touch exploration enabled (TalkBack service temporarily enabled; dumpsys
  `touchExplorationEnabled=true`) -> controls stayed visible >6 s without auto-hide; settings
  secure restored exactly to baseline afterwards (secure/system snapshots match).
- Legacy smoke test (Aurora Glass toggle off -> legacy Default player over fullscreen video with
  inline video lyrics): overlay rendered reading mode over the clip, auto-hide after 4 s left only
  karaoke line (XML chrome faded, host scrim faded), tap to reveal restored controls without
  toggling playback; no crash. (Not part of the six required screenshots; legacy layout overlaps
  reading lyric with legacy bottom chrome visually — noted limitation, POCO/user check.)
- No FATAL/AndroidRuntime lines during the run (`evidence/logcat-final-no-crash.txt`).

## Required screenshots (saved in `screenshots/`)

| # | File | Shows | Size | SHA-256 |
| --- | --- | --- | --- | --- |
| 1 | `01-controls-shown.png` | Aurora Now Playing over fullscreen video, controls shown | 146,728 | `53be87f7b69ae680ad0dc23ca2a09452bdfd695020cd0d992f34429af661d5ad` |
| 2 | `02-auto-hidden.png` | Hidden after 4 s: Title - Artist + 2 dp progress only | 138,412 | `9f1928190857817554a59fd87b40d6e9927d3f9a09f1cc982d3f157c2f01ebc8` |
| 3 | `03-reading.png` | Reading mode: prev 60 % / current 26sp ExtraBold / next 60 %, soft shadow, video visible | 186,333 | `d8e8111f6a8481b3bd16553f94eca1c872161b5e99d001c59a0e4ef3808b2d69` |
| 4 | `04-karaoke-hidden.png` | Controls hidden with lyrics: current line 30sp + thin progress | 157,399 | `56b6594106b4f7cf5a30bfdbee76b42554ce6d431374e39bd2eca4a199cd1d95` |
| 5 | `05-navigation.png` | Navigation mode: blurred video, full list, close top-left, play/pause+title+progress | 319,985 | `5b7284717b1a8614a051fe542143472248f8be504fd09b67a3e2f57c243559db` |
| 6 | `06-back-to-current.png` | Scrolled away from active line, "Back to current line" pill | 282,824 | `ad772c985cc2cd8ab8de4140629aaff0aac33d8005ca0d10a10d7c61ba40d20a` |

Fixtures used: sharp grid gradient video (`np_video_sharp.mp4`) and `np_alpha_long.lrc`.
Visual feel is a USER CHECK ON POCO per the brief.

## Restoration and device release

- External owned fixtures removed (`/sdcard/Download/np_alpha_long.lrc`, `/data/local/tmp` copies,
  `/sdcard/ui.xml`); media scan call on `/sdcard/Download`; Download empty again.
- Exact baseline restored with own copied `tools/restore-baseline.ps1`: app force-stopped, remote
  `shared_prefs databases files` replaced from original baseline tar, guest `sync` executed; app not
  running.
- Post-restore raw tar `evidence/restored-app-data.tar` sha256
  `7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799` == original; manifest sha256
  `d504f9338a4d09775b745ecfbc234487e954a86d8ab23378975e2f6e3eef8b12` matches; 30/30 device
  per-file hashes match (`evidence/restored-device-file-hashes-direct.txt`).
- Logical proof (`evidence/restored-logical-summary.txt`): ordered rows and full dump hashes match
  original; all table counts match (11/129/2/56/52/220 etc.).
- MediaStore audio rows 58 normalized hash matches original `6398a633...`; images rows 149 hash
  matches; Download empty; `/sdcard/Music` and `/sdcard/Pictures` listings identical except
  `.thumbnails` mtime; `settings secure` and `settings system` identical to baseline; global
  differs only ephemeral `Phenotype_boot_count` (130→131); appops modes identical (timestamps only).
- Guest `sync`, final mute check, then own helper `stop-final.ps1` -> mcp stop + `adb emu kill`;
  actual emulator/qemu exit confirmed at 2026-12-21 12:56:22.685 after 18 s, no emulator/qemu
  processes remain (`evidence/final-stop-log.txt`). `.orchestra/DEVICE_RELEASED` written.

## Limitations

- API < 31 light radial vignette path was not device-tested (emulator is API 36; blur path
  verified). Code path is guarded by `Build.VERSION.SDK_INT < Build.VERSION_CODES.S`.
- Legacy was smoke-tested on the Default legacy player (overlay reading/karaoke + auto-hide +
  reveal); other legacy styles and legacy navigation/selection were not separately
  screenshotted/verified on device. Legacy reading lyric overlaps legacy bottom controls
  visually, as noted.
- System Back closing navigation was not separately exercised on device (close button and pill
  were); BackHandler code is enabled only while navigation is open and not in selection.
- Final feel/contrast judgment belongs to user POCO testing.
