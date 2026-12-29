# Proposal: Translation selection on display

## Why

The lyrics-translate worker documented that manual translations are drawn only when the
resolved lyrics have no embedded translation. That precedence hides a user-saved
target-language edit for any song whose lyrics already carry an embedded translation.

## What Changes

- In the shared synced lyrics renderer, a nonblank manual/cache translation for a line wins
  over the embedded source translation and is drawn under the original line.
- The embedded translation is only drawn where that line has no manual translation, so both
  sources are never shown together for the same line.
- `Show translation` keeps controlling both sources; karaoke highlighting stays on the
  original line. The plain renderer keeps drawing manual/cache translations under each line.
- No cache, network, download, backup, flavor, preference, dependency, test, version, schema
  or runtime-behavior change; songs without manual translations keep the previous display.
