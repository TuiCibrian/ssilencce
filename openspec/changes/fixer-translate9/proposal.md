# Whole-song translation marker alignment (R9-R4-2)

## Why

Automatic whole-song lyrics translation joins the non-blank lines with `\n`, but the ML Kit
17.0.3 on-device engine does not preserve line breaks inside a batched request. The response came
back as a single line, the line-count check failed and the per-line-with-context fallback also
failed, so a 40-line song issued 81 requests (1 whole-song + 40 context + 40 standalone). The
marked retest expects one request for a 40-line, ~439-character document with exact positional
alignment.

## What Changes

- `WholeSongLyricsTranslator` prefixes every non-blank line of a chunk with a numbered marker
  (`[1] text`) instead of relying on `\n`, and keeps the same 4000-character chunk budget
  (marker overhead included).
- The response is split by marker number, not by line count: markers are matched leniently
  (one or two ASCII/full-width/CJK/curly brackets, optional whitespace, any Unicode decimal
  digits), and each marker's text is assigned to its original line. The alignment therefore
  survives newline collapse and marker whitespace/case normalisation.
- If a chunk's markers are missing, duplicated, out of range or leave a line blank, only that
  chunk falls back to plain one-line-per-request translation (no per-line context request).
- Debug builds log the whole-song attempt, marker-loss fallback and the total ML Kit call count.
- Blank/instrumental lines are never sent and stay blank; the saved JSON document, manual
  translation precedence, the `LyricsTranslationEngine` contract and the fdroid `src/nomlkit`
  no-op engine are unchanged.
