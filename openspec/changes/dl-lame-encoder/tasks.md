# dl-lame-encoder tasks

- [x] Inspect inherited `Mp3Transcoder` contract, placeholder Koin bindings,
      `lib-decoder-ffmpeg` module pattern, and build wiring
- [x] Vendor LAME 3.100 (`libmp3lame` + `lame.h` + LGPL `COPYING`) with
      provenance README; pick Android `config.h` defines
- [x] `:lib-encoder-lame` module: `build.gradle.kts` (NDK 26.1.10909125,
      4 ABIs), CMakeLists, JNI `LameEncoder` (init/encode/flush/close),
      consumer ProGuard rules
- [x] Verify native sources compile for all four ABIs with the NDK clang
      (direct CMake Release builds, prior session — recorded in
      DOCS_DELTA) and encode correctly on host
      (48 kHz in -> all frames 128 kbps CBR @ 44.1 kHz out)
- [x] `LameMp3Transcoder` in `src/downloads`: MediaExtractor/MediaCodec →
      PCM16, chunked LAME encode at 128 kbps CBR / 44.1 kHz out, progress,
      cancellation, streaming (no full-file buffering)
- [x] Wire Koin binding + github/fdroid-only Gradle dependency; playstore
      untouched (no-op transcoder, no entry point)
- [x] Compile gate green (github + fdroid + playstore compiles,
      `:lib-encoder-lame:assembleDebug`); one diff self-review
      (build artifacts `.cxx/`/`build/` removed); DOCS_DELTA + STATUS
- [x] Narrowed continuation finish (fresh session, code unchanged):
      re-ran fdroid/playstore compiles + `:lib-encoder-lame:assembleDebug`
      via build-gate exit 0 (all 4 ABI `.so` produced; playstore
      UP-TO-DATE), one bounded own-delta review vs PATCH_BASE (findings
      recorded in DOCS_DELTA Decisions/Verification), artifacts removed
- [ ] Deferred to parent QA/build (no devices for feature workers):
      on-device 4-minute m4a + opus transcode acceptance and header check;
      exact APK size delta from a parent build (not claimed as measured)
