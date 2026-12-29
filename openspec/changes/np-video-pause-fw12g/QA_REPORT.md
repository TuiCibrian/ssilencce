# QA_REPORT — np-video-pause-fw12g

## Scope and environment

- Feature: item 11 persistent hidden-state play/pause over fullscreen background video (Aurora +
  legacy players, portrait/landscape) + director finding fixes (one-line lyric shadow clipping;
  navigation lines colliding with the top controls / hard cut at status bar).
- Device: sole AVD `ssilencce-mcp` (`emulator-5554`), Android 16 API 36, logical 540x1200 @210 dpi
  (override density 210), default GPU, `-no-audio`; audio stream 3 set to volume 0 + muted before
  launch and after every relaunch. No physical device, main repo or user host Music touched.
- Evidence root: `runtime/verify/results/run12-fw12g/np-video-pause-fw12g/` (`screenshots/`,
  `evidence/`, `tools/`).
- Own baseline captured before any mutation (`capture-baseline.ps1 -Label original-baseline`):
  populated 11 named queues / 129 items / 2 playlists / 56 history / 52 play counts / 220 play
  events / 58 MediaStore audio rows / setup complete. Raw app-data tar SHA-256
  `87c121625ecba52b08bee9678be0a1ed866aa1cd37b29fdcf6b91b9ed6a017d3`; tree manifest
  `9414efe91037988a9d8b25116e4b05b9fe4939e2f696f4807006abf79924f04d`.

## Owned disposable fixtures (removed before restore)

- `/sdcard/Music/QAFW12G/np_gap_song.wav` + `np_gap_song.lrc` (synced fixture with a 10 s blank
  line 3–13 s and lines every 0.9 s from 13 s), `np_plain_song.wav/.lrc`, `np_nolyrics_song.wav`
  from kit fw12g fixtures; MediaStore ids 1919/1921/1923.
- App-private `files/song_media/{1919,1921,1923}.mp4` (kit color-bar clip SHA-256
  `9536e187262d0c4c24ad0964da5180ac883fca8d0f751cb20df0d67b7aee8100`) and
  `files/song_media/song_video_config.json` mapping all three ids to `FullscreenBackground`.
- No original library file or tag was modified; no forbidden YouTube id was accessed.

## Build receipts (serial one-slot JDK21 gate; no build overlapped emulator)

- `evidence/build-github-compile.log` — `:app:compileGithubDebugKotlin` BUILD SUCCESSFUL exit 0.
- `evidence/build-fdroid-compile.log` — `:app:compileFdroidDebugKotlin` BUILD SUCCESSFUL exit 0.
- `evidence/build-playstore-compile.log` — `:app:compilePlaystoreDebugKotlin` BUILD SUCCESSFUL exit 0.
- `evidence/build-assemble-github-debug.log` — `:app:assembleGithubDebug` BUILD SUCCESSFUL exit 0.
- ktlint `check` on the 4 touched Kotlin files: clean.
- Own Debug APK: `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`,
  SHA-256 `427D364B0EC19BA7198FB190F6BE61A2F3CC0551CA27DF85757B587869131F3D` (71906587 bytes);
  universal `ssilencce-1.4.0-beta.3.debug-github-universal.apk`, SHA-256
  `7298AB2550E7FBE56D982BFCF7BB9A639CF74B184B488089A6751086B869AE14` (132184736 bytes).
  Installed with `adb -s emulator-5554 install -r` (x86_64 split).

## Root causes confirmed and fixes

1. **Clipped one-line lyric shadow.** `SyncedOneLineLyrics` had `.clipToBounds()` on the lyric
   block (`heightIn(max) + width`), clipping the 26 dp wide shadow to the text-height rectangle
   (straight top/bottom edges, dark band). Fix: removed the clip and skipped the alpha
   `graphicsLayer` at `alpha >= 1f`. Pixel proof on device: hidden paused pair
   `aurora-shadow-hidden-nolyrics.png` vs `aurora-shadow-hidden-lyrics.png` (same paused frame
   position 1908 ms): identical background (diff 0 in untouched regions) and vertical brightness
   ratio `on/off` through the lyric block fades smoothly: y520 1.000, 528 0.993, 536 0.983,
   544 0.962, 552 0.934, 556 0.912 → text 560–648 → 652 0.976, 660 0.987, 676 0.996, 684 0.998,
   696 1.000. Legacy pair `legacy-shadow-hidden-nolyrics.png` vs `legacy-shadow-hidden-lyrics.png`
   (position 2297 ms): y538 0.996, 546 0.991, 562 0.959, 574 0.904 → text 578–666 → 674 0.983,
   690 0.994, 706 0.999, 710 1.000. No rectangular edge remains.
2. **Navigation header collision / hard cut at status bar.** Navigation lists filled the whole
   inset content from the status bar; lines passed under the three-dots/close row and clipped hard
   at the viewport. Fix: list viewport top inset `topClearance + floatingCircleSize + 8 dp`
   (`VideoNavigationLayout`), 32 dp top `DstIn` alpha fade on both navigation `LazyColumn`s, and
   synced anchor offset compensated by the inset. Verified Aurora (`aurora-nav2-1-open.png` active
   line rows 538–562, `aurora-nav2-2-scrolled-up.png` top faded line ~y160, controls y86–131,
   no line under controls, list top y151; swipe from y950 scrolled; `aurora-nav2-4` reverse swipe)
   and legacy (`legacy-nav-open.png` active line rows 500–524 = same as pre-fix QA 500–532;
   `legacy-nav-scrolled.png` first line y~192, controls y~76–126, no hard cut at status bar
   y66; swipe from y950 scrolled; `legacy-nav-closed.png` restores hidden state).
3. **Persistent hidden-state play/pause (item 11).** Extracted `VideoPlaybackToggleButton` reused
   by the lyrics navigation bottom bar and the new `VideoHiddenBottomBar`; hidden title/progress/
   button now rendered once in the shared topmost over-video overlay (`AbsPlayerFragment`) with
   safe-drawing + nav-ribbon insets and `fadeMillis` (200 ms; 0 when animations disabled), above
   the tap catchers and lyric area; old hidden title/progress removed from
   `AuroraPlayerScreen` and the legacy hidden overlay.

## Proof matrix

Aurora (portrait; fixture paused near 1.87 s unless noted; adb coordinates logical 540x1200):

| Case | Evidence | Observed |
|---|---|---|
| chrome visible, paused, lyrics on | `aurora-1-visible-paused-lyrics.png` | XML-less Aurora chrome visible, lyric in free band, hide-lyrics button top-right (498,104), normal transport controls, **no** bottom-left button. |
| hidden, paused, lyrics on | `aurora-2-hidden-paused-lyrics.png` | Chrome gone; lyric centred at screen centre; bottom-left play icon (white glyph bbox x34–50,y1028–1048, centre 42,1038) + 2 dp progress line (rows 1070–1072, ~width fraction 0.47); title hidden; hide button hidden. |
| hidden first tap → playing, still hidden | `aurora-3-hidden-playing-lyrics.png`; media state `PAUSED→PLAYING` pos 1873→1885 ms within 0.5 s | Tap (42,1038): icon changed to pause, chrome still hidden, lyric still one-line (no navigation opened). |
| hidden second tap → paused, still hidden | `aurora-4-hidden-paused-again.png`; `PLAYING→PAUSED` pos 2992 ms | Toggles back; interface stays hidden. |
| tap elsewhere reveals | `aurora-5-visible-revealed.png`; play state still PAUSED | Tap (60,320) outside lyric/button reveals normal chrome; no control triggered. |
| lyrics off (hide button), visible | `aurora-6-visible-nolyrics.png` | Lyrics hidden; top-right button switches to show-lyrics; no bottom-left button. |
| hidden paused, lyrics off | `aurora-7-hidden-nolyrics-paused.png` | Play icon + title `np_gap_song - Unknown Artist` next to it (title visible when lyrics off) + progress line; persistent show-lyrics button top-right. |
| hidden playing, lyrics off | `aurora-8-hidden-nolyrics-playing.png`; `PLAYING` pos 3001 ms | Pause icon + title + progress line; still hidden; toggle works. |
| outside tap reveal with lyrics off | `aurora-9-visible-nolyrics-revealed.png` | Chrome revealed. |
| shadow visible/hidden pairs | `aurora-shadow-visible-lyrics.png`, `aurora-shadow-visible-nolyrics.png`, `aurora-shadow-hidden-nolyrics.png`, `aurora-shadow-hidden-lyrics.png` (all paused at 1908 ms) | Smooth shadow fade measured above; no box. |
| navigation open / scroll / header | `aurora-nav2-1-open.png`, `aurora-nav2-2-scrolled-up.png`, `aurora-nav2-4-scrolled-back-down.png` | Active line preserved; swipe from y950 scrolls; lines fade out below controls; no control collision; reverse swipe. |
| navigation bottom-bar button position == hidden button | pixel bbox on `aurora-nav2-1-open.png`: x37–50,y1029–1047 centre (43.5,1038.0); hidden `aurora-3`: x34–50,y1028–1048 centre (42.0,1038.0) | Same y centre 1038.0, same 48 dp component/position above progress line. |
| landscape hidden/playing/reveal | `aurora-landscape-hidden-1.png`, `aurora-landscape-hidden-playing.png`, `aurora-landscape-revealed.png` | Hidden button at (109.5,378.0) (safe-drawing left cutout 66 px + 8 dp), progress rows 410–412, ribbon starts y414; lyric centred; tap (110,378) PAUSED→PLAYING→PAUSED staying hidden; tap (600,100) reveals. |

Legacy player, Default style (`aurora_appearance=false`, `now_playing_screen=Default`; paused near
1.85 s):

| Case | Evidence | Observed |
|---|---|---|
| chrome visible, paused, lyrics on | `legacy-1-visible-paused-lyrics.png`, `legacy-7-visible-paused-lyrics.png` | XML controls visible; lyric + shadow; hide button top-right; no bottom-left button. |
| lyrics off visible / hidden paused / playing | `legacy-2-visible-nolyrics.png`, `legacy-3-hidden-nolyrics-paused.png`, `legacy-4-hidden-nolyrics-playing.png` | Hidden play icon + title + progress; tap (42,1133) PAUSED→PLAYING (pos 1859 ms) then →PAUSED (pos 2824 ms), chrome stayed hidden. |
| outside tap reveal, lyrics off/on | `legacy-6-visible-nolyrics-revealed.png`, `legacy-10-visible-revealed-lyrics.png`; state PAUSED | Tap (60,320) reveals XML chrome, playback unchanged. |
| hidden paused/playing, lyrics on | `legacy-8-hidden-lyrics-paused.png`, `legacy-9-hidden-lyrics-playing.png`, `legacy-11-hidden-lyrics-playing.png` | Hidden play/pause icon + progress line only (title hidden with lyrics on); toggle at (42,1133) works (PLAYING pos 2313 ms). |
| shadow visible/hidden pairs | `legacy-shadow-visible-lyrics.png`, `legacy-shadow-visible-nolyrics.png`, `legacy-shadow-hidden-nolyrics.png`, `legacy-shadow-hidden-lyrics.png` (paused 2297 ms) | Smooth fade measured above; no box. |
| navigation open / scroll / close | `legacy-nav-open.png`, `legacy-nav-scrolled.png`, `legacy-nav-closed.png` | Active line 500–524; swipe from y950 scrolls; top fade below controls; close restores hidden one-line. |
| navigation bottom-bar button position == hidden button | `legacy-nav-open.png` icon bbox x37–50,y1124–1142 centre (43.5,1133.0); hidden `legacy-3`: x37–50,y1124–1142 centre (43.5,1133.0) | Identical y 1133.0. |
| landscape hidden bar | `landscape-search-1.png` / `landscape-hidden-1.png` + UI dump node bounds `[77,442][140,505]` (centre 108.5,473.5), progress rows 505–508 | Button + progress rendered at safe content bottom-left (66 px left cutout / 37 px top / 32 px bottom respected); no overlap with top-right show-lyrics button. |

Accessibility/semantics: paused hidden UI dump (`evidence/aurora-landscape-hidden-paused.xml`,
`evidence/landscape-player.xml`) exposes a clickable node with content-desc `Play` at the 63x63 px
(48 dp) target bounds plus the 48 dp button semantics; `Pause` label uses the existing
`R.string.action_pause` in the same shared `VideoPlaybackToggleButton` (source) and the icon
switches with real `isPlayingFlow` (verified in screenshots). `uiautomator dump` reports
`could not get idle state` while playback is actively playing, so live playing-state dump was not
captured.

## Restoration and device release

- Owned fixtures removed (`/sdcard/Music/QAFW12G`; MediaStore ids 1919/1921/1923 deleted; temp UI
  and Download files removed). Post-cleanup MediaStore audio: 58 rows, normalized SHA-256
  `6398a6337b73cd0f2eab1b815d2bf4aa2ff17bb87cc4eba96c5f4cd54c240fbf` equals baseline;
  `/sdcard/Music` listing differs only in `.thumbnails` dir mtime.
- `restore-baseline.ps1 -Label restored` (10:30:49): restored raw tar SHA-256
  `87c121625ecba52b08bee9678be0a1ed866aa1cd37b29fdcf6b91b9ed6a017d3` matches baseline archive;
  manifest SHA-256 `9414efe91037988a9d8b25116e4b05b9fe4939e2f696f4807006abf79924f04d` matches;
  logical ordered rows + full dump match True; re-verified device per-file hashes 30/30 match
  (`evidence/restored-device-file-hashes-verified.txt`). Rotation settings restored
  (`accelerometer_rotation=1`, `user_rotation=0`); secure/system settings diff empty, global only
  emulator boot counter `Phenotype_boot_count 133→135`.
- Guest sync executed; audio stream 3 volume 0 + muted before stop; graceful own-helper
  `stop-final.ps1 -KillEmulator`: actual emulator/qemu exit at `2026-12-22 10:31:50.959` after
  18 s, no emulator/qemu process remains, `adb devices` empty (`evidence/final-stop-log.txt`).
  `.orchestra/DEVICE_RELEASED` written.

## Limitations (honest)

- In legacy Default **landscape**, the inherited one-line over-video lyric placement yields a 1 px
  max height (the full-height XML right controls column is treated as a bottom block by
  `LegacyVideoChromeController.updateControlsBounds`), so the lyric itself is not drawn; this
  predates and is outside this brief's change. The hidden play/pause bar in that state renders and
  is positioned correctly inside safe content bounds (`landscape-hidden-1.png`, dump bounds).
- Reduced-motion instant fade was verified by source path (`rememberAnimationsEnabled` →
  `fadeMillis = 0`, same as the existing hide-lyrics button) rather than mutating the emulator's
  animator scale setting.
- Visual feel on the user's POCO remains the user's check; no physical device used.
