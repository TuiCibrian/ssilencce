# docs-sync-fw12c — Run 12 fw12c final documentation pass

## Why

Run 12 received ten integrated fix-wave workers plus follow-up merger/fixer and
fw2 work after `docs-sync12`. Their behaviour and architecture changes were
recorded only in each worker's `openspec/changes/<slug>/DOCS_DELTA.md`; the
maintained docs (`docs/CODE_MAP.md`, `docs/FEATURES.md`, `AGENTS.md`,
`docs/agents/domain.md`, ADRs) still describe the earlier run-12 snapshot and
several superseded behaviours (Lyrics status navigation, default-off tag
splitting, 26 dp repeat badge, old seek-cancel target, thumbnail-only Now
Playing covers, cover-only song videos, downloads without review/destination/
ownership/hardening details).

## What Changes

- Apply the reconciled behaviour and architecture deltas to `docs/CODE_MAP.md`
  (new per-file entries and updated existing entries for the run-12 fw12b/fw12c
  changes), `docs/FEATURES.md` (user-facing behaviour updates across Playback,
  Lyrics, Library, Search, Now Playing, Downloads, Metadata and Backup),
  `AGENTS.md` (condensed Repository Code Map) and `docs/agents/domain.md`
  (ADR count/range and summaries).
- Add `docs/architecture/ADR-086-extra-tags-index.md` for the shared per-song
  extra-tags index (Tags section + sort-name search + custom-tag editing) and
  amend ADR-085 (run-12 fw2/fw3 download changes) and ADR-072 (run-12 fw3
  foreground-start handling).
- Replace the temporary Lyrics status navigation wording with the Tags
  section (saved `lyrics_status` tokens migrate to `tags`).
- Record no source, version, metadata, contributor, README, locale, test or
  device changes; docs-only worker. Record the applied changes and decisions in
  `openspec/changes/docs-sync-fw12c/DOCS_DELTA.md`.
