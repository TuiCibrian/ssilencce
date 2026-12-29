# RUN12 fw12c focused offline/retry retest — emulator-qa-offline-fw12c

QA-only fresh session, max TWO cases (Case 1 has sub-checks a + b), no source fixes, no source
edits. Evidence: `runtime/verify/results/run12-fw12c/offline-retest/` (`evidence/`, `screenshots/`,
`tools/`). Manifest: `C:/Users/geode/Documents/Repos/ssilencce-orchestra/qa-artifacts/fw12c/apks.json`
(Tree `85e34c041169c1f17e57edafebc98113ee649d82`; DebugApk sha256
`b651338b39d19a81795f213e1525d7287a5eb8fa0fce66baacae1e6070dea28f`; verified gate
`logs/fw12c-5task-OFFLINE-20261216-184536.log`; `OFFLINE_REVIEW.md` PASS).

## Verdict

| Case | Status | Result |
|---|---|---|
| 1a. Offline/constraint wait while app stays open in same process | **PASS** | Safe `dQw4w9WgXcQ` enqueued offline (Wi-Fi-only off, Wi-Fi+mobile data off, `Active default network: none`): job `Queued`, attempts 0, progress 0, error NULL, `next_attempt_at=0`; queue UI `Queued` → `Rick Astley • Waiting for network` + `Cancel download`, no Downloading/progress; Downloads home strip `Waiting for network` / `0%`; WorkManager JobScheduler job NET constraint unsatisfied; 30 s bounded observations unchanged (same PID 4407, no attempts, no output dir). |
| 1b. Real safe extraction/HTTP failures with usable transport → live backoff wake → further attempts → Failed in SAME process without restart | **PASS** | Dual-stack app-UID-only firewall rejection (system connectivity online/validated, ping OK) produced three real `no_audio_stream` failures: attempts 1→2→3, persisted backoff 10 s then 20 s woke live in the same process PID 6151, UI alternated `Waiting to retry` + `Couldn't extract audio from YouTube.` → `In progress` → `Waiting to retry` → terminal `Failed` (`Needs attention`, reason, `Copy details`, `Retry`); no output file/dir. (First bounded attempt had an IPv4-only block incident — disclosed below; reset before clean retry.) |
| 2. Retry/Cancel wait races, cancel before reconnect, no unintended output | **PASS** | Offline `Retry` on `Failed` → `Queued` attempts 0 error NULL, UI `Waiting for network`; `Cancel` tapped during that wait before connectivity restored → `Cancelled` error NULL attempts 0, UI `Finished today`/`Cancelled`; app blocks removed + network restored, bounded 10 s wait unchanged (`Cancelled`, PID 6151, no output); cold relaunch kept `Cancelled` in `Finished today`, Downloads home showed no active strip/badge, no output file. |

## Mandatory first action — player QA cleanup gap repair (before APK launch/retest mutation)

Started fresh silent AVD (`tools/mcp-emulator.ps1 start`), muted stream 3, kept app force-stopped,
and inspected current device data before any mutation (`reconcile-current-*`, `reconcile-proof.txt`).

- **Sources / provenance.** Preceding complete tar
  `emulator-qa-downloads-fw12c/.../downloads/evidence/baseline-app-data.tar` (1,176,064 B, sha256
  `43b89b5c62775f7cf8674fb4ced091aeb0150383b056931726bc29b62911d1ab`) was restored exactly by the
  downloads QA (`postqa-final-exact-restore-log.txt`: `final full app-data tree match=True`) and its
  final device tar `postqa-final-device-app-data.tar` has the identical sha256. Player baseline
  captures are in `emulator-qa-player-fw12c/.../player/evidence/baseline-*`.
- **Recovered layout originals (from the tar, not reconstructed).** Extracted to
  `evidence/recovery-sources/downloads-tar-originals/` and restored:
  - `files/datastore/appWidgetLayout-2`: 250 B sha256 `0467a4906d31cd06257165356f152c80cdc6580f46a097e28643f406d333b1bf` (device already 250/`0467a490…`; verified).
  - `files/datastore/appWidgetLayout-3`: 260 B sha256 `e21490fdb872228650f5f3cfe1439993d2e35c101d3b183710f934a0790c0d4a` (device was 258/`354a5d31…`; now 260/`e21490fd…`).
  - Device post-restore sizes/hashes match tar originals 2/2 (`repair-device-hashes.txt`).
- **Primary player baseline files preserved byte-for-byte** from player evidence copies (verified
  against player `baseline-capture-hashes.txt` before use):
  - `databases/music_database.db` 4096 `bfaef8fa…2513` (match)
  - `databases/music_database.db-wal` 148352 `9ca926b6…676d6` (restored; fresh boot had 152472 `451ccde6…`)
  - `databases/music_database.db-shm` 32768 `224b61e4…3950` (restored; boot had `ff6b28be…`)
  - `shared_prefs/com.ssilencce.debug_preferences.xml` 11101 `1a6d65ea…b1f` (match)
  - `shared_prefs/playback_state.xml` 446 `7c0a522d…99d` (restored; boot had 445 `ede49667…`)
  - `files/extra_tags_index.json` 2927 `25615106…8006` (match)
  - Device post-restore hashes match 6/6; DB logical dump sha `8e3b44c0…` equals the player baseline
    logical dump (no sqlite3 opened after final repair/extraction).
- **Other differences found, not replaced (preservation anomaly, flagged).** Player baseline captures
  mismatch the older complete downloads tar on primary and other files: player DB has schema with 0
  rows in all entity tables vs tar populated (56 history, 11 named queues, 129 items, 2 playlists…);
  player prefs 184 keys with `setup_wizard_completed=false` vs tar 204 keys/setup complete; playback
  state reset; crash logs, ML Kit/balloon/crash prefs, datatransport events and
  `extra_formats/library.json` are 0 B vs tar content; datastore equalizer/Glance/playback_state/
  widget_settings are 774/367/0/0 B vs tar 1287/524/78/51. No app run occurred between the verified
  downloads restore (17:42:34) and player baseline capture (17:50:47), suggesting emulator data loss
  across the non-graceful stop. Per mandate I preserved the player-captured primary files
  byte-for-byte and did not replace them from the mismatching snapshot; only the ordered derived
  layout files were recovered from the tar; remaining differences are listed in
  `evidence/reconcile-proof.txt` for subdirector decision. Side effect: first launch showed Library
  setup (`setup_wizard_completed=false`); skipped via UI during retest and restored by baseline.
- Repair log: `repair-restore-log.txt`, `repair-device-hashes.txt`. Then captured own complete stopped
  baseline (`baseline-*`): tar 222,208 B sha256 `a75e912373e8bfd8bf8f79b97c1bccfc06a3145afecddbc7c6791cef50812288`,
  35 entries tree (`baseline-tree.txt`), per-file hashes/listing, DB dump/counts, prefs, network
  settings + connectivity/wifi dumps, iptables/ip6tables baseline, MediaStore (58 rows), audio.

## Environment

- Only AVD `ssilencce-mcp` (`emulator-5554`), Android 16 / API 36 x86_64, 540x1200 @ 210 dpi;
  started via own `tools/mcp-emulator.ps1 start` (default GPU, `-no-audio`, `-no-snapshot`,
  `-no-boot-anim`). Own `tools/mcp.ps1` reused one MCP session; uiautomator only for static captures.
- NO SOUND: `cmd audio set-volume 3 0` + `cmd audio adj-mute 3` before every launch/relaunch and at
  cleanup; final `VOLUME GROUP AUDIO_STREAM_MUSIC … Muted: true … Current: 2 (speaker): 0`
  (`postqa-stream3.txt`, `postqa-audio-muted-final.txt`). PC audio untouched.
- Refreshed manifest DebugApk installed with `adb install -r` (data preserved; `firstInstallTime`
  2026-11-25 unchanged, `lastUpdateTime` 2026-12-16 19:02:50); device `base.apk` sha256 equals
  manifest `b651338b…fca28f`. Only DebugApk used.
- Baseline network: `airplane_mode_on=0 wifi_on=1 mobile_data=1 wifi_scan_always_enabled=0 http_proxy=null`.
  Wi-Fi-only pref was toggled off via Settings > Downloads for the scenarios (`downloads_wifi_only=false`).
- Protected ids `___5em4BNjg` / `H5eOMgssfbU` never enqueued/downloaded; only safe unrelated
  `dQw4w9WgXcQ` used, never completed.

## Case 1a — PASS (offline/constraint wait)

Evidence: `case1-01c-typed.txt`, `case1-02-form-resolved.txt`, `case1-02-snapshot.json` (videoId
`dQw4w9WgXcQ`, title `Never Gonna Give You Up`, artist `Rick Astley`, year 2009; `download_job`
count 0), `case1-04-network-off-*` (`Active default network: none`, ping `Network is unreachable`,
`wifi_on=0 mobile_data=0`), `case1-05-after-enqueue-offline.txt/png`, `case1-06-offline-wait-timeline.txt`,
`case1-06-offline-queue-30s.png`, `case1-07-downloads-home-waiting.*`, `case1-06-jobscheduler-job565.txt`.

- Tap `Download song` while offline (19:11:27.786) → snackbar `Added to the download queue.` →
  Download queue screen. DB row `yt-v-dQw4w9WgXcQ|Queued|0.0|0||0|1797477086998` (attempts 0,
  progress 0, error NULL, next_attempt_at 0, updated_at = enqueue time).
- UI: `Queued` section, `Never Gonna Give You Up` / `Rick Astley • Waiting for network`,
  `Cancel download`; no Downloading text, no progress bar. Downloads home: queue badge `1`, title,
  `Waiting for network`, `0%`, Recent `No downloads yet`.
- Bounded timeline (t2 s / t10 s / t20 s / t30 s, PID 4407 all): DB row byte-identical every sample,
  UI identical, no artificial attempts while CONNECTED constraint unmet; WorkManager JobScheduler job
  `u0a219/565` shows `NET satisfied:0x3600000 unsatisfied:0x10000000`; output dir absent; logcat
  filter showed no extraction activity. PASS.

## Case 1b — PASS (real safe failure with usable transport → live retry wake → Failed, same process)

**Incident disclosure (first bounded attempt, reset before clean retry).** The first attempt blocked
only IPv4 (`iptables … --uid-owner 10219 -j REJECT`). Attempt 1 failed (`no_audio_stream`, matches
attempts=1 next_attempt_at +10 s), but attempt 2 connected over IPv6 (emulator `wlan0` has IPv6
addresses; `ip6tables` was not blocked) and actually downloaded the audio for safe `dQw4w9WgXcQ`,
reaching `Encoding` 0.822 before QA force-stopped the process to prevent completion. No download
completed (stage never `Done`), no output file/dir was created at the final path, the partial work
dir `cache/downloads/yt-v-dQw4w9WgXcQ` was deleted, the IPv4 rule removed, and app data was restored
byte-exact from my baseline tar (`incident-reset-tree.txt` equals baseline tree) before the clean
bounded retry. This was a QA tooling error, not an app failure.

**Clean bounded retry (dual-stack block).** Fresh process PID 6151; resolved link online to the
metadata form; added app-UID-only rejection to BOTH families: `iptables -I OUTPUT 1 -j QA_BLOCK4`
(`-m owner --uid-owner 10219 -j REJECT`) and `ip6tables -I OUTPUT 1 -j QA_BLOCK6` (same reject
`icmp6-port-unreachable`). System connectivity stayed online/validated: `Active default network:
103`, ping `1 received` (`case1b2-block-rules.txt`). Wi-Fi-only off. Tap `Download song`
(19:21:12.7); same process PID 6151 throughout (no force-stop/relaunch).

| Time (host) | DB row (`stage\|progress\|attempts\|error\|next_attempt_at\|updated_at`) | UI |
|---|---|---|
| 19:21:13.651 | `Downloading\|0.0\|0\|\|0\|1797477671903` (claimed, initial) | `In progress` / `Downloading…` + Cancel |
| 19:21:53.041 | `Downloading\|0.0\|1\|no_audio_stream\|1797477721948\|1797477711948` (backoff +10,000 ms) | `Queued` / `Waiting to retry Couldn't extract audio from YouTube.` + Cancel |
| 19:22:02.992 | `Downloading\|0.0\|1\|\|1797477721948\|1797477721969` (live wake/claim #2, 1.04 s after due) | `In progress` / `Downloading…` |
| 19:22:12.528 | `Downloading\|0.0\|2\|no_audio_stream\|1797477751344\|1797477731344` (backoff +20,000 ms) | `Queued` / `Waiting to retry Couldn't extract audio from YouTube.` |
| 19:22:40.478 | `Failed\|0.0\|3\|no_audio_stream\|0\|1797477760478` (after due 1797477751344; attempt 3 failed in same process) | `Needs attention` / red `Couldn't extract audio from YouTube.` / `Copy details` / `Retry` (desc Retry), no progress/Cancel |

Evidence: `case1b2-timeline.txt`, `case1b2-continuation-timeline.txt`, `case1b2-001…-ui.txt`,
`case1b2-final-queue.txt`, `case1b2-final-ui-nodes.txt`, `case1b2-final-queue.png`,
`case1b2-final-db.txt`, `case1b2-final-pid.txt`, `case1b2-output-check.txt` (path absent). Attempt 3's
claim fell between poll samples; its terminal `Failed` at attempts=3 after the 20 s due time, with
unchanged PID 6151, proves the wake and further attempt executed live. Attempts incremented only on
real `no_audio_stream` failures; backoff durations exactly 10 s then 20 s. PASS.

## Case 2 — PASS (Retry/Cancel wait race, cancel before reconnect, no output, cold relaunch)

Evidence: `case2-01-offline.txt`, `case2-02-after-retry-offline.txt/png`, `case2-02b-before-cancel.txt`,
`case2-03-after-cancel.txt/png`, `case2-04-after-network-restore.txt`,
`case2-05-after-reconnect-10s.txt/png`, `case2-06-cancelled-before-relaunch.png`,
`case2-07-cold-relaunch-job.txt`, `case2-08-cold-launch.*`, `case2-10-*`, `case2-11-queue-after-relaunch.txt/png`.

- Start: Failed row attempts=3 error=`no_audio_stream`, PID 6151. Disabled Wi-Fi + mobile data while
  app open (19:23:30): `Active default network: none`, ping `Network is unreachable`,
  `wifi_on=0 mobile_data=0`; job still `Failed`.
- Retry tapped on Failed row while offline (19:23:31.5): DB `Queued|0.0|0||0|1797477809230`, UI
  `Queued` → `Rick Astley • Waiting for network` + `Cancel download`; PID 6151 unchanged; no attempt.
- Cancel tapped 0.6 s later during the wait (19:23:32.17, before reconnecting): DB
  `Cancelled|0.0|0||0|1797477811271`; UI `Finished today` → `Never Gonna Give You Up` /
  `Rick Astley • Cancelled`; no Cancel/Retry/Copy details/progress; PID 6151 unchanged.
- Removed QA_BLOCK4 + QA_BLOCK6, restored Wi-Fi + data (`svc … enable`): online at 19:23:41.884
  (`Active default network: 105`, ping OK, `wifi_on=1 mobile_data=1`). Bounded 10 s wait
  (19:23:52): DB still `Cancelled` with same `updated_at` 1797477811271, PID 6151, UI unchanged,
  output path absent.
- Cold relaunch: force-stop (pid empty) → launch: Downloads home shows only Recent `No downloads yet`
  (no active strip/badge/queue count); Download queue shows `Finished today` / `Cancelled`; DB
  `Cancelled|0.0|0||0|1797477811271`; new PID 7464; output dir absent. PASS.

## Cleanup / state restoration

- Own residue: `cache/downloads` work dir removed (`postqa-cache-ls.txt`); no external fixtures were
  created; `/sdcard/Music` root and `QA/` subdirs match baseline (`postqa-music-ls.txt`,
  `postqa-music-qa-ls.txt` vs `baseline-*`); MediaStore audio rows 58
  (`postqa-mediastore-audio.txt`); thumbnail file names identical to baseline
  (`postqa-thumbnails-ls.txt`); no `Rick Astley` output directory (`postqa-output-check.txt`).
- App force-stopped (pid empty); restored complete baseline app-data tar while stopped (no sqlite3
  opened afterwards). Final device app-data tar sha256
  `a75e912373e8bfd8bf8f79b97c1bccfc06a3145afecddbc7c6791cef50812288` equals baseline tar; full
  normalized tree (`postqa-device-tree.txt`) equals `baseline-tree.txt` byte-for-byte (dirs, files,
  sizes, sha256; file set equality 35 entries). 8/8 key hashes match: 6 player primary baseline
  captures (`bfaef8fa…`, `9ca926b6…`, `224b61e4…`, `1a6d65ea…`, `7c0a522d…`, `25615106…`) and the 2
  recovered tar layout originals (`0467a490…` 250 B, `e21490fd…` 260 B). Absent files remain absent
  (`files/download_review_snapshot.json`, `files/lyrics_translations`).
- Network/settings equal baseline: `airplane_mode_on=0 wifi_on=1 mobile_data=1
  wifi_scan_always_enabled=0 http_proxy=null`; connectivity online; iptables v4 nat/filter rule-lines
  diff 0; ip6tables filter `-A` rule-lines 42/42 diff 0; no QA chains remain; `adb unroot` restored
  shell uid 2000. Final mute confirmed; emulator killed via own helper semantics (`adb emu kill`
  after the helper's `forward --remove` error); `adb devices` empty and
  `NO_EMULATOR_OR_QEMU_PROCESSES` (`post-stop-*`).
- Transient app cache directories outside the baseline tar scope (`shared_prefs`, `databases`,
  `files`, matching the preceding complete tar) changed with launches/resolution/download attempts
  (`cache/okhttp-cache`, `cache/covers`, `cache/coil3_disk_cache`, `cache/music_database.db.lck`);
  disclosed. No source fixes, main repo untouched, no physical device or user Music access.

## Limitations / notes

- x86_64 API 36 emulator only (no POCO/HyperOS physical device).
- The player baseline preservation anomaly above needs a subdirector decision; per mandate I did not
  overwrite the captured primary player baseline files with the older complete tar.
- Attempt 3's live claim transition was not sampled by the 250 ms DB poll (it fell between samples);
  its completion 9.1 s after the due time to `Failed` attempts=3 in PID 6151 is recorded.
- Retry/Cancel race was exercised as Retry (Failed→waiting) then Cancel 0.6 s later during the same
  offline wait; a separate Cancel-during-live-backoff tap was not run to keep the chunk bounded.
- db dump/logcat filters could not parse shell inner quotes in a couple of adb calls; state was
  verified via MCP UI dumps + sqlite queries instead.

## Evidence index (`runtime/verify/results/run12-fw12c/offline-retest/`)

- `tools/`: `qa.ps1`, `mcp.ps1` (single reused session), `mcp-emulator.ps1` (own copy),
  `repair_restore.ps1`, `capture_baseline.ps1`, `case1b.ps1` (incident attempt),
  `case1b2.ps1` (clean attempt), `case2.ps1`, `restore_final.ps1`.
- Recovery: `reconcile-current-*`, `reconcile-proof.txt`, `recovery-sources/`,
  `repair-restore-log.txt`, `repair-device-hashes.txt`, `incident-reset-*`.
- Baseline: `baseline-*` (app-data tar/tree/hashes, DB dump/counts, prefs, audio, settings, network,
  iptables/ip6tables, MediaStore, thumbnails).
- Navigation/setup: `nav-*`, `reset-*`; Case 1a: `case1-*`; Case 1b: `case1b2-*`; Case 2: `case2-*`.
- Restoration: `postqa-*`, `post-stop-*`; screenshots in `screenshots/` (`case1-*`, `case1b2-*`,
  `case2-*`).
