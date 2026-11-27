# Tasks: Configurable album-merge strategy

## 1. Grouping policy

- [x] 1.1 Add `AlbumMergeField` enum and `AlbumGroupingPolicy` (identity key, group key, synthetic
  stable id, bounded id cache).
- [x] 1.2 Add `Preferences.albumMergeByName` and `Preferences.albumMergeFields`; defaults keep the
  current grouping.
- [x] 1.3 Apply the policy in `RealAlbumRepository` (list, search, detail by id, similar albums).

## 2. Consistency

- [x] 2.1 Use the same grouping for album-weighted smart shuffle.
- [x] 2.2 Resolve merged album ids for album detail, covers, shortcuts and Android Auto through
  `repository.albumById`; song > Go to album uses the song's group id.
- [x] 2.3 Keep MediaStore artwork working for merged albums (opening song album id).

## 3. Settings UI

- [x] 3.1 Add the Library preferences category/rows, arrays and English strings.
- [x] 3.2 Refresh the library when the preference changes; show the selected fields in the summary.

## 4. Documentation

- [x] 4.1 Write `DOCS_DELTA.md` with the bullets for FEATURES, MISSING_FEATURES, CODE_MAP,
  AGENTS.md and the ADR-066 text.

## 5. Verification

- [x] 5.1 `powershell -NoProfile -ExecutionPolicy Bypass -File .orchestra\build-gate.ps1` passes.
- [x] 5.2 Self-review the diff (no debug code, no unrelated edits) and ktlint format.
