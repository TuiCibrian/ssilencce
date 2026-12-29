# DOCS_DELTA — fixer-sync-layout-r11

No maintained-doc changes for this bugfix. `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`,
`docs/CODE_MAP.md`, `docs/agents/domain.md`, `AGENTS.md` and ADRs already describe the lyrics
Sync editor and AI alignment; this change is a layout correction inside existing
`LyricsSyncEditor.kt` / `LyricsEditorScreen.kt` with no new file, feature, preference, string or
architectural decision.

## Decisions (ambiguity resolved to keep behavior)

- The default click flow and text/timing semantics are unchanged; Save and the Tap/undo/back
  stamping controls are pinned in a compact footer so they remain reachable on short viewports,
  while the preview line moves into that footer and offset/speed options move below the lyric
  rows inside the single scroll list.
- Portrait Sync mode lets the song header/source/mode selectors scroll as leading content of the
  sync editor so compact screens, large fonts and the IME cannot starve the editor; portrait
  Edit mode and landscape layout are unchanged.

## Root cause (for future notes)

The sync editor was a fixed `Column` whose children exceeded the ~460 dp remaining viewport at
411x914 dp / font_scale 1.0, leaving the lyric `LazyColumn(weight(1f))` at zero height and the
trailing Save button clipped with no scroll container. It is now a single bounded `LazyColumn`
with a pinned footer and minimal target-line scrolling.
