# Docs delta — lyrics-select (run 9)

## Decisions

- A long-press on a lyric line now always enters/extends selection and opens the selection
  sheet; the old long-press A-B line sheet is removed. A-B repeat remains on the player
  menu/transport and is available through the sheet's Repeat… page.
- Dismissing the selection sheet keeps the selected lines so taps can keep toggling lines; a
  later long-press reopens the sheet, the header X and system back clear selection.
- The repeat page is a second page inside the same `ModalBottomSheet` (nested modal sheets are
  not supported); the header back arrow returns to the actions page.
- "Sync" opens the existing lyrics editor with a new optional `startInSync` navigation argument
  (default false, so every existing editor entry point keeps opening Edit mode).
- Plain (unsynced) lyrics disable the timestamp-dependent repeat rows and show a short hint;
  Clear A-B repeat stays available while a loop is active.
- The sheet always uses the Aurora dark glass surface; the selection highlight uses
  `Preferences.accentColor` when set and white otherwise.
- No Room schema change, no new preference key, no new dependency.

## docs/FEATURES.md

Replace the **Lyric line selection** bullet with:

- **Lyric line selection** - In the inline lyrics layer (cover or fullscreen), long-pressing a
  lyric line enters selection mode with that line selected and opens the selection sheet; while
  selection mode is active a tap toggles a line and another long-press reopens the sheet. The
  overflow's Select lyrics entry still enters selection mode without preselected lines. The
  sheet header shows the count, Select all and close; the round-action grid offers Favorite
  line, Share as card, Create edit, Copy, Share, Translate, Edit lyrics and Sync, and a
  Repeat… row opens the repeat page. Copied/shared text contains the main line text only
  (translations/transliterations are not included). Selection is reset when the song or
  resolved lyrics change.

Replace the **A-B repeat from lyrics** bullet with:

- **A-B repeat from lyrics** - Select one or more lyric lines and open the selection sheet's
  Repeat… page: **Repeat selected lines** sets the A-B loop from the start of the first
  selected line to the end of the last selected line; **Set A here** and **Set B here** stage
  the range manually (Set B needs a staged A and at least 500 ms); **Clear A-B repeat** is
  shown only while a loop is active. The range is shown by the player A-B chip. Plain
  (unsynced) lyrics show a hint and disable the timestamp-dependent rows; Clear stays
  available.

Replace the **Inline lyrics controls** bullet with:

- **Inline lyrics controls** - The inline layer has a single top-end row of subtle ghost
  controls (overflow with a vertical-dots glyph, expand/collapse and close) anchored on the top
  edge of the lyrics area, respecting the status bar insets in fullscreen, with no chips,
  backgrounds or borders. Icons are 24 dp at 60 % alpha inside 56 dp
  `AuroraDesign.floatingCircleSize` targets with 12 dp gaps and an 8 dp end inset; compact
  over-the-cover lyrics and fullscreen lyrics share the same row, anchor, icon size and alpha;
  only the expand icon swaps to collapse. 72 dp content top padding keeps the first lyric line
  16 dp clear of the row.

Replace the **Inline lyrics tools** bullet with:

- **Inline lyrics tools** - The inline lyrics overflow exposes the lyrics editor, the per-song
  lyrics source picker (including LRC/TTML file selection), Translation…/Show translation and
  Select lyrics. Selecting lines opens the Aurora selection sheet (favorite line, share as
  card, create edit, copy, share, translate, edit lyrics, sync and the repeat page). Manual LRC
  sync and lyrics search remain in the lyrics editor, reachable from the same overflow, from
  the sheet's Edit lyrics/Sync actions and from the Now Playing menu ("Lyrics editor").

Append to the **Manual lyric synchronization** bullet:

  The Sync action in the lyrics selection sheet opens the editor directly in Sync mode.

In the **Image edits (Create edit)** bullet, replace "the lyric-selection bar overflow" with
"the lyrics selection sheet's Create edit action".

In the **Local profile** bullet, replace "in the lyrics selection bar" with "in the lyrics
selection sheet".

## docs/MISSING_FEATURES.md

No changes: no listed gap was implemented or partially closed by this brief.

## docs/CODE_MAP.md

### Delete entries

- `ui/component/compose/lyrics/AbRepeatLineSheet.kt` (A-B repeat line menu).
- `ui/component/compose/lyrics/LyricsSelectionBar.kt` (lyric multi-select top bar).

### Add entries

- `ui/component/compose/lyrics/LyricsSelectionSheet.kt` — Aurora lyric selection bottom sheet.
  - **Purpose:** Host the multi-select actions and the A-B repeat options while lyric lines are
    selected.
  - **Responsibilities:** ModalBottomSheet with the Aurora dark glass surface and 24 dp top
    radius; actions page header ("N lines selected", Select all, close), a 4×2 grid of 56 dp
    round actions (Favorite line, Share as card, Create edit, Copy, Share, Translate, Edit
    lyrics, Sync) with disabled states, and a full-width "Repeat…" row with chevron; repeat page
    with a back arrow and Repeat selected lines / Set A here / Set B here / Clear A-B repeat
    rows, plus a hint and disabled timestamp rows for plain lyrics.
  - **Inputs:** selected count, current page, plain/synced flags, repeat availability and A-B
    state, hasSong/canTranslate, dismiss/close/select-all/page callbacks and the eight action
    callbacks.
  - **Outputs:** Modal bottom sheet UI.
  - **Dependencies:** Compose Material3 ModalBottomSheet, `AuroraDesign`, string resources,
    `ic_sync_24dp`.
  - **Consumed by:** `ui/screen/lyrics/InlineLyrics.kt`.
  - **Related files:** `LyricsSelectionDecoration.kt`, `LyricsView.kt`, `InlineLyrics.kt`,
    `ui/screen/lyrics/card/LyricCardSheet.kt`,
    `ui/screen/edits/ImageEditorDialogFragment.kt`, `ui/screen/lyrics/LyricsEditorScreen.kt`.
  - **Notes:** Actions that navigate or open another surface dismiss the selection sheet first;
    dismissing the sheet itself keeps the selected lines so taps can still toggle lines.
- `ui/component/compose/lyrics/LyricsSelectionDecoration.kt` — Lyric selection highlight.
  - **Purpose:** Draw the soft rounded selected-line highlight used by synced and plain lyrics.
  - **Responsibilities:** Resolve the user accent (white when unset) and draw a 14 dp-radius
    fill (14 % alpha) with a 1 dp inner border (22 % alpha) that fades in/out over 220 ms
    inside the line bounds without changing the text layout.
  - **Inputs:** selected flag, highlight color.
  - **Outputs:** `Modifier` draw decoration.
  - **Dependencies:** Compose animation/draw, `Preferences.accentColor`.
  - **Consumed by:** `LyricsView.kt`, `InlineLyricsContent.kt`.
  - **Related files:** `LyricsSelectionSheet.kt`.
  - **Notes:** The player theme replaces the Material primary with the cover palette, so the
    accent is read from preferences instead.

### Update entries

- `ui/component/compose/lyrics/LyricsView.kt` — description: "... line selection with the
  rounded accent-aware highlight and long-press selection callback" (no longer A-B callback).
  Responsibilities: add the fading fill/border selection decoration and the guard so blank
  lines cannot enter selection; the long press now always reaches `InlineLyricsLayer`, which
  starts/extends selection. Dependencies: add `LyricsSelectionDecoration`. Notes: selecting
  lines pauses auto-scroll; the highlight color is white or the configured accent.
- `ui/screen/lyrics/InlineLyrics.kt` — purpose/responsibilities: selection state now drives
  `LyricsSelectionSheet` (actions + repeat page) instead of `LyricsSelectionBar`; selection
  functions (`enterSelection`, `toggleLine`, `clearSelection`), A-B range calculation from the
  first/last selected line with the synced offset, copy/share/card existing actions plus
  Translate/Edit lyrics/Sync callbacks and repeat toasts; top controls now sit on the top edge
  (72 dp content padding). Inputs: add `onSyncClick: (Song) -> Unit`. Dependencies: replace
  `LyricsSelectionBar` with `LyricsSelectionSheet`, add `MIN_AB_REPEAT_RANGE_MS` and
  `asReadableDuration`. Related files: add `LyricsSelectionSheet.kt`,
  `LyricsSelectionDecoration.kt`, `res/drawable/ic_sync_24dp.xml`.
- `ui/screen/lyrics/InlineLyricsContent.kt` — responsibilities: remove the A-B line sheet;
  forward `onLineLongPress` to the layer, keep the plain/synced selection toggles and the new
  highlight. Dependencies: drop `AbRepeatLineSheet`; add `LyricsSelectionDecoration`.
- `ui/screen/lyrics/InlineLyricsFullscreen.kt` — inputs: add the sync entry callback
  `onSyncClick`; the layer now receives it.
- `ui/screen/lyrics/LyricsUiState.kt` — `SelectableLyricLine` now carries `startMs` and `endMs`
  (both null for plain lyrics) so the repeat range can use the last line's end.
- `ui/screen/lyrics/LyricsEditorFragment.kt` — reads both `extraSong` and the optional
  `startInSync` argument and forwards it to the screen.
- `ui/screen/lyrics/LyricsEditorScreen.kt` — inputs: add `startInSync` (default false); the
  initial Edit/Sync mode follows it and the loaded text is fed to `LyricsSyncState` so Sync
  mode opens ready to stamp. Existing entry points keep Edit mode.
- `ui/component/compose/sharecard/LyricShareCard.kt` — related files:
  `LyricsSelectionBar.kt` → `LyricsSelectionSheet.kt`.
- `ui/screen/lyrics/card/LyricCardSheet.kt` — related files: `LyricsSelectionBar.kt` →
  `LyricsSelectionSheet.kt`.
- Run-8 final-responsibilities line starting with `ui/screen/lyrics/LyricsViewModel.kt,
  ui/screen/lyrics/LyricsUiState.kt, ...` — replace `LyricsSelectionBar.kt` with
  `LyricsSelectionSheet.kt`, and note `endMs`, the selection sheet/repeat page and the
  start-in-Sync editor entry.
- Old lyrics change-log lines:
  - `ui/screen/lyrics/InlineLyrics.kt` — "... select-lines action (coexisting with A-B
    long-press) ..." → selection action opens the Aurora selection sheet; long-press starts
    selection; source picker/SAF picks remain.
  - `ui/component/compose/lyrics/LyricsView.kt` — "normal-mode tap seeks, long-press opens
    A-B" → long-press starts line selection; the accent-aware highlight replaces the old box.
- Run-7/7b historical bullets that name `LyricsSelectionBar.kt` (inline lyrics and profile
  entries) — keep history but rename the referenced file to `LyricsSelectionSheet.kt` where
  the profile favorite-line action is described; do not rewrite the run-7 narrative.

### Run 9 change bullets (add to the run-9 section)

- `ui/component/compose/lyrics/LyricsSelectionSheet.kt`,
  `LyricsSelectionDecoration.kt`, `ui/screen/lyrics/InlineLyrics.kt`,
  `InlineLyricsContent.kt`, `InlineLyricsFullscreen.kt`, `LyricsUiState.kt`,
  `ui/component/compose/lyrics/LyricsView.kt`, `LyricsEditorFragment.kt`,
  `LyricsEditorScreen.kt`, `ui/component/base/AbsPlayerFragment.kt`,
  `ui/screen/player/cover/CoverLyricsFragment.kt`, `res/navigation/graph_main.xml`,
  `res/drawable/ic_sync_24dp.xml`, `res/values/strings.xml` — lyrics selection rework:
  long-press opens the Aurora selection bottom sheet (round actions grid and Repeat… page with
  A-B range/set A/set B/clear), tap toggles lines, the old top selection bar and A-B line sheet
  are removed, selected lines use the fading 14 dp accent-aware highlight, the top ghost
  controls move to the lyrics top edge (safe insets in fullscreen), and a new `startInSync`
  editor argument opens the lyrics editor directly in Sync mode.

## AGENTS.md

- In the `ui/component/compose/` bullet, replace "LyricsSelectionBar with Set as favorite
  line and Share as card" with "LyricsSelectionSheet with the selection actions grid and A-B
  repeat page, LyricsSelectionDecoration with the accent-aware fading highlight".
- In the `ui/screen/` → `lyrics/` bullet, replace "shared top-end subtle ghost controls,
  select-lines multi-select/copy/share plus Share as card and Set as favorite line" with
  "shared top-end subtle ghost controls at the lyrics top edge, long-press line selection with
  the Aurora bottom sheet (favorite line, share as card, create edit, copy, share, translate,
  edit lyrics, sync and the repeat page) and the accent-aware fading highlight"; add that the
  Sync action opens the lyrics editor in Sync mode.

## docs/agents/domain.md

No changes (no new ADR; ADR count unchanged).

## ADR

No architectural decision was made: the feature reuses the existing A-B repeat engine and
lyrics editor, stores no new state and adds no schema or dependency.
