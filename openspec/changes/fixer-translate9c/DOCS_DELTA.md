# Docs delta - fixer-translate9c (exact id alignment, R9-F2-1)

## docs/FEATURES.md - Section 3 (Lyrics), automatic translation bullet

Replace the existing **Automatic lyrics translation (github/playstore)** bullet with:

> - **Automatic lyrics translation (github/playstore)** - **Translate automatically** detects the lyrics language with ML Kit Language Identification, asks for explicit confirmation showing the approximate model size (about 30 MB per missing model, Wi-Fi-only download default on and persisted) and translates on-device with ML Kit Translation as a whole-song batch: each non-blank lyric line is framed with an opaque numeric id (for example `[[1]] text`) and, when it does not already end a sentence, closed with a period so ML Kit 17.0.3 translates the framed lines as separate sentences instead of one long repeated block; the frame family is chosen so its brackets do not occur in the source, and the parser tolerates whitespace/NBSP/invisible characters, any Unicode decimal digits and a lost opening or closing bracket (a collapsed single bracket is accepted only when no source line contains a bracketed number in the chosen frame family); the response is mapped strictly by id instead of by line count (blank/instrumental lines stay blank), with both prefix and suffix marker readings checked and disagreement between two otherwise complete readings treated as ambiguity, so every expected id must appear exactly once, in range and with non-empty text; a missing, duplicated, out-of-range or empty id is ambiguity, never a reason to map by order or copy a neighbour; the affected original lines plus two neighbouring lines on each side (a lost id can merge its text into an adjacent segment) are re-requested with a fresh frame, and two generic structural checks also flag a segment that kept its id but merged or duplicated content (an unexpected internal sentence break, or an adjacent identical translation for different source lines); only the still-ambiguous remainder after bounded grouped repair uses plain per-line translation (no per-line context); the text is chunked on line boundaries only when the 4000-character budget, including the frame and terminator overhead, requires it; debug builds log marker/ambiguity/repair counts and the total ML Kit request count, never lyric content. Results are saved to the same editable JSON cache and reused offline; translator resources are closed after each operation, a missing model on a metered connection reports the Wi-Fi requirement, and failures show a clear message. The action is hidden and ML Kit is absent in `fdroid` (`src/mlkit` vs `src/nomlkit`, same pattern as cast/nocast). Manual translation and editing remain available in every flavor.

## docs/CODE_MAP.md - update the existing `WholeSongLyricsTranslator.kt` entry

Replace the **Responsibilities** line with:

>   - **Responsibilities:** Keep blank lines unchanged; frame each non-blank line of a chunk with an opaque numeric id (`[[1]] `) chosen from a bracket family that does not collide with the source, and, when the line does not already end a sentence, append a period so ML Kit translates the framed lines as separate sentences; pack the framed lines into chunks on line boundaries under a conservative 4000-character budget (frame and terminator overhead included); split the translated response by frame in both prefix and suffix readings, tolerating whitespace/NBSP/invisible characters, any Unicode decimal digits, a lost opening or closing bracket and (only when no source line contains a bracketed number in the chosen frame family) a collapsed single bracket; strip the appended terminator; accept a reading only when every expected id appears exactly once, in range and with non-empty cleaned text, and the other reading is ambiguous or identical; treat missing, duplicated, out-of-range or empty ids as ambiguity and never map by candidate order or copy a neighbour; flag an unexpected internal sentence break or an adjacent identical translation for different source lines; re-request the ambiguous originals plus two neighbouring lines on each side with a fresh frame (bounded grouped repair) and use plain per-line translation only for the still-ambiguous remainder (no per-line context); count requests and log marker/ambiguity/repair counts plus the total request count in debug builds; always return exactly one string per input line.

## AGENTS.md - Repository Code Map

Replace the **Tech Stack -> On-device translation** snippet:

> - **On-device translation:** ML Kit Translation + Language Identification for `github`/`playstore` (`src/mlkit`); automatic translation prefixes each non-blank line with a numeric marker and a sentence terminator because ML Kit does not preserve line breaks, tolerates a missing square bracket and a repeated translated segment when realigning markers, chunks only on line boundaries under a 4000-character budget and falls back to plain per-line translation only for a chunk whose markers are still ambiguous; `fdroid` uses the no-op `src/nomlkit` provider

with:

> - **On-device translation:** ML Kit Translation + Language Identification for `github`/`playstore` (`src/mlkit`); automatic translation frames each non-blank line with an opaque numeric id and a sentence terminator because ML Kit does not preserve line breaks, maps strictly by id (missing/duplicate/out-of-range/empty ids are ambiguity, never order), re-requests only the affected originals plus a small merge window with a fresh frame, uses generic sentence-break/duplicate-translation checks, chunks only on line boundaries under a 4000-character budget and falls back to plain per-line translation only for the still-ambiguous remainder; `fdroid` uses the no-op `src/nomlkit` provider

Replace the **Repository Code Map -> `data/local/`** snippet:

> `src/mlkit/.../translation/WholeSongLyricsTranslator` (numeric-marker, sentence-terminated whole-song batching with duplicate-segment repair and debug request counts plus per-chunk plain fallback)

with:

> `src/mlkit/.../translation/WholeSongLyricsTranslator` (opaque-id, sentence-terminated whole-song batching with strict identity mapping, subset frame repair, generic merge/duplicate checks, debug request counts and per-remainder plain fallback)

## docs/MISSING_FEATURES.md

No change; this closes an open QA finding, not a Musicolet gap.

## docs/agents/domain.md

No change; no ADR is added or superseded and the doc-reference count is unchanged.

## Decisions

- **Strict identity is the only success path.** A missing, duplicated, out-of-range or empty id is
  ambiguity. The previous order/±1 realignment is removed; no translated text is assigned to a slot
  by candidate position.
- **Neighbour window selects source text only.** A lost marker can leave its text merged into an
  adjacent segment, so the originals around an ambiguous id (two lines each way) are re-requested.
  This never copies a translated neighbour into the missing slot.
- **Generic structural checks.** A segment with an internal sentence break where its source line has
  none, or an adjacent identical translation for two different source lines, is marked ambiguous and
  re-requested from the original. These checks are language-agnostic and never inspect fixture text.
- **Both marker readings are checked.** A prefix and a suffix reading that both map every id but
  disagree (for example a wrapper quote or an added intro) are ambiguity; the code repairs the chunk
  instead of guessing which orientation is real.
- **Opaque frame.** Double-bracket numeric ids are used because ML Kit copies bracketed tokens. A
  frame family already present in the source is skipped, and a collapsed single bracket is accepted
  only when the source has no bracketed number that could be mistaken for an id.
- **Bounded repair.** At most two grouped subset requests, then plain per-line translation only for
  the remaining subset. No per-line context and no change to the 4000-character line-boundary chunking.
- **No runtime claim.** This worktree only compiles both Kotlin flavors; retest of the fixture is QA's
  job. No emulator/device operation was performed.
