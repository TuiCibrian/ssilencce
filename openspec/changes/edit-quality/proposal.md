# Image edits and share cards: full-quality covers

## Why

Exporting an image edit (PNG, MP4, GIF, Instagram story) or a lyric share card draws a 512 px
cover, itself produced by resampling a 2048 px copy, into a 1080 px canvas. A song with a
>=1000 px cover therefore looks visibly blurred or pixelated in the exported file, while the
same cover is sharp on the Now Playing screen. Recent edit drafts only kept the 512 px copy, so
reopening a draft could not recover the source quality either.

## What Changes

- New `ShareCardCovers` loader for edits and share-card renders. It loads the song artwork at its
  native resolution through the existing Coil fetchers (embedded tag, folder image, MediaStore
  art or online art), bounded to 2048 px with `Precision.INEXACT` (no upscaling, no
  intermediate 2048 -> 512 pass). Preview surfaces keep a 512 px bitmap.
- The image editor reloads the full-quality cover for every export target and builds the same
  card spec with it, so PNG, MP4, GIF and Instagram story exports share one sharp cover frame.
  Animated templates (Karaoke, CoverLoop) keep that cover for every frame.
- Recent edit drafts keep their 512 px cover as the thumbnail and, on the first export, store a
  full-quality copy capped at 2048 px. Exports prefer the live source when the draft belongs to
  the current song and fall back to the stored copy for drafts whose source is no longer
  reachable (other songs, deleted files). The stored copy is pruned with the draft.
- The lyric card sheet exports its PNG with the same full-quality loader; the preview stays
  small.
