# QA_REPORT — song-video-v2-fw12d

## Scope implemented

1. **Crop/scale picker**
   - `SongVideoCropActivity` + `SongVideoCropScreen` (Compose full-screen editor) opened from:
     - global now-playing display toggle switching to Fullscreen background when the current song
       is fullscreen-active with a visible clip (`AbsPlayerFragment`);
     - Settings > Appearance > Song video display changing to Fullscreen background when the
       current song is fullscreen-active with a visible clip (`AppearancePreferencesFragment`);
     - per-song display cycle selecting Fullscreen background (`SongVideoActions.cycleSongDisplayMode`);
     - new Now Playing overflow item **Adjust video** (and song menus) for the effective mode.
   - Preview aspect ratio: Now Playing panel/player view bounds for Fullscreen background, actual
     cover view bounds for In cover (fallback 1:1 / display metrics).
   - Pinch zoom 1x..4x, drag pan within covered bounds, double-tap reset + Reset button,
     Done/Cancel. Done persists only on Done.
   - Per-song config in `SongVideoStore` (`files/song_media/song_video_config.json`) with
     separate `inCover`/`fullscreen` transforms (`scale`, normalized `offsetX`/`offsetY` in
     -1..1 relative to the maximum pan range at current scale).
   - Included in the Song videos backup entry as `songVideos/song_video_config.json`; restore
     merges valid entries; malformed/oversized entries rejected. New import/delete resets that
     song's config.
   - Applied in `SongVideoView` via `TextureView` matrix and equivalent GIF matrices; view is
     never resized.

2. **Show cover without deleting clip**
   - Per-song `showVideo` flag; Now Playing overflow and song overflow actions show
     **Show cover** / **Show video** and toggle it while keeping the clip file.
   - Global Settings **Song videos** master switch and global display mode remain authoritative
     defaults; per-song display override is optional (null = follow global).

3. **Lyrics over fullscreen video**
   - Fullscreen background video keeps playing behind inline lyrics and the fullscreen lyrics
     overlay. Lyrics surfaces are transparent over a dark gradient scrim (alpha 0.84/0.88/0.94);
     legacy inline lyrics switch to white/62% inactive alpha over the dark scrim while fullscreen
     video is active; normal theme colors return when lyrics hide.
   - In cover mode keeps the prior rule: lyrics release the in-cover clip. Panel collapse,
     screen off and app hidden continue to release the clip; playback/stage lifecycle is
     otherwise unchanged.
   - WCAG contrast over the measured worst-case white frame under the scrim:
     - active white over black 0.84 scrim on white: (1.05)/(0.024+0.05) = 14.2:1; measured inline
       screen yellow 255→36-40, blue 255→30-36; luminance Y≈0.016 → white contrast ≈15.8:1;
     - inactive white at 62% alpha over that scrim: ≈7.1:1 (measured background), above AA 4.5:1.

4. **Quality always**
   - Import remains byte-for-byte (`copyBounded` -> temp file -> rename; no transcoding,
     downscaling or re-encode; 50 MiB cap and signature rejection unchanged).
   - `VideoOnlyTrackSelector` uses a `MaxResolutionVideoTrackSelectionFactory` that picks the
     largest decoded area, then frame rate, then bitrate; clears video-size/viewport constraints
     and disables tunneling; no `setMaxVideoSize`/viewport constraints exist in the clip player.
   - `SongVideoView` owns the ExoPlayer `Surface` from `TextureView`'s `SurfaceTexture`, calls
     `setDefaultBufferSize(decodedWidth, decodedHeight)` (never view size); live TextureView
     rendering only (no snapshot, no RGB_565).
   - GIFs decode with `ImageDecoder.decodeDrawable` at full source size (target-size downscale
     removed); scaling/filtering occurs only through the image matrix; API 26-27 `Movie` uses
     `FILTER_BITMAP_FLAG`.

## Verification

- Formatting: `scripts/ktlint.ps1 format` and `check` on all 24 touched Kotlin files exit 0.
- Compile gate:
  `& .\.orchestra\build-gate.ps1 -Tasks ':app:compileGithubDebugKotlin',':app:compileFdroidDebugKotlin',':app:compilePlaystoreDebugKotlin'`
  — BUILD SUCCESSFUL (exit 0); log confirms all three tasks.
- No Room schema/version change; no new dependencies; strings only in `res/values/strings.xml`.
- Temporary measurement instrumentation (probe logs in `SongVideoView`/`VideoOnlyTrackSelector`
  plus the earlier debug geometry logger) was removed before the final ktlint + compile gate.
  Production source has no `SongVideoView` logging probes.
- Focused self-review vs `.orchestra/PATCH_BASE`: 25 modified + 3 new Kotlin files only; no
  unrelated edits, no debug leftovers.

## Device measurement (completed on silent ssilencce-mcp)

Measurement APK built through the shared gate and installed `-r` only:
`ssilencce-1.4.0-beta.3.debug-github-x86_64.apk` 71,466,487 B SHA256
`D6382F54A5BB4013172BAF21BB26F1B0895F807A02C36EBDCE5051C61CA5DDBD`
(`runtime/verify/results/run12-fw12d/video-v2/apks/`). Device `ssilencce-mcp` (API 36 x86_64,
540x1200 @210, `-no-audio`, default GPU, audio stream 3 volume 0 + muted).

Fixtures (all under `runtime/verify/results/run12-fw12d/video-v2/`, removed from device after use):

| Fixture | Bytes | SHA-256 | Imported as |
|---|---:|---|---|
| `fixture_1920x1080.mp4` (H.264 baseline 1920x1080@30, 6 s) | 4,780,202 | `13A437D91493312C810416630ACD823F86C56F23B8F43005A484E2D99DA7565E` | `337.mp4`, `434.mp4`, `138.mp4` (all same size + hash) |
| `fixtures/fixture_gif_1920x1080.gif` (1920x1080 animated) | 2,239,927 | `AB8CF65D8B35C66B7755DEC65F4098862F3776B90C0A9EE0389596B6E669BE4A` | `437.gif` (same size + hash) |
| `fixtures/fixture_multitrack_360p_1080p.mp4` (640x360 + 1920x1080) | 1,952,553 | `1422EE9FE9EA9844D265D661BCB104022263DC7D66F8704395E5D858AEABC00C` | `438.mp4` (same size + hash) |

Imports used the real Now Playing overflow -> **Set video or GIF…** photo picker flow. Stored
clip files were byte-identical to the source fixture (no transcode/downscale).

### Measured geometry (actual probe logcat, not expected text)

| State | Decoded track | Surface buffer request | View px | Matrix applied |
|---|---|---|---|---|
| In cover, identity (song 337, then 434) | `1920x1080` | `1920x1080` | `466x466` (aspect 1.7778) | scaleX `1.7778`, scaleY `1.0`, pan `(0,0)` |
| In cover, saved transform scale 2.0 offsets (-0.06286,-0.03614) (song 434) | `1920x1080` | `1920x1080` | `466x466` unchanged | scaleX `3.555556`, scaleY `2.0000002`, pan `(-37.43,-8.42)` |
| Fullscreen, identity (song 434) | `1920x1080` | `1920x1080` | `540x1200` (aspect 0.45) | base `(3.9506, 1.0)`, pan `(0,0)` |
| Fullscreen, saved transform scale 1.5 offsets (-0.05002,-0.13082) (song 434) | `1920x1080` | `1920x1080` | `540x1200` unchanged | scaleX `5.925925`, scaleY `1.4999996`, pan `(-66.52,-39.25)` |
| GIF In cover (song 437) | `gif 1920x1080` intrinsic | n/a (ImageView matrix) | `466x466` | base scale matrix (`466/1920`, center-crop 1080 high) |

- Crop editor preview: Fullscreen `406x902` (aspect 0.4501 = panel 540/1200), In cover `498x498`
  (cover bounds); both logged decoded `1920x1080` + buffer `1920x1080`.
- Crop editor gestures driven through the silent MCP gesture service: pinch to 2.0× and to 3.0×
  (and 1.5×), drag pan to offsets, double-tap reset back to `Zoom 1.0×` with identity matrix;
  Done persisted `{"434":{"fullscreen":{"scale":1.4999996,"offsetX":-0.050016686,
  "offsetY":-0.13082051}}}` then `{"434":{"displayMode":"InCover","inCover":{"scale":2.0000002,
  "offsetX":-0.062860124,"offsetY":-0.03614457},"fullscreen":{...}}}`; Cancel after changing zoom
  to 3.0× left the file unchanged. View dimensions were never changed by any transform.
- Entry points verified on device: Now Playing overflow **Adjust video**; global Now Playing
  display toggle to Fullscreen opens the editor for the current clip song; per-song cycle
  **Use fullscreen background for this song** opens it; Settings > Appearance > Song video
  display -> Fullscreen background opens it (screenshot 32).
- Show cover: `showVideo:false` persisted, video released, `434.mp4` stayed 4,780,202 B with the
  original hash; **Show video** rebound it with the saved transform; song 437/138 stayed default
  (per-song isolation). Per-song display override and both mode transforms also isolated.
- Lyrics over fullscreen video: inline lyrics (`21-*.png`) and fullscreen lyrics (`22-*.png`)
  kept the fullscreen host bound and playing (no `release file=434.mp4`; 5,389 changed video
  pixels between frames two seconds apart under the scrim; status-bar-free content yellow
  255→36-40, blue 255→30-36; fullscreen overlay ~5/255). In cover mode showing lyrics released
  the clip (`release file=434.mp4`, `26-*.png`).
- Lifecycle: panel collapse (`release file=434.mp4`), screen off via keyevent 26 (release), and
  Android Home (release) all released the clip; reopening/rebinding re-applied the saved
  fullscreen transform (view still 540x1200, decoded/buffer 1920x1080).
- Multi-track/ABR: device TrackSelection log for the 2-video-track fixture selected the
  `w=1920 h=1080 br=3663824` video format (fixed selection); the platform selection exposed a
  single video format for that MP4, so the multi-candidate max-area/then-fps/then-bitrate
  comparator is additionally verified by source review (`MaxResolutionVideoTrackSelectionFactory`
  + `FixedTrackSelection`, cleared size/viewport constraints, no `setMaxVideoSize`).
- Import/downscale check: all stored clip hashes match fixtures; GIF intrinsic `1920x1080` with
  no `targetSize`/`inSampleSize`; `SongVideoView` has no snapshot/RGB_565 path.

Evidence: `runtime/verify/results/run12-fw12d/video-v2/evidence/` (baseline tar/tree/hashes/
logical dump, `05/07/09/10/14/15/17/20/21/22/24/26/28/29/30/31-*.txt|png`, `device-release-proof.txt`,
`baseline-restore-summary.txt`, `post-restore-device-info.txt`).

## Data preservation and device release

- Captured complete baseline before mutation: `evidence/baseline-app-data.tar` 1,250,304 B SHA256
  `f5a97c3ff9525abcd32f45ec5d2c76f7c73f3e4485f2f1ce919108f296255d6b`; logical DB SHA256
  `4405379f7c9b9ccdf6504f293ea8f06c35233847f478f4032f268ab00ecb9dfd`; 11 named queues / 129 items /
  2 playlists / 56 history / 52 play counts / 220 play events / 58 MediaStore audio rows /
  `setup_wizard_completed=true` / 204 prefs keys. (28/29 raw file hashes equal cover's restored
  baseline; only `shared_prefs/playback_state.xml` differs 348 vs 454 B after boot; logical DB
  and prefs are identical.)
- Removed own fixture folder/MediaStore rows; audio rows stayed 58.
- Restored exact baseline tar while app force-stopped: pre-SQLite raw tar equal, re-extracted raw
  baseline after SQLite verification checkpoints, guest `sync`, final raw tar SHA256 exact equal,
  29/29 file hashes, table counts and ordered logical dump equal; display overrides back to
  `540x1200`/`210`, rotation/network/timeout unchanged, app stopped, audio stream 3 volume 0.
- Graceful helper stop `mcp-emulator.ps1 stop -KillEmulator`; actual `emulator.exe` +
  `qemu-system-x86_64.exe` exit verified after 20.3 s, `adb devices` empty; wrote
  `.orchestra/DEVICE_RELEASED`; no further device use.

## Premeasurement playback_state.xml drift analysis

- Cover worker's final restored baseline had `shared_prefs/playback_state.xml` 454 B, SHA256
  `edcbaaa57f14f507584a80d36d01bb99110e35878bf9c5a95563b5d1c80048f3`:
  `repeat_mode=0`, `shuffle_mode=false`, `last_index=2`, `shuffle_state=off`,
  `position_in_track=95000`, `was_playing=false`, plus an orphan `shuffle_order`
  `{"data":[2,1,0],"seed":7536093791125256182}`.
- Our premeasurement capture after the cold boot (app force-stopped, before any measurement
  mutation) had the same file at 348 B, SHA256
  `1e76346abb34f627c80fc5d457ea16daf18d325832bce8d6ed2e7f93a6ed890b`, with exactly the same six
  keys/values and no `shuffle_order`. 28/29 raw file hashes and the pref XML hash match cover's
  baseline; logical DB SHA256 `4405379f...` and all ordered rows/counts match; no intervening
  user operation was performed by this worker before capture.
- Source explanation: `PersistentStorage.restoreState` (PlaybackService startup) reads
  `shuffle_state`; when it is `Off` and `shuffle_order` exists, it treats it as an orphan, logs
  `Found orphan shuffle order`, and executes
  `preferences.edit(commit = true) { putString(SHUFFLE_ORDER, null) }` (lines 325-330).
  `PersistentStorage.persistCurrentState` (lines 472-485) similarly writes null when the live
  ExoPlayer order is not an `ImprovedShuffleOrder` (shuffle off uses `UnshuffledShuffleOrder`).
  Removing that single string from the six-key XML yields the observed 348 B file byte-for-byte
  shape. So this is an **expected derived-state rewrite by the app's own restore path**, not
  corruption or loss of persisted queue/playlist/library data: Room tables (including all 11
  named queues / 129 items and legacy `QueueEntity` 3 rows), ordered logical dump, resume index,
  position, repeat mode and all other files are unchanged.
- **What was lost:** only the inactive stale improved-shuffle order `[2,1,0]` (saved while
  `shuffle_state=off`, so not used for the unshuffled active playback). If the user later enables
  Shuffle, a new improved order will be generated instead of restoring `[2,1,0]`.
- **Limits:** both baseline captures are preserved
  (`evidence/playback_state-cover-final-baseline-454B.xml` and
  `evidence/playback_state-our-baseline-348B.xml`, plus the full baseline tars) and the
  byte-level rewrite matches the source path; however the exact component that started the app
  restore path after cold boot (e.g. launcher AppWidget update / system broadcast / media
  resumption bind) was not captured in logcat before our first capture, so the trigger remains
  an inference. No evidence indicates external corruption or user data order loss.
  Analysis record: `evidence/playback_state-drift-analysis.md`.

## Limitations / observations

- Device logs for the temporary measurement APK include probe lines; measurement APK provenance
  is recorded above. All probe code is removed from source and the final compile gate is green.
- Multi-track MP4 on the emulator exposed one video selection format (the 1920x1080 stream);
  max-resolution comparator behavior across multiple candidates is source-verified as noted.
- Screenshot 21/22 lyrics screens show the "No lyrics found" placeholder on the test songs
  (fixtures have no lyrics files); the scrim/transparency and lifecycle behavior are measured on
  the real overlay surfaces.
- Installed APK remains the `-r` measurement DebugApk; app data was restored to the exact
  baseline. No further device work performed after release.
