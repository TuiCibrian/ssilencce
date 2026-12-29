# Tasks: edit-quality

- [x] Add `ShareCardCovers` (preview 512 px / export <=2048 px, INEXACT, software bitmaps,
      uncached export bitmaps that callers can recycle).
- [x] Image editor: preview uses the small loader, exports load the full-quality cover.
- [x] Image editor: pass the full-quality cover to PNG, MP4, GIF and Instagram story renders.
- [x] `ImageEdit` gains an optional `fullCoverImage` file reference (backward-compatible JSON).
- [x] `ImageEditStore`: store/prune the full-quality (<=2048 px) draft cover next to the 512 px
      thumbnail, with atomic writes and stale-snapshot merge.
- [x] Image editor: background full-cover prefetch for the open draft and an on-export stored copy
      for sources that are no longer reachable; the live source wins for the current song.
- [x] Lyric card sheet: export PNG with the full-quality cover, keep the 512 px preview.
- [x] Verify the remaining surfaces: recap row covers (~97 px on a 1080 page from 320/512 px
      sources) and the profile card avatar (~178 px from the stored 512 px avatar) were already
      supersampled; no change needed.
- [x] Compile gate green.
- [x] Self-review diff.
