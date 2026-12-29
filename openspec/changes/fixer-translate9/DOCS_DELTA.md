# Docs delta — fixer-translate9 (R9-R4-2 marker alignment)

## docs/FEATURES.md — Section 3 (Lyrics), automatic translation bullet

In **Automatic lyrics translation (github/playstore)**, replace:

> and translates on-device with ML Kit Translation as a whole-song batch: the non-blank lyric lines are joined and mapped back to their original positions (blank/instrumental lines stay blank), the text is chunked on line boundaries only when the per-request character budget requires it, and a request whose line count does not match falls back to per-line translation with the previous/next line as context, so results always stay aligned with the original lyrics. Debug builds log how many ML Kit requests a song needed.

with:

> and translates on-device with ML Kit Translation as a whole-song batch: each non-blank lyric line is prefixed with a numbered marker (for example `[1] text`) because ML Kit 17.0.3 does not preserve line breaks, and the response is split back by marker number instead of by line count (blank/instrumental lines stay blank), so a 40-line song needs one request; the text is chunked on line boundaries only when the per-request character budget requires it, and only a chunk whose markers are lost falls back to plain per-line translation for that chunk (no per-line context round trips), so results always stay aligned with the original lyrics. Debug builds log the whole-song attempt, any marker-loss fallback and how many ML Kit requests a song needed.

The rest of the bullet (language identification, model-size confirmation, Wi-Fi policy, JSON cache, failure messages, flavor split, manual translation availability) is unchanged.

## docs/CODE_MAP.md — update existing entries

`src/mlkit/java/com/ssilencce/data/local/translation/WholeSongLyricsTranslator.kt`:

- **Responsibilities:** Keep blank lines unchanged; prefix each non-blank line of a chunk with a numbered marker (`[1] `) and pack the marked lines into chunks on line boundaries under a conservative 4000-character budget (marker overhead included); split the translated response by marker number, tolerating one or two ASCII/full-width/CJK/curly brackets, whitespace/NBSP around the number, any Unicode decimal digits, and markers moved to the end of their translated line; assign each segment to its original line by marker index; when a chunk's markers are missing, duplicated, out of range or leave a line blank, translate that chunk with one plain request per line (no per-line context); count requests and log marker-loss fallback in debug builds; always return exactly one string per input line.

`MlKitLyricsTranslationEngine.kt` entry:

- Replace "whole-song batched translation through `WholeSongLyricsTranslator`, per-line context fallback on a line-count mismatch, debug request-count log" with "whole-song marker-aligned translation through `WholeSongLyricsTranslator`, plain per-line fallback only for a chunk whose markers are lost, and a debug log of the whole-song attempt plus the total request count".

`data/local/translation/LyricsTranslationEngine.kt` entry:

- In the translation responsibility, say marker-aligned whole-song translation returning exactly one result per input line (blank lines unchanged); the rest of the entry is unchanged.

## docs/MISSING_FEATURES.md

No change; no translation gap was listed.

## docs/agents/domain.md

No change; no ADR or doc-reference count changes.

## AGENTS.md — Repository Code Map

- **Tech Stack** bullet (**On-device translation**): replace "chunks only on line boundaries under a 4000-character budget and falls back per line with neighbour context when a request line count mismatches" with "prefixes each non-blank line with a numbered marker because ML Kit does not preserve line breaks, chunks only on line boundaries under a 4000-character budget and falls back to plain per-line translation only for a chunk whose markers are lost".
- **Repository Code Map → `data/local/`** bullet: replace "whole-song batching with debug request counts and per-line context fallback" with "numbered-marker whole-song batching with debug request counts and per-chunk plain fallback".

## Decisions

- **Marker-first, no line-count split.** ML Kit 17.0.3 collapses batched newlines (R9-R4-2: 81 calls for a 40-line song), so the translator no longer splits by line count. Every non-blank line is sent as `[n] text` and the response is segmented by marker index. The 4000-character budget now includes marker overhead; chunking still happens only on line boundaries.
- **Lenient marker parsing.** The engine can add whitespace, widen brackets or localise digits, so parsing accepts extra/full-width/CJK/curly brackets, whitespace/NBSP around the number and any Unicode decimal digits; each marker number is validated against the expected range and duplicates are rejected. Prefix and suffix marker placement are both accepted because the engine may move a marker to the end of its translated line.
- **Per-chunk fallback only.** If a chunk loses its markers (missing/duplicate/out-of-range/blank segment), only that chunk is translated with one plain request per line. The old per-line context round trip is removed, so the worst case is `chunks + lines` requests instead of `2N + chunks`; a normal 40-line song stays at one request.
- **Debug logs kept and clarified.** The engine logs the whole-song attempt (line/character count) and the total ML Kit call count; the translator logs marker-loss fallback. No polling or background work is added.
- **Unchanged contracts.** The saved JSON document shape, the manual editor and per-line manual precedence, the `LyricsTranslationEngine` contract and the fdroid `src/nomlkit` no-op engine are unchanged. No Room, preference or strings change.
- **No new ADR.** Internal alignment fix inside the existing flavor-isolated ML Kit path (ADR-081 flavor boundary); no architectural, schema, storage or UI-contract change.
