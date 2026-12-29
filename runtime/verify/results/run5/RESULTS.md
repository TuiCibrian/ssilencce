# Run 5 emulator QA — observations

Date: 2026-11-28. AVD `ssilencce-mcp` (Android 16 / API 36, x86_64, 540x1200 @ 210 dpi),
started with the emulator DEFAULT GPU (no `-gpu` flag, no swiftshader/angle, window visible).
Aurora appearance enabled (`aurora_appearance=true`).

## APK under test

| Item | Value |
| --- | --- |
| File | `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk` |
| SHA-256 | `0AF319AB0D0524929AF8155EF0006A3BF0CF59DD0213A61DA82AC5DB0FC6B356` |
| Installed package | `com.ssilencce.debug` versionName `1.4.0-beta.3.debug` code `1400103` |
| Installed base.apk SHA-256 | `0af319ab0d0524929af8155ef0006a3bf0cf59dd0213a61da82ac5db0fc6b356` (matches the file) |
| Install | `adb install -r` in place 2026-11-28 17:55, app data preserved |
| Device | API 36, 540x1200 logical, density 210, navigation temporarily set to 3-button to test the left-edge drawer |

## Home + navigation — PASS (one visual bug in Playlists header)

- Home shows the Aurora 2x2 tile grid: `Top Tracks`, `Last added`, `History`, `Shuffle all`
  with the real `25 songs` subtitle (later 46 songs after Q5 fixtures). Evidence
  `screens/01-home.png`, `02-home.xml`.
- Top artists render as circles: `Alpha Artist`, `Aurora Test`, `Beta Artist` with the name
  centered below. Evidence `screens/01-home.png`.
- **Navbar/More is superseded and paused.** The run-5 `nav-more-popup` brief restores the
  bottom-bar More item and its secondary row/popup, so the earlier “no More in the navbar”
  requirement must not be evaluated against the old APK. The earlier observation (five
  destinations, no More) is retained only as a pre-brief snapshot; final verdict is pending
  the nav-more-popup build.
- `Browse library` header icon opens the drawer. Drawer groups: Library (Songs, Albums,
  Artists, Folders, Playlists, Home, Genres, Years, Album artists, Composers, Queue),
  Discover (Most played, Recently added, Search), Sound & system (Show lyrics, Equalizer,
  Settings). `Show lyrics` sits in Sound & system, matching the docs delta.
  `screens/07-drawer-menu.png`, `08-drawer-scrolled.png`, `11-drawer-scrolled4.png`.
- Left-edge drawer under the original **gesture navigation**: a fast edge swipe was consumed
  by the system back gesture (returned Home, `screens/29-edge-gestural-slow.png`). With a
  slow/hold `input draganddrop` from the left edge on the Albums top-level list, the drawer
  opened normally (`screens/30-edge-dragdrop.png`). Under 3-button navigation a plain slow
  edge swipe also opened it (`screens/16-edge-slow.png`). Observed limitation: the quick edge
  swipe conflicts with the system gesture; the slow/hold gesture works.
- **Playlists title bug (first APK 0AF3…):** the six shortcut rows and New playlist button
  rendered, but the `Your playlists` section title was missing (empty MaterialTextView).
  `screens/17-playlists.png`, `17-playlists.xml`.

## Rebuilt APK after the Playlists title fix

| Item | Value |
| --- | --- |
| File | `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk` |
| SHA-256 | `D73CD2C3B610BA0ADC59E0E921B1EBB5ADFD4D89D72DC7717A38A0943DF616D3` |
| Installed base.apk SHA-256 | `d73cd2c3b610ba0adc59e0e921b1ebb5adfd4d89d72dc7717a38a0943df616d3` |
| Install | `adb install -r` in place 2026-11-28 18:08, app data preserved |

- **Playlists header — PASS on D73C…** `Your playlists` is now rendered above the
  New playlist button. `screens/45-playlists-newapk.png`, `45-playlists-newapk.xml`.

## Folders tree + breadcrumb — PASS

- Root lists `Internal shared storage 11 folders · 25 songs` (only volumes that contain music;
  Q5 fixtures were below the 15 s minimum-duration filter at that moment).
  `screens/19-folders.png`, `19-folders.xml`.
- Level 1: breadcrumb `Internal shared storage`; only subfolders, then direct songs
  (`long-test.mp3`). `screens/20-folders-level1.png`.
- Two levels deep: `Internal shared storage › Music › QA`; subfolders first
  (Album Beta 0 folders · 2 songs, MultiDisc 2 folders · 4 songs, …) with the device folder icon
  and counts. `screens/21-folders-music.png`, `screens/22-folders-qa.png`.
- Breadcrumb `Music` jumped straight back to the Music level. System back went Music → internal
  volume → hierarchy root. `screens/23-folders-back-crumb.png`, `24/25` dumps.

## Queue screen — PASS except the known long-press release defect

- No drag-handle glyph is rendered on the rows. `screens/60-queue-all.png`.
- A new named queue was created by starting playback from an album:
  DB `NamedQueueEntity` contained `Q5 Album 01` (1 item) and the source map entry
  `{type: Album, displayName: Q5 Album 01, entityId: …}`; media session state PLAYING.
  `55-album-playing.png`; queue screen `56-queue-one.png`.
- Starting playback from the Songs list created a second queue, `All songs` (46 items), and
  activated it. `60-queue-all.png`, `q.py` output.
- Whole-row long-press drag (injected `input draganddrop`): the DB order changed from
  `334,345,335,346,…` to `334,335,345,346,…` after a successful drag, and the current index
  adjusted (6/46 → 7/46). `66-queue-drag3.png`, `69-queue-drag5.png`, `q.py` output.
- **FAIL (confirmed by code review, fixer dispatched): release is not recognized.**
  `detectLongPressRowDrag` consumes the change before `changedToUp()`, so after a drag the
  lifted row stays overlapping the list until the list is scrolled (`67-queue-drag4.png`,
  `69-queue-drag5.png`), and a long press released without movement does not run the old
  selection action (`71-queue-longpress.png`, `72-queue-longpress2.png`). Reorder movement
  itself works; only the release/selection path fails. Do not count the drag as fully verified.
- X confirm: `Remove queue All songs?` dialog with explanatory text; Remove deleted the active
  queue and loaded `Q5 Album 01` paused (`screens/77/79-queue-x-confirm.png`,
  `80-queue-removed-next.png`; media session state PAUSED, position 3314 ms; DB now one queue).
- Only-queue X: `Remove queue Q5 Album 01?` → Remove left the empty state
  `Your queue is empty. Play a song from your library to get started.`, header changed to
  `Close queue`, DB queues empty, `0 / 0`, 0:00. `screens/81/82-queue-empty.png`.
- Locate pill: after scrolling far from the current song, the compact `Locate` pill (my-location
  glyph, hairline border) appeared at the bottom end above the search field; tapping it
  scrolled smoothly back to the highlighted current song.
  `screens/73-queue-scrolled-locate.png`, `74-queue-locate-tapped.png`.
- Queue-tab re-tap: after scrolling away, re-tapping the Queue destination scrolled back to the
  current song (`Starlight` highlighted). `screens/75-queue-scrolled-away.png`,
  `76-queue-retap.png`.
- Past rows are dimmed (alpha .5) and the red remove glyph of the swipe background shows through,
  matching reference `2.png` (past rows red glyph, current row none).
- Swipe-to-remove: a right swipe on a queue row removed it (`9 / 45`), showed
  `Removed Alpha Two from the queue.` with Undo, and the current index decreased. The Undo
  snackbar expired before it could be tapped (harness delay), so Undo was not executed.
  A persistent empty row slot with the large red remove glyph remained between rows after the
  removal even after scrolling (`screens/108-swipe-remove.png`, `110-swipe-settled.png`,
  `111-swipe-scrolled.png`). This is a visual queue defect to fix (medium), separate from the
  pointer-release fix.

## Gesture-fix APK

| Item | Value |
| --- | --- |
| File | `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk` |
| SHA-256 | `2B7F0F77E2F34B105DA6504E9FA564A4D69B93190DE3114EA8B6512D2EB3E086` |
| Installed base.apk SHA-256 | `2b7f0f77e2f34b105da6504e9fa564a4d69b93190de3114ea8b6512d2eb3e086` |
| Install | `adb install -r` in place 2026-11-28 18:28, app data preserved |

- **Long-press release selection — PASS.** Hold without movement on a queue row:
  `1 selected`, `Select all`, `Cancel`, `Select at least 2 songs to move.`
  `screens/100-longpress-release.png`, `100-longpress-release.xml`.
- **Released row placement — PASS.** Drag Alpha Two down one row; DB order changed
  `[334,345,335,346…] → [334,345,346,335…]`; the row settled with no overlap and the list
  continued normally. `screens/102-drag-release.png`, `q.py` output.
- **Selected-block drag — PASS.** Two rows selected (`2 selected`), drag moved both as one
  block (`[334,345,…] → [345,334,…]`), selection cleared and rows settled cleanly.
  `screens/105-block-select2.png`, `107-block-drag.png`, `q.py` output.

## Aurora player + repeat — PASS (pending tinted-backdrop and queue-end boundary)

- No top bar, cover-first layout, no frame border/halo: `screens/84-player-cover.png`.
  Cover tap opens in-place lyrics with close and expand buttons; close returns to the cover
  (`screens/85-cover-tap-lyrics.png`).
- One static action row (favorite, details, add to playlist, overflow, repeat, shuffle) and a
  plain-icon transport (volume, previous, play/pause, next, equalizer).
  `screens/84-player-cover.png`.
- Overflow `⋯` contains `Cast to device` (plus Screencast, fullscreen art, lyrics, sleep timer,
  queue, seek, notes, pause/load-next, A-B, sound, go-to, tag editor, web search…).
  `screens/118-more-852.png`. Note: the action-row touch target sits ~11 px below the drawn glyph
  center on this build (taps at y=852 work; y=841 may not). Not a functional failure after using
  the target bounds.
- Repeat tap opens the sheet with both radio groups and the three queue-transition switches:
  `screens/98-repeat-sheet-scrolled.png`, `113/119-repeat-sheet*.png`.
- `Stop after this song` persisted (`repeat_song_end=stop_after_this_song`), paused at the end of
  the 20 s track (`state=PAUSED`, position 20046 ms) and reverted to `play_next_song`; queue-end
  stayed `jump_to_next_queue`. `screens/121-stop-after-end.png`, prefs output.
- Long-press on the Aurora repeat action cycles only the song-end mode
  (`stop_after_this_song → repeat_song`) while `repeat_queue_end` stayed `jump_to_next_queue`.
  `screens/124-repeat-longpress2.png`, prefs output.
- External next/previous with `repeat_song` active: MEDIA_NEXT moved active item 8 → 9
  (`Long Test Chapter`, position 0); MEDIA_PREVIOUS moved 9 → 8 (`Gamma Two`, position 0).
  Normal next/previous behavior preserved; dumpsys media_session output.

## Repeat boundary — mixed PASS, one unisolated branch

- Single saved queue, queue-end `Jump to next queue`, song-end `Play next song`,
  **jump-to-first ON**: at the end the queue restarted in place from 0 and stayed PLAYING
  (samples 11.9 s → 14.9 s → **0** → 2.9 s → 5.9 s). `screens/146-single-wrap-on.png`.
- Same single queue with **jump-to-first OFF**: at the end the media session went STOPPED at
  18052 ms and did not restart. `screens/159-jump-first-off-end.png`.
- Multi-queue automatic jump: with two 18 s album queues, the active queue and metadata
  switched Q5 Album 03 → Q5 Album 02 → Q5 Album 03 with playback continuing; selector order
  was respected and the active-queue id followed. `screens/137-after-jump2.png`,
  `screens/138-jump-next.png`, media-session dumps.
- **Automatic non-zero next-queue resume — PASS (final isolated case).** Fixture (app
  force-stopped, DB/prefs seeded as a test fixture): `Long Album` (media id 138, the 12-minute
  Long Test Chapter) with `resume_position_ms=20000`, created first; `Q5 Album 01` (media id
  375, 18 s), created second and active. Repeat prefs: song-end `play_next_song`, queue-end
  `jump_to_next_queue`, jump-to-first `true`, resume `true`. After Q5 Album 01 ended, the
  active queue switched to `Long Album`, metadata became `Long Test Chapter`, state PLAYING,
  position **32044 ms**, and the outgoing Q5 Album 01 resume reset to 0. The 720 s target
  could not finish before observation.
- Resume was also observed on a manual queue-selector switch earlier: switching back to
  Q5 Album 02 landed at `position=5374 ms` (its stored resume).
- During the first wrap test the app paused at 8.5 s when the system music stream was muted;
  the cause was the app default `pause_on_zero_volume=true`. Under the director's silent-test
  allowance, `pause_on_zero_volume` and `prevent_playback_when_muted` were both set false
  (UI-verified, screenshot 156) while STREAM_MUSIC stayed volume 0 / `Muted: true`; playback
  then reached PLAYING normally and no system volume was raised.

## Notification lifecycle (System style) — lifecycle PASS, **native buttons/repeat FAIL**

- Notification style set to `system` (`screens/167-system-selected.png`); there are **no**
  saved notification button-layout override keys in preferences (`notification_style=system`,
  no `notification_*buttons*`), so the untouched `SYSTEM_DEFAULT` applies.
- While the app content is visible and music is PLAYING, `dumpsys notification` contains no
  record for `com.ssilencce.debug` (`168-inapp-no-notif.png`).
- After Home with music playing, the native System media card appears
  (`169-home-notif.png`, `170-shade.png`; notification record id 1, channel
  `playing_notification`, category transport, `MediaStyle`, actions=3 in the one-song queue
  and actions=5 in the 46-song queue).
- **Native card button failure (multi-song All songs queue, 46 items, no layout overrides):**
  the actual Android 16 media card renders previous, seek, next, repeat, shuffle and
  play/pause plus the output chip. It does **not** render the documented default favorite /
  previous / play-pause / next / close, and there is no close button.
  `screens/176-shade-swipe.png`, `175-shade-multi.xml`. The NotificationRecord does contain
  5 actions, but SystemUI renders the session's custom layout instead. This is a concrete
  FAIL of the “System style buttons” item.
- **Native Repeat action failure:** tapping the actual native media-card repeat glyph in the
  shade (not the notification body, not an inferred PendingIntent) changed
  `repeat_song_end` from `play_next_song` to `repeat_song` (queue-end unchanged) and left the
  top activity on the launcher; the Repeat options sheet did not open.
  `screens/177-native-repeat2.png`, prefs before/after, `topResumedActivity=NexusLauncher`.
  This confirms SystemUI is following the MediaSession `CYCLE_REPEAT` custom action rather
  than the provider's direct activity PendingIntent. Fixer action needed.
- Paused card then recents swipe: pause on the native card left the notification record in
  place; swiping the app task from recents removed the notification and the media session
  (`Media button session is null`), and the service was gone. `screens/178-paused-notif.png`,
  `179-recents.xml`, `181-after-swipe2.png`.
- Classic provider: its fixed layout has no repeat action and the notification-button layout
  preference is disabled for Classic, so a “Classic repeat custom action configured and
  visible” case does not exist on this build. Recorded N/A, to be distinguished from the
  System failure above.

## Final integrated APK (nav-more-popup + swipe-fix)

| Item | Value |
| --- | --- |
| File | `app/build/outputs/apk/github/debug/ssilencce-1.4.0-beta.3.debug-github-x86_64.apk` |
| File SHA-256 | `2395AD88744DB6AF2D3FE7F33C9D5D4410FDEBD8DA867B06C11BC866CE02CBC1` |
| Installed base.apk SHA-256 | `2395ad88744db6af2d3fe7f33c9d5d4410fdebd8da867b06c11bc866ce02cbc1` |
| Install | `adb install -r` in place 2026-11-28 19:09, app data preserved |
| Note | `.orchestra/QA_BUILD.md` still names the previous `2B7F…` hash/tree; the director confirmed the 19:04 APK and green gate. APK timestamp 19:04:43. |

- **Playlists header — PASS on the final APK**; `Your playlists` is still rendered above
  `New playlist`. `screens/225-playlists.png`.
- **Swipe empty-slot fix — PASS on the final APK.** Right-swipe removed Alpha Two from the
  Q5 Sync queue (1/2), snackbar `Removed Alpha Two from the queue.`; the list compacted
  immediately with **no empty slot and no red background glyph**.
  `screens/235-swipe-fixed.png`. The earlier 2B7F gap is fixed.
- **More item — PASS for structure/close behavior; FAIL for close target alignment.**
  - Bottom bar on 2395 has Home, Queue, Player, Folders, Albums, More
    (`screens/188-new-nav.png`); no need to re-evaluate the superseded five-item layout.
  - Tapping More opens the secondary row (Search, Artists, Playlists, Show lyrics, Browse
    library, Settings) **and** the small popup (Equalizer, Sleep timer, Scan, Settings,
    Help and info, red Close app). The mini player slides up above the row.
    `screens/189-more-open.png`, `198-more-again.png`.
  - More again, scrim tap, back and choosing Settings all close both layers and either stay
    or navigate to the chosen destination (`190/191/192/193-more-*`).
  - Left-edge slow/hold swipe still opens the library drawer.
    `screens/194-edge-drawer-navbuild.png`.
  - **Close app — PASS (earlier hit-offset note retracted).** Fresh row bounds from the
    More popup: Help and info row `[223,830][519,898]` (text 830–862), Close app row
    `[223,898][519,966]` (text 916–948). Tapping y=848 is inside the **Help** row and
    correctly opened About (`screens/203-close-tap-settled.png`); tapping y=925 is the
    **Close** row centre and correctly executed Close app: playback stopped, media button
    session became null, notification removed, task closed to the launcher
    (`screens/201-close-app-925.png`). The earlier “hit target offset” finding was a
    coordinate-reading error and is withdrawn.
- **Queue limit — PASS.** Starting playback from 18 further Q5 albums while 3 queues existed
  left exactly 20 saved queues; the oldest inactive `Q5 Album 03` was evicted. The last
  creation showed `Max. queues limit (=20) is reached. Oldest queue deleted.`
  `screens/183-after-21st.png`, DB query lists 20 queues.

## Playlist queue live update — PASS

- Created user playlist `Q5 Sync` (Playlists > Your playlists > New playlist) and staged two
  songs (Alpha One, Alpha Two) through the song menu > Add to playlist > Q5 Sync > Add.
- Playing the playlist created/activated the `Q5 Sync` queue with 2 items (`334,335`) and
  media metadata Alpha One, `state=PLAYING`.
- Adding a third song (Beta One) from the Songs list through the same menu updated the
  playlist and the live queue: DB `Q5 Sync` became `334,335,336` (3 items) while playback
  continued at Alpha One position 11124 ms (no interruption), and `SongEntity` held the
  three staged rows. `screens/225-playlists.png`, DB query output.
- **Playlist removal / currently-playing protection — PASS.** With `Q5 Sync` active and
  Alpha One (334, item 0) paused at position 1150 ms, removing Alpha One through
  `More > Remove from playlist > Remove` reduced the playlist from 3 to 2 songs but the
  Q5 Sync queue stayed at 3 items and the media session stayed on Alpha One
  (`screens/264-removed-playing.png`, DB output). Removing the non-playing Beta One (336)
  reduced the playlist to 1 song and the queue to 2 items; Alpha One stayed present and
  playback did not move (`screens/265-removed-nonplaying.png`, DB output).

## Final requested-check matrix

| Check | Result | Evidence |
| --- | --- | --- |
| Home 2x2 tiles + circular artists | PASS | `01-home.png`, `222-app.png` |
| Navbar More item / secondary row / popup | PASS (except Close-app hit target below) | `189-more-open.png` |
| More dismiss: scrim / More / back / item | PASS | `190`–`193` |
| More Close app stops playback, removes notification, closes task | PASS (earlier hit-offset note retracted; row bounds confirmed) | `201-close-app-925.png`, `203-close-tap-settled.png` |
| Left-edge drawer (slow/hold, gesture nav) | PASS | `194-edge-drawer-navbuild.png`, `30-edge-dragdrop.png` |
| Playlists header (six shortcuts + Your playlists + New playlist) | PASS | `225-playlists.png`, `45-playlists-newapk.png` |
| Folders tree + breadcrumb | PASS | `22-folders-qa.png`, `19`–`23` |
| Queue: no handle, long-press drag, release, block drag | PASS | `60`, `100`, `102`, `107` |
| Queue X confirm / only-queue stop | PASS | `79`–`82` |
| Queue locate pill / Queue-tab re-tap | PASS | `74`, `76` |
| Queue swipe removed-row slot | PASS on 2395 (was FAIL on 2B7F) | `235-swipe-fixed.png` |
| New queue when playing from album | PASS | `55`, `56`; DB source map |
| 21st queue evicts + toast | PASS | `183-after-21st.png` |
| Playlist add updates its queue | PASS | DB `334,335 → 334,335,336`, `225` |
| Playlist remove: playing item protected / non-playing removed | PASS | `264-removed-playing.png`, `265-removed-nonplaying.png`, DB counts 3→3→2 |
| Now playing: no top bar, cover tap lyrics, action row, ⋯ cast | PASS | `84`, `85`, `118` |
| Repeat sheet opened from player | PASS | `98-repeat-sheet-scrolled.png` |
| Stop after this song one-shot + return to Play next | PASS | `121-stop-after-end.png`, prefs |
| Long-press repeat cycles only song-end | PASS | `124-repeat-longpress2.png`, prefs |
| External next/previous unchanged | PASS | media-session active ids 8→9→8 |
| Queue-end jump multi-queue | PASS, including automatic non-zero resume (Long Album at 32044 ms) | media-session dump; DB resume 20000→20385 |
| Single-queue boundary: wrap on restart / off stop | PASS | `146`, `159` |
| Notification absent in app / present after Home / gone paused+swiped | PASS | `168`, `170`, `178`, `181` |
| System native buttons = favorite/previous/play-pause/next/close | **FAIL** on 2B7F and 2395; card renders prev/progress/next/repeat/shuffle/play | `176-shade-swipe.png`, `237-final-shade.png` |
| Native System repeat action opens Repeat options | **FAIL**; it cycles repeat state, no dialog | `238-final-native-repeat.png`, prefs before/after |
| Classic repeat custom action | N/A (fixed layout has no repeat; layout preference disabled) | code + Classic summary |
| Aurora appearance used | PASS | `aurora_appearance=true`; all screenshots Aurora |

## Audio-safety record

- **Scope:** this claim covers the period after the director's no-sound instruction. Earlier
  playback in this session was not volume-verified and is not claimed to have been silent.
- From that instruction onward, `cmd audio set-volume 3 0` and `cmd audio adj-mute 3` were
  applied after every install/relaunch; `dumpsys audio` reported `STREAM_MUSIC` volume 0 and
  `Muted: true`. No system volume or audio UI was ever raised.
- To allow state-based playback while silent, `pause_on_zero_volume` and
  `prevent_playback_when_muted` were temporarily set false through the app's Playback
  settings during the silent period; no other preference was changed for this purpose.
