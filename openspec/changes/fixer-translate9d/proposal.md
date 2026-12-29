# Paired-id framing for whole-song lyrics translation (R9-F2-1 performance)

## Why

The 9c whole-song translator keeps strict identity and saves 40/40 aligned lines, but the
391-character, 40-line fixture needs 8 ML Kit calls (1 whole + 2 grouped repairs + 5 plain
remainder). The corrected acceptance is at most 3 calls, normally 1, with exact alignment.
The ambiguity comes from single leading markers being relocated by ML Kit to the end of the
translated sentence: a prefix/suffix reading then cannot tell which side owns the text, and the
bounded subset repair repeats the same shape.

## What Changes

- Frame every non-blank line with an unambiguous start/end id pair, for example
  `[[1]] text [[41]]`, where end ids occupy the range above the start ids. A line owns only the
  text bounded by its own pair; source line numbers are not marker candidates.
- When ML Kit relocates the leading id to the end of its translated sentence, the pair becomes
  adjacent. The text immediately before the pair, bounded by the previous marker, is then that
  line's translation. Text on both sides of a pair is ambiguity, and a line mapped from the
  before-side is invalidated when the previous line is unresolved (so a front-shifted frame
  cannot silently shift ownership).
- Keep strict identity: exactly one start and one end per line, in range, with non-empty cleaned
  text; missing, duplicated, out-of-range or empty ids are ambiguity. Never map by candidate
  order or count and never copy a neighbour.
- Re-request only the ambiguous originals plus the existing two-line window, rotating the frame
  family per attempt when available. Two bounded grouped repairs, then plain per-line translation
  only for the genuinely unresolved remainder.
- Keep the 4000-character line-boundary budget, now including both frame ids and the terminator.
  Blank/instrumental lines, manual-translation precedence, the saved JSON/cache shape, the
  `LyricsTranslationEngine` contract and the fdroid no-op are unchanged.
- Debug builds log marker candidate/ambiguity/repair counts and the total request count only,
  never lyric content. No fixture-specific text, numerals or number-pattern repair.
- No new dependencies, schema, version, tests, README, metadata or history changes.
