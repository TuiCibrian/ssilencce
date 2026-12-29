# DOCS_DELTA — merger-lyrics12b

This worker only merged `lyrics-status-fw12b.patch` (applied with
`git apply --3way`) onto the integrated run-12 tree. All doc edits for the
feature itself are already written in the patch's own delta — apply that
file unchanged:

- `openspec/changes/lyrics-status-fw12b/DOCS_DELTA.md` — apply as-is
  (FEATURES TCON/TXXX replacement and Lyrics status section bullet,
  CODE_MAP entries, ADR-085/AGENTS sync notes, contract changes:
  `LyricsStatus.tconValue` -> `tagValue`, `DownloadTagWriter.verify`
  optional `lyricsStatus` parameter, `DownloadTrackMetadata.genres`).

## Merger-specific notes for the docs agent

- `docs/CODE_MAP.md` — `data/download/Id3DownloadTagWriter.kt` entry: the
  merged writer keeps the integrated responsibilities (artists `TPE1`
  joined with the configured multi-value separator via
  `TagSplitPolicy.joinForWriting`, chosen-cover `APIC` handling, verify
  requires `APIC` when `coverUrl` or `localCoverPath` is set) and gains
  the patch responsibilities (`TCON` = real genre from catalog `genres`
  joined with the configured separator or the review-edited genre,
  `TXXX:LYRICS_STATUS` frame, read-back checks for both).
- `AGENTS.md` — no additional wording beyond the patch delta; the
  `data/download/` summary keeps describing `Id3DownloadTagWriter` as the
  hand-written ID3v2.3 writer (its `TCON`/`TXXX` behaviour is spelled out
  in the patch delta).
- No new ADR: the TCON -> TXXX convention decision is documented in the
  patch delta (ADR-085 addendum territory); the merger introduced no
  architectural decision of its own.

## Decisions

- The only `--3way` conflict was the import block of
  `Id3DownloadTagWriter.kt`. Resolution keeps BOTH imports
  (`TagSplitPolicy` from the integrated side, `DownloadEditedField` from
  the patch); every other hunk merged cleanly and already contained both
  sides (integrated `TPE1` join + `localCoverPath` APIC verify check,
  patch `expectedGenre`/`genreSeparator` + `TXXX` write/read-back).
  No other file was hand-edited.
- Genre joining kept exactly as authored on each side: `TPE1` uses
  `TagSplitPolicy.joinForWriting` (integrated), `TCON` catalog genres use
  the patch's `genreSeparator()` (first configured separator, `;` -> `"; "`,
  `,` -> `", "`). Both read `Preferences.tagSplitSettings`; unifying the
  two helpers was out of scope ("no redesign").
- Chosen-cover handling is unchanged: the caller supplies `coverJpeg`
  (including gallery picks via `localCoverPath`); the writer's
  `coverJpeg ?: fetchCoverJpeg(coverUrl)` order and the verify-time APIC
  requirement for `coverUrl`/`localCoverPath` are the integrated ones.
- Folder options (`outputRootPath`, `createAlbumFolder`,
  `createArtistFolder`, `ownedLibraryPath`) live in
  `DownloadTrackMetadata`/pipeline and were untouched by the conflict.

## Verification

- `shared2slot` 3-flavor compile gate green: github (compiled in the
  combined run; up-to-date on re-check), fdroid (executed, success after
  one infra OOM retry), playstore (executed with `--rerun-tasks`,
  success). Only pre-existing deprecation warnings.
- Touched-file formatter (`scripts/ktlint.ps1 format` on all 20 `.kt`
  files of the patch): no changes needed.
- No remaining `tconValue` references under `app/src`.
- No Room schema change, no new preferences, no strings beyond the
  patch's own `values/strings.xml` additions (applied unchanged).
