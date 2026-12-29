# Whole-song automatic lyrics translation

## Why

Automatic lyrics translation currently sends one ML Kit request per lyric line. A 40-line song
makes ~40 on-device model calls: slow, battery-heavy, and every line is translated in isolation,
so the result reads line by line instead of as a song. Translating the whole text at once uses the
engine's cross-line context and needs only a few calls.

## What Changes

- The GMS-flavor ML Kit engine joins the song's non-blank lyric lines with `\n` and translates
  them in as few requests as possible. A line-index map restores blank/instrumental lines in their
  original positions, so the returned list is always one string per input line.
- Very long lyrics are chunked on line boundaries only when the joined text exceeds a conservative
  per-request character budget; a typical song (including 40-line songs) stays within one request.
- If a request returns a different number of lines than it was given (the engine dropped, added or
  merged line breaks), the affected lines fall back to one request per line with the previous and
  next non-blank lines as context. The middle line is kept, so the document never shifts or loses
  lines.
- Debug builds log how many ML Kit calls one whole-song translation needed.
- The saved JSON document shape, the manual translation editor, per-line manual precedence, the
  `LyricsTranslationEngine` contract and the fdroid `src/nomlkit` no-op engine are unchanged.

## Acceptance

- A 40-line song is translated with one (at most a few) ML Kit calls, logged in debug builds.
- Translated lines align positionally with the originals, including blank lines.
- A line-count mismatch triggers the per-line context fallback and still aligns.
- fdroid builds are untouched (`src/nomlkit` still returns the input unchanged).
