# ADR-070: Local FFmpeg extension for APE and WMA

## Status

Accepted and implemented. The focused run-3 default-GPU emulator retest (Android 16/API 36, x86_64) passed APE (MAC 3990) playback and seeking with zero decode errors, and generated WMA v1/v2 playback in Automatic mode. Offline packet validation matches ffprobe (APE 37/37, generated WMA v1/v2 431/431 each). WMA Pro has no fixture and remains unverified; WMA Lossless and WMA Voice are intentionally unsupported.

## Context

ssilencce shipped `org.jellyfin.media3:media3-ffmpeg-decoder:1.9.0+1`, whose native build enables
only flac/alac/pcm_mulaw/pcm_alaw/mp3/aac/ac3/eac3/dca/mlp/truehd. Musicolet also plays Monkey's
Audio (APE) and Windows Media Audio (WMA v1/v2/Pro in ASF). APE and WMA need decoders that the
packaged artifact lacks, and Media3's JNI bridge does not pass `bit_rate`, `block_align` or
`bits_per_coded_sample`, which FFmpeg's APE and WMA decoders require. No Media3 extractors exist for
the APE or ASF containers.

## Decision

- Vendor a local Android library module `lib-decoder-ffmpeg` with the Media3 1.10.1 decoder-extension
  Java sources (Apache-2.0) and a locally built FFmpeg 6.0.1 JNI library.
- Build FFmpeg with the previous Jellyfin decoder set plus `ape`, `wmav1`, `wmav2`, `wmapro`, using
  `--disable-gpl --disable-nonfree` (LGPL-2.1-or-later only), for arm64-v8a, armeabi-v7a, x86 and
  x86_64; check in the stripped, 16 KB-page-aligned `libffmpegJNI.so` files.
- Extend the JNI initialization with bit rate, block alignment, bits per coded sample, raw sample
  rate and channel layout. Select WMA variants through `Format.codecs` (`wmav1`/`wmav2`/`wmapro`);
  pass the WAVEFORMATEX plus a small parameter block through `Format.initializationData`.
- Add `ApeExtractor` (Monkey's Audio descriptor/seek table/frame demux) and `AsfExtractor` (ASF
  header objects, WAVEFORMATEX/WAVEFORMATEXTENSIBLE, packet payloads, WMA frame re-chunking, packet
  seek table), registered before Media3's default extractors. The external-audio mini player uses
  the same factory so files opened from other apps are demuxed without replacing the main queue.
- All flavors ship the module. The four checked-in stripped native libraries total about 6.38 MB,
  roughly 538 KB (525 KiB) more than the Jellyfin 1.9.0+1 libraries; these are native-library
  sizes, not measured packaged APK growth.

## Consequences

- APE (3.98+) and WMA v1/v2/Pro become playable and `.ape`/`.wma` files are indexed only when a
  usable decoder is present (bundled FFmpeg for APE; platform MediaCodec or bundled FFmpeg for
  WMA); WMA Lossless and WMA Voice remain unsupported. APE/WMA opened from other apps also play in
  the external-audio mini player.
- The repository now carries native binaries; rebuilding them requires NDK 26.1.10909125, CMake and
  an MSYS2/POSIX host. The recipe is in `lib-decoder-ffmpeg/README.md`.
- The FFmpeg portion is built from FFmpeg 6.0.1 without GPL/nonfree components
  (LGPL-2.1-or-later) and statically linked into `libffmpegJNI.so`. The app itself is GPL-3.0.
  Distribution/relinking compliance has not been legally reviewed.
- ADR-059's statement that APE/WMA remain unplayable is superseded.

## Decisions

- APE support starts at file version 3980 (Monkey's Audio 3.98, 2005). Older variants use a
  different bit-table layout and are rejected explicitly rather than decoded incorrectly.
- APE packet starts are 4-byte aligned, so the aligned end of one packet can hold up to 6 bytes of
  the next packet. The sequential reader reuses that overlap from the immediately preceding frame;
  if the cursor is ahead for any other reason (seek, missing predecessor, unexpected overlap) it
  returns `RESULT_SEEK` to the frame's aligned position. The synthesized packet header and
  extradata are unchanged.
- ASF uses the Maximum Data Packet Size as the default packet length (the minimum is kept for
  validation) and handles the WMA Pro `decode_flags & 0x6 == 0x6` frame-length case by subtracting
  two bits, matching FFmpeg's `ff_wma_get_frame_len_bits`.
- WMA Lossless (0x0163) and WMA Voice (0x000A) are not advertised and are rejected with explicit
  unsupported-codec messages; no decoder support is added.
- WMA decoder parameters travel as `Format.initializationData[1]` (block align at offset 0, bits per
  coded sample at offset 4); APE uses a 4-byte bit-depth block at offset 0. Index 0 carries the APE
  extradata or the complete ASF WAVEFORMATEX/WAVEFORMATEXTENSIBLE: the vendored decoder slices the
  FFmpeg-specific bytes, while a platform MediaCodec decoder sees a normal CSD.
- The scanner and song-info screen keep using `BundledFfmpegProbe`, so a stripped or incompatible
  native build degrades to "decoder missing" instead of failing playback.

## Native library size delta

Measured stripped `libffmpegJNI.so` sizes (bytes), not packaged APK sizes:

| ABI | Jellyfin 1.9.0+1 | This build | Delta |
|---|---:|---:|---:|
| arm64-v8a | 1,462,200 | 1,572,600 | +110,400 |
| armeabi-v7a | 1,360,588 | 1,466,812 | +106,224 |
| x86 | 1,468,228 | 1,669,208 | +200,980 |
| x86_64 | 1,554,928 | 1,675,128 | +120,200 |
| **Total (4 libraries)** | **5,845,944** | **6,383,748** | **+537,804 (~525 KiB)** |

These rows compare native-library bytes only. Packaged APK growth was not measured and is
generally smaller because APK entries are compressed.

## Verification notes

- Implementation-worker compile gate: `:app:compileGithubDebugJavaWithJavac` (Kotlin + Java) passed in that worker.
- `llvm-nm` on the built `libavcodec.a` confirms `ff_ape_decoder`, `ff_wmav1_decoder`,
  `ff_wmav2_decoder` and `ff_wmapro_decoder`; `strings` on the stripped `.so` confirms the same
  decoder names and the JNI `ffmpegHasDecoder` symbol.
- `llvm-readelf -d` shows only platform libraries (`libandroid`, `liblog`, `libm`, `libdl`, `libc`);
  LOAD segments are 0x4000-aligned (16 KB page support).
- Run-3 emulator QA (Android 16/API 36, x86_64 AVD) played FFmpeg-generated WMA v1/v2 to
  completion in Extensions mode. `luckynight.ape` (MAC 3990) played via the external-audio mini
  player with AudioTrack output but logged 35 startup `Invalid data found` errors from
  `avcodec_send_packet` before recovering.
  The real-world `luckynight.wma` sample is WMA Lossless (ASF codec tag 0x0163), whose rejection is
  intentional rather than an ASF v1/v2/Pro defect. WMA Pro has no fixture and remains unverified.
- Format-fixer offline validation: the patched APE packet state machine produced 37/37 packets
  byte-identical to ffprobe on `luckynight.ape`, and the ASF parser produced 431/431 byte-identical
  packets for each generated WMA v1 and v2 fixture. WMA Pro is source-reviewed against FFmpeg 6.0
  only. The focused default-GPU emulator retest passed APE playback/seeking with zero invalid-data errors and WMA v1/v2 playback. See `runtime/verify/results/run3/FOCUSED_RETEST.md`; this supersedes the initial APE failure above.

## Related

- ADR-017 (FFmpeg ALAC decoding), ADR-059 (extra audio container extractors; its APE/WMA-unplayable
  consequence is superseded by this ADR), ADR-024 (TagLib metadata).
- `openspec/changes/ffmpeg-ape-wma/`.
