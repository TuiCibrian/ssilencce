# Documentation delta — ffmpeg-ape-wma

Apply the bullets below in a later docs pass. Do not apply them from this worker.

## Implementation summary

- Added module `lib-decoder-ffmpeg` (Media3 1.10.1 decoder extension, Apache-2.0 Java sources)
  with a local FFmpeg 6.0.1 JNI build.
- FFmpeg decoder set: `flac alac pcm_mulaw pcm_alaw mp3 aac ac3 eac3 dca mlp truehd ape wmav1
  wmav2 wmapro`; built with `--disable-gpl --disable-nonfree` (LGPL-2.1-or-later only).
- ABIs: arm64-v8a, armeabi-v7a, x86, x86_64; all prebuilt `libffmpegJNI.so` files checked in under
  `lib-decoder-ffmpeg/src/main/jniLibs/` and 16 KB-page aligned.
- JNI init now forwards `bit_rate`, `block_align`, `bits_per_coded_sample`, raw sample rate and
  channel layout. `Format.codecs` selects `ape` / `wmav1` / `wmav2` / `wmapro`.
- New extractors: `ApeExtractor.kt` (Monkey's Audio 3.98+, descriptor + seek table + synthesized
  FFmpeg packet header) and `AsfExtractor.kt` (ASF header objects, WAVEFORMATEX /
  WAVEFORMATEXTENSIBLE, packet/payload parsing, block-align re-framing, packet-level seek map).
- `ExtraExtractorsFactory` registers both; `ExtraFormatSupport` advertises APE and WMA when the
  bundled probe finds the decoders; `ExtraFormatFileProbe` adds APE/ASF duration fallbacks.
- The external-audio mini player's lightweight ExoPlayer now enables Media3 extension renderers, so
  APE/WMA files opened from other apps play without going through the main queue first.
- The Jellyfin `media3-ffmpeg-decoder` dependency was removed and replaced by the local module; the
  module is included in all three flavors.

## docs/FEATURES.md

Replace the **Software decoding fallback** bullet in section 1 with:

```
- **Software decoding fallback** — A locally vendored Media3 FFmpeg decoder extension
  (`lib-decoder-ffmpeg`, FFmpeg 6.0.1 LGPL) is auto-loaded by the Media3 extension renderer for
  codecs MediaCodec cannot handle (e.g. ALAC, APE, WMA). The native build enables
  flac/alac/pcm_mulaw/pcm_alaw/mp3/aac/ac3/eac3/dca/mlp/truehd plus ape/wmav1/wmav2/wmapro, and the
  JNI bridge forwards the bit rate, block alignment, bits per coded sample and channel layout those
  decoders need. Custom Media3 extractors add AIFF/AIFC, DSF/DFF, APE and ASF/WMA v1/v2/Pro playback:
  AIFF is converted to the sink's little-endian PCM encodings, DSF/DFF 1-bit DSD is decimated to
  88.2 kHz PCM16 (DST-compressed DSDIFF is rejected), APE uses the Monkey's Audio descriptor and seek
  table (file versions 3.98 and newer), and ASF parses header objects plus WMA packet payloads with
  packet-level seeking. Song info reports the decoder actually bundled with the build.
```

## docs/MISSING_FEATURES.md

Replace the section-1 bullet **Extra format playback (APE, WMA)** with:

```
- **Extra format playback (APE, WMA)** - AIFF/AIFC, DSF/DSDIFF, APE and ASF/WMA v1/v2/Pro now play
  through custom Media3 extractors and the locally built FFmpeg decoder extension, with an opt-in
  supplementary indexer for files MediaStore misses and container/codec/decoder/bit-depth rows in
  song info. Still missing vs Musicolet: system-decoder switch and multi-threaded decode.
```

## docs/CODE_MAP.md

Add these entries next to the other `playback/extractor/` entries:

```
- `playback/extractor/ApeExtractor.kt` - Monkey's Audio parser and frame demuxer.
  - **Purpose:** Play .ape files without a platform extractor.
  - **Responsibilities:** Skip leading ID3v2, validate the 3.98+ descriptor, read the seek table,
    synthesize the little-endian [blocks, skip] packet header expected by FFmpeg, frame-aligned
    seek map, reject older file versions.
  - **Inputs:** Extractor input.
  - **Outputs:** Compressed APE samples, Format (extradata + bit depth) and SeekMap.
  - **Dependencies:** `ExtractorSupport`, Media3 extractor APIs.
  - **Consumed by:** `ExtraExtractorsFactory`.
  - **Related files:** `ExtractorSupport.kt`, `lib-decoder-ffmpeg/`.
  - **Notes:** Supports mono/stereo 8/16/24-bit APE; max frame count is bounded.

- `playback/extractor/AsfExtractor.kt` - ASF/WMA header and packet parser.
  - **Purpose:** Play WMA v1/v2/Pro inside ASF containers.
  - **Responsibilities:** Parse file/stream properties (WAVEFORMATEX and
    WAVEFORMATEXTENSIBLE), map codec tags to wmav1/wmav2/wmapro, scan packet headers into a seek
    table, parse payloads and re-chunk audio into block-align frames, derive WMA frame duration from
    sample rate/decode flags.
  - **Inputs:** Extractor input.
  - **Outputs:** Compressed WMA samples, Format (codec, extradata, block align, bit depth), SeekMap.
  - **Dependencies:** `ExtractorSupport`, Media3 extractor APIs.
  - **Consumed by:** `ExtraExtractorsFactory`.
  - **Related files:** `ExtractorSupport.kt`, `lib-decoder-ffmpeg/`.
  - **Notes:** WMA Lossless (0x0163) and WMA Voice are rejected as unsupported.

- `lib-decoder-ffmpeg/` - Local Media3 FFmpeg decoder extension.
  - **Purpose:** Ship the APE/WMA decoders and the extra JNI parameters Media3's stock bridge omits.
  - **Responsibilities:** Vendored Media3 1.10.1 `FfmpegLibrary`/`FfmpegAudioDecoder`/
    `FfmpegAudioRenderer` Java sources; `Format.codecs` codec selection; JNI forwarding of bit rate,
    block align, bits per coded sample and channel layout; prebuilt `libffmpegJNI.so` for four ABIs;
    consumer proguard keeps.
  - **Inputs:** `Format` fields and initialization data.
  - **Outputs:** Decoded PCM through Media3's extension renderer.
  - **Dependencies:** `media3-decoder`, `media3-exoplayer`, FFmpeg 6.0.1 static libraries.
  - **Consumed by:** `DefaultRenderersFactory` extension loading; app module dependency.
  - **Related files:** `ExtraExtractorsFactory.kt`, `BundledFfmpegProbe.kt`, module `README.md`.
  - **Notes:** LGPL-2.1-or-later FFmpeg build (no GPL/nonfree components).
```

Update existing entries:

- `playback/extractor/ExtraExtractorsFactory.kt`: purpose "Prepend AIFF/DSD/APE/ASF extractors";
  dependencies/related add `ApeExtractor`, `AsfExtractor`.
- `playback/extractor/ExtraFormatSupport.kt`: dependencies now include the local FFmpeg module and
  WMA probe checks wmav1/wmav2/wmapro.
- `playback/extractor/BundledFfmpegProbe.kt` notes: the local build now contains ape/wmav1/wmav2/
  wmapro, so APE/WMA report available.
- `data/local/extra/ExtraFormatFileProbe.kt`: add APE/ASF duration fallback responsibilities.

## AGENTS.md

In the Repository Code Map, replace:

```
- `playback/extractor/` — AIFF/DSD extra extractors, DSD decimator, FFmpeg capability probe and extra-format support.
```

with:

```
- `playback/extractor/` — AIFF/DSD/APE/ASF extra extractors, DSD decimator, FFmpeg capability probe and extra-format support; `lib-decoder-ffmpeg/` is a local Media3 FFmpeg extension (FFmpeg 6.0.1 LGPL) that adds ape/wmav1/wmav2/wmapro and forwards bit rate/block align/bits per coded sample through JNI.
```

Also add to the Tech Stack or build notes: `lib-decoder-ffmpeg` contributes prebuilt
`libffmpegJNI.so` for arm64-v8a/armeabi-v7a/x86/x86_64; rebuild recipe in
`lib-decoder-ffmpeg/README.md`.

## docs/agents/domain.md

- Change `69 ADRs, ADR-001 through ADR-069` to `70 ADRs, ADR-001 through ADR-070`.
- Append to the ADR summary paragraph: `ADR-070 replaces the Jellyfin FFmpeg AAR with a local LGPL
  Media3 FFmpeg extension and adds APE plus ASF/WMA v1/v2/Pro extractors; this supersedes the
  APE/WMA unplayable consequence of ADR-059.`

## New ADR

Create `docs/architecture/ADR-070-local-ffmpeg-ape-wma.md`:

```
# ADR-070: Local FFmpeg extension for APE and WMA

## Status

Accepted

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
  seek table), registered before Media3's default extractors.
- All flavors ship the module; APK size increases by ~0.5 MB across the four per-ABI splits
  (~0.15 MB per arm64-v8a APK) versus the Jellyfin artifact.

## Consequences

- APE (3.98+) and WMA v1/v2/Pro become playable and `.ape`/`.wma` files are indexed only when the
  bundled decoder is present; WMA Lossless and WMA Voice remain unsupported.
- The repository now carries native binaries; rebuilding them requires NDK 26.1.10909125, CMake and
  an MSYS2/POSIX host. The recipe is in `lib-decoder-ffmpeg/README.md`.
- The FFmpeg portion is LGPL-2.1-or-later and statically linked into the GPL-3.0 app; the build is
  reproducible from public FFmpeg source and contains no GPL/nonfree components.
- ADR-059's statement that APE/WMA remain unplayable is superseded.
```

## Decisions

- APE support starts at file version 3980 (Monkey's Audio 3.98, 2005). Older variants use a
  different bit-table layout and are rejected explicitly rather than decoded incorrectly.
- WMA Lossless (0x0163) and WMA Voice are not advertised even though the container parser sees them;
  the brief requested v1/v2/Pro only.
- WMA decoder parameters travel as `Format.initializationData[1]` (block align at offset 0, bits per
  coded sample at offset 4); APE uses a 4-byte bit-depth block at offset 0. Index 0 carries the APE
  extradata or the complete ASF WAVEFORMATEX/WAVEFORMATEXTENSIBLE: the vendored decoder slices the
  FFmpeg-specific bytes, while a platform MediaCodec decoder sees a normal CSD.
- The scanner and song-info screen keep using `BundledFfmpegProbe`, so a stripped or incompatible
  native build degrades to "decoder missing" instead of failing playback.

## APK size delta

Measured `libffmpegJNI.so` sizes (stripped):

| ABI | Jellyfin 1.9.0+1 | This build | Delta |
|---|---:|---:|---:|
| arm64-v8a | 1,462,200 | 1,572,600 | +110,400 |
| armeabi-v7a | 1,360,588 | 1,466,812 | +106,224 |
| x86 | 1,468,228 | 1,669,208 | +200,980 |
| x86_64 | 1,554,928 | 1,675,128 | +120,200 |
| **Total (4 splits)** | **5,845,944** | **6,383,748** | **+537,804 (~525 KB)** |

Per-ABI APK growth is the corresponding row; the universal APK grows by ~525 KB.

## Verification notes

- Compile gate: `:app:compileGithubDebugJavaWithJavac` (Kotlin + Java) passes.
- `llvm-nm` on the built `libavcodec.a` confirms `ff_ape_decoder`, `ff_wmav1_decoder`,
  `ff_wmav2_decoder` and `ff_wmapro_decoder`; `strings` on the stripped `.so` confirms the same
  decoder names and the JNI `ffmpegHasDecoder` symbol.
- `llvm-readelf -d` shows only platform libraries (`libandroid`, `liblog`, `libm`, `libdl`, `libc`);
  LOAD segments are 0x4000-aligned (16 KB page support).
- No Android device/emulator was available to this worker, so on-device APE/WMA playback and seeking
  are not runtime-verified. The APE demux arithmetic was cross-checked against `ffprobe` packet
  sizes/duration on a real `luckynight.ape` sample, and the ASF packet walk was cross-checked against
  locally generated wmav1/wmav2 files.
