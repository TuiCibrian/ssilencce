# FIX_REPORT — fixer-sync-layout-r11

Scope: only RUN 11 emulator QA FINDING-1 (lyrics Sync editor unusable at default settings on
411x914 dp portrait, font_scale 1.0). Off-device source fix only; no emulator, adb, mock server,
provider call or runtime validation was performed or claimed.

## Root cause mapped to the default-scale failure

- In portrait, `LyricsEditorScreen` placed the song header, source selector and Edit/Sync mode
  selector as fixed siblings above `LyricsSyncEditor`, then gave the sync editor the remaining
  `weight(1f)` height. From the QA accessibility bounds those fixed siblings plus the outer
  paddings leave about 460 dp for the sync editor at font_scale 1.0 on 411x914 dp.
- `LyricsSyncEditor` was a plain `Column` whose fixed children (title/Cancel row, hints, AI
  banners/review notice, transport row, offset row with an OutlinedTextField, preview, 56 dp Tap
  row, reaction hint, speed row, divider, Save button) total about 473 dp at default scale.
  Its lyric `LazyColumn(weight(1f))` therefore measured to 0 dp (zero visible row height) and
  the trailing Save button was placed beyond the viewport and clipped below the navigation
  chrome; there was no outer scroll container, so swipes did nothing. With `font_scale=0.85`
  the same fixed children shrank just enough for Save to peek above the chrome, while the
  weighted list still had zero height.
- On compact screens, larger fonts or with the IME open, the same fixed-height arrangement
  loses even more viewport, so the failure was structural, not tied to one font scale.

## Changes

### `app/src/main/java/com/ssilencce/ui/screen/lyrics/LyricsSyncEditor.kt`

- Replaced the fixed `Column` + zero-height `LazyColumn(weight(1f))` with one bounded scroll:
  a `LazyColumn(state = listState, Modifier.weight(1f).fillMaxWidth())` inside the existing
  `Column`, so the list always receives the remaining positive viewport height.
- Moved into that `LazyColumn` (all scrollable, never clipped): optional leading editor chrome
  (`leadingContent`), the "Synchronize lyrics"/Cancel header, hints/not-current warning/AI
  running-error-Sync-with-AI states/review notice, playback time/stamped-count row, the keyed
  lyric rows (`SyncLineRow`, individually selectable/shiftable with their overflow menus), and
  the secondary Global offset + Speed options below the rows.
- Added a compact pinned footer directly above the shell chrome: current-line preview ("Now:
  …"), the primary Tap + Undo + Back-5s row, the reaction-compensation hint and the
  "Save synced lyrics" button. The footer stays reachable at any viewport height (including IME
  open), while the list takes the rest of the height.
- Kept target following but replaced unconditional `animateScrollToItem(targetIndex)` (which
  would jump to the top of the unified list and hide the leading header/controls) with minimal
  visibility scrolling: an on-screen target only scrolls if clipped (8 dp margin), an off-screen
  target scrolls to the top margin when above or is placed near the lower edge (`72.dp ×
  fontScale` reveal) when below, and the initial open at target 0 no longer jumps past the
  controls on compact viewports.
- Kept the offset text field visible above the keyboard: the field reports focus, and when
  focus + IME visibility coincide the row requests bring-into-view after the next frame.
- Preserved all state, timing, stamp/undo/shift, AI alignment, save-dialog and LRC building
  logic unchanged. Tap button uses `heightIn(min = 56.dp)` so larger fonts can grow it instead
  of clipping.

### `app/src/main/java/com/ssilencce/ui/screen/lyrics/LyricsEditorScreen.kt`

- Portrait Sync mode now renders only `LyricsSyncEditor` filling the portrait column and passes
  the song header, source selector and Edit/Sync mode selector as `leadingContent` inside the
  sync editor's scroll. Those chrome items scroll away instead of permanently consuming the
  viewport, so compact screens, larger fonts and the keyboard shrink the scroll viewport but
  never squeeze the editor to zero height.
- Portrait Edit mode is byte-for-byte the previous flow (header, source selector, mode selector,
  expanding `OutlinedTextField`, bottom bar, file notice). Landscape keeps its fixed left pane
  and passes no `leadingContent`.

## Static verification (no runtime claim)

- Formatted both touched Kotlin files with `scripts/ktlint.ps1 format`.
- Shared one-slot build gate, three debug flavors serially, all exit 0 / `BUILD SUCCESSFUL`:
  - `:app:compileGithubDebugKotlin`
  - `:app:compileFdroidDebugKotlin`
  - `:app:compilePlaystoreDebugKotlin`
- Layout budget check from the QA accessibility bounds (411x914 dp, density 210, font_scale 1.0):
  outer content height ~668 dp; pinned footer ~148 dp (preview ~16, Tap row 56, reaction hint
  ~16, Save ~48, 4 dp gaps, plus 8 dp column gap) leaves ~512 dp for the `LazyColumn`. Leading
  header/source/mode + sync header + hint + transport total ~330 dp (~352 dp with header bottom
  padding), leaving ~160-180 dp for lyric rows at the initial top position; a row is ~56 dp
  (48 dp overflow icon + 8 dp vertical padding) with 6 dp arrangement gaps, so two full rows
  plus the third row's timestamp/text are on screen without scrolling and everything else is
  reachable by swiping the list. With the review notice or AI button present the list still
  has positive height and scrolls; with font scale/IME/compact heights the pinned footer keeps
  Tap and Save visible while the list continues to scroll.
- Grep: no new strings, preferences, Room schema, dependency, version or test changes.

## Limitations

- No device/emulator run in this worker (off-device role); exact pixel counts above are derived
  statically from the QA report bounds and Compose layout rules. A fresh QA worker must retest
  the failed layout, including scrolling, row selection/overflow, save dialog and the IME/font
  cases, on the integrated build.
- Offset/Speed controls now sit below the lyric rows in the scroll list instead of above them;
  they remain fully functional and reachable by scrolling. On height-starved viewports the song
  header/selectors also scroll with the editor in portrait Sync mode by design.
