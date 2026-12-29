# DOCS_DELTA — lyrics-sync (run 8)

Apply with docs-sync. No other doc lines change. No ADR is requested (the offset reuses the
existing `SyncedLyrics.offset` contract and the LRC tag, not a new architectural decision).

## docs/FEATURES.md — section 3 (Lyrics)

REPLACE the current **Manual lyric synchronization** bullet with:

- **Manual lyric synchronization** - The lyrics editor has Edit and Sync modes. Sync mode lists the plain lyric lines, plays the current song, and assigns timestamps line by line: a large **Tap** button stamps the target line at the current position minus the configurable tap reaction compensation (Settings > Lyrics > Advanced, 0-500 ms, default 150 ms), with Undo last tap, Back 5 s, 0.5x/0.75x/1x playback speed while syncing (the previous speed is restored on leaving the mode) and automatic scrolling to the next unstamped line. Increasing timestamps are enforced. A global **offset** can be nudged by 50 ms (buttons repeat while held) or typed as a number and previews live against the current position; it is persisted as the standard LRC `[offset:]` tag so every lyrics view applies it. Each line menu shifts that line and all following lines by ±100/±500 ms. Stamped lines can be saved as embedded synced lyrics (existing metadata writer) or exported as an `.lrc` file next to the audio file (direct write when possible, SAF `CreateDocument` otherwise; a SAF export becomes the song's chosen lyrics file); leaving Sync or pressing Discard throws the stamps away. TTML sources are not offered as stampable plain text.

REPLACE the current **Lyrics editor** bullet with:

- **Lyrics editor** - Edit text with preview across Embedded/Downloaded/File sources, instrumental detection, online search, save to lyrics/LRC files, and an Edit/Sync mode switch for manual lyric timing (Tap with reaction compensation, Undo, Back 5 s, 0.5x/0.75x/1x sync speed, global LRC offset with live preview, shift-from-line, embedded or `.lrc` output).

REPLACE the current **Advanced** bullet at the end of section 3 with:

- **Advanced** — Ignore blank lines, preferred file format (TTML/LRC), force UTF-8, resume-on-seek, line-crossfade settings, and tap reaction compensation for tap-sync (0–500 ms, default 150 ms).

## docs/CODE_MAP.md

REPLACE the `data/local/lyrics/lrc/LrcTools.kt` entry with:

- `data/local/lyrics/lrc/LrcTools.kt` - LRC timestamp helpers.
  - **Purpose:** Convert plain lines to/from `[mm:ss.xx]` LRC text and carry the global `[offset:]` tag.
  - **Responsibilities:** Format/parse 1-3 fraction digits, strip existing timestamps, skip metadata/TTML markup, read the standard `[offset:]` attribute, serialize stamped lines in order with the offset tag prepended when non-zero.
  - **Inputs:** Lyric text, stamped lines, playback millis, offset millis.
  - **Outputs:** LRC string or stamped-line list, parsed offset.
  - **Dependencies:** `java.util.Locale`.
  - **Consumed by:** `LyricsSyncEditor`, `LyricsEditorScreen`.
  - **Related files:** `LrcLyricsParser.kt`.
  - **Notes:** Sorting on write keeps third-party players compatible; a zero offset omits the tag so resetting it removes a previously saved tag.

REPLACE the `ui/screen/lyrics/LyricsSyncEditor.kt` entry with:

- `ui/screen/lyrics/LyricsSyncEditor.kt` - Manual LRC sync surface.
  - **Purpose:** Stamp plain lines against playback, correct global and per-line timing, and export the result.
  - **Responsibilities:** Play/pause/position, monotonic Tap with reaction compensation and tap undo, Back 5 s, 0.5x/0.75x/1x sync speed selector, live current-line preview, ±50 ms global offset with hold-repeat buttons and a numeric field (shown as effective timestamps), shift-this-line-and-following menu (±100/±500 ms), auto-scroll to the next unstamped line, embedded/LRC save, Bundle-saveable state and Discard.
  - **Inputs:** `LyricsSyncState`, position/play/speed state, tap reaction millis, callbacks.
  - **Outputs:** Stamped LRC (with `[offset:]`) through embedded/file save.
  - **Dependencies:** `LrcTools`, Compose, `Saver`, `ButtonGroup`, `OverflowMenu`.
  - **Consumed by:** `LyricsEditorScreen`.
  - **Related files:** `LrcTools.kt`, `LyricsEditorScreen.kt`.
  - **Notes:** Disabled when the song is not current; TTML yields no stampable lines. A group shift clears the tap undo stack so an old undo cannot desynchronize the shifted block.

REPLACE the `ui/screen/lyrics/LyricsEditorScreen.kt` entry with:

- `ui/screen/lyrics/LyricsEditorScreen.kt` - Compose lyrics editor: text editing with preview, instrumental detection, online search, saving lyrics/LRC files, Edit/Sync mode and stamped LRC export.
  - **Purpose:** Edit lyrics across Embedded/Downloaded/File sources.
  - **Responsibilities:** TextFieldState per source, MediaStore write permission requests, download/search dialogs, save via viewModel, clipboard/select-all/undo, landscape layouts, tap reaction preference hand-off, and applying/restoring the transient Sync-mode playback speed (never persisted).
  - **Inputs:** Song, LyricsViewModel, PlayerViewModel, onBackClick.
  - **Outputs:** LyricsEditorResult events; lyrics saved through LyricsRepository.
  - **Dependencies:** LyricsViewModel, PlayerViewModel, Preferences, LyricsSource, LyricsMode, NetworkFeature, MediaStore.createWriteRequest, TopAppBarMenu.
  - **Consumed by:** LyricsEditorFragment.
  - **Related files:** LyricsEditorFragment.kt, LyricsViewModel.kt, LyricsSyncEditor.kt, LyricsResult helpers.
  - **Notes:** File source is read-only; SnapshotMapSaver persists edits across config changes. Aurora uses shell-owned navigation clearance and explanatory disabled manual-sync/QR actions. Leaving Sync (mode switch, source change, back) restores the pre-sync speed.

APPEND to the `ui/screen/player/PlayerViewModel.kt` Responsibilities sentence:

`setTransientPlaybackSpeed(speed)` applies a non-persisted speed (preserving the current pitch) to the active MediaController for the lyrics sync editor; it never writes `song_playback_params`.

APPEND to the `util/Preferences.kt` Responsibilities sentence:

`lyricsTapReactionMs` (key `lyrics_tap_reaction_ms`, default 150, clamped 0-500 by the settings slider) exposes the tap-sync reaction compensation.

## docs/MISSING_FEATURES.md

No change: no lyrics-sync gap was listed.

## Decisions

- The global offset reuses the existing `SyncedLyrics.offset` contract (`display position = playback position + offset`; positive values show lyrics earlier, matching the LRC convention) and is persisted as `[offset:<ms>]`, so all existing lyrics views apply it without renderer changes.
- Sync line timestamps are displayed as their effective values (`raw - offset`) and taps add the offset back to the stored raw timestamp, so the editor preview, the stamping result and playback agree at any offset.
- The sync speed is applied through the controller as a transient tempo, not through `SET_SONG_PLAYBACK_PARAMS`, so nothing is written to Room and the previous speed is restored on exit.
- The two old per-line ±100 ms buttons were replaced by the line menu; their English keys (`lyrics_sync_adjust_earlier`/`later`) stay in `values/strings.xml` and remain translated elsewhere to avoid ExtraTranslation errors.
- No Room schema change, no new dependency, no non-English strings edits.
