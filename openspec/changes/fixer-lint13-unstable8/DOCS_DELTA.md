# DOCS_DELTA

No documentation updates required. This is a lint-only annotation change with no user-facing
behavior or architectural impact.

## Decisions

- Opt-in scope: method-level `@OptIn(UnstableApi::class)` on the private `bindVideo` method,
  the only place that calls the unstable `ExoPlayer.Builder.setTrackSelector`. A class-level
  annotation was avoided so the opt-in does not cover unrelated code, and no caller needs the
  marker.
