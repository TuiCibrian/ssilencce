# Docs delta - fixer-translate9d (paired-id framing, R9-F2-1 performance)

## docs/FEATURES.md - Section 3 (Lyrics), automatic translation bullet

Replace the existing **Automatic lyrics translation (github/playstore)** bullet with:

> - **Automatic lyrics translation (github/playstore)** - **Translate automatically** detects the lyrics language with ML Kit Language Identification, asks for explicit confirmation showing the approximate model size (about 30 MB per missing model, Wi-Fi-only download default on and persisted) and translates on-device with ML Kit Translation as a whole-song batch: each non-blank line is framed with an opaque start/end numeric id pair (for example `[[1]] text [[41]]`, end ids above the start range) and a sentence terminator where needed, then mapped back strictly by id because ML Kit does not preserve line breaks. A line owns only the text bounded by its own pair; when ML Kit relocates the leading id to the end of the translated sentence, the adjacent pair is anchored by the text before it, while text on both sides, a missing/duplicated/out-of-range/empty id and a before-side line whose predecessor is unresolved are ambiguity, never order or a neighbour copy. Only the affected originals plus two lines on each side are re-requested with a rotated frame family when available; an adjacent identical translation for different source lines remains a generic ambiguity check, and only the still-ambiguous remainder after bounded repair falls back to plain per-line translation. Requests split only on line boundaries under the 4000-character budget (both ids and terminator overhead included); results use the same editable JSON cache and work offline, translator resources are closed, a missing model on a metered connection reports the Wi-Fi requirement, and `fdroid` hides the action and compiles the no-op `src/nomlkit` provider while manual translation and editing stay available in every flavor.

## docs/CODE_MAP.md - update the existing `WholeSongLyricsTranslator.kt` entry

Replace the **Responsibilities** line with:

>   - **Responsibilities:** Keep blank lines unchanged; frame each non-blank line of a chunk with a start/end opaque numeric id pair (`[[1]] ` ... ` [[41]] `) whose end ids sit above the start range, and add a sentence terminator when needed; split requests on line boundaries under a 4000-character budget (both ids and terminator overhead included); map each line only to the text bounded by its own pair, accepting the text immediately before an adjacent pair when ML Kit relocated the leading id after the translated line; treat text on both sides of a pair, a missing/duplicated/out-of-range/empty id and a before-side line whose predecessor is unresolved as ambiguity, never order or neighbour copies; re-request the ambiguous originals plus two lines on each side with a rotated frame family when available, keep the generic adjacent-identical-translation check, use plain per-line translation only for the still-ambiguous remainder, log counts only and return exactly one string per input line.

## AGENTS.md - Repository Code Map

Replace the **Tech Stack -> On-device translation** snippet with:

> - **On-device translation:** ML Kit Translation + Language Identification for `github`/`playstore` (`src/mlkit`); automatic translation frames each non-blank line with a start/end opaque numeric id pair and a sentence terminator because ML Kit does not preserve line breaks, maps strictly by id (missing/duplicate/out-of-range/empty ids are ambiguity, never order), anchors an adjacent pair whose leading id ML Kit moved after the text, re-requests only the affected originals plus a small merge window with a rotated frame when available, chunks only on line boundaries under a 4000-character budget and falls back to plain per-line translation only for the still-ambiguous remainder; `fdroid` uses the no-op `src/nomlkit` provider

Replace the **Repository Code Map -> `data/local/`** snippet:

> `src/mlkit/.../translation/WholeSongLyricsTranslator` (opaque-id, sentence-terminated whole-song batching with strict id mapping, bounded window repair, generic merge/duplicate checks and per-remainder plain fallback)

with:

> `src/mlkit/.../translation/WholeSongLyricsTranslator` (paired start/end opaque-id, sentence-terminated whole-song batching with strict id mapping, adjacent-pair anchoring, bounded window repair, generic duplicate checks and per-remainder plain fallback)

## docs/MISSING_FEATURES.md

No change; this closes an open QA performance finding, not a Musicolet gap.

## docs/agents/domain.md

No change; no ADR is added or superseded and the doc-reference count is unchanged.

## Decisions

- **Paired ids are the unit of ownership.** A line is exactly the text between its own start and
  end id; the pair cannot be confused with another line's id, and a source line number outside the
  frame is not a marker candidate.
- **Adjacent-pair anchoring handles the observed ML Kit relocation.** When the leading id moves
  after the translated sentence, the pair is adjacent and the text before it (bounded by the
  previous marker) is the line. A before-side mapping is invalidated when the previous line is
  unresolved, so a front-shifted frame cannot silently shift ownership.
- **Text on both sides is ambiguity.** A start id that landed inside its own line leaves text on
  both sides; it is repaired, never truncated. The old internal sentence-break heuristic is no
  longer needed because the pair, not punctuation, bounds the line.
- **Rotated frame per attempt when available.** Repair attempts start from the next bracket family,
  so a repeated model corruption is not normally re-requested with the identical surface form.
- **Bounded repair.** At most two grouped subset requests, then plain per-line translation only
  for the genuinely unresolved remainder. No per-line context and no change to the
  4000-character line-boundary chunking.
- **No runtime claim.** This worktree only compiles both Kotlin flavors; retest of the fixture is
  QA's job. No emulator/device operation was performed.
