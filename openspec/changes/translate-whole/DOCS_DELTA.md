# Docs delta — translate-whole

## docs/FEATURES.md — Section 3 (Lyrics), update the automatic translation bullet

Replace in **Automatic lyrics translation (github/playstore)**:

> and translates on-device with ML Kit Translation.

with:

> and translates on-device with ML Kit Translation as a whole-song batch: the non-blank lyric lines are joined and mapped back to their original positions (blank/instrumental lines stay blank), the text is chunked on line boundaries only when the per-request character budget requires it, and a request whose line count does not match falls back to per-line translation with the previous/next line as context, so results always stay aligned with the original lyrics. Debug builds log how many ML Kit requests a song needed.

The rest of the bullet (language identification, model-size confirmation, Wi-Fi policy, JSON cache, failure messages, flavor split, manual translation availability) is unchanged.

## docs/CODE_MAP.md — update existing entries

`data/local/translation/LyricsTranslationEngine.kt`:

- **Responsibilities:** `isAvailable`, language identification, model presence/download, whole-song translation returning exactly one result per input line (blank lines unchanged), approximate size, `TranslationModelResult` (Ready/WifiRequired/Failed).
- **Outputs:** Detected language, translated lines positionally aligned with the input, model result.

`src/mlkit/java/com/ssilencce/data/local/translation/MlKitLyricsTranslationEngine.kt`:

- **Responsibilities:** Language identification, `TranslateRemoteModel` presence, Wi-Fi-aware model download, whole-song batched translation through `WholeSongLyricsTranslator`, per-line context fallback on a line-count mismatch, debug log of the request count, translator cleanup, unmetered-network check.
- **Related files:** `data/local/translation/LyricsTranslationEngine.kt`, `src/mlkit/.../WholeSongLyricsTranslator.kt`.

## docs/CODE_MAP.md — add this entry (after `MlKitLyricsTranslationEngine.kt`)

```text
- `src/mlkit/java/com/ssilencce/data/local/translation/WholeSongLyricsTranslator.kt` - Whole-song batching for the ML Kit engine.
  - **Purpose:** Translate a song's lyrics with as few engine requests as possible and map every result back to its original line.
  - **Responsibilities:** Keep blank lines unchanged; join the non-blank lines with `\n` and pack them into chunks on line boundaries under a conservative 4000-character request budget; split the translated chunk on line breaks and assign line by line when the count matches; on a count mismatch, translate each affected line with its nearest non-blank previous/next lines as context (keeping the middle line) and retry the line alone if the context request does not keep line breaks; count requests and log fallback activation in debug builds; always return exactly one string per input line.
  - **Inputs:** Original lyric lines and a suspend whole-text translation function.
  - **Outputs:** Translation list positionally aligned with the input; engine request count.
  - **Dependencies:** `android.util.Log`, `BuildConfig` (debug logging only).
  - **Consumed by:** `MlKitLyricsTranslationEngine`.
  - **Related files:** `src/mlkit/.../MlKitLyricsTranslationEngine.kt`, `data/local/translation/LyricsTranslationEngine.kt`.
  - **Notes:** `src/mlkit` only; fdroid (`src/nomlkit`) has no batching and still returns the input unchanged.
```

## docs/MISSING_FEATURES.md

No change; no translation gap was listed.

## AGENTS.md — Repository Code Map

- **Tech Stack** bullet: change "On-device translation: ML Kit Translation + Language Identification for `github`/`playstore` (`src/mlkit`)" to mention that automatic translation batches the whole song and falls back per line with context on a line-count mismatch. The existing "fdroid uses the no-op `src/nomlkit` provider" clause stays.
- **Repository Code Map → `data/local/`** bullet: mention the whole-song batching helper under `translation/WholeSongLyricsTranslator.kt` and that the engine returns one result per input line.

## Decisions

- **Whole-song request first, per-line fallback second.** The ML Kit path joins non-blank lines with `\n` and maps the split result by original index; blank/instrumental lines never reach the engine and are restored unchanged. This keeps the saved JSON, manual editor and per-line manual precedence untouched.
- **4000-character request budget.** A conservative per-request budget keeps chunks safely below the on-device engine's input limit and still fits a typical 40-line song in one request. Chunks are split only on line boundaries, never inside a line.
- **Context fallback uses the nearest non-blank neighbours.** Each affected line is sent together with its previous and next non-blank lines and the middle line is kept. If that request does not preserve the line breaks either, the line is translated alone, so the output list is always the same size as the input and lines are never dropped or shifted.
- **A single-line chunk is translated directly** (no context round trip).
- **fdroid is untouched.** `src/nomlkit` still has no ML Kit dependency and returns the input lines unchanged.
- **Debug-only logging.** The ML Kit request count and the fallback activation are logged only when `BuildConfig.DEBUG` is true.
- **No new ADR.** This is an internal change to an existing flavor-isolated engine (ADR-039-style source-set split already covers the flavor boundary); no schema, preference, storage or UI contract changes.
