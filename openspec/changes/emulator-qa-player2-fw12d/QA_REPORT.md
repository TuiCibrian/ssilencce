# QA_REPORT — emulator-qa-player2-fw12d (RUN 12 fw12d FINAL QA-2 resume, player)

**Session status: DONE — all five cases accepted.** Case 1 is cited from the prior
same-APK-SHA PASS (`emulator-qa-player-fw12d`); Cases 2–5 were executed fully in this fresh
session on the final manifest DebugApk, with exact baseline capture/restoration and graceful
emulator stop proven below. No source edits, instrumentation, rebuilds, commits or source
fixes were made by QA.

Worktree: `C:\Users\geode\Documents\Repos\ssilencce-wt\emulator-qa-player2-fw12d`
Evidence root: `runtime/verify/results/run12-fw12d/player2/` (`evidence/`, `screenshots/`,
`tools/`, `fixture/`, `recordings/`, `tmp/`). Fixtures/tools copied from the prior
interrupted session's own results (tools' `session.txt` freshly created here).

## Final APK / environment

- Manifest: `C:/Users/geode/Documents/Repos/ssilencce-orchestra/qa-artifacts/fw12d/apks.json`
  (Tree `8dc28deabf2283e6634947e317b5790ea6213dfc`, final DebugApk
  `final-debug-x86_64.apk`, 77,246,759 B). Local SHA256 and manifest SHA256
  **`8842D502492AB17C268629897BC6EE7280469FF8AD51E5268D05985F6AB4FBBF`**
  (`evidence/apk-verification-local.txt`).
- Device base APK verified **identical** SHA256
  `8842d502492ab17c268629897bc6ee7280469ff8ad51e5268d05985f6ab4fbbf`
  (`evidence/apk-verification-device.txt`, `evidence/identity-baseline.txt`:
  `com.ssilencce.debug` version `1.4.0-beta.3.debug`, package lastUpdateTime
  `2026-12-17 21:20:09`). The same final manifest APK remained installed with data preserved;
  QA did not rebuild/reinstall/instrument.
- Device: only AVD `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36 x86_64. Cold
  started via own helper copy `mcp-emulator.ps1 start` (`-avd ssilencce-mcp -no-snapshot
  -no-boot-anim -no-audio`, default GPU, no window/GPU tricks); one MCP session reused:
  `57388be1-b2a5-482d-a016-2aea430a76ab` (`tools/session.txt`).
- NO SOUND: `cmd audio set-volume 3 0` + `cmd audio adj-mute 3` before every playback,
  relaunch and stop; `dumpsys audio` verified `stream_music_muted=true speaker_volume=0`
  (`evidence/audio-mute-*.txt`, `evidence/fixture-device-proof.txt`). PC audio untouched; no
  physical devices, main repo, user Music folder or protected YouTube ids used.
- Display: baseline override `540x1200` / density `210` (physical `1080x2400` / `420`)
  unchanged throughout; verified equal to baseline capture at finish.
- Feature measurement provenance read (no probe APKs installed in this session):
  `qa-artifacts/fw12d/COVER-MEASUREMENTS.md`, `VIDEO-MEASUREMENTS.md`;
  `openspec/changes/np-cover-quality-fw12d/QA_REPORT.md` (probe APKs before
  `CDD183D8...EBA`, after `CC7AFA00...417`);
  `openspec/changes/song-video-v2-fw12d/QA_REPORT.md` (probe APK
  `D6382F54...DDBD`).

## Data preservation (hard gate) — PASS

Baseline captured before any fixture/mutation while app force-stopped
(`evidence/baseline-capture-summary.txt`):

- `evidence/baseline-app-data.tar`: **1,287,168 B**, SHA256
  **`1fd48588401498730bb279358f012bee2d76b9bf63e52e496bff06b9df530d63`**; normalized tree
  35 lines, 29 raw device file hashes; raw DB/WAL/SHM in `evidence/baseline-db-raw/`.
  Compared with prior session baseline `d0e7f240...ccd7ca`, only the derived SQLite shared
  memory `databases/music_database.db-shm` hash differs; all DB/WAL/prefs/logical content
  matches.
- Populated baseline verified (`evidence/baseline-table-counts.txt`,
  `evidence/baseline-key-tables-device.txt`): History 56, NamedQueue 11, NamedQueueItem 129,
  Playlist 2, PlayCount 52, PlayEvent 220, Queue 3, Song 4, InclExcl 3; 58 MediaStore audio
  rows, 149 image rows, 0 video rows; prefs 204 keys / 14,729 B SHA
  `04cabf5b1d6b3ad7fb7386a270ab07042c618f22b1f1bb6191dac2c969d69182`; setup complete;
  active queue `d33148b5-3fd8-4745-b7eb-9e60f7aa3116`; ordered rows SHA
  `0a50f2e379ebbc407e9eb9f10eab9d23386f18a3ecbdcc8680d1340985b4225a`; canonical logical
  dump `9fcccaed9b882e8a63be186d1ee07753c94883f70ad3c558aaa670d7ee45c67f` (18 tables).
- Settings/display/network captured (`baseline-settings-*`, `baseline-wm-*`); Music/QA
  listing = 5 baseline dirs (`baseline-music-qa-ls.txt`), Download empty.
- Own fixtures: audio `QAPlayerCover1400.mp3` (+ `.lrc` with real lyric lines),
  `QAPlayerClipA/B/C.mp3` in `/sdcard/Music/QA/PlayerFw12d/` (MediaStore audio rows 58→62,
  ids 1850/1852/1853/1854); video/GIF probes `fixture_1920x1080.mp4`,
  `fixture_gif_1920x1080.gif` (30 frames rejected by intended budget),
  `fixture_gif_1920x1080_12f.gif`, `fixture_multitrack_360p_1080p.mp4`,
  `fixture_over50mb.mp4` in `/sdcard/Download/VideoFw12d/`; app-created backup
  `Backup_2026-12-19_093104.bmgbak` + crafted restore archives in `/sdcard/Download/`.
  Stored clips under app `files/song_media/1850.mp4`, `1852.mp4`, `1853.gif`,
  `song_video_config.json`.

After QA:

- Removed only own fixtures/artifacts: `/sdcard/Music/QA/PlayerFw12d`,
  `/sdcard/Download/VideoFw12d`, `Backup_2026-12-19_093104.bmgbak`, `QA_case3_*.bmgbak`,
  `qa-*.mp4`/`window_dump.xml`; rescanned `content call ... scan_volume external_primary`
  (`evidence/cleanup-fixtures.txt`). MediaStore back to **58 audio / 0 video / 149 image
  rows**, row lists/sets identical to baseline (`evidence/final-verify-summary.txt`); Audio
  rows 58; Download `total 0`; Music/QA back to 5 dirs; no fixture leftovers.
- Exact full baseline restored while app force-stopped (`restore-baseline.ps1 -Label final`;
  `evidence/restore-final-summary.txt`, `restored-final-*`): tar SHA equal before/after
  (`tarShaMatch=True finalTarShaMatch=True`), tree match true (35/35), device file hashes,
  table counts, ordered rows SHA `0a50f2e3...4225a`, canonical dump `9fcccaed...5c67f`,
  prefs SHA `04cabf5b...69182`; MediaStore 58 rows identical.
- Independent final verify (`evidence/final-verify-summary.txt`): raw re-extracted tar
  `evidence/final-verify-app-data.tar` 1,287,168 B SHA
  `1fd48588401498730bb279358f012bee2d76b9bf63e52e496bff06b9df530d63` equals baseline; 29
  device file hashes; audio normalized rows identical; video `No result found.`; image
  id/name sets identical; wm size/density match baseline files; app `pidof` empty; guest
  `sync` exit 0; audio mute verified.
- Graceful stop (`stop-graceful.ps1 -Label final`; `evidence/stop-final-summary.txt`,
  `stop-final-log.txt`, `stop-final-adb-devices.txt`): helper `stop -KillEmulator` printed
  "Emulator stopped"; actual emulator/qemu processes exited at 10:17:44 after ~21.7 s,
  remaining 0, `adb devices` empty, no emulator/qemu process names running. No device use
  after stop.

## Case results

| Case | Status | Summary |
|---|---|---|
| 1. 1400x1400 APIC cover quality through pager transitions / art roles | **PASS (cited prior same-APK-SHA session)** | Prior `emulator-qa-player-fw12d/openspec/changes/emulator-qa-player-fw12d/QA_REPORT.md` Case 1 PASS: manifest hash same `8842D502...FBBF`; Aurora cover Laplacian 42,299.38 vs before 14,576.97; Legacy Default 36,731.68 vs 11,866.84; FullCover whole-frame 11,130.82 vs 3,129.20; lock screen 42,308.85; CoverProvider `1_1829.q2.jpg` 1024x1024 817,117 B Laplacian 36,350.50 vs 280 upsample 3,157.55; Aurora backdrop RGB `[87.6,58.0,12.2]` vs before `[98.6,47.0,14.1]`; pager recordings no stale low-res placeholder; system media card/mini player captured. Prior instrumentation-free limits apply. |
| 2. Editor aspects / gestures / Done/Cancel / isolation / relaunch / matrix | **PASS** | Global toggle, per-song cycle, Adjust video and Settings display entry open editor at correct panel/cover aspect; pinch 1→2→4 clamp, pan, Reset button, double-tap reset; preview bounds unchanged; Done persists, Cancel preserves; per-song and per-mode (InCover/Fullscreen) isolation; relaunch keeps config/pref and persisted Zoom 2.2×; final screenshots show transformed live fullscreen/in-cover video; matrix-only proof from feature probe + source + unchanged preview/view bounds. |
| 3. Song-video backup/restore + clip-only + invalid/oversize/clamp | **PASS** | Own backup contains 1850.mp4, 1852.mp4, 1853.gif + `song_video_config.json` (showVideo:false on 1850, both-mode transforms on 1850/1852). Remove all clips via UI → restore roundtrip restores all clips byte-identical and config exact bytes SHA `f65056ce...f076`; old clip-only archive restores missing clip 1852 byte-identical while existing config stays unchanged; malformed JSON and >512 KiB config-only archives rejected with "The archive was readable, but none of the selected content could be restored." and files/config untouched; out-of-range config-only clamped (scale 9→4, offsets ±5→±1; fullscreen scale 0.1→1, offsets −2→−1/2.5→1; bogus displayMode dropped; default showVideo omitted) on corrected 1850-key archive. |
| 4. Show cover/video, global switch, lyrics over fullscreen video, InCover release, lifecycle | **PASS** | Show cover persists per song (`showVideo:false`) without deleting clip (hash `13a437d9...7565e` unchanged), isolated from Clip Alpha, retained across relaunch; Show video restores; global Song videos OFF shows static cover (0.03% changed px) vs ON live video (23,409 px/4.2% changed, mean frame diff 64.34), pref restored ON. Real LRC fixture lines visible: inline lyrics over live fullscreen video background median/p95 luma 2.74/36.18, 35k changed px (dark bg 8,663/8,906) with sampled line contrast 8.58–19.91:1; fullscreen lyrics overlay p95 22.0, 1,350/2,034 changed px (dark bg 558/731) with line contrast 6.32–8.92:1. InCover while lyrics visible: background region y650–900 pixel-identical to static Show-cover/global-OFF screenshots (zero changed px) proving clip released. Collapse, Home/app-hidden and screen-off resumed playback with live video motion (13k–23k changed px), no crash lines. |
| 5. 1920x1080 import/50 MiB, GIF full-res matrix sizing, bounded memory/lifecycle | **PASS** | 1920x1080 MP4 imported via real picker byte-identically into 1850.mp4 & 1852.mp4 (4,780,202 B SHA `13a437d9...7565e` equal fixture). 51 MiB probe rejected with toast "The selected file is larger than 50 MB." and no file; 30-frame 1920x1080 GIF rejected with intended preflight toast and no file; 12-frame 1920x1080 GIF imported byte-identically (123,754 B SHA `ce9fc7fd...905`), live animation motion 11–49% changed px. InCover GIF view bbox 466x466 at `x37..502 y174..639`, color bands 26/207/207/26 px matching center-crop of 1920x1080 into 466px (expected 25.9/207.1/207.1/25.9); fullscreen shows yellow|blue split boundary x=270 with red/green cropped out exactly as 540x1200 center-crop; screen-off/wake resumed live GIF animation (48–49% changed px). PSS 271,088 KB before → 274,081 KB fullscreen (+2,993 KB) → 257,627 KB InCover → 264,160 KB post-resume. Feature proof decoded/buffer 1920x1080, view 466x466/540x1200 (probe `D6382F54...`); final artifact live rendering verified, no snapshot/still replacement. |

### Case 2 detail (evidence)

- Fixture song ids resolved dynamically: 1850 Cover, 1852 Clip Alpha, 1853 Clip Beta,
  1854 Clip Gamma (MediaStore rows in `evidence/fixture-device-proof.txt`).
- Entry points and preview geometry (final APK, 540x1200):
  - Now Playing More → **Use fullscreen video background** opened Fullscreen editor preview
    `82,150,458,986` = **376x836**, aspect **0.4498** ≈ panel 540/1200; pinch 2.2× + pan →
    Done persisted `{"1850":{"fullscreen":{"scale":2.2000003,"offsetX":-0.034557957,
    "offsetY":0.1395534}}}`, global pref `FullscreenBackground`.
  - Per-song cycle **Show video in cover for this song** set `displayMode:"InCover"`; More →
    **Adjust video** opened InCover editor `21,319,519,817` = **498x498** (1.000); pinch
    2.5× + pan → Done persisted separate `inCover` transform while keeping `fullscreen`;
    cycling **Use default display for this song** cleared `displayMode` preserving both
    transforms (`evidence/case2-cover-configs.txt`; screenshots `case2-cover-*`).
  - Clip Alpha **Adjust video** in Fullscreen opened `82,150,458,986`; pinch 2.0→4.0→third
    pinch clamped 4.0×, pan; **Reset** button → Zoom 1.0×; final pinch 1.5× + pan → Done
    wrote only 1852 fullscreen; reopening showed **Zoom 1.5×**, extra pinch to 3.0× then
    **Cancel** left config byte-identical (`cfg after Cancel equal prior?: True`). Per-song
    cycle to InCover + **Adjust video** opened `21,319,519,817`; pinch 1.8× + pan, bounds
    stayed `21,319,519,817`; double-tap reset → Zoom 1.0×; re-applied 1.8× + pan → Done wrote
    1852 `inCover` alongside `fullscreen`; 1850 entry unchanged per-song
    (`evidence/case2-clipa-configs.txt`; screenshots `case2-clipa-*`).
  - Force-stop/relaunch: config SHA `a9ba8586...0bb` unchanged, global pref
    `FullscreenBackground`; **Adjust video** reopened **Zoom 2.2× / Fullscreen background**
    at `82,150,458,986`; Cancel preserved config.
  - Settings → Appearance → **Song video display**: choosing **In cover** changed pref; then
    choosing **Fullscreen background** opened `SongVideoCropActivity` editor at
    `82,150,458,986`, **Zoom 2.2×**, and Cancel left config unchanged
    (`evidence/case2-relaunch-settings.txt`; screenshot
    `case2-relaunch-settings-entry-editor.png`).
- Matrix-only / no view resize proof: editor preview bounds never changed across any gesture
  (screenshots/metrics logs above). Player transform application is via `SongVideoView`
  TextureView/GIF matrix without view resize; feature measurement probe logged unchanged
  views: InCover 466x466 identity base matrix `1.7778/1.0`, saved scale 2.0 matrix
  `3.5556/2.0` and Fullscreen 540x1200 base `3.9506/1.0`, saved scale 1.5 matrix
  `5.9259/1.5`; decoded/Surface buffer stayed 1920x1080 (`VIDEO-MEASUREMENTS.md`).
  Final APK screenshots `case2-cover-fullscreen-playing.png`,
  `case2-cover-incover-playing.png`, `case2-clipa-fullscreen-playing.png`,
  `case2-relaunch-fullscreen-playing-after-relaunch.png` show live transformed video.
- Honest limit: final instrumentation-free APK cannot print internal matrix/view values;
  those numbers come from the feature probe APK with provenance above; final artifact
  evidence is editor bounds/zoom labels, config hashes, player screenshots and unchanged UI
  bounds.

### Case 3 detail (evidence)

- Backup via Settings → Advanced → Backup app data with **Song videos** checked:
  `evidence/case3-backup-original.bmgbak` **9,641,775 B** SHA
  `20307c60ba3026c34eac1bdfd332868a1817ce443389827727351f7173550768`; zip entries
  include `songVideos/1850.mp4` (4,780,202 B), `songVideos/1852.mp4` (4,780,202 B),
  `songVideos/1853.gif` (123,754 B), `songVideos/song_video_config.json` (306 B SHA
  `f65056ce466b56e6308079cbac08754eeb0ae65924ae4b4248670b5f0c67f076`) with
  `showVideo:false` on 1850 and separate transforms on 1850/1852
  (`evidence/case3-backup-log.txt`).
- Removed all three clips through the real More → **Remove video** actions; `files/song_media`
  empty and config file deleted. Restored `QA_case3_roundtrip.bmgbak` selecting only Song
  videos → message **"Data restored successfully."**; 1850.mp4/1852.mp4/1853.gif restored
  byte-identical (`13a437d9...7565e` / `ce9fc7fd...905`) and config bytes exactly equal
  original archive config SHA `f65056ce...f076` (`evidence/case3-roundtrip-proof.txt`).
- Clip-only compatibility (`evidence/case3-variants-proof.txt`): removed Clip Alpha clip
  (files left 1850.mp4/1853.gif, config only 1850, SHA `80b5698a...db5e4`); restored
  `QA_case3_clip_only.bmgbak` (no config entry) → "Data restored successfully."; 1852.mp4
  restored byte-identical, config SHA stayed `80b5698a...db5e4` unchanged.
- Invalid metadata: `QA_case3_invalid_config_only.bmgbak` and >512 KiB
  `QA_case3_oversize_config_only.bmgbak` both rejected with **"The archive was readable, but
  none of the selected content could be restored."**; config SHA `80b5698a...db5e4` and clip
  hashes unchanged.
- Sanitize: first copied crafting script used prior session's key `1829` (QA tooling error,
  not app failure) leaving an orphan positive-key entry while real song 1850 was unchanged;
  rebuilt `QA_case3_sanitize_1850.bmgbak` (281 B SHA `f92ebbd8...5472`) and restored it:
  `{"1850":{"inCover":{"scale":4.0,"offsetX":1.0,"offsetY":-1.0},"fullscreen":{"offsetX":-1.0,"offsetY":1.0}}}`
  with bogus `displayMode:"Bogus"` dropped and default `showVideo` omitted; existing
  `1852`/orphan entries retained per merge semantics (`evidence/case3-sanitize-corrected.txt`).
  Restored round-trip archive again: 1850/1852 entries exactly equal original archive; only
  orphan 1829 remained in volatile QA state (removed by whole-baseline restore).

### Case 4 detail (evidence)

- Visibility (`evidence/case4-visibility-log.txt`, `evidence/case4-visibility-log` + screenshots):
  Show cover on Cover wrote `showVideo:false`, clip 1850 hash `13a437d9...7565e` unchanged;
  Clip Alpha config/clip unaffected; force-stop/relaunch kept config equal + Show cover +
  menu **Show video**; Show video cleared `showVideo:false`, menu returned **Show cover** and
  clip hash unchanged. Screenshots `case4-visibility-cover-show-cover-paused.png`,
  `case4-visibility-relaunch-showcover.png`, `case4-visibility-clipalpha-after-cover-showcover.png`,
  `case4-visibility-after-show-video-player.png`.
- Global master switch (`evidence/case4-global-log.txt`, `evidence/case4-extra-metrics.txt`):
  Settings → Appearance → Song videos toggled `true→false→true`. OFF: live region static
  (167/200 changed px = 0.03%, center BGR `[98.5,112.2,89.3]` cover); ON: live video
  (23,409 changed px = 4.2%, center BGR `[48.2,22.1,22.2]`, off-vs-on frame mean diff 64.34).
  Screenshots `case4-global-off-paused.png`, `case4-global-off-t0/t1/t2.png`,
  `case4-global-on-paused.png`, `case4-global-on-t0/t1/t2.png`,
  `case4-settings-appearance-off/on.png`.
- Real-LRC lyrics over live fullscreen video (`evidence/case4-lyrics-log.txt`,
  `evidence/case4-lyrics-metrics.txt`, `evidence/case4-extra-metrics.txt`): fixture sidecar
  `QAPlayerCover1400.lrc` lines ("First bright lyric line over the moving video", …,
  "Eighth line finishes the synced lyric fixture") appeared in inline and fullscreen lyrics
  while media session stayed PLAYING and screen state captured positions advancing.
  - Inline: scrim content median bg luma **2.74**, p95 **36.18**; motion t0→t1/t2 changed
    34,953/35,030 px (7.53%/7.54%), dark-scrim background changed 8,663/8,906 px (2.00%/
    2.06%); sampled lyric text contrast **8.58–19.91:1** (active white peak up to 252 vs
    dark BGR ~0–38), all ≥ WCAG AA 4.5:1.
  - Fullscreen overlay: p95 **22.0**; changed 1,350/2,034 px (0.26%/0.38%), dark bg changed
    558/731 px; line contrast **6.32–8.92:1** all AA. Screenshots `case4-inline-t0/t1/t2.png`,
    `case4-inline-fullscreen-t0/t1/t2.png`.
  - Back collapsed fullscreen lyrics back to inline Player without pausing.
- InCover release while lyrics cover (`case4-incover-lyrics-t0/t1/t2.png`): with Cover
  cycle set to InCover, playing real lyrics, background region y650–900 BGR `[57.6,34.7,9.5]`
  was **pixel-identical across all three frames** (`changed_px_gt8=0`) and identical to
  static `case4-visibility-cover-show-cover-paused.png` / `case4-global-off-t0.png`
  (cover art/backdrop, no video motion), proving the clip is released while lyrics cover it
  in InCover mode. Reset per-song display to follow-global afterwards.
- Lifecycle (`evidence/case4-lifecycle-log.txt`, `evidence/case4-logcat-crashcheck.txt`,
  `evidence/case4-extra-metrics.txt`): Back collapse returned to Home/mini player with
  playback still PLAYING (`case4-collapsed-mini.png`); reopening Player and playing gave
  live video motion (13,235 changed px). Home/app-hidden kept media session PLAYING; relaunch
  MainActivity resumed and live video moved (22,142 changed px). Power key off
  (`mWakefulness=Asleep`, media session still PLAYING) then wake (`Awake`) + dismiss keyguard
  resumed; live video moved (23,374 changed px) and playback advanced. `logcat` contained
  `NO_CRASH_LINES` for app. Release-on-collapse/hidden/screen-off is confirmed by source
  (`CoverPagerFragment.onPause`/`onStop`/visibility `releaseAndHide`) and feature probe
  release logs; final instrumentation-free APK cannot print the internal release event —
  honest limit.

### Case 5 detail (evidence)

- 1920x1080 MP4 imports via real picker (Now Playing More → **Set video or GIF…** → system
  photo picker → fixture): `files/song_media/1850.mp4` and `1852.mp4` are **4,780,202 B**
  SHA `13a437d91493312c810416630acd823f86c56f23b8f43005a484e2d99da7565e`, byte-identical to
  `fixture_1920x1080.mp4` (`evidence/06-clipa-import-proof.txt`,
  `evidence/06-clipb-import-proof.txt`, `evidence/case5-gif-metrics.txt`, `evidence/fixture-device-proof.txt`); MediaStore row
  fixture_1920x1080.mp4 width 1920 height 1080 duration 6000. No transcode/downscale.
- 50 MiB cap: 51 MiB `fixture_over50mb.mp4` (53,477,376 B) selected in the same picker on
  QA Clip Gamma → toast **"The selected file is larger than 50 MB."** (`07-over50-t1.png`);
  no clip/config stored (`07-over50-after.txt`). 30-frame 1920x1080 GIF → intended
  `GifPreflight` cumulative budget rejection toast **"This GIF is too large or has too many
  frames to play safely."** (`07-gif30-t1.png`); no file stored. 12-frame 1920x1080 GIF
  accepted: `1853.gif` 123,754 B SHA
  `ce9fc7fde8b30658c4e4921620cc63d88a5175d87b248869ac498acc5bfec905` equals
  `fixture_gif_1920x1080_12f.gif`.
- Feature proof provenance (probe APK `D6382F54...` removed before final): decoded track
  **1920x1080**, Surface buffer request **1920x1080**, InCover view 466x466, Fullscreen view
  540x1200, editor preview inner 406x902/498x498, GIF intrinsic **1920x1080** with no
  `targetSize`/`inSampleSize`, MP4 import byte-identical (`VIDEO-MEASUREMENTS.md`).
  Final artifact live rendering (`evidence/case5-gif-metrics.txt`):
  - InCover GIF (12-frame 1920x1080) rendered in view bbox `x37..502 y174..639` =
    **466x466** (matches probe view); detected bands red/yellow/blue/green widths
    **26/207/207/26 px**, matching center-crop source x420..1500 scaled to 466 px
    (expected 25.9/207.1/207.1/25.9) — full-resolution source matrix sizing, not stretching
    or low-res substitute; live motion 63,259 / 91,007 / 42,930 changed px between frames.
  - Fullscreen GIF rendered across 540x1200 with yellow|blue split boundary at x=270 and
    red/green completely cropped out, matching 540x1200 center-crop of 1920x1080; live
    motion 172,091 / 223,629 px (30.9%/40.2%).
  - MP4 live rendering screenshots: `case2-cover-incover-playing.png` (InCover 466x466 view
    with 2.5× matrix), `case2-cover-fullscreen-playing.png` /
    `case2-relaunch-fullscreen-playing-after-relaunch.png` (540x1200 with 2.2× transform),
    `case4-inline-t*`/`case4-inline-fullscreen-t*` (motion behind lyrics under scrim),
    lifecycle resume frames 13k–23k changed px. No snapshot/still replaced live video.
  - Bounded memory (`evidence/case5-meminfo-*.txt`, `case5-gif-metrics.txt`): Total PSS
    **271,088 KB** before GIF → **274,081 KB** fullscreen GIF (+2,993 KB) → **257,627 KB**
    InCover GIF → **264,160 KB** post-screen-off resume (Java/Native heap within normal
    range; emulator software rendering reports Graphics 0 KB). Screen-off/wake resumed live
    GIF animation 267,855/274,525 changed px (48.2%/49.4%), no crash lines
    (`case5-gif-log.txt`, `case5-logcat-crashcheck.txt`).
- Only 12-frame GIF was actually exercised (accepted, above); 30-frame fixture is rejected by
  the final integrated 32M cumulative-pixel budget (`fixer-gif-budget-fw12d`), which
  documents 1080p acceptance up to 16 frames. Multi-track max-resolution comparator remains
  as documented in `VIDEO-MEASUREMENTS.md` (platform exposed one video format for that
  fixture; comparator verified by source review), not rerun here.

## USER CHECKS ON POCO

All screenshots are in `runtime/verify/results/run12-fw12d/player2/screenshots/` (540x1200
baseline viewport for fresh cases; Case 1 POCO 720x1640 screenshots are cited from prior
same-APK session's `screenshots/`). Suggested priority:

- Case 2: `case2-clipa-incover-open.png` (square editor), `case2-clipa-fullscreen-open.png`
  (panel-aspect editor), `case2-cover-global-editor-open.png`,
  `case2-cover-fullscreen-playing.png`, `case2-cover-incover-playing.png`,
  `case2-relaunch-adjust-reopen.png`, `case2-relaunch-settings-entry-editor.png`.
- Case 3: `case3-backup-dialog.png`, `case3-backup-saved.png`,
  `case3-roundtrip-result.png`, `case3-cliponly-result.png`, `case3-invalid-result.png`,
  `case3-oversize-result.png`, `case3-sanitize1850-result.png`.
- Case 4: `case4-visibility-cover-show-cover-paused.png`,
  `case4-visibility-relaunch-showcover.png`, `case4-global-off-t0.png`,
  `case4-global-on-t1.png`, `case4-inline-t0.png`, `case4-inline-t1.png`,
  `case4-inline-fullscreen-t0.png`, `case4-inline-fullscreen-t1.png`,
  `case4-incover-lyrics-t1.png`, `case4-collapsed-mini.png`,
  `case4-resume-collapse-t2.png`, `case4-resume-apphidden-t2.png`,
  `case4-resume-screenoff-t2.png`.
- Case 5: `07-gif30-t1.png` (budget toast), `07-over50-t1.png` (50 MB toast),
  `case5-gif-fullscreen-t1.png`, `case5-gif-incover-t1.png`,
  `case5-gif-resume-screenoff-t1.png`; MP4 live rendering
  `case2-cover-incover-playing.png` / `case2-cover-fullscreen-playing.png`.
- Case 1: cite prior report/screenshots `01-aurora-cover-720x1640.png`,
  `case1-legacy-default-720x1640.png`, `case1-legacy-fullcover-720x1640.png`,
  `case1-lockscreen-720x1640.png`, `case1-system-media-card-720x1640.png`,
  `case1-aurora-home-mini-720x1640.png` under the prior worktree's player results.

Check crispness/live video/transforms/galley contrast/scrim readability in the above;
Case 3/Case 5 rejects and geometry are also numerically documented in `evidence/`.

## Evidence index (`runtime/verify/results/run12-fw12d/player2/`)

- APK/env: `evidence/apk-verification-{local,device}.txt`, `identity-baseline.txt`,
  `audio-mute-*.txt`, `coldboot-start-summary.txt`, `baseline-wm-*`,
  `baseline-settings-*`, `fixture-device-proof.txt`.
- Baseline/restore/stop: `evidence/baseline-*`, `evidence/restore-final-*`,
  `restored-final-*`, `final-verify-*`, `cleanup-fixtures.txt`, `stop-final-*`,
  `evidence/case4-lyrics-metrics.txt`, `case4-extra-metrics.txt`, `case5-gif-metrics.txt`,
  `case2-*-configs.txt`, `case3-*.txt`, `case4-*-log.txt`, `case5-gif-log.txt`.
- Tools: `tools/` (copied helpers + our run scripts `run_*.py`, `qalib.py`,
  `restorelib2.py`, `analyze_evidence.py`, `mcp.py` with one session).
- Screenshots: `screenshots/` (119 PNG). No recordings (`recordings/` empty) or device
  temp files remain; no `.orchestra/` edits.
