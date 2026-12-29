# Docs delta — merger-lyrics9 (run 9)

## Scope

Apply `openspec/changes/lyrics-select/DOCS_DELTA.md` as the authoritative documentation delta
for the lyrics selection feature. The inherited `accent-aurora`, `edit-quality` and
`home-profile-bar` changes are already covered by their own deltas and must not be re-documented
here. Only the integration corrections below are new.

## Decisions

- **Conflict resolution:** `LyricsView.kt` keeps the inherited
  `currentLineColor = if (Preferences.isAuroraAppearance) MaterialTheme.colorScheme.primary else contentColor`
  line and adds the new `selectionColor = rememberLyricsSelectionColor()`; neither the
  accent-derived current-line tint nor the new selection behavior is dropped.
- **Selection highlight color:** the lyrics-select delta says the highlight uses
  `Preferences.accentColor` (white when unset). In this merged build the highlight uses the
  accent-derived `MaterialTheme.colorScheme.primary` while Aurora Glass is active, matching the
  current lyric line (and staying consistent with the player theme); outside Aurora the patch's
  configured-accent/white fallback is kept.
- The original `openspec/changes/lyrics-select/` proposal, tasks, DOCS_DELTA and STATUS are
  preserved unchanged.

## docs/CODE_MAP.md correction

Replace the `LyricsSelectionDecoration.kt` "Responsibilities"/"Dependencies" sentence about the
accent with:

- **Responsibilities:** Resolve the selection color from the accent-derived
  `MaterialTheme.colorScheme.primary` while Aurora Glass is active, otherwise from the configured
  accent (white when unset); draw a 14 dp-radius fill (14 % alpha) with a 1 dp inner border
  (22 % alpha) that fades in/out over 220 ms inside the line bounds without changing the text
  layout.

## Other docs

- `docs/FEATURES.md`, `docs/MISSING_FEATURES.md`, `docs/agents/domain.md` and `AGENTS.md`: use the
  lyrics-select delta, with the highlight-color correction above. No further changes.
- No ADR: the merge reuses the existing A-B repeat engine, lyrics editor and accent scheme, adds
  no state, schema, dependency or preference key.
