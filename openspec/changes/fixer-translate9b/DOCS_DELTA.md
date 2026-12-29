# Docs delta - fixer-translate9b (R9-F2-1 marker realignment)

## docs/FEATURES.md - Section 3 (Lyrics), automatic translation bullet

Replace the existing **Automatic lyrics translation (github/playstore)** bullet with:

> - **Automatic lyrics translation (github/playstore)** - **Translate automatically** detects the lyrics language with ML Kit Language Identification, asks for explicit confirmation showing the approximate model size (about 30 MB per missing model, Wi-Fi-only download default on and persisted) and translates on-device with ML Kit Translation as a whole-song batch: each non-blank lyric line is prefixed with a numeric marker (for example `[1] text`) and, when it does not already end a sentence, closed with a period so ML Kit 17.0.3 translates the marked lines as separate sentences instead of one long repeated block; the response is split back by marker instead of by line count (blank/instrumental lines stay blank), so a 40-line song needs one request; a marker may lose one square bracket, use full-width/CJK square brackets, add whitespace or use localised digits, a response with every marker unique is mapped by marker number, and a near-complete response with one repeated translated segment carrying a duplicated marker is repaired by removing that segment and mapping the remaining lines in order (a stream that would need more than one slot of drift falls back for that chunk only); the text is chunked on line boundaries only when the per-request character budget requires it, and only a chunk whose markers are still ambiguous falls back to plain per-line translation for that chunk (no per-line context round trips), so results always stay aligned with the original lyrics. Debug builds log the whole-song attempt, any marker-loss fallback, any order realignment and how many ML Kit requests a song needed. Results are saved to the same editable JSON cache and reused offline; translator resources are closed after each operation, a missing model on a metered connection reports the Wi-Fi requirement, and failures show a clear message. The action is hidden and ML Kit is absent in `fdroid` (`src/mlkit` vs `src/nomlkit`, same pattern as cast/nocast). Manual translation and editing remain available in every flavor.

The rest of the bullet (language identification, model-size confirmation, Wi-Fi policy, JSON cache,
failure messages, flavor split, manual translation availability) is unchanged.

## docs/CODE_MAP.md - update the existing `WholeSongLyricsTranslator.kt` entry

Replace the **Responsibilities** line with:

>   - **Responsibilities:** Keep blank lines unchanged; prefix each non-blank line of a chunk with a numeric marker (`[1] `) and, when the line does not already end a sentence, append a period so ML Kit translates the marked lines as separate sentences; pack the marked lines into chunks on line boundaries under a conservative 4000-character budget (marker and terminator overhead included); split the translated response by marker, tolerating one or two ASCII/full-width/CJK square brackets, a missing opening or closing square bracket, whitespace/NBSP/invisible characters around the number, any Unicode decimal digits, and markers moved to the end of their translated line; strip the appended terminator from the translated segment; map by marker number when every expected marker is unique; otherwise remove one adjacent repeated translated segment whose marker number is duplicated and map the remaining segments by order, requiring each marker to stay within one slot of the sent order; when the marker stream is still too damaged or leaves a line blank, translate that chunk with one plain request per line (no per-line context); count requests and log marker-loss fallback plus count-only order realignment in debug builds; always return exactly one string per input line.

Keep the rest of the entry (Purpose, Inputs, Outputs, Dependencies, Consumed by, Related files,
Notes) unchanged. No change to the `MlKitLyricsTranslationEngine.kt` or
`LyricsTranslationEngine.kt` entries.

## docs/MISSING_FEATURES.md

No change; the whole-song translation feature was not listed as missing and this fix closes an open
QA finding, not a Musicolet gap.

## docs/agents/domain.md

No change; no ADR is added or superseded and the doc-reference count is unchanged.

## AGENTS.md - Repository Code Map

Replace the **Tech Stack -> On-device translation** snippet:

> automatic translation prefixes each non-blank line with a numbered marker because ML Kit does not preserve line breaks, chunks only on line boundaries under a 4000-character budget and falls back to plain per-line translation only for a chunk whose markers are lost

with:

> automatic translation prefixes each non-blank line with a numeric marker and a sentence terminator because ML Kit does not preserve line breaks, tolerates a missing square bracket and a repeated translated segment when realigning markers, chunks only on line boundaries under a 4000-character budget and falls back to plain per-line translation only for a chunk whose markers are still ambiguous

Replace the **Repository Code Map -> `data/local/`** snippet:

> `src/mlkit/.../translation/WholeSongLyricsTranslator` (numbered-marker whole-song batching with debug request counts and per-chunk plain fallback)

with:

> `src/mlkit/.../translation/WholeSongLyricsTranslator` (numeric-marker, sentence-terminated whole-song batching with duplicate-segment repair and debug request counts plus per-chunk plain fallback)

## Decisions

- **Keep the numeric `[n]` framing.** The framing already uses digits and punctuation rather than a
  translatable word; the retest evidence shows the markers mostly survive. A sentence terminator is
  added only when the source line does not already end a sentence, and exactly one appended
  terminator is removed from the translated segment.
- **Repair only the observed corruption shape.** A response with every expected marker unique is
  still mapped by marker number (including a reordered response). If the response has one adjacent
  repeated translated segment whose marker number is duplicated, that segment is removed and the
  remaining lines are mapped by order; each marker must stay within one slot of the sent order.
  Repeated lyric text with unique marker numbers is a translation-quality artifact and is accepted.
- **Square brackets only.** Curly brackets and parentheses are no longer marker candidates because
  lyric numbers inside parentheses are a likely false positive; ASCII, full-width and CJK square
  brackets remain accepted.
- **Fallback unchanged.** A chunk whose marker stream cannot be repaired still uses one plain
  request per line (no per-line context round trip). Blank/instrumental lines stay unsent, manual
  translation precedence and the saved JSON shape are untouched, and fdroid still uses the
  `src/nomlkit` no-op engine.
- **No runtime claim.** This worktree only compiles both Kotlin flavors; the coordinator re-gates
  and retests the failed fixture in fresh QA. No emulator/device operation was performed.
