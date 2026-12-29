# Docs delta — lyrics-controls-corner

Docs are owned by docs-sync; nothing under `docs/` or `AGENTS.md` was edited here.

## Decisions

- The ghost row keeps the run-7 sizing/style: 24 dp icons at 60 % alpha, 56 dp
  `AuroraDesign.floatingCircleSize` targets, 12 dp gaps, overflow / expand-collapse / close,
  existing descriptions. Only its anchor changes.
- End inset is **4 dp after the safe-drawing horizontal inset**, matching the Home/Profile
  floating header circles' side inset; top inset is **1 dp after the safe-drawing top inset**,
  matching those headers' vertical inset. This is the "screen end padding used by the other
  floating top controls".
- Inline lyrics host the row in a new player-root Compose overlay (screen coordinates); the
  fullscreen surface hosts its own copy at the same screen position. The row is not inside the
  lyrics container anymore.
- Legacy (non-Aurora) players that show the M3/Expressive top toolbar start the row 57 dp below
  the content top; when the optional legacy top quick-access row is configured it starts 65 dp
  below so the two floating rows never overlap. Aurora has neither, so it stays at 1 dp.
- The lyrics content keeps its 72 dp top padding; the first line stays clear of the floating
  row without moving the lyrics text.
- No new strings, preferences, Room schema or ADR. The selection request uses a small
  `MutableSharedFlow` in `LyricsViewModel` so "Select lyrics" still opens the selection sheet in
  the active layer.

## docs/FEATURES.md

Replace the `- **Inline lyrics controls**` bullet (currently says the row is anchored on the top
edge of the lyrics area with an 8 dp end inset) with:

```markdown
- **Inline lyrics controls** - The subtle ghost controls (overflow with a vertical-dots glyph,
  expand/collapse and close) sit on the top-right corner of the **screen** in both over-the-cover
  and fullscreen lyrics, not on the lyrics area: the player root hosts the inline row and the
  fullscreen surface hosts its own copy, both just below the status bar inset with the 4 dp end /
  1 dp top inset of the floating header circles. Icons are 24 dp at 60 % alpha inside 56 dp
  `AuroraDesign.floatingCircleSize` targets with 12 dp gaps; only the expand icon swaps to
  collapse. When a legacy player has an M3/Expressive top toolbar or the optional top
  quick-access row, the inline row drops below it so the floating top controls never overlap.
  72 dp content top padding keeps the first lyric line clear of the row.
```

In the `- **Aurora floating circles**` bullet, replace `inline-lyrics ghost controls` with
`inline/fullscreen-lyrics ghost controls (screen top-right anchor)`.

## docs/CODE_MAP.md

Replace the `- `ui/screen/lyrics/InlineLyrics.kt`` entry (currently lists the top-end row,
source picker, SAF pick, editor entry, Translation…/Show translation and translation editor
host as its responsibilities) with:

```markdown
- `ui/screen/lyrics/InlineLyrics.kt` - Inline lyrics layer shared by the player cover overlay and
  the inline fullscreen surface.
  - **Purpose:** Draw lyrics over the player's own backdrop with the line-selection sheet and the
    selection-dependent lyrics actions.
  - **Responsibilities:** `InlineLyricsLayer` (long-press line selection opening the Aurora
    `LyricsSelectionSheet` — favorite line, share as card, create edit, copy, share, translate,
    edit lyrics, sync and the Repeat… page — selection state, A-B range/set/clear, `LyricCardSheet`
    capture, `LyricsTranslationEditorHost` for the sheet's Translate action, selected-line edit
    entry), `InlineLyricsLayout` (Inline/Fullscreen) and the compact `CoverLyricsScreen` wrapper.
    Reacts to `LyricsViewModel.lineSelectionRequests` only when its layout matches the active
    inline/fullscreen mode.
  - **Inputs:** `LyricsViewModel`, `PlayerViewModel`, layout, `LyricsViewSettings`, content color,
    power-save/animation flags, inactive alpha, edit/sync callbacks.
  - **Outputs:** Rendered lyrics, selection sheet and selection actions.
  - **Dependencies:** `LyricsViewModel`, `PlayerViewModel`, `InlineLyricsContent`,
    `LyricsSelectionSheet`, `LyricsTopControls`, AuroraDesign, Preferences.
  - **Consumed by:** `CoverLyricsFragment`, `InlineLyricsFullscreen`.
  - **Related files:** InlineLyricsContent.kt, InlineLyricsFullscreen.kt, LyricsTopControls.kt,
    LyricsUiState.kt, ui/component/compose/lyrics/LyricsView.kt.
  - **Notes:** No backplate or background rectangle: the caller's cover-tinted backdrop stays
    visible. Inactive lines are muted (Aurora .62, legacy .4) while the active line is full white,
    larger and bolder. The screen-corner row and its source/translation dialogs live in
    `LyricsTopControls.kt`; 72 dp content top padding keeps the first lyric line clear of it. The
    compact tint follows the appearance split (Aurora/fullscreen `AuroraDesign.foreground`, legacy
    `onSurface`), both at 60 % alpha.
```

Add this new file entry immediately after the `ui/screen/lyrics/InlineLyrics.kt` entry:

```markdown
- `ui/screen/lyrics/LyricsTopControls.kt` - Screen-corner lyrics top controls.
  - **Purpose:** Render the overflow/expand-collapse/close ghost row on the screen's top-right
    corner and own the dialogs it opens.
  - **Responsibilities:** `LyricsTopControls` (24 dp R2 ghost icons at 60 % alpha, 56 dp
    `AuroraDesign.floatingCircleSize` targets, 12 dp gaps; overflow menu with lyrics editor,
    Translation…, Show/Hide translation, lyrics source and Select lyrics; source picker with SAF
    LRC/TTML document pick; `LyricsTranslationEditorHost`) and the shared
    `LyricsTranslationEditorHost` used by the line-selection sheet.
  - **Inputs:** `LyricsViewModel`, `PlayerViewModel`, `InlineLyricsLayout`, edit/sync/fullscreen/
    close callbacks, placement modifier.
  - **Outputs:** Rendered control row plus source/translation dialogs.
  - **Dependencies:** `LyricsViewModel`, `PlayerViewModel`, `LyricsSourceDialog`,
    `LyricsTranslationEditorDialog`, AuroraDesign, Preferences.
  - **Consumed by:** `ui/component/base/AbsPlayerFragment.kt` (inline player-root overlay) and
    `InlineLyricsFullscreen.kt` (fullscreen surface).
  - **Related files:** InlineLyrics.kt, InlineLyricsFullscreen.kt, LyricsViewModel.kt,
    `res/drawable/ic_lyrics_more_24dp.xml`, `ic_lyrics_expand_24dp.xml`,
    `ic_lyrics_collapse_24dp.xml`, `ic_lyrics_close_24dp.xml`.
  - **Notes:** The caller applies `WindowInsets.safeDrawing` (top + horizontal) plus the floating
    header insets (1 dp top, 4 dp end). The player-root host clears the legacy M3/Expressive top
    toolbar (57 dp) and the optional legacy top quick-access row (65 dp) so top controls never
    overlap. The selection action emits `LyricsViewModel.requestLineSelection()` instead of owning
    the sheet state.
```

In the AbsPlayerFragment entry responsibilities (around line 3628), add this sentence at the end:

```markdown
Run 9 hosts the inline lyrics screen-corner `LyricsTopControls` row as a top-end player-root
Compose overlay (visible only while inline lyrics are shown and the panel is expanded, with
legacy toolbar/quick-access clearance) and removes it with the view; the fullscreen surface keeps
its own copy.
```

In the `- **Notes:**` of the same entry, append:

```markdown
The inline lyrics row is a sibling Compose overlay above the cover/player chrome, not part of the
cover-sized lyrics fragment.
```

## docs/MISSING_FEATURES.md

No change: this placement fix is not listed as a missing feature.

## docs/agents/domain.md

No change: no ADR was added or superseded.

## AGENTS.md

In the condensed code map's `lyrics/` bullet, change `shared top-end subtle ghost controls` to
`shared screen-corner subtle ghost controls (LyricsTopControls.kt, hosted by the player root for
inline lyrics and by the fullscreen surface)`, and add `LyricsTopControls.kt` to the file list in
that bullet.

## QA note

Compile gate green. Runtime screenshot check of inline and fullscreen top-right placement is for
the QA worker (no emulator/device was used here).
