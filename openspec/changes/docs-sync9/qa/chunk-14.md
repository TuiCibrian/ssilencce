# QA chunk 14 — Image editor and export dimensions/sharpness

Fresh opencode session. Run only this chunk.

## Mandatory environment

`ssilencce-mcp` only; `C:\Users\geode\Documents\Repos\ssilencce-wt\_integration9\scripts\mcp-emulator.ps1` invocation only (`-no-audio`, default GPU); no
other AVD/PC audio. Mute before playback and after relaunch. Evidence:
`_integration9\runtime\verify\results\run9\chunk-14\`.

## Preconditions

One song with a high-resolution embedded/folder cover (≥1000 px; also prepare a ~4000 px source),
and a short MP4 clip for the video background. Use gallery/share outputs only in runtime evidence.

## Cases

1. **Editor basics.** Open Create edit from Now Playing and from the lyrics sheet; switch templates,
   format, text/lines/background; reopen the last draft. **Expected:** preview edits apply; draft
   reopens with the same cover/palette/lines/audio; no crash; history delete works.
2. **PNG quality/dimensions.** Export Image from the ≥1000 px source; pull the PNG and inspect
   dimensions/pixels. **Expected:** 1080 px wide in the chosen aspect; content is sharp (no 512 px
   upscale), artwork honours the native/bounded 2048 px path; gallery/share destination correct.
3. **MP4 quality/dimensions.** Export Video (with and without audio) from the same source; probe the
   MP4 (`MediaMetadataRetriever`/ffprobe). **Expected:** 1080-wide chosen format, H.264 30 fps,
   AAC 48 kHz when audio on; duration bounded by the selected range/60 s; frames show the same sharp
   cover; no temp files after success/failure/cancel.
4. **GIF + export sheet.** Export GIF; open the export destination sheet and switch formats.
   **Expected:** GIF ≤10 s/≤8 MiB, silent, dimensions at the chosen 1080-wide format; sheet chips,
   No audio/video-source switches and Instagram/Save/Other apps destinations render once with no
   duplicate sheet.
5. **Bounded decode of ~4000 px source.** Use the ~4000 px cover; repeat PNG plus one video frame and
   watch memory/logcat. **Expected:** decode stays bounded (≤2048 px per the implementation, no OOM,
   no crash), output remains 1080 and sharp; source-only full-cover fallback works after the source
   is removed.

## Result

`notes.md` with exact dimensions/codecs/byte sizes, logcat memory excerpt and evidence. FAIL IDs
`R9-14-<n>`.
