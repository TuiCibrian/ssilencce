# PROGRESS — np-video-autohide-fw12f

## 2026-12-21 11:24 — work started (OFF-DEVICE, then lease granted 12:05)

- Mapped fullscreen video, lyrics surfaces and legacy player hosts; proposal/tasks/DOCS_DELTA/QA_REPORT written.
- Both NP parts implemented: auto-hide controls (Aurora + legacy + fullscreen lyrics surface) and
  lyrics restyle/navigation (reading / karaoke / navigation / Back-to-current pill, blur/vignette,
  no dark scrim/pills). New `VideoChromeAutoHide.kt` + `VideoOverlayLyrics.kt` rewrite; English strings only.

## 2026-12-21 12:05–12:15 — all three flavor compiles green (separate shared-gate runs)

After the combined 3-flavor run OOM'd (4.7 GiB Kotlin daemon, plus a fixed `setHidden` property
setter clash renamed to `updateHidden`), each flavor compiled through the shared one-slot gate:
- `:app:compileGithubDebugKotlin` -> BUILD SUCCESSFUL 2m40s exit 0
- `:app:compileFdroidDebugKotlin` -> BUILD SUCCESSFUL 2m35s exit 0
- `:app:compilePlaystoreDebugKotlin` -> BUILD SUCCESSFUL 2m23s exit 0
- `:app:assembleGithubDebug` -> BUILD SUCCESSFUL 1m02s exit 0 — APK sha256
  `bf37d7c8a9683c696957991c84874e1fd3a23afb3ab6f2397e1fe1a312152309`.
- ktlint 1.8.0 clean; focused diff self-review done (no debug code, no unrelated/version/test/
  metadata/translated-string/maintained-doc edits).

## 2026-12-21 12:16–12:38 — first device verification pass (ssilencce-mcp, emulator-5554, silent)

- Own copied helpers only (`runtime/verify/results/run12-fw12f/np-video-autohide-fw12f/tools/`);
  emulator started `-avd ssilencce-mcp -no-audio -no-snapshot -no-boot-anim`, default GPU/window;
  AVD identity verified; STREAM_MUSIC vol 0 + muted before playback and after every launch/reboot.
- Full populated baseline captured before mutation (`evidence/original-baseline-*`): tar sha256
  `7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799` (30 files/6 dirs, manifest
  `d504f9338a4d09775b745ecfbc234487e954a86d8ab23378975e2f6e3eef8b12`); counts 11 queues/129 items/
  2 playlists/56 history/52 playcounts/220 events; 58 MediaStore audio rows; setup complete.
  Ordered rows sha256 `c1fc398a94eb4f887ed7a01cff563861f0d4642911c943d1f4d1f3f7be17760d`;
  full dump `992c938e81f25b96268bc3d653f316681e48402f604bcb1ce87e26aef522d8a8`.
- Installed own APK `-r only`; owned fixtures: app-private `files/song_media/334.mp4` + `345.mp4`,
  `/sdcard/Download/np_alpha_long.lrc` (loaded via app Lyrics source -> File SAF picker for Alpha
  One id 345); global display mode switched to FullscreenBackground via app overflow menu.
- Verified: fullscreen video, controls shown, 4 s auto-hide -> Title - Artist + thin progress,
  tap-to-reveal (playback stayed PAUSED), reading mode, karaoke hidden, navigation mode, tap-line
  seek, scroll-away Back-to-current pill. Found nav list could run behind the bottom bar; fixed
  with 52 dp bottom clip padding. Generated sharper grid fixture to prove API 31+ blur visually.

## 2026-12-21 12:40–12:42 — post-polish rebuild (all3 + own Debug green)

- `videoChromeHidden`/nav polish edit formatted; shared gate: github compile 20s, fdroid compile
  38s, playstore compile 37s, `:app:assembleGithubDebug` 25s — all BUILD SUCCESSFUL exit 0.
- Final APK `ssilencce-1.4.0-beta.3.debug-github-x86_64.apk` sha256
  `94ce8309cd2786d5810f77aa71a97084d8c202fe09ecb26887f5288f16628e87` (72,802,194 bytes,
  12:41:16) installed `-r only`; polished nav bottom clip.

## 2026-12-21 12:42–12:56 — final device evidence, exact restore, actual exit, release

- Replaced both owned video fixtures with `np_video_sharp.mp4` (gradient + crisp white grid so
  RenderEffect blur is visibly proven). Recaptured all six required screenshots with the final
  APK (hashes in QA_REPORT.md):
  - [x] `01-controls-shown.png`
  - [x] `02-auto-hidden.png`
  - [x] `03-reading.png`
  - [x] `04-karaoke-hidden.png`
  - [x] `05-navigation.png` (grid visibly blurred behind the lyric list)
  - [x] `06-back-to-current.png`
- Extra checks: pill tap returns to active line; close returns to reading + chrome restored;
  lyrics overflow menu open 5.5 s did not hide controls; TalkBack/touch exploration enabled
  (`touchExplorationEnabled=true`) kept controls visible >6 s; legacy smoke test (Aurora Glass
  off, legacy Default over fullscreen video + inline video lyrics) reading/karaoke/auto-hide/
  reveal worked without crash; no FATAL/AndroidRuntime lines.
- Removed external fixtures (`/sdcard/Download/np_alpha_long.lrc`, /data/local/tmp copies,
  `/sdcard/ui.xml`), media scan call on Download, Download empty.
- Exact baseline restored with own copied `restore-baseline.ps1`: raw tar sha256
  `7960f2e0014bb4bc1560f109c282309b7caa28662c285a519cf5c0188b947799` == original (byte-identical
  tar), manifest equals, 30/30 device per-file hashes match, logical ordered rows/full dump and
  all table counts match, MediaStore audio 58/images 149 hashes match, music/pictures listings
  match (thumbnails mtime only), settings secure/system identical, global only
  Phenotype_boot_count 130→131, appops modes identical; guest `sync` executed.
- Own `stop-final.ps1`: mcp stop + `adb emu kill`; actual emulator/qemu exit confirmed at
  2026-12-21 12:56:22.685 (18 s), no emulator/qemu processes remain. `.orchestra/DEVICE_RELEASED`
  written. QA_REPORT.md, DOCS_DELTA.md, tasks.md, STATUS finalized.

## Final status

- Controls auto-hide: DONE + device-verified on Aurora + legacy smoke verified.
- Lyrics restyle/navigation: DONE + device-verified (six screenshots).
- Legacy coverage: SOURCE COMPLETE, all3 compiles green, legacy Default smoke-verified.
- Compile gates: all3 flavors green on final source; own Debug APK built and used.
- Baseline restore/sync/actual exit/release: DONE.
