# DOCS_DELTA — dl-lame-encoder (run 12, in-app downloads)

Adds the MP3 encoder for the run-12 downloads pipeline: a new local module
`:lib-encoder-lame` (vendored LAME 3.100, JNI) + `LameMp3Transcoder` in
`src/downloads` (github/fdroid only), implementing the shared
`Mp3Transcoder` contract unchanged. No shared-contract (MusicCatalog
revision 2 / Deezer + song.link / no credentials), Room, version, string,
or manifest changes. Docs below are for docs-sync to apply; this worker
edited none of `${FEATURES,CODE_MAP,MISSING_FEATURES}.md` / `AGENTS.md`.

## Implementation summary

- `lib-encoder-lame/` (new local Android library module, mirrors
  `:lib-decoder-ffmpeg`):
  - `build.gradle.kts` — namespace `com.ssilencce.encoder.lame`,
    `compileSdk 37`, `minSdk 26`, `ndkVersion = "26.1.10909125"`,
    `externalNativeBuild` CMake, `abiFilters` arm64-v8a / armeabi-v7a /
    x86 / x86_64. Consumer ProGuard rules keep the JNI class/methods.
  - `src/main/cpp/CMakeLists.txt` — builds `libssilencce-lame.so` from
    `lame_jni.cpp` + the 19 vendored `libmp3lame` C sources; `-O2` forced
    (AGP Debug would otherwise be `-O0`); `-Wl,-z,max-page-size=16384`
    (16 KB alignment, same as the decoder module).
  - `src/main/cpp/lame_jni.cpp` — JNI bridge: init (CBR via `vbr_off` +
    `lame_set_brate`, quality, JOINT_STEREO/MONO, automatic ID3 disabled),
    chunked `lame_encode_buffer_interleaved` with a grown-on-demand scratch
    sized from the configured bitrate/duration, flush, close, version.
  - `src/main/cpp/lame/` — vendored, unmodified upstream files from
    `lame-3.100.tar.gz` (SHA-256
    `ddfe36cab873794038ae2c1210557ad34857a4b6bdc515785d1da9e175b1da1e`):
    `include/lame.h`, `libmp3lame/*.{c,h}` (encoder sources per upstream
    `Makefile.am` minus `mpglib_interface.c`), `libmp3lame/vector/lame_intrin.h`
    (header-only, included unconditionally by `fft.c`/`quantize.c`), and
    `COPYING` (LGPL-2.1, verbatim). Not vendored: frontend, mpglib, asm.
  - `src/main/cpp/lame/libmp3lame/config.h` — the only authored vendored
    file: hand-written stand-in for the configure-generated header
    (Bionic feature macros + `ieee754_*` typedef fallbacks; vendored
    sources use no `SIZEOF_*`).
  - `src/main/java/com/ssilencce/encoder/lame/LameEncoder.java` — Java API:
    `init(sampleRate, channels[, bitrateKbps=128, quality=2,
    outputSampleRate=44100])`, `encode(short[], samplesPerChannel)`,
    `flush()`, `close()`, `isAvailable()`/`getVersion()`. Load or native
    failure degrades to `false`/null, never throws.
  - `README.md` — provenance, tarball hash, inclusion/exclusion list,
    build recipe, measured library sizes, license notes.
- `app/src/downloads/java/com/ssilencce/data/download/LameMp3Transcoder.kt`
  (new) — `Mp3Transcoder` implementation: MediaExtractor audio track →
  MediaCodec decode (PCM16 or PCM_FLOAT output) → stereo PCM16 staging
  (8192-frame chunks) → `LameEncoder` at the decoded sample rate (LAME
  resamples internally to 44.1 kHz) → buffered MP3 file. Progress from
  presentation timestamps vs. track duration (1% throttle, final 1f);
  `Dispatchers.IO`; no full-file buffering; coroutine cancellation checked
  each chunk/dequeue round.
- Wiring: `settings.gradle.kts` includes `:lib-encoder-lame`;
  `app/build.gradle.kts` adds it as `githubImplementation` +
  `fdroidImplementation` only (playstore untouched: no-op transcoder, no
  native library, no entry point). The downloads Koin module now binds
  `single<Mp3Transcoder> { LameMp3Transcoder() }` (wave-0
  `PlaceholderMp3Transcoder` removed).

## Decisions

- Output is always stereo: mono sources duplicate their channel,
  multichannel sources keep the first two channels. Encoder rate is the
  decoded stream's rate; LAME's internal resampler produces the 44.1 kHz
  output (verified, see below).
- Failure contract: any failure returns `false` and deletes the output
  file only if this call opened it (an existing file at the output path is
  never deleted when the open never happened; `input == output` is
  rejected up front). Cancellation cleans up, deletes the partial file,
  then rethrows `CancellationException`.
- The encoder is initialized lazily from the decoder's first output format
  (falling back to the track format) and parameters are frozen once encoding
  starts: an `INFO_OUTPUT_FORMAT_CHANGED` after that point is not re-read, so
  a genuine mid-stream format change would be converted with the initial
  parameters (known limitation from the continuation own-delta review; the
  pipeline feeds single-format m4a/opus/webm tracks, where MediaCodec emits
  no mid-stream format change). Noted for parent QA/follow-up; not changed
  in this narrowed finish scope.
- `-O2` is forced via CMake `target_compile_options` so Debug builds also
  encode at usable speed; upstream sources are not edited for warnings.
- Emulator acceptance (4-minute m4a + opus → valid MP3) is deferred to the
  emulator-qa worker: Run-12 rules forbid devices for feature workers.
  Substituted evidence: host encode verification (below) + NDK/AGP builds
  for all four ABIs. QA should still run one real m4a and one opus/webm
  transcode on-device and parse the result (app `MetadataReader` or frame
  headers: MPEG-1 Layer III, 128 kbps index 9, 44100 Hz index 0).

## Verification

- Host smoke encode (prior session, recorded here not re-derived in the
  continuation; MSYS2 gcc, vendored sources + JNI-equivalent settings,
  3 s of 48 kHz stereo sine, `lame_set_out_samplerate(44100)`): 48,900-byte
  MP3, 117 frames, every frame bitrate index 9 (128 kbps) and sample-rate
  index 0 (44100 Hz), joint stereo — confirms CBR 128 @ 44.1 kHz output and
  LAME internal resampling from 48 kHz.
- Direct NDK CMake Release builds (prior session, recorded here; NDK
  26.1.10909125) for arm64-v8a,
  armeabi-v7a, x86, x86_64: all OK; JNI symbols exported; arm64 LOAD
  alignment 0x4000 (16 KB). Stripped `.so` sizes: arm64-v8a 471,480 B,
  armeabi-v7a 348,196 B, x86 475,068 B, x86_64 479,344 B (universal-APK sum
  1,774,088 B ≈ 1.69 MiB; per-ABI split delta ≈ its stripped size plus the
  small Java class; Debug keeps symbols, ~3x unstripped).
- Compile gate (`.orchestra/build-gate.ps1`) exit 0 for
  `:app:compileGithubDebugKotlin` (default gate), and in a second run for
  `:app:compileFdroidDebugKotlin`, `:app:compilePlaystoreDebugKotlin`
  (proves playstore compiles without the module) and
  `:lib-encoder-lame:assembleDebug` (proves the AGP externalNativeBuild
  wiring for all four ABIs).
- Continuation re-verification (fresh narrowed session, code unchanged):
  build-gate exit 0 for `:app:compileFdroidDebugKotlin`,
  `:app:compilePlaystoreDebugKotlin` (UP-TO-DATE — inputs unchanged since
  the prior green run) and `:lib-encoder-lame:assembleDebug` (native
  merge/strip/bundle tasks executed; `libssilencce-lame.so` produced for
  all four ABIs). AGP-stripped Debug `.so` sizes from that run: arm64-v8a
  530,424 B, armeabi-v7a 401,260 B, x86 547,172 B, x86_64 536,816 B
  (unstripped cxx objects ≈2.8x larger, e.g. arm64-v8a 1,492,264 B).
  Github compile was already green before the continuation and was not
  re-run. Build artifacts under `lib-encoder-lame/build` were removed
  after verification.
- Pending parent QA/build (explicitly NOT run or claimed here): on-device
  transcode of a 4-minute m4a and an opus file with MP3 header verification
  (feature workers may not use devices), and the exact APK size delta from
  a parent build. The stripped `.so` sizes above (direct Release record
  and AGP Debug) are the estimate for the per-ABI delta, not a measured
  APK delta.

## Docs bullets for docs-sync

### `docs/CODE_MAP.md` — add entries

- `lib-encoder-lame/build.gradle.kts` — Local LAME encoder library module
  (run-12 downloads): namespace `com.ssilencce.encoder.lame`, NDK
  `26.1.10909125` pinned, CMake `externalNativeBuild`, ABIs
  arm64-v8a/armeabi-v7a/x86/x86_64; consumed only by github/fdroid.
- `lib-encoder-lame/src/main/cpp/CMakeLists.txt` — Builds
  `libssilencce-lame.so` from the JNI bridge + vendored `libmp3lame`
  sources; forces `-O2`; 16 KB ELF page alignment.
- `lib-encoder-lame/src/main/cpp/lame_jni.cpp` — JNI bridge to LAME 3.100:
  CBR init (128 kbps default, quality 2), interleaved PCM16 chunk encode
  with bitrate-sized scratch buffer, flush/close/version; no automatic
  ID3 (tagging is `DownloadTagWriter`'s job).
- `lib-encoder-lame/src/main/cpp/lame/` — Vendored unmodified LAME 3.100
  release files (`lame.h`, `libmp3lame` encoder sources minus
  `mpglib_interface.c`, header-only `vector/lame_intrin.h`, LGPL `COPYING`)
  plus the authored Android `config.h` stand-in; see module README for
  provenance (tarball URL + SHA-256) and exclusions.
- `lib-encoder-lame/src/main/java/com/ssilencce/encoder/lame/LameEncoder.java`
  — Java encoder API (init/encode/flush/close, `isAvailable`/`getVersion`);
  native-load failure degrades to false/null instead of throwing.
- `lib-encoder-lame/README.md` — Provenance, build recipe, measured
  per-ABI library sizes, LGPL notes.
- `app/src/downloads/java/com/ssilencce/data/download/LameMp3Transcoder.kt`
  — Streaming `Mp3Transcoder`: MediaExtractor/MediaCodec decode of
  m4a/opus/webm to PCM16/float, stereo conversion, chunked LAME encode to
  MP3 128 kbps CBR 44.1 kHz (LAME resamples), timestamp progress,
  cancellation-safe partial-file cleanup.
- Update `settings.gradle.kts` / `app/build.gradle.kts` module notes:
  `:lib-encoder-lame` is included in settings and depended on only by the
  github/fdroid flavors.

### `AGENTS.md` — Repository Code Map

- Root & Build Configuration: add `lib-encoder-lame/` next to
  `lib-decoder-ffmpeg/` (local LAME 3.100 JNI encoder module, CMake
  externalNativeBuild, NDK 26.1.10909125, four ABIs, 16 KB aligned;
  github/fdroid only). In the Tech Stack / FFmpeg decoding area, note MP3
  *encoding* for downloads uses this LAME module (the FFmpeg build remains
  decode-only). In `data/`, note the downloads transcoder implementation
  lives in `src/downloads` as `LameMp3Transcoder`. Update the
  `:app` + local-library build sentence to include `:lib-encoder-lame`.

### `docs/FEATURES.md`

- No standalone bullet from this worker (the user-facing feature is the
  run-12 downloads pipeline, documented by its owning worker). When that
  section lands, its transcoding bullet should read approximately:
  "Downloaded audio is transcoded locally with the vendored LAME 3.100
  encoder (`:lib-encoder-lame`) to MP3 128 kbps CBR 44.1 kHz (github/fdroid
  only; playstore has no downloads)."

### `docs/MISSING_FEATURES.md`

- No change: removing any downloads-related gap requires the full
  pipeline (matcher/catalog/manager/UI), not the encoder alone.

### ADR (docs-sync assigns the next number, in the run-12 downloads ADR)

- Decision text to fold in: "MP3 encoding for downloads uses LAME 3.100
  (LGPL-2.1) vendored into the new local module `:lib-encoder-lame`,
  built by CMake `externalNativeBuild` with NDK 26.1.10909125 for
  arm64-v8a/armeabi-v7a/x86/x86_64 (16 KB-aligned `libssilencce-lame.so`,
  ~0.33–0.46 MiB stripped per ABI). The existing FFmpeg build stays
  decode-only and GPL-free. The encoder is a github/fdroid-only
  dependency; playstore ships no downloads feature and no encoder.
  LAME writes no ID3 tag; `DownloadTagWriter` owns tagging. YT audio is
  decoded with MediaExtractor/MediaCodec and fed to LAME at its native
  rate — LAME resamples internally to the 44.1 kHz output."
- Consequences to state: per-ABI APK growth ≈ stripped `.so` sizes above
  (exact APK delta pending parent build); LGPL source
  availability is satisfied by the vendored sources + module README
  provenance; no legal review of a specific distribution has been done
  (same caveat style as the FFmpeg decoder README).
