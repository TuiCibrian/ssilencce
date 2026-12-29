# RUN6 emulator-qa results

Final for build2 (full gate green). AVD ssilencce-mcp / emulator-5554, 540x1200 @210 dpi, Aurora ON.
NO SOUND: STREAM_MUSIC speaker volume 0, muted true, verified via `dumpsys audio`; mute re-applied after every install/launch and before playback. PC audio untouched.

## Installed build under test (actual)
- APK: `.orchestra/qa-builds/run6-green-2-x86_64.apk`
- Expected SHA256 (QA_BUILD.md): `57C7B8D00CE0DB4133A5164249EB5FB31907657EC152BDF9D206AB0470F5F4CB`
- Installed base.apk path: `/data/app/~~aGzmM4UZGSO-hVuyudcH7A==/com.ssilencce.debug-MOIHUHzDla9DWKAdvoLWPA==/base.apk`
- Device sha256sum: `57c7b8d00ce0db4133a5164249eb5fb31907657ec152bdf9d206ab0470f5f4cb` — **MATCH**
- Package 1.4.0-beta.3.debug (1400103); `install -r` preserved data. build1 results preserved for hash `8E294F…8128`.

## Case matrix (build2)
| Case | Status | Concrete observation |
|---|---|---|
| N1 | PASS | More row expands/collapses with one 260 ms block: collapsed search 999..1062, mini 905..981, nav 1074; expanded search 915..978, mini 821..897, nav 989 (84/85 px). 4 rapid taps settle exactly at collapsed bounds; drawer opens/slides with fading scrim via hamburger; ribbon selection indicator animates. Exact frame timing not instrumented (source spec 260 ms FastOutSlowIn). |
| N2 | **FAIL (F-4)** | More row has no Library action; old saved `library` token ignored; Home hamburger opens drawer. Left-edge swipe on Albums triggers system back (Home) at x=4/20; x=40 selects a row instead of opening drawer. |
| N3 | PASS | Default drawer: Library Songs→…→Home last, Discover, Sound & system; no subtitle; app mark drawn directly (unboxed); duplicate unavailable Composers absent. Editor custom ribbon order persisted (`queue,home,…`) and restored; drawer custom order (Albums before Songs) persisted. One unavailable Custom tags row remains at bottom. |
| N4 | **FAIL (F-6)** | List/queue/detail normal placement fixed (999..1062, 8 dp). Empty queue: top-level list correct (999..1062) and no mini; detail screen `quick_search_bar [0,1080][540,1143]` overlaps nav 1074..1200 and blocks nav taps. Field taps focus; blank/search drags do not expand; mini drag expands (F-3 fixed). |
| Q1 | PASS | 36 dp Reorder handles; long-press enters selection (1 selected, “Select at least 2 songs to move”); block drag from handle moved two selected rows; body drag scrolled without reorder; no lyrics glyph; TalkBack “Reorder”. |
| Q2 | PASS | Both swipe directions remove with error strip/icon on revealed side; small slow swipe snaps back; vertical scroll no removal; fast 150 px/60 ms fling below 40 % removes (velocity); consecutive removals immediately allowed (per-row gate); snackbar + Undo above mini; Undo restored original index; locked/searching/selection block swipes; sideways motion during handle drag reorders with count unchanged and no removal. Simultaneous second-row swipe during an active drag not possible with single-pointer automation (coverage limit). |
| Q3 | PASS | Queue search is the standard pill (“Search in queue”), no full-width strip/divider, ~8 dp above nav, list padding clears search/mini, snackbar and Locate above mini. |
| Q4 | PASS | Shared 48 dp/24 dp pill verified on list (999..1062), queue, detail, and XML main Search (`search_view` 48 dp, no strip); clear only with text. Ghost search field reached with ghost mode enabled through its prefs/folder route (`q4_ghost_active.png`): standard pill at the top bar, muted placeholder, same geometry; the configured test folder had no hidden songs, so only the empty state was shown. |
| P1 | PASS | All 12 combined states captured from the Aurora player as a 4×3 montage, clearly distinguishable main glyph + queue badge; long-press cycles song-end. Sampled Peek and Expressive entry points. Notification icons unchanged/out of scope per brief. |
| P2 | PASS | Repeat modal Basic presets map exactly (Repeat off=PlayNext+Stop; Play through queues=PlayNext+Jump; Repeat queue=PlayNext+RepeatQueue; Repeat song=RepeatSong keeps queue end); Advanced 4 song-end + 3 queue-end axes and three switches; selections apply immediately; long-press cycles without opening modal. |
| L1 | PASS | Inline plain lyrics render directly on the cover-tinted player (no rectangle), muted lines; synced LRC fixture shows 4 lines with active line bold/white, comfortable spacing, soft edges, controls overlay. Saved via retained editor; ffmpeg-embedded USLT was not read by the app. |
| L2 | PASS | Glass circular overflow/expand/close buttons exposed as 63×63 px (48 dp) nodes with content-desc “More”, “Collapse lyrics”, “Hide lyrics”; text not obscured. Verified with paused playback a11y dump. |
| L3 | **FAIL (F-5)** | Expand makes lyrics fullscreen, cover/chrome hidden, progress + transport reachable; collapse button returns. System back from fullscreen returns to the album detail (player panel closed) instead of the normal player. |
| L4 | PASS | Inline overflow menu opens (Lyrics editor, Lyrics source, Select lyrics); source dialog (Automatic/Embedded/Downloaded/Choose LRC/TTML) works; select-lines bar with select-all/copy/share; lyrics editor route retained. Manual LRC sync opens (“Synchronize lyrics”, Play/Stamp, line counter, Save synced lyrics) and the editor keeps the “Search lyrics” action; Aurora More “Show lyrics” opens inline fullscreen, no standalone destination. |
| F1 | PASS | With one chosen root (/Music/QA) Folders opens directly at QA and back exits the tab; with two roots top level lists QA and Q5; inside path QA/Album Alpha restored after relaunch; outside last path falls back to chosen roots; no roots falls back to prior Music folder list. |
| F2 | PASS | Folder rows show only names (no “N folders · M songs”); folder detail has no count/duration header; song rows keep normal duration/artist data. |
| F3 | PASS | Real multi-album mosaic exercised with two reversible distinct-art albums (red/blue embedded covers, “Mosaic QA” playlist): list tile shows a crisp rotated red/blue grid at its pixel size; detail header shows the same mosaic at full size; back/reopen twice retained sharpness and correct tile colors. Custom Favorites cover also rendered at view size; memory bounded by requested size per implementation. Fixtures retained for the next-build handoff, then removed. |
| F4 | PASS | Favorites default dark-rose heart cover; “Use album cover” replaced it (Alpha Album cover) and “Remove cover” restored the heart after refresh; custom image stored in `files/custom_playlist_images`, removed on clear. List tile refresh after edit is delayed until navigation/restart (minor). |
| H1 | PASS | Scrolled Home, Albums, album detail, artist detail, playlist detail, Top Tracks and Recently added generic detail, and Search show only floating glass icon circles, no black/lifted/scrim bar; status area is a soft gradient; system animation scales 0 (reduced motion) kept the pill-only header. Screenshots include `b2_h1_top_tracks_scrolled.png`, `b2_h1_recently_added_scrolled.png`, `h1_artist_detail_scrolled.png`. |

## Known failures to retest on next gated APK
- F-4 (N2): left-edge drawer swipe vs system back.
- F-5 (L3): system back from fullscreen lyrics exits player.
- F-6 (N4): empty-queue detail search pill overlaps nav; additionally, detail-host pills drift down 84 px per open (playlist detail 1019..1082 → 1103..1166; artist detail 1041..1104 with mini present). Likely same QuickSearchHost root cause.
All three are in `.orchestra/QA_FAILURES.md` with exact steps and captures; source owners assigned.

## Fixture/data state (handoff for next gated APK)
- Earlier lyrics fixtures under `/sdcard/Music/QA/Lyrics/` were removed and MediaStore rescanned; DB/prefs/playback state were restored from the pre-test backup (46 songs, original playlists/queues). Those passed observations remain valid for hash 57C7B8D.
- **Retained for the next-build retest (do not remove yet):** `Mosaic QA` playlist (DB id 3) with “Red One”/“Blue One”, and their files under `/sdcard/Music/QA/MosaicRed/` and `/sdcard/Music/QA/MosaicBlue/` (distinct red/blue embedded covers). Library currently 48 songs. Remove these only after the F-4/F-5/F-6 retest.
- Ghost prefs were removed after the Q4 observation (ghost mode off, no ghost folders); the normal library is visible again.
- Playback paused; STREAM_MUSIC volume 0/muted; no PC audio changes.
