# RUN6 emulator-qa current report

Updated: 2026-11-29 18:50 local. AVD ssilencce-mcp / emulator-5554, 540x1200 @ density 210 (1 dp = 1.3125 px), Aurora ON. NO SOUND: STREAM_MUSIC `Muted: true`, `streamVolume:0`, speaker current 0 (dumpsys audio); mute re-applied after install and relaunch and before playback.

## ACTUAL installed build (current)
- `.orchestra/qa-builds/run6-green-2-x86_64.apk`
- Expected (QA_BUILD.md): `57C7B8D00CE0DB4133A5164249EB5FB31907657EC152BDF9D206AB0470F5F4CB`
- Installed path `/data/app/~~aGzmM4UZGSO-hVuyudcH7A==/com.ssilencce.debug-MOIHUHzDla9DWKAdvoLWPA==/base.apk`
- Device `sha256sum` of installed base.apk: **57c7b8d00ce0db4133a5164249eb5fb31907657ec152bdf9d206ab0470f5f4cb — MATCH**.
- Package com.ssilencce.debug 1.4.0-beta.3.debug (1400103), install -r preserved data.
- build1 (`8E294F…8128`) independent results remain in the earlier report; no broad repeat.

## Fixed-area retests on build2 (all fresh UI bounds)
- **F-1 FIXED**: Albums top-level list `quick_search_bar [0,999][540,1062]` (48 dp), `auroraNavigation [0,1074][540,1200]`, `mini_player_container [16,905][524,981]` → 12 px (8 dp) pill-to-nav gap and 18 px mini gap; taps at y=1000 and y=1005 both focus the field (`mInputShown=true`). More expanded: search 915..978, mini 821..897, nav 989, FAB 623..697 — the block moves 84/85 px together and the 8 dp placement is maintained. 4 rapid More taps settle exactly at collapsed bounds; 5th expands. Queue/detail pills already correct.
- **F-2 FIXED**: Aurora navigation editor opens without crash. Top bar group order Home, Queue, Player, Folders, Albums, More; More menu group Search, Artists, Playlists, Show lyrics, Settings — no Library action. Aurora library drawer editor shows Library (Songs, Albums, Artists, Album artists, Folders, Playlists, Genres, Years, Composers, Queue, Home), Discover (Search, Most played, Recently added), Sound & system (Equalizer, Show lyrics, Settings) — no Library action. Legacy navigation tabs editor opens (Home, Songs, Albums, Artists, Playlists, Genres, Years, Folders, Album artists, Composers). Custom order: moved Home down in the ribbon (saved `queue,home,player,folders,albums,more`), verified ribbon reorder, moved it back (`home,queue,player,folders,albums,more`); moved Albums above Songs in the drawer (saved pref), drawer showed Albums then Songs. All persisted through Done/reopen; prefs will be restored to defaults at cleanup.
- **F-3 FIXED**: a vertical drag on the mini player (300,940→300,300) expands the player; a drag starting in the search pill or the blank band below it (270,1030/1068→500) does not expand, and taps on the pill focus the field. No overlay z-order blockage observed; collapsed sheet does not steal search taps.

## STILL-FAILING fixed area (new, reported)
- **F-4 (N2) left-edge drawer swipe**: starting at x=4 or x=20 on a library screen (Albums) triggers the system back gesture (navigates to Home) instead of opening the drawer; starting at x=40 is outside the app's edge slop and selected the album row instead. The Home hamburger opens the same drawer correctly. See `.orchestra/QA_FAILURES.md` F-4.

## Independent case status on build2
- N2 More no-Library + old `library` token ignored (build1 injection result preserved); Home hamburger works; edge drawer FAILS (F-4).
- N3 default/custom drawer order, no subtitle, unboxed mark, Composers dedupe verified on build1 and build2 default; editor custom order PASS build2.
- Q1/Q3/Q4 build1 PASS/partial preserved; Q2 fast short fling on build2 removed the row with a <40 % 150 px/60 ms swipe and Undo snackbar appeared (undo not re-verified this time; earlier build1 undo restored index). Handle drag with sideways motion reordered 2-row queue, count stayed 2, no removal/snackbar and no handle/swipe conflict.
- P1/P2 build1 all-12 icon montage and presets PASS; build2 sampled Peek and Expressive repeat entry points — both open the same Basic/Advanced modal; button position 418,881 in both. Exact runtime coverage: Aurora (12 states), Peek, Expressive; other saved styles share the wiring but were not re-run.
- L1-L4: retained lyrics editor used to save plain lyrics into the QA Lyrics Plain fixture (Save confirmed; second Save said “There are no changes to save.”). Embedded media tags written by ffmpeg were NOT read by the app (editor Embedded tab empty, overlay “No lyrics found”); editor-saved text is the intended fixture path. Next: verify plain overlay render and source/tools/fullscreen controls from a clean player.
- F1-F4 folders, F2/F3/F4 covers, H1 header float: not yet run on build2.

## Current fixture/state notes
- QA Lyrics Synced/Plain MP3 fixtures (ids 433/434) remain under `/sdcard/Music/QA/Lyrics/`; remove at cleanup.
- Queue currently sparse/modified from swipe tests; DB snapshot backup exists locally; restore DB/prefs and remove fixtures at cleanup.
- App now uses style Expressive and editor-saved plain lyrics on QA Lyrics Plain; custom drawer order Albums-first saved (will restore).
