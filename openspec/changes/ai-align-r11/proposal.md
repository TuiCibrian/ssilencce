# ai-align-r11 — F4 v2 "Sync with AI" for plain lyrics

## Why

Songs that only have plain (unsynced) lyrics can now be aligned with the user's own text and a
cloud transcription provider that returns word timestamps. The user's words and line order must
never be rewritten; only line start times are added so the existing sync editor can review and
save them.

## What Changes

- New pure alignment algorithm `AiLyricsAligner` (off the main thread, bounded token caps):
  normalizes user lines and recognized words (case, accents, punctuation), aligns them with a
  global dynamic-programming pass, anchors reliable lines on matched word starts, interpolates
  unreliable lines between reliable neighbours, flags them for review, rejects results where
  fewer than half the lines match, and returns `NoTimestamps` for text-only answers.
- `AiLyricsTranscriptionManager` reuses its single-job pipeline, network/metered confirmation,
  cancellation and stage reporting for alignment requests (`requestAlignment`), with its own
  per-song `alignmentStates` (`Running`/`Review`/`Error`) kept in memory until consumed.
- "Sync with AI" entry in the lyrics three-dots menu (only when AI lyrics is configured and the
  displayed lyrics are plain, with the plain lyrics source tracked on `LyricsUiState.Plain`) and
  a "Sync with AI" button in the existing sync editor (only when configured and all lines are
  still unstamped).
- The alignment result opens in the existing sync editor: lines are pre-populated with times,
  interpolated lines are marked "Needs review", the source selector switches to the source the
  plain lyrics came from, and saving offers that source first (including in-app/Downloaded
  lyrics). The editor shows running stages with Cancel and typed errors (no timestamps, lyrics do
  not match the audio, provider errors) with Retry.
- English strings only in `values/strings.xml`; no Room, version, test or dependency changes.
