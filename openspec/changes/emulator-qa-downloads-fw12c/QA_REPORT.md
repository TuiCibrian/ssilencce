# RUN12 fw12c QA chunk 5 (downloads / YouTube link review / translation language) — emulator-qa-downloads-fw12c

QA-only fresh session, five assigned cases, no source fixes or source edits. Evidence lives in
`runtime/verify/results/run12-fw12c/downloads/` (`evidence/`, `screenshots/`, `tools/`, `fixture/`).

## Verdict

| Case | Status | Short result |
|---|---|---|
| 1. `youtu.be` share URL (incl. leading-underscore id) reaches pre-enqueue Review & edit | **PASS** | Shared `https://youtu.be/___5em4BNjg` via ACTION_SEND to `.activities.DownloadsActivity`: link populated and resolved to the editable metadata form (the YouTube pre-enqueue review step, titled `Download from YouTube`) with canonical `https://www.youtube.com/watch?v=___5em4BNjg`, title `Me dejo la piel`, artist/album artist `Porta`, year 2012, duration 2:49; `download_job` rows 0; never enqueued/downloaded. |
| 2. `watch?v=…&list=…&start_radio=1` reaches pre-enqueue Review & edit | **PASS** | Typed `https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PLFgquLnL59alCl_2TQvOiD5Vgm1hCaGSI&start_radio=1` → `Continue` → editable metadata form with canonical `https://www.youtube.com/watch?v=dQw4w9WgXcQ` (`list`/`start_radio` stripped), title `Never Gonna Give You Up`, artist/album artist `Rick Astley`, year 2009, duration 3:33; snapshot `videoId=dQw4w9WgXcQ`; `download_job` rows 0; never enqueued/downloaded. |
| 3. Cancel/Back returns to Downloads home and relaunch stays there | **PASS** | Header Back on the metadata form returned to Downloads home (link card + Recent "No downloads yet"); `files/download_review_snapshot.json` removed immediately; force-stop + cold launch left snapshot absent; reopening Downloads landed on Downloads home with empty link field and no restored form/Review & edit draft. Same Back/clear verified after Case 2. |
| 4. Safe unrelated failed/cancelled job shows short reason / Copy details / Retry instead of downloading | **PASS** (separate offline-backoff observation below) | Safe job `yt-v-dQw4w9WgXcQ` failed offline; queue "Needs attention" row showed red `Couldn't extract audio from YouTube.`, `Copy details`, Retry icon (desc `Retry`), no progress/Cancel; Copy details toast `Error details copied.` and clipboard carried full diagnostics (no stream URLs/secrets); Retry restarted the pipeline (In progress + Cancel); Cancel produced `Cancelled` row in `Finished today`; no output directory/file created; after network restored job stayed Cancelled and never downloaded. |
| 5. Per-song translation language persists while switching two fixture songs; favorite-language picker/settings persist | **PASS** | Own fixtures `QA Lang One` (1793) and `QA Lang Two` (1795) with `.lrc`: default English; language dialog favorites starred Afrikaans and Arabic (`af,ar`, pinned Favorites section); selected Afrikaans for One (`song_languages.json {"1793":"af"}`), switched via Next to Two (editor default English), selected Arabic (`{"1793":"af","1795":"ar"}`), global `lyrics_translation_language` unchanged/absent; switching back/forward showed Afrikaans/Arabic. Settings > Lyrics favorite sheet reordered (`ar,af`), added Danish (`ar,af,da`), removed Afrikaans (`ar,da`), moved Danish up (`da,ar`); summary `Pinned: Danish, Arabic`. After force-stop/relaunch: pref `da,ar`, `song_languages.json` unchanged, Two editor Arabic, picker Favorites [Danish, Arabic], One editor Afrikaans, Settings summary `Pinned: Danish, Arabic` and sheet [Danish, Arabic]. |

No app crash, ANR, OOM or uncaught exception occurred during the session (`evidence/final-logcat-crash-check.txt`, 0 hits).

## Environment and artifacts

- Worktree `C:\Users\geode\Documents\Repos\ssilencce-wt\emulator-qa-downloads-fw12c` (QA only; only untracked
  `runtime/verify/results/run12-fw12c/` and `openspec/changes/emulator-qa-downloads-fw12c/` added by this chunk).
- Device: only AVD `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36 x86_64, 540x1200 @ 210 dpi, started
  fresh through own copy `runtime/verify/results/run12-fw12c/downloads/tools/mcp-emulator.ps1 start`
  (same args: default GPU, `-no-audio`, `-no-snapshot`, `-no-boot-anim`). Stopped with the same helper
  `stop -KillEmulator`; final `adb devices` empty and no emulator/qemu processes
  (`evidence/post-stop-emulator.txt`, `post-stop-adb-devices.txt`, `post-stop-processes.txt`).
- Supplied manifest `C:/Users/geode/Documents/Repos/ssilencce-orchestra/qa-artifacts/fw12c/apks.json`
  (Tree `24163e13a6b0db4f27f0ddad12f4a43c03f64a6f`).
- DebugApk `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration12\app\build\outputs\apk\github\debug\ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`:
  local SHA256 and installed device `base.apk` SHA256 both
  `36787bd4afef303557a33351c1465787e757ab7ee4f67bf3fcc93488c18cde8a`, matching supplied
  `36787BD4...CDE8A`. `com.ssilencce.debug`, no reinstall/clear/uninstall, data preserved baseline-first.
- NO SOUND: `cmd audio set-volume 3 0` + `cmd audio adj-mute 3` before launch, every playback/relaunch and at
  cleanup; final `STREAM_MUSIC Muted: true`, `streamVolume:0` (`evidence/postqa-dumpsys-audio.txt`). PC audio untouched.
- MCP helper reused one single MCP session (`tools/mcp.ps1`); never hit the 100-session cap.
- Own removable fixture set for Case 5: `tools/make_lang_fixtures.py` generated
  `01 - QA Lang One.mp3/.lrc` and `02 - QA Lang Two.mp3/.lrc` (16 s, 32 kbps, LRC 3 lines each), pushed to
  `/sdcard/Music/QA/DownloadsFw12c` (MediaStore 1793/1795), removed and rescanned afterwards.
- Protected ids `___5em4BNjg` and `H5eOMgssfbU`: never enqueued, never downloaded; `___5em4BNjg` only had
  metadata resolved for Case 1 then Back (Case 3). No YouTube download was completed in this session.

## Case details

### Case 1 — PASS

Evidence: `mcp-case1-01-after-share-2s.txt`, `mcp-case1-02-after-share-5s.txt`,
`case1-02-youtube-form-resolved.png`, `case1-form-download-jobs.txt`, `case1-form-state-*`.

- `adb shell am start -a android.intent.action.SEND -t text/plain --es android.intent.extra.TEXT "https://youtu.be/___5em4BNjg" -n com.ssilencce.debug/com.ssilencce.activities.DownloadsActivity`
  delivered while Downloads home was open. At 2 s the link field held `https://youtu.be/___5em4BNjg` and
  Continue was busy/disabled resolving; at 5 s the screen was the editable metadata form titled
  `Download from YouTube` showing candidate `Porta - Me dejo la piel (Official vídeo)`, `Porta`, `2:49`,
  canonical `https://www.youtube.com/watch?v=___5em4BNjg`, fields Title `Me dejo la piel`, Artists `Porta`,
  Album artist `Porta`, Year `2012`, Cover URL `https://i.ytimg.com/vi/___5em4BNjg/maxresdefault.jpg...`.
- `download_job` count 0; `files/download_review_snapshot.json` held the pending resolution while the form was
  open (expected process-recreation behavior) and no download was enqueued. Back was used (Case 3).
- Note: this YouTube pre-enqueue review form is the app's editable metadata review step for YouTube links;
  the sheet literally titled `Review & edit` is used for catalog (Spotify/Deezer) collections/tracks
  (see DOCS_DELTA wording note). The brief's metadata-review requirement is satisfied at this form.

### Case 2 — PASS

Evidence: `mcp-case2-01c-typed.txt`, `mcp-case2-01d-typed.txt`, `mcp-case2-02-resolving.txt`,
`mcp-case2-03-resolved.txt`, `case2-03-resolved.png`, `case2-form-snapshot.json`,
`case2-form-download-jobs.txt`, `mcp-case2-04-after-back.txt`, `case2-04-after-back.png`.

- Entered `https://www.youtube.com/watch?v=dQw4w9WgXcQ&list=PLFgquLnL59alCl_2TQvOiD5Vgm1hCaGSI&start_radio=1`
  in the Downloads link field and tapped `Continue`.
- Resolved to the editable metadata form with canonical `https://www.youtube.com/watch?v=dQw4w9WgXcQ`
  (`list` and `start_radio` dropped), candidate `Rick Astley - Never Gonna Give You Up (Official Video) (4K Remaster)`,
  `Rick Astley • 3:33`, fields Title `Never Gonna Give You Up`, Artists `Rick Astley`, Album artist `Rick Astley`,
  Year `2009`. Snapshot confirms `"videoId":"dQw4w9WgXcQ"` and canonical URL; `download_job` count 0.
- Header Back returned to Downloads home (link field retaining typed URL, Recent "No downloads yet");
  snapshot file absent immediately.
- Safe unrelated id `dQw4w9WgXcQ` was used (not a protected id); nothing enqueued or downloaded.

### Case 3 — PASS

Evidence: `mcp-case3-01-after-back.txt`, `case3-01-after-back.png`, `mcp-case3-02-relaunch.txt`,
`case3-02-relaunch.png`, `mcp-case3-03-drawer.txt`, `mcp-case3-04-downloads-after-relaunch.txt`,
`case3-04-downloads-after-relaunch.png`, `case3-relaunch-logcat.txt`, `case3-after-back-download-jobs.txt`.

- Back from Case 1's metadata form: Downloads home visible (`Downloads` header, link card, `No downloads yet`,
  no `Download from YouTube`/editor); snapshot file removed (`snapshot file absent after back`); `download_job` 0.
- Force-stop → cold launch: app opened its default Home (Genres) with snapshot still absent; drawer →
  Downloads showed Downloads home with empty link field/placeholder `Paste a Spotify, Deezer or YouTube link`
  and `No downloads yet` — no restored metadata form or Review & edit draft. (Cold launch does not auto-open
  the Downloads destination; reopening Downloads stays at Downloads home.)
- Same Back→home→snapshot-removed was verified after Case 2's typed-link form.

### Case 4 — PASS (offline backoff observation noted)

Evidence: `case4-01-*`…`case4-31-*` txt/png (`mcp-case4-22-queue-failed.txt`, `case4-22-queue-failed.png`,
`mcp-case4-23-copy-details.txt`, `case4-24-clipboard.txt`, `case4-25-clipboard-paste-field.png`,
`case4-26-clipboard-node-details.txt`, `mcp-case4-30-after-retry.txt`, `case4-31-after-cancel.txt`,
`case4-09/10/11` SQL snapshots), plus `case4-15-form-resolved.png`, `case4-16-form-bottom.png`.

- Setup: temporarily turned `Download on Wi-Fi only` off in Settings > Downloads (`downloads_wifi_only=false`,
  restored by baseline), resolved safe `https://youtu.be/dQw4w9WgXcQ` to the metadata form, then disabled
  Wi-Fi + mobile data (verified `Active default network: none`, DNS failed), tapped `Download song`.
- Enqueued `yt-v-dQw4w9WgXcQ` (output `/storage/emulated/0/Music/Rick Astley/Unknown Album/Never Gonna Give You Up.mp3`);
  attempt 1 failed `no_audio_stream`; attempts 2 and 3 (after process restart/reopen Downloads →
  `reconcileActiveStages`; backoff 10 s then 20 s) reached `Failed` with `error=no_audio_stream`, `attempts=3`.
- Queue UI (`case4-22-queue-failed.png`): `Needs attention` → `Never Gonna Give You Up`, red
  `Couldn't extract audio from YouTube.`, `Copy details` button, Retry icon (`content-desc Retry`);
  `Retry errors` and `Clear finished` header actions; no progress bar, no Cancel. Downloads home showed
  no active progress strip and Recent stayed `No downloads yet`.
- Copy details: toast/snackbar `Error details copied.`; clipboard verified by pasting into the app's own link
  field and reading full node details: `Title: Never Gonna Give You Up`, `Artists: Rick Astley`,
  `Album artist: Rick Astley`, `Job id: yt-v-dQw4w9WgXcQ`, `Source: YouTubeUrl`, `Stage: Failed`,
  `Error: no_audio_stream`, `Reason: Couldn't extract audio from YouTube.`,
  `YouTube URL: https://www.youtube.com/watch?v=dQw4w9WgXcQ`, `Output path: ...`, `Created at: 1797470872382`
  (no stream URLs/secrets).
- Retry: tapping Retry icon reset the failed job and moved it to `In progress` with Cancel; attempt 1 failed
  again with `no_audio_stream`, `attempts=1`, next attempt scheduled.
- Cancel: tapping Cancel persisted `stage=Cancelled`, `error=null`; UI `Finished today` → `Never Gonna Give You
  Up` / `Rick Astley • Cancelled` (no Retry/Copy details/progress/Cancel). Network restored (`Active default
  network` back, ping OK): job stayed `Cancelled`, no `/storage/emulated/0/Music/Rick Astley` directory or output file.
- **Separate observation (not counted as Case 4 FAIL):** while the network was off and WorkManager's
  `CONNECTED` constraint was unmet, after attempt 1 the same process left the job in `Downloading` at
  `attempts=1` for >2 min (UI showed `Downloading.` + Cancel, no reason/Retry) until the app was force-stopped,
  relaunched and Downloads reopened; reconciliation then ran attempts 2→3 and reached `Failed`. Flagged in
  DOCS_DELTA for the fixer; the assigned failed/cancelled-row behavior verified once the job reached `Failed`
  and after Cancel. No protected id involved; nothing downloaded.

### Case 5 — PASS

Evidence: `fixture/` (generated 2×MP3+LRC), `mcp-case5-*` txt, screenshots `case5-*`:
`case5-12-translation-editor-one.png`, `case5-13-language-dialog.png`, `case5-14/15-lang-after-star-*.png`,
`case5-16-editor-af.png`, `case5-18-player-two.png`, `case5-19-editor-two.png`, `case5-21-editor-two-ar.png`,
`case5-23/24-*again.png`, `case5-27-lyrics-settings.png`, `case5-28-favorite-sheet.png`,
`case5-29-favorite-reordered.png`, `case5-30-add-language-picker.png`, `case5-31/32/33-favorite-*.png`,
`case5-34-settings-summary.png`, `case5-37-relaunch-editor-two.png`, `case5-38-relaunch-lang-dialog.png`,
`case5-41-relaunch-editor-one.png`, `case5-45-favorite-sheet-after-relaunch.png`;
`case5-song-languages-after-one.json`, `case5-song-languages-after-two.json`,
`case5-after-relaunch-prefs.xml`, `case5-after-relaunch-song-languages.json`.

- Fixtures (`/sdcard/Music/QA/DownloadsFw12c`, MediaStore 1793/1795) showed in Search under `QA Lang`; played
  `QA Lang One` and paused (`PAUSED`, position 618 ms) so track switching used the paused queue (Next/Previous).
- Opened Now Playing lyrics (LRC shown) → top-bar More → `Translation…`; editor for `QA Lang One` showed
  default `English` and 3 line fields. Language dialog initially listed `Default (English)` + `All languages`.
- Starred `Afrikaans` (`lyrics_translation_favorite_languages=af`, `Favorites` section appeared with
  Afrikaans first); starred `Arabic` (`af,ar`, Favorites `[Afrikaans, Arabic]`). Selected Afrikaans → editor
  shows `Afrikaans`; `files/lyrics_translations/song_languages.json` = `{"1793":"af"}`; no global
  `lyrics_translation_language` pref.
- Next → `QA Lang Two` (paused): editor shows `English` default (no bleed from song one); language dialog
  Favorites still `[Afrikaans, Arabic]`. Selected Arabic → editor shows `Arabic`; `song_languages.json` =
  `{"1793":"af","1795":"ar"}`; global target still absent.
- Previous → `QA Lang One`: editor `Afrikaans`; Next → `QA Lang Two`: editor `Arabic` (switching preserves each song).
- Settings > Lyrics > `Favorite translation languages` summary `Pinned: Afrikaans, Arabic`; sheet showed
  Afrikaans/Arabic with Move up/Move down/Remove/Add language/Done. Move Arabic up → pref `ar,af`, sheet
  `[Arabic, Afrikaans]`; `Add language` picked `Danish` → pref `ar,af,da`, sheet 3 rows; Remove Afrikaans →
  pref `ar,da`; Move Danish up → pref `da,ar`, sheet `[Danish, Arabic]`; Done summary `Pinned: Danish, Arabic`.
- Force-stop + relaunch: prefs `da,ar`; `song_languages.json` still `{"1793":"af","1795":"ar"}`; global target
  absent. Restored Now Playing on paused `QA Lang Two` → translation editor `Arabic`; language dialog Favorites
  `[Danish, Arabic]` followed by `All languages` (`Afrikaans` back under All languages with `Add to favorites`).
  Previous → `QA Lang One` editor `Afrikaans`. Settings > Lyrics summary `Pinned: Danish, Arabic`; favorite
  sheet after relaunch `[Danish, Arabic]`. All persist across relaunch.

## Cleanup / state restoration

- Baseline captured while app stopped (`evidence/baseline-*`): full app-data tar (`baseline-app-data.tar`,
  1,176,064 bytes), individual DB + WAL + SHM, app prefs, `playback_state.xml`, crash prefs,
  `extra_tags_index.json`, logical dump, table counts, app-data listing, MediaStore/Music/thumbnails,
  package/APK hash, audio, settings. Baseline had no `download_review_snapshot.json`, no
  `lyrics_translations/song_languages.json`, `download_job=0`, `lyrics_status=0`, `downloads_wifi_only=true`,
  no `downloads_notice_shown`, active queue `d33148b5-...`.
- Own fixture folder `/sdcard/Music/QA/DownloadsFw12c` removed and both MP3 paths rescanned: MediaStore audio
  rows back to **58** with **0** `QA Lang` rows; `/sdcard/Music/QA` lists only baseline dirs
  (Album Alpha, Album Beta, Formats, Long, MultiDisc); `.thumbnails` count unchanged (15); no
  `QA Lang`/`Never Gonna`/`Porta` files remain (`evidence/postqa-mediastore-audio.txt`, `postqa-music-qa-ls.txt`,
  `postqa-thumbnails-ls-final.txt`).
- App data restored **exactly** from `baseline-app-data.tar` while app forced-stopped (removed `shared_prefs`,
  `databases`, `files`, then extracted baseline tar; no sqlite3 opened afterwards on the final extraction).
  Verified: 7/7 individual baseline file SHA256 matches (DB, DB-WAL, DB-SHM, prefs, playback_state, crash prefs,
  extra_tags_index); full app-data tree (dirs+files+sizes+sha256) matches baseline tar exactly
  (`postqa-final-tree-baseline.txt` == `postqa-final-tree-device.txt`); logical dump SHA
  `d2feee01...e82e7` and table counts matched baseline before the final raw re-extract (an intermediate
  sqlite3 verification checkpointed WAL, so the baseline tar was re-extracted afterwards and only read-only
  hash/tar checks were run); QA-created files `files/download_review_snapshot.json` and
  `files/lyrics_translations/song_languages.json` absent; restored prefs `downloads_wifi_only=true`,
  `downloads_notice_shown` absent, `lyrics_translation_favorite_languages` absent
  (`evidence/postqa-restore-log.txt`, `postqa-final-exact-restore-log.txt`,
  `postqa-final-exact-restore-summary.txt`, `postqa-final-device-app-data.tar`).
- Network settings restored (`svc wifi enable`, `svc data enable`; wifi_on=1, mobile_data=1, airplane=0);
  app force-stopped, pid empty. Stream 3 remains muted at volume 0. Emulator stopped with
  `-KillEmulator`; `adb devices` empty; no emulator/qemu processes after the `emulator -kill` helper exited
  (`evidence/post-stop-*`).

## Limitations / notes

- Only `ssilencce-mcp` (Android 16/API 36 x86_64) was leased; no POCO/HyperOS physical test.
- YouTube links use the editable `Download from YouTube` form as the review step; a literal `Review & edit`
  sheet is only for catalog links. Catalog Spotify/Deezer Review & edit was not exercised (not assigned;
  network resolution itself was not blocked for YouTube).
- Case 4 offline-backoff stall observation above is reported separately for the fixer; not counted as a FAIL
  of the assigned failed/cancelled-row criterion.
- Case 3 cold relaunch opens the app's default Home; "stays there" verified by reopening Downloads and seeing
  Downloads home with no restored draft.
- No ML Kit model download or automatic translation was attempted (manual translation/favorites only);
  no upstream network block occurred in these five cases. Protected ids were never enqueued/downloaded.

## Evidence index (`runtime/verify/results/run12-fw12c/downloads/`)

- Tools: `tools/qa.ps1`, `tools/mcp.ps1` (single reused session), `tools/mcp-emulator.ps1` (own copy),
  `tools/capture_baseline.ps1`, `tools/restore_and_verify.ps1`, `tools/make_lang_fixtures.py`.
- Baseline/restore: `evidence/baseline-*`, `evidence/postqa-*`, `evidence/post-stop-*`.
- Case 1: `evidence/mcp-case1-*`, `case1-*`, `screenshots/case1-*`.
- Case 2: `evidence/mcp-case2-*`, `case2-*`, `screenshots/case2-*`.
- Case 3: `evidence/mcp-case3-*`, `case3-*`, `screenshots/case3-*`.
- Case 4: `evidence/mcp-case4-*`, `case4-*`, `screenshots/case4-*`.
- Case 5: `evidence/mcp-case5-*`, `case5-*`, `fixture/`, `screenshots/case5-*`.
- Final: `evidence/final-logcat-crash-check.txt`, `evidence/pre-cleanup-download-job.txt`.
