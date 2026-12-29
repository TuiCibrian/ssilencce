# DOCS_DELTA

Product docs stay behaviorally accurate: this is a bug fix that restores the already documented
MP4 gallery/share delivery. Only the implementation-detail entries needed wording updates; the
parent authorized applying exactly these two `docs/CODE_MAP.md` bullets in this worktree (done).

## `docs/CODE_MAP.md` (applied in this worktree)

Replace in the `data/local/edits/EditMediaExporter.kt` **Responsibilities** bullet:

- `MP4 metadata read-back/validation` -> `MP4 metadata read-back/validation (rotation-aware size, codec, duration and audio checks)`

Replace in the `data/local/edits/EditExportFiles.kt` **Responsibilities** bullet:

- `MediaStore inserts into Movies/ssilencce or Pictures/ssilencce (API 29+, pending, rollback)` -> `MediaStore inserts into Movies/ssilencce or Pictures/ssilencce (API 29+, pending, published-row verification, rollback)`

## `docs/FEATURES.md`

No change. Section 7 already documents the Video/GIF exports, `Movies/ssilencce` /
`Pictures/ssilencce` destinations, MediaStore on Android 10+, the FileProvider share sheet and the
temporary-file cleanup; the fixed behavior is exactly that documented behavior.

## `docs/MISSING_FEATURES.md`

No change. No missing feature was implemented here; an existing export path was repaired.

## ADRs / `docs/agents/domain.md` / `AGENTS.md`

No change and no new ADR. The fix stays inside ADR-080 (Media3 Transformer MP4 export, MediaStore
save, FileProvider share, temp cleanup); it does not alter stack, layering, storage model or
packaging. ADR count is unchanged.

## Decisions

- Accept the requested width/height in either orientation during MP4 read-back instead of swapping
  based on `METADATA_KEY_VIDEO_ROTATION`. The emulator encoder writes a landscape coded stream
  (1920x1080) plus a 90 degree display matrix for the portrait request; AOSP reports the coded size
  and the rotation separately, while some device stacks may already report display-oriented values.
  Either-order matching is correct for both conventions, and every edit format is portrait or
  square, so a swapped match cannot hide a wrong resolution. Codec, duration, audio presence, AAC
  rate and the song-video warning keep their previous strictness.
- Keep the rotated MP4 as encoded: players and MediaStore honor the container rotation matrix
  (QA ffmpeg decode showed the correct 1080x1920 display). Re-encoding to remove rotation would
  add a render pass, change the verified duration repair and risk quality/time regressions.
- Require the MediaStore `IS_PENDING` -> `0` publish update to affect the inserted row. A hidden
  pending row (for example a lost ownership race) must roll back and report failure, never show
  "saved" without a gallery item.
- The completed `cache/edit_export` file is still caller-owned and deleted after delivery
  (success or failure) per ADR-080; a successful MediaStore copy and the staged `cache/share/`
  FileProvider copy are independent of that deletion. Cancellation and rollback paths are
  unchanged.
