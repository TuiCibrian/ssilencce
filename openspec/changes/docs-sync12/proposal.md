# Proposal — docs-sync12

## Why

Run 12 integrated the in-app downloads feature (dl-contracts, dl-contracts2,
dl-lame-encoder, dl-metadata, dl-tags-lyrics, dl-youtube, dl-pipeline, dl-ui,
dl-wiring, fixer-lame-size12, fixer-lint12-encoder, merger-pipeline12,
merger-ui12, merger-yt12) and left only per-worker `DOCS_DELTA.md` records.
The maintained documentation must reflect the reconciled, revision-2 behavior —
Deezer public API + throttled/cached song.link metadata, YouTube Music audio
via NewPipeExtractor, local LGPL LAME encoder, Room v12, WorkManager pipeline —
and must not carry the superseded wave-0 Spotify Web API / credential claims.

## What changes

- `docs/CODE_MAP.md`: appended run-12 section with per-file entries for every
  new download source/module file and "Updated" bullets for significantly
  changed existing files (database, build, preferences, navigation, settings).
- `docs/FEATURES.md`: new Downloads section (github/fdroid only) plus the
  flavor-differences note.
- `docs/MISSING_FEATURES.md`: record downloads as ssilencce-only (no Musicolet
  gap existed or closes); no other gap change.
- `AGENTS.md`: condensed map/build/flavor/Room notes for downloads and
  `:lib-encoder-lame`; ADR range to ADR-085.
- `docs/agents/domain.md`: ADR count 84 → 85 and the ADR-085 summary.
- `docs/architecture/ADR-085-*.md`: new ADR recording the downloads decision;
  explicitly supersedes the obsolete Spotify-credential guidance in the wave-0
  delta (no ROADMAP7A document exists in this repo).

No app/source, dependency, version, locale, test, history, metadata,
contributor or top-level README change.
