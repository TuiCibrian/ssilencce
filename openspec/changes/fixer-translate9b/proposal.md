# Realign malformed whole-song markers (R9-F2-1)

## Why

The whole-song translator already prefixes each non-blank line with a numeric `[n]` marker, but
ML Kit 17.0.3's Spanish output for the 40-line R9 fixture is not marker-perfect. The evidence in
`run9/fix-2/translate-01` shows one marker without its opening bracket (`11]`), a repeated
translated segment with a stale `[17]`, and `[28]` left on the next line while `[29]` is omitted.
The strict parser rejected the whole stream, so the fixture still used 1 whole-song request plus
40 plain per-line requests (41 total) and R9-F2-1 stayed open.

## What Changes

- Keep the numeric `[n]` framing (no language word to translate) and the existing 4000-character,
  line-boundary chunking.
- End each marked line with a sentence terminator when it does not already end a sentence, so ML Kit
  translates the lines as separate sentences instead of one long repeated block. The appended
  terminator is removed from the translated segment.
- Match markers leniently: one missing opening or closing square bracket, full-width/CJK square
  brackets, whitespace/invisible characters and localised digits are accepted. Only the
  square-bracket family is treated as a marker so numbers in lyric parentheses are not misread.
- Map a response with every expected marker unique by marker number. For a near-complete stream,
  remove one adjacent repeated translated segment whose marker number is duplicated, then map the
  remaining segments by order while requiring every marker to stay within one slot of the sent
  order. A stream that needs a larger shift is ambiguous and falls back to plain per-line
  translation for that chunk only.
- Keep blank/instrumental lines unsent, manual translation precedence, the saved document shape,
  the `LyricsTranslationEngine` contract and the fdroid `src/nomlkit` no-op engine unchanged.
- Keep the debug whole-song attempt and exact total call-count logs; add a count-only debug log
  when a response needs order realignment.
