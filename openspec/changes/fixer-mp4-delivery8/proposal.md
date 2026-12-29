# Fixer: MP4 edit delivery

## Why

Gate4 fixed the Media3 image-input duration, so ED2/ED3 now encode a complete, playable MP4
(15.07 s audio-bearing; 15.57 s no-audio; H.264/AAC, portrait 1080x1920 display). Runtime QA still
saw Save to gallery delete the finished `cache/edit_export` MP4 without a `Movies/ssilencce` file or
MediaStore video row, and Other apps finish without opening the chooser, while PNG/GIF delivery
worked on the same build.

Root cause (source diagnosis; no parent diagnosis existed): the software AVC encoder satisfies the
portrait request by encoding a landscape stream plus a rotation matrix. The captured file has
`avc1`/`tkhd` 1920x1080 and a -90 degree display matrix (displayed 1080x1920). Android's
`MediaMetadataRetriever` reports the coded size from `kKeyWidth`/`kKeyHeight` (1920x1080) and the
rotation separately (`METADATA_KEY_VIDEO_ROTATION` = 270). `EditMediaExporter.validateMetadata`
required the requested display size (1080x1920) exactly, so the export was rejected with
`Unexpected size 1920x1080`. `exportVideo` then deleted the output in its failure path
(`keepOutput` stayed false), so `ImageEditorViewModel.deliverMedia` never ran: no MediaStore insert,
no staged FileProvider share, no chooser.

## What Changes

- `EditMediaExporter` reads `METADATA_KEY_VIDEO_ROTATION`, carries it in `EditVideoMetadata` and
  logs it.
- Size validation accepts the requested width/height in either orientation (a 90/270 degree coded
  orientation is the same requested output). Codec, duration, audio presence/rate and the
  song-video warning path are unchanged.
- `EditExportFiles.saveToGalleryQ` verifies the `IS_PENDING` 1 -> 0 publish update actually touched
  the inserted row; an unpublished (hidden) row now fails and rolls back instead of being reported
  as a successful save.
- No changes to the image-duration fix, classic async Create edit visibility, PNG/GIF paths, draft
  metadata, cancellation cleanup, MIME (`video/mp4`), FileProvider staging, read grant, ClipData or
  chooser construction.
