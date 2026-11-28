# Proposal: Skip already tagged songs during ReplayGain calculation

## Why

The ReplayGain calculator always measures and rewrites every selected song, even when a song
already carries valid ReplayGain tags. Users who only want to fill in missing tags must either
re-measure an entire library or select songs manually.

## What Changes

- Add a persisted `replay_gain_skip_existing_tags` preference (default `false`, which keeps the
  current recalculate-everything behavior).
- Expose the option as a **Skip already tagged songs** switch in the ReplayGain card of the
  Equalizer screen and as a switch on the ReplayGain calculation screen before the scan starts.
- When enabled, a song whose resolved tags contain a valid track gain is counted as skipped and is
  not decoded, measured or rewritten.
- Report the skipped count in the scan progress and result (`N skipped, already tagged`).
- Keep the album rule: album gain is still written only for a complete, fully measured album. A
  Skip that leaves an album partially measured preserves any existing album gain/peak tags on the
  measured files and never writes newly computed album values for that album.
- Invalidate the playback ReplayGain tag cache after successful calculation writes so a later scan
  in the same process sees the new tags.
- No Room migration, dependency or version change.

## Impact

- New: OpenSpec change; `replay_gain_skip_existing_tags` preference.
- Modified: `ReplayGainScanner`, ReplayGain scan ViewModel/Activity, ReplayGain card,
  `Preferences`, English strings and docs.
