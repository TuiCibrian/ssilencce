# Tasks: Skip already tagged songs during ReplayGain calculation

## 1. Persistence and scanner

- [x] 1.1 Add the `replay_gain_skip_existing_tags` preference (default `false`) to
  `util/Preferences.kt`.
- [x] 1.2 Add the skip-existing option to `ReplayGainScanner`, resolving existing tags through
  `ReplayGainTagExtractor`/`ReplayGainTagResolver`; count skipped songs and keep the album rule
  intact.
- [x] 1.3 Invalidate the ReplayGain tag cache after successful calculation writes.

## 2. UI and state

- [x] 2.1 Add the skipped count to the scan progress/result model and ViewModel state, including
  cancellation.
- [x] 2.2 Show the switch and skipped count on the ReplayGain calculation screen; require the
  Calculate tap instead of auto-starting so the choice can be made first.
- [x] 2.3 Add the **Skip already tagged songs** switch to the ReplayGain card in the Equalizer
  screen.

## 3. Strings, docs and verification

- [x] 3.1 Add English strings next to the existing ReplayGain strings.
- [x] 3.2 Write `DOCS_DELTA.md` for the docs agent.
- [x] 3.3 Run the compile gate until green and self-review the diff.

## Verification

- [x] `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1`: PASS.
- [x] `scripts/ktlint.ps1 format` on the changed Kotlin files: PASS (no changes).
- [x] Self-review: no debug code, unused imports or unrelated edits; only the ReplayGain scan,
  Equalizer ReplayGain card, preferences, strings and OpenSpec files changed.
