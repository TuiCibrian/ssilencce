# Run 2 emulator QA report

Status: **QA pass complete with one filed product defect and a host-blocked
remainder** (see the matrix and `BUGS.md`). No production code was edited.
A post-fix retest of the fixed APK was attempted and is **BLOCKED** by the host
qemu crash (see `RETEST.md`); no fixed-APK PASS/FAIL is claimed.

## Device and build identity

- AVD: `ssilencce-mcp`, API 36 (`ro.build.version.sdk=36`), x86_64,
  1080x2400 physical, later overridden to 540x1200 at density 210 to reduce
  render load. Headless emulator (`-no-window`), `-no-audio`.
- App: `com.ssilencce.debug`, versionName `1.4.0-beta.3.debug`,
  versionCode `1400103` (targetSdk 36), installed from this tree:
  `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk`
  SHA-256 `90013C43B31FCAA9ED7EF3CF30C995B385322C369E2DADBB25283A2BB1997450`.
- Fresh app data: debug package uninstalled before install; release package
  untouched. AVD data was preserved throughout (no `-wipe-data`, no AVD data
  clear); the only device-level change was the temporary 540x1200/210 display
  override on this QA AVD.
- Library: `/sdcard/Music` (11 songs: `long-test.mp3`,
  `ssilencce-test/*`, `lib03-api36/*`). Permissions granted via `pm grant`:
  `READ_MEDIA_AUDIO`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`,
  `BLUETOOTH_CONNECT`, `POST_NOTIFICATIONS`; exact-alarm appop allowed.
- Notification channel: `playing_notification`; notification id 1.

## Commands used (representative)

```powershell
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
& $adb -s emulator-5554 install -r app\build\outputs\apk\github\debug\ssilencce-1.4.0-beta.3.debug-github-x86_64.apk
& $adb -s emulator-5554 logcat -c
& $adb -s emulator-5554 shell am start -n com.ssilencce.debug/com.ssilencce.activities.MainActivity
& $adb -s emulator-5554 shell cmd statusbar expand-notifications
& $adb -s emulator-5554 shell uiautomator dump /sdcard/ui.xml
& $adb -s emulator-5554 pull /sdcard/ui.xml ...
& $adb -s emulator-5554 shell dumpsys notification --noredact
& $adb -s emulator-5554 shell dumpsys media_session
& $adb -s emulator-5554 shell dumpsys activity services com.ssilencce.debug
& $adb -s emulator-5554 shell run-as com.ssilencce.debug cat shared_prefs/com.ssilencce.debug_preferences.xml
& $adb -s emulator-5554 shell content query --uri content://com.ssilencce.debug.cover
& $adb -s emulator-5554 shell content query --uri content://com.ssilencce.debug.cover/art/not-a-token
```

Helper scripts: `tools/ui2.ps1` (UI dump/find/tap/screenshot) and
`tools/notif_update_time.ps1`. Evidence is under `evidence/`.

## Priority: notification-classic (API 36)

| Requirement | Status | Runtime evidence / notes |
| --- | --- | --- |
| Classic is the default style, including migration of the old default | PASS | Fresh install prefs: `notification_style=classic` and `notification_style_classic_migrated=true` (`evidence/54-prefs.xml`). |
| Expanded layout: artwork left, title/artist right; favorite far left, progress in the middle, Close far right; Previous / centered Play-Pause / Next below | PASS | `evidence/18-classic-expanded.png`, `22-favorite-after.png`. UI bounds: root `[179,1243][996,1738]`; favorite `[221,1464][326,1569]` (same left edge as artwork `221`); progress `[347,1489][828,1500]`; close `[849,1464][954,1569]`. |
| Collapsed layout: artwork, title/artist, Previous / Play-Pause / Next / Close | PASS | `evidence/12-shade-collapsed.png`, `17-shade-ready.png`; bounds from the same dump: prev/play/next/close in the small layout. |
| Favorite shows outline when not favorite, filled heart when favorite; tapping toggles and persists | PASS | Content description changed `Add to favorites` -> `Remove from favorites`; filled heart in `22-favorite-after.png`; Room `PlaylistEntity` gained `1|Favorites` and `SongEntity` contained the current track; toggling back removed it (`0` rows). |
| Close with an activity open: pause, persist, notification disappears immediately, no foreground/started playback, activity stays paused | **FAIL (pre-fix); fixed-APK retest BLOCKED** | `BUGS.md` BUG-1. Pre-fix: playback paused and the activity stayed open, but the notification and `PlaybackService` remained after 9+ s. Evidence `38-closeA-before.png`, `39-closeA-after.png`, `40-closeA-app-open-after.png`. The fixed APK (`59D34...`) was installed but host qemu crashed at playback start before any Close observation; see `RETEST.md`. |
| Close with the app swiped away: pause, notification disappears, service stops | PASS | App task removed from recents (playback continued), then notification Close: no remaining notification record, media session inactive, no active audio player, service record gone. `42-after-swipe-recents.png`, `43-closeB-before.png`, `44-closeB-after.png`. |
| Play/Pause exactly horizontally centered below the progress bar | PASS | Geometry from the expanded dump: progress center x=`(347+828)/2=587.5`; play/pause center x=`(519+656)/2=587.5`; favorite and close are symmetric (94.5 px from each content edge). Screenshot `22-favorite-after.png`. |
| Progress stops updating while paused | PASS | Paused at `1:43`; after 5 s the notification still showed `1:43` (`24-paused-a`, `25-paused-b`). While playing the value advanced (`26-playing-a` 1:43 -> `27-playing-b` 2:02). |
| Refresh at most 1/s and only while playing + screen interactive | PARTIAL (runtime cadence + code) | Code: `NOTIFICATION_PROGRESS_TICK_MS = 1000`, runnable checks `isPlaying` and `PowerManager.isInteractive` (PlaybackService lines 269-278, 2879-2883); logcat showed notification posts roughly every second while playing (16:32:14-16:32:34). Screen-off run was **not** completed: the host qemu process crashed before a clean screen-off window. |
| Colors follow the background setting; readable text | PARTIAL | Default Theme mode rendered a dark surface with white text (`18`/`22`). Cover-derived and custom colors were not exercised. Code resolves Theme/Cover/Custom and chooses text by luminance (`ClassicMediaNotificationProvider`). |
| Ghost mode masks title/art in Classic | CODE INSPECTION | Provider uses `ghost_hidden_track` / `ghost_mode_title` and hides artwork for ghost songs; no runtime ghost fixture/test. |
| Plain notification, not MediaStyle, renders the custom views on API 36 | PASS | `dumpsys notification --noredact`: `contentView=...0x7f0d032c`, `bigContentView=...0x7f0d032b`, `android.contains.customView=true`; resource map: `0x7f0d032b layout/notification_classic`, `0x7f0d032c layout/notification_classic_small`. The shade showed the app-rendered layout, not the system media card. |
| VISIBILITY_PUBLIC, ongoing while playing, channel, content/delete intents, category | PASS | Notification record: `vis=PUBLIC`, `category=transport`, `flags=ONGOING_EVENT\|ONLY_ALERT_ONCE` while playing, `contentIntent` and `deleteIntent` present, channel `playing_notification`. |
| Settings: Classic first, system style retained, fixed-layout note | PASS (resources/prefs), UI not re-captured | `arrays.xml` entries start with Classic, then system media player, small, big simple, big with upcoming; description string says Classic uses a fixed layout. Default runtime pref `classic`. |
| MediaSession stays alive for BT/headset/Auto/widgets | PARTIAL | Session was active and playing during the test; no Bluetooth/Auto/widget host available to exercise external control. |

## Other briefs of this run

Legend: **PASS** = runtime behavior verified; **PARTIAL** = representative
runtime or settings presence verified plus code inspection, remaining branches
listed; **CODE** = code/resource inspection only; **BLOCKED** = no host
(receiver/hardware) or host crash prevented the check.

| Brief | Status | Evidence / remaining gap |
| --- | --- | --- |
| album-merge | PARTIAL | Settings present: `Merge albums by name` + `Album identity fields` (Album artist / Year / Folder), default `album_merge_enabled=false` (runtime prefs `54-prefs.xml`; `preferences_screen_library.xml` lines 83-98). Central grouping wired through `AlbumGroupingPolicy`, `AlbumRepository`, `ShuffleManager`, album detail/nav. No same-name/different-album-artist fixture and no runtime toggle test (host crashes). |
| multi-value-tags | PARTIAL | Settings present: Split artist / album artist / composer / genre, separators (default off) and custom separators; all defaults false in runtime prefs. `TagSplitResolver`/`TagSplitPolicy` wired into `ArtistRepository`, `GenreRepository`, navigation and cache; original display string is left for rows. No runtime split fixture test. |
| library-views | PARTIAL | Runtime: `Song row extra info` setting with "Choose up to two fields..." summary (`52-library-settings`, `55/56` attempts) and an `Album artists` drawer entry (`46-drawer`). Code: `ArtistAlbumGroupingPolicy`, `SongListInfoBinder`, `SongListInfoDialog`, item layouts. No runtime subcategory/count or extra-line toggle test. |
| scan-plus | PARTIAL (good runtime) | Setup wizard: Storage access / SAF per-volume step with skippable tips (`05-wizard-scan`), "Rescan when media is mounted" and Android scan-limits tips (`06-wizard-ready`), `Rescan now` -> `Scan finished.` (`08-wizard-rescan`), Ready summary (`07-wizard-finish`). Defaults off in runtime prefs: `scan_on_start`, `auto_rescan_on_media_mount`, `scan_videos_as_audio`, `full_file_scan`. Code: `LibraryRescan`, `MediaMountRescanReceiver`, extra-format video merge. Runtime scan-on-start/unmount/video and full-file walk not separately exercised. |
| tags-website-seek | PARTIAL | `hide_website_info_mode=OFF` runtime default; strings for Off/Current song/Everywhere and "Cancel seeking". Code: `TagWebsiteFilter` wired into row/album/artist/notification/now-playing display; seek-cancel button in legacy `MusicSlider` plus Aurora, mini-player and lock-screen Compose sliders; `AdvancedTempoControls` + `TempoFormat` use 4 decimals in advanced mode. No runtime drag/URL/tempo-precision test. |
| headset-plus | PARTIAL / BLOCKED for hardware | Settings code and strings present: dedicated Next/Previous mode (skip / seek / seek for long audio), output-device filter for wired/USB/BT with default all devices; `PlaybackService` checks the mode and device filter before consuming next/previous. No headset/AVRCP hardware on the emulator, so real key behavior is BLOCKED. |
| system-guides | PARTIAL | Code/strings: `BalanceWarningCard` in both Sound settings and Equalizer, one-time now-playing balance hint, battery/background guide with optimization + background activity + OEM steps, `WriteSettingsGuide`, navigation customization state/dialogs for Aurora bar/drawer/legacy tabs. Runtime screens not captured (host crashed while entering Library settings). |
| auto-art-provider | PARTIAL | Runtime: provider `com.ssilencce.coil.CoverProvider` registered under exported authority `com.ssilencce.debug.cover`; `content query` on the root and on `/art/not-a-token` returned **No result found**; opening a bad art URI returned null. Code enforces opaque SHA-256 tokens, image-only `getType`, null query/insert/update/delete and read-only `openFile("r")`, plus disable-album-art/ghost checks. Positive artwork fetch not exercised (needs a valid token/current cover). |
| cast-decode-on-device | BLOCKED / CODE | Preference `cast_decode_on_device` exists with default `false` (runtime prefs) and a `Cast settings` toggle; `CastPcmStream` / `CastDecodeMirror` only in the github/playstore `src/cast` source set. **No Cast receiver was available**, so no runtime cast/decode check was claimed. |
| notification-classic | PASS with one FAIL | See the priority matrix above; BUG-1 is the only failed required sub-item. |

## Host instability (environmental, not an app crash)

The API 36 emulator qemu process repeatedly died on this host:

| Crash dump (host) | Time |
| --- | --- |
| `qemu-system-x86_64-headless.exe.4388.dmp` | 16:37:07 |
| `qemu-system-x86_64-headless.exe.12576.dmp` | 16:42:57 |
| `qemu-system-x86_64-headless.exe.31040.dmp` | 16:44:15 |
| `qemu-system-x86_64-headless.exe.3768.dmp` | 16:46:52 |
| `qemu-system-x86_64-headless.exe.26704.dmp` | 16:48:55 |
| `qemu-system-x86_64-headless.exe.28852.dmp` (fixed-APK retest, SwiftShader) | 17:01:06 |
| `qemu-system-x86_64-headless.exe.34708.dmp` (fixed-APK retest, ANGLE) | 17:02:16 |

- Occurred with `-gpu swiftshader_indirect` and `-gpu off`, before and after
  lowering the display to 540x1200/density 210.
- Captured logcat before the crashes contains **no app FATAL EXCEPTION or ANR**
  (only the expected missing-art `AudioCoverFetcher` errors). The failures are
  Windows qemu access violations (same class as the earlier run's
  `0xc0000005` host crashes).
- Effect: after the notification-classic checks, broad UI smoke of the other
  briefs could not be completed; those rows are truthfully marked PARTIAL or
  CODE rather than PASS. Screen-off refresh telemetry was abandoned per the
  bounded-QA instruction; the available code inspection and 1 s playing cadence
  are recorded above.

## Not claimed

- Cast/Chromecast receiver behavior, Android Auto host, Bluetooth/AVRCP
  hardware, external displays, physical devices, release keystore/signing.
- Positive auto-art fetch through the exported provider.
- Runtime screen-off notification refresh cadence.
- Any PASS that depends only on compilation.

## Fixed-APK retest (post-fix)

- Installed the newest tree x86_64 GithubDebug APK:
  SHA-256 `59D34BD2885765728E4BAC615A5722F308E1956C8DC8562E13459FF5DD5D3BAF`,
  build 16:52:43, install Success at 17:00:27, AVD data preserved.
- Two authorized recovery attempts (SwiftShader and ANGLE host path, both
  cold boot with Vulkan disabled) each crashed host qemu as soon as playback
  started: 17:01:06 (`...28852.dmp`) and 17:02:16 (`...34708.dmp`).
- No fixed-APK observation of activity-open Close, swipe-away Close,
  expanded/collapsed/favorite regression, or Play-after-Close exists.
  Therefore the Close fix remains **unverified**, not PASS and not FAIL.
  Original pre-fix failure evidence is preserved. See `RETEST.md`.

## Follow-up requested

- Retest both Close cases on a stable API 36 host with the fixed APK
  (`59D34...`): activity open (paused activity, immediate notification
  disappearance, no foreground/started playback, queue/position persisted;
  a service object kept alive by the bound activity is acceptable) and app
  swiped away, plus the quick Classic layout/favorite regression and explicit
  Play-after-Close. `BUGS.md` BUG-1 and `RETEST.md` contain the steps.
