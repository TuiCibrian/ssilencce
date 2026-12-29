# Exact id alignment for whole-song lyrics translation (R9-F2-1)

## Why

The 9b whole-song translator got the 40-line fixture down to one ML Kit call, but it still
accepted a near-complete marker stream by order after removing one repeated segment. The retest
saved `R9 Línea 19` for both source lines 18 and 19 and merged 27/28 into line 28. A candidate
order is not an identity: a missing or duplicated marker must never be filled by a positional
guess.

## What Changes

- Frame every non-blank line with an opaque numeric id (`[[1]] text`) and a sentence terminator.
  The frame family is chosen so its bracket characters are not present in the source, and
  single-bracket acceptance is disabled when the source contains a bracketed lyric number in that
  family. The parser accepts a lost opening/closing bracket, a collapsed single bracket only when
  that is safe, whitespace/invisible characters and Unicode decimal digits.
- Map strictly by id. Every expected id must appear exactly once, in range, with non-empty cleaned
  text. Missing, duplicated, out-of-range and empty ids are ambiguity; never order, never copy a
  neighbour.
- Mark an ambiguous slot plus two neighbouring lines on each side, because a lost id may have merged
  its text into an adjacent segment, and re-request only those original lines with a fresh frame. Two generic
  structural checks also flag a segment that kept its id but merged/duplicated content: an
  unexpected internal sentence break and an adjacent identical translation for different source
  lines. Bounded grouped repair (two attempts) is followed by plain per-line translation only for
  the still-ambiguous remainder; no per-line context.
- Count framing overhead in the 4000-character budget and split only at line boundaries.
- Keep blank/instrumental lines unsent, manual translation precedence, the saved JSON/cache shape,
  the `LyricsTranslationEngine` contract and the fdroid no-op unchanged. Debug logs count marker
  candidates, ambiguous/repair summaries and total requests, never lyric content.
- No new dependencies, schema, version, tests, README, metadata or history changes.
