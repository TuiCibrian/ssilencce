# Run 9 QA Plan — docs-sync9

> **SUPERSEDED IN PART — DIRECTOR/USER DECISION A (2026-12-04).** This 26-chunk exhaustive plan is
> now history. Only **chunk-01 (PASS)** and the **in-flight chunk-02** result are retained; let
> `qa9-c02` finish without touching its evidence. Old chunks **03-26 are NOT to be run**. The
> authoritative remaining QA is `RISK_QA_PLAN.md` and `risk-qa/chunk-01.md` …
> `risk-qa/chunk-05.md` (five fresh-session risk chunks, at most five focused cases each). The
> original chunk files stay as history; runtime evidence and `QA_STATE.md` are not rewritten.
> The "Plan only / QA is not started" paragraph below describes the original pre-QA state; QA did
> start with chunk-01/02. Do not dispatch new work from the old chunk index.

Plan only. QA is **not started** by this worker: no emulator, device, APK or screenshot was used.
Future QA runs one chunk per **fresh opencode session**, in order, against the integrated run-9
build. Each chunk has at most five cases/screens.

## Mandatory environment rules (every chunk)

- Target **only** the `ssilencce-mcp` AVD. Never start or touch any other AVD.
- Start/stop the emulator **only** through the isolated run-9 launcher
  `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1`
  (invocation only; the script is never edited). This integrated copy is the run-9 QA launcher
  and it enforces **`-no-audio`** with the **default GPU** (no `-no-window`, no swiftshader, no
  angle). The main repo remains untouched: never run or edit its `scripts\mcp-emulator.ps1`.
  If a launch does not use `-no-audio` with the default GPU, stop and report instead of
  changing either copy.
- **NO SOUND.** Before playback and after **every** app/emulator relaunch or reboot run, on the
  target serial only:
  - `adb -s <serial> shell cmd audio set-volume 3 0`
  - `adb -s <serial> shell cmd audio adj-mute 3`
  Verify playback through `dumpsys media_session`/UI state, never by listening.
- **Never change PC audio** (do not mute/unmute/raise the host, no host volume scripts).
- Never add test configurations. Temporary QA probes (scripts, fixtures, dumps) belong only in
  the runtime evidence folder, never in `app/` or Gradle.
- Old `_integration8` QA templates/backups may be **read only**; do not edit or overwrite them.
- One chunk at a time. A finding goes to a fixer, then a re-gate, then a retest of the failed
  item only. Do not start the next chunk while a finding is open.
- Visual judgement of dots, profile circles, badges, lyrics-sheet look, blur, accent tint,
  dialog/sheet look and icon glyphs is **not** emulator QA. Those go to
  `USER_CHECKS_ON_POCO.md`.

## Evidence

All future evidence goes only under:

`C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\runtime\verify\results\run9\`

Use one folder per chunk (`chunk-01/` … `chunk-26/`). Each folder records:
`notes.md` (build/commit, AVD serial, timestamps, case table PASS/FAIL, finding link),
screenshots/logs/dumps used as proof, and the mute commands run after each relaunch. PNG stays
out of patches.

## Chunk index

| Chunk | Cases | Scope |
|---|---|---|
| 01 | 4 | 10-minute smoke, feedback/Undo, empty/loading, accessible controls |
| 02 | 4 | Home, Songs, Albums list, Most played detail list |
| 03 | 5 | Album detail, Artists, Artist detail, Album artists, Composers |
| 04 | 4 | Genres, Genre detail, Years, Year detail |
| 05 | 4 | Playlists, Playlist detail, create/edit/delete playlist |
| 06 | 5 | Folders, subfolder levels, folder modes, folder play-all |
| 07 | 5 | Global search + Back origins Songs/Albums/Folders subfolder/Settings |
| 08 | 4 | Four IME search entries (top-bar, bottom pill, detail quick, queue) |
| 09 | 5 | Ghost, Settings, Add-to-playlist, MusicBrainz and Lyrics search |
| 10 | 5 | Queue, Queues manager, browse without switching, song-tap switch |
| 11 | 5 | Queue order relaunch/next-queue, named-queue backup/restore |
| 12 | 4 | Now Playing Aurora/legacy, inline lyrics, fullscreen lyrics |
| 13 | 5 | Lyrics selection sheet, A-B, Sync, whole-song translation, manual precedence |
| 14 | 5 | Image editor, PNG/MP4/GIF dimensions/sharpness/bounded decode |
| 15 | 5 | Settings root/search, accent/customizer, clear statistics |
| 16 | 5 | Settings dialogs I: choice/input/reorder/multi-select/color |
| 17 | 5 | Settings dialogs II: backup/statistics/restore cancel/scrobble/EQ profile |
| 18 | 5 | Library dialogs I: confirm/input/info/folder chooser/multi-check |
| 19 | 5 | Library dialogs II: playlist import/conflict/cover, Not played, SAF/web |
| 20 | 5 | Player dialogs/sheets: repeat/shuffle/seek/background color/sleep timer |
| 21 | 5 | Profile, Customize profile, recap/share, Ghost search/settings |
| 22 | 5 | Setup wizard, tag editor, batch editor, MusicBrainz, tag confirmations |
| 23 | 4 | Audio cutter, Equalizer, Sound settings, ReplayGain |
| 24 | 4 | Lock screen player, mini player, widget config, song info |
| 25 | 4 | About/update, notes, screencast, widget preview fallback |
| 26 | 5 | Last tappable row of five long screens |

`USER_CHECKS_ON_POCO.md` lists the visual-only checks and is not an emulator chunk.

## Inventory → chunk coverage

**Top-level screens**

- Home → 02. Songs → 02. Albums → 02. Artists → 03. Album artists → 03. Composers → 03.
  Genres → 04. Years → 04. Playlists → 05. Folders → 06. Queue → 10. Search → 07/08.
  Settings → 15/16/17. Profile → 21. Equalizer → 23. Most played / Recently added →
  02. Ghost search → 09/21. Queue manager/browser → 10.

**Detail screens**

- Album detail → 03. Artist detail → 03. Album artist detail → 03. Composer detail → 03.
  Genre detail → 04. Year detail → 04. Playlist detail → 05. Folder detail/subfolder → 06.
  Detail lists (Most played/Recently added/Recently played/Not played/Top tracks) → 02.
  Now Playing → 12/20. Inline/fullscreen lyrics → 12/13. Lyrics editor/sync → 13.
  Translation editor → 13. Image editor → 14. Audio cutter → 23. Equalizer → 23.
  Sound settings → 23. ReplayGain → 23. Tag editor single/batch → 22. Song info → 24.
  Profile recap hub/story → 21. Customize profile/UI → 15/21. Ghost settings → 21.
  Lock screen player → 24. Mini player → 24. Widget config → 24. Setup wizard → 22.
  About/update → 25. Notes → 25. Screencast → 25.

**Search entries**

- Top-bar global Search → 07/08. Library bottom pill → 08. Detail quick search → 08.
  Queue search → 08/10. Ghost search → 09. Settings search → 15. Add-to-playlist → 09.
  MusicBrainz → 22. Lyrics search → 09/13. Home/drawer/hold-to-search entry points → 07.

**Dialog/sheet types (opened at least once)**

- Centered confirmation → 05/18. Single choice → 16. Short input → 16/18.
  Multi-select → 16/18. Info/notice → 18. Long list sheet → 18/19.
  Drag-reorder sheet → 16. Color picker sheet → 15/16. Export destination sheet → 14.
  Media picker → 19/24. Repeat modal → 20. Shuffle modal → 20. Seek input → 20.
  Sleep-timer picker → 20. Queue manager sheet → 10. Lyrics selection sheet → 13.
  Lyric card sheet → 13. Translation language sheet → 13. Background-color sheet → 20.
  Backup options/share/scheduled/statistics sheets → 17. Restore picker + cancel → 17.
  Setup folder picker → 22. Not Recently Played modal → 19. SAF dialog → 19.
  Delete songs/playlist → 05/18/19. MusicBrainz dialog → 22. Update dialog → 25.
  About/licenses sheets → 25. Scrobbling login sheet → 17. EQ profile/engine picker → 17.
  Screencast picker/fullscreen art → 25. Widget config → 24.

**Required risk cases**

- Browse a saved queue without switching; switch only on a song tap → 10.
- Queue order across relaunch and queue-end jump → 11.
- Named-queue backup/restore including a run-8 archive and restore CANCEL → 11/17.
- Whole-song translation engine-call counts, alignment, mismatch fallback, manual precedence → 13.
- Folder modes persisted across relaunch, including a special mode → 06.
- PNG/MP4 dimensions/sharpness from a ≥1000 px source; bounded decode of a ~4000 px source → 14.
- Delete playlist, clear statistics, restore-backup CANCEL → 05/15/17.
- ~10-minute smoke → 01.
- Back from search to Songs/Albums/Folders subfolder/Settings → 07.
- Four IME search entries → 08.
- Last tappable row of five long screens → 26.
- Representative feedback/Undo, empty/loading and accessible controls → 01 (plus 05/10).

## Pass/fail rules

- A case is PASS only when its expected observable state is reached without a crash/ANR and the
  evidence is saved. Screenshot-only "looks fine" is not a behavioral PASS; pair it with a text
  assertion from UI hierarchy/dumps where possible.
- A FAIL gets a stable ID (`R9-<chunk>-<n>`), steps, expected/actual, logcat excerpt and a
  screenshot. The fixer fixes it; the coordinator re-runs the compile gate; this chunk retests
  the failed item only.
- Do not silently drop a screen/type from this plan. If a screen cannot be reached, record it as
  a blocker/finding instead of marking it N/A.
