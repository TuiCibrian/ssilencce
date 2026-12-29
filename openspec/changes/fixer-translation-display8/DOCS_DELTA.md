# DOCS_DELTA — fixer-translation-display8

This conformance fix only changes which translation source the lyrics renderer prefers.
The exact docs text is recorded in the updated `openspec/changes/lyrics-translate/DOCS_DELTA.md`:

- `docs/FEATURES.md` translation display bullet: a nonblank manual/automatic translation takes
  precedence per line and suppresses the embedded source translation for that line; the
  embedded translation is only the fallback where no manual line is available, so
  translations are never duplicated.
- `docs/CODE_MAP.md`: `LyricsView` draws a nonblank manual/cache translation under the
  original line and suppresses the embedded translation for that line; `InlineLyricsContent`
  forwards aligned manual translations to it (plain lines keep drawing them directly).
- `docs/MISSING_FEATURES.md`: no change; no translation gap was listed.
- No ADR: this is a precedence fix inside the existing renderers.

## Decisions

- **Manual/cache wins per line, embedded is the fallback.** This reverses the lyrics-translate
  decision that manual translations only appear when the source has no embedded translation.
- **Both sources are never drawn for the same line**, preserving the no-duplicate rule.
- **`Show translation` and karaoke behavior are unchanged**; songs without a saved translation
  keep their previous embedded-translation display.
