# merger-lyrics12b — merge lyrics-status-fw12b into integrated run-12 tree

## Why
Run-12 fix wave 2 moved the lyrics status out of the ID3 genre frame: `TCON`
carries the real genre again and the status lives in `TXXX:LYRICS_STATUS`,
plus a new Lyrics status library section. That patch (`lyrics-status-fw12b`)
was authored before the integrated wave-2 changes (dl-owned-fw12b,
dl-pick-fw12b, artist-split-fw12b), so it must be merged on top without
losing either side.

## What Changes
- Apply `lyrics-status-fw12b.patch` with `git apply --3way`, preserving all
  of its files unchanged (LyricsStatus/`tagValue`, catalog `genres`, TXXX
  codec, `LyricsStatusIndexStore`, genre exclusion, Compose Lyrics status
  section, navigation entry, strings, Koin bindings).
- Resolve the single conflict in `Id3DownloadTagWriter.kt` keeping BOTH
  sides: the integrated Review & edit overrides (`editedFields` genre wins),
  chosen-cover handling (`coverJpeg` / `localCoverPath` in verify), the
  multi-value artist join with the configured separator (`TPE1` via
  `TagSplitPolicy.joinForWriting`), and the patch convention (`TCON` = real
  genre joined with the configured separator, lyrics status in
  `TXXX:LYRICS_STATUS`, read-back verification updated for both).
- No redesign, no Room schema change, no new preferences.
