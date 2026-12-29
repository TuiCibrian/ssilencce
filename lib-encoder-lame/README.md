# lib-encoder-lame

Local LAME MP3 encoder (JNI) used by the in-app downloads transcoder
(`LameMp3Transcoder`, github/fdroid flavors only) to produce MP3
128 kbps CBR 44.1 kHz files. Built by AGP `externalNativeBuild` (CMake)
with NDK `26.1.10909125` for `arm64-v8a`, `armeabi-v7a`, `x86` and
`x86_64`; the native library is `libssilencce-lame.so`, 16 KB-page aligned
like `libffmpegJNI.so` in `:lib-decoder-ffmpeg`.

## Provenance

Vendored from the official LAME 3.100 release tarball:

- Source: https://downloads.sourceforge.net/project/lame/lame/3.100/lame-3.100.tar.gz
- SHA-256: `ddfe36cab873794038ae2c1210557ad34857a4b6bdc515785d1da9e175b1da1e`
- License: LGPL-2.1 (see `src/main/cpp/lame/COPYING`, kept verbatim).

Included, unmodified except for the build glue around them:

- `lame/include/lame.h` — public encoder API.
- `lame/libmp3lame/*.c` / `*.h` — the encoder library sources listed in
  upstream `libmp3lame/Makefile.am`, minus `mpglib_interface.c` (the MP3
  *decoder* interface; not needed and pulls in `mpglib`).
- `lame/libmp3lame/vector/lame_intrin.h` — header-only file that `fft.c`
  and `quantize.c` include unconditionally (declarations only; no SIMD
  routines are compiled, the generic C paths are used).

Not vendored: the `lame` frontend, `mpglib`, the `i386`/`vector` assembly
routines, autotools files, and documentation. No upstream source was
modified; the only new C/C++ file authored for this module is the JNI
bridge (`src/main/cpp/lame_jni.cpp`) and the hand-written
`src/main/cpp/lame/libmp3lame/config.h` (stand-in for the
configure-generated header: Bionic feature macros plus the `ieee754_*`
typedef fallbacks from upstream `config.h.in`; the vendored sources
reference no `SIZEOF_*` macros).

## API

`com.ssilencce.encoder.lame.LameEncoder`:

- `init(sampleRate, channels[, bitrateKbps = 128, quality = 2, outputSampleRate = 44100])`
  — CBR (VBR off); LAME resamples internally to the output rate.
- `encode(pcm16Interleaved, samplesPerChannel): ByteArray?` — chunked;
  null on failure.
- `flush(): ByteArray?`, `close()` (idempotent).
- `isAvailable()` / `getVersion()` — load diagnostics; every method
  degrades to `false`/null instead of throwing when the `.so` is absent.

No ID3 tag is written by LAME (`lame_set_write_id3tag_automatic(gfp, 0)`);
tagging is the downloads pipeline's `DownloadTagWriter` job.

## Building

Normal app builds compile the library through Gradle:

```bash
./gradlew :app:assembleGithubDebug   # or :lib-encoder-lame:assembleDebug
```

To build the native library directly for one ABI (same CMake entry point):

```bash
NDK=${ANDROID_NDK_HOME:-$HOME/AppData/Local/Android/Sdk/ndk/26.1.10909125}
SDK_CMAKE=$HOME/AppData/Local/Android/Sdk/cmake/3.31.1/bin/cmake
$SDK_CMAKE -S lib-encoder-lame/src/main/cpp -B /tmp/lame-arm64 -G Ninja \
  -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a -DANDROID_PLATFORM=android-26 \
  -DCMAKE_BUILD_TYPE=Release
$SDK_CMAKE --build /tmp/lame-arm64
```

Measured `.so` sizes (Release, `llvm-strip --strip-unneeded`): arm64-v8a
471,480 B, armeabi-v7a 348,196 B, x86 475,068 B, x86_64 479,344 B. Debug
builds keep symbols and are roughly 3x larger unstripped. APK splits are
per-ABI, so a split APK grows by roughly its ABI's stripped size plus the
small Java class; the universal APK grows by the sum.

## License

LAME is LGPL-2.1-or-later (`src/main/cpp/lame/COPYING`); the library is
statically linked into `libssilencce-lame.so` and the ssilencce app itself
is GPL-3.0. LAME relinking/source-availability compliance for a particular
distribution has not been reviewed by legal counsel; the vendored sources
in this repository are the corresponding source for the bundled binary.
