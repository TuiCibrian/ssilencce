# lib-decoder-ffmpeg

Local Media3 FFmpeg decoder extension (Apache-2.0 sources from `androidx.media3:1.10.1`) bundled
with an FFmpeg 6.0.1 build that adds Monkey's Audio and Windows Media Audio decoders:

`flac alac pcm_mulaw pcm_alaw mp3 aac ac3 eac3 dca mlp truehd ape wmav1 wmav2 wmapro`

The prebuilt JNI libraries under `src/main/jniLibs/<abi>/libffmpegJNI.so` are 16 KB-page aligned and
cover `arm64-v8a`, `armeabi-v7a`, `x86` and `x86_64`.

## Why this module exists

`org.jellyfin.media3:media3-ffmpeg-decoder:1.9.0+1` does not compile the APE/WMA decoders, and
Media3's stock JNI bridge only forwards extradata, sample rate and channel count. APE needs
`bits_per_coded_sample`; WMA needs `bit_rate`, `block_align` and `bits_per_coded_sample`. The
vendored `ffmpeg_jni.cc` and `FfmpegAudioDecoder.java` forward all three plus the channel layout.

## Rebuilding the native libraries

Tested with Android NDK `26.1.10909125`, CMake `3.31.1`, MSYS2 `make`/`gcc`, FFmpeg `n6.0.1` on a
Windows host. Run the recipe from the repository root; `REPO` keeps the module paths usable after
the per-ABI `cd`.

```bash
# Run from the repository root.
REPO=$(pwd)
NDK=${ANDROID_NDK_HOME:-$HOME/AppData/Local/Android/Sdk/ndk/26.1.10909125}
TOOL=$NDK/toolchains/llvm/prebuilt/windows-x86_64/bin
FFSRC=/c/Users/geode/AppData/Local/Temp/opencode/ffmpeg-src
FFBUILD=/c/Users/geode/AppData/Local/Temp/opencode/ffmpeg-build
FFLIBS=/c/Users/geode/AppData/Local/Temp/opencode/ffmpeg-libs
DECODERS=(flac alac pcm_mulaw pcm_alaw mp3 aac ac3 eac3 dca mlp truehd ape wmav1 wmav2 wmapro)

# 1. Acquire the FFmpeg 6.0.1 source.
mkdir -p "$FFSRC"
curl -L https://ffmpeg.org/releases/ffmpeg-6.0.1.tar.xz -o /tmp/ffmpeg-6.0.1.tar.xz
tar -xJf /tmp/ffmpeg-6.0.1.tar.xz -C "$FFSRC" --strip-components=1

# 2. Build FFmpeg static libraries for each ABI (LGPL only: no --enable-gpl/--enable-nonfree).
COMMON=(
  --target-os=android --enable-cross-compile --enable-static --disable-shared --disable-doc
  --disable-programs --disable-everything --disable-avdevice --disable-avformat --disable-swscale
  --disable-postproc --disable-avfilter --disable-symver --enable-swresample --disable-v4l2-m2m
  --disable-vulkan --disable-autodetect --disable-network --enable-pic --host-cc=gcc
  --extra-cflags="-fPIC -O2" --extra-ldflags="-fPIC"
)
for d in "${DECODERS[@]}"; do COMMON+=(--enable-decoder="$d"); done

build_abi() {
  abi=$1; arch=$2; cpu=$3; trip=$4
  shift 4
  mkdir -p "$FFBUILD/$abi" && cd "$FFBUILD/$abi" || exit 1
  "$FFSRC/configure" --arch="$arch" --cpu="$cpu" \
    --cc="$TOOL/$trip-clang" --cxx="$TOOL/$trip-clang++" \
    --nm="$TOOL/llvm-nm" --ar="$TOOL/llvm-ar" --ranlib="$TOOL/llvm-ranlib" \
    --strip="$TOOL/llvm-strip" "$@" "${COMMON[@]}" || exit 1
  make -j16 || exit 1
  mkdir -p "$FFLIBS/$abi"
  cp libavcodec/libavcodec.a libavutil/libavutil.a libswresample/libswresample.a "$FFLIBS/$abi/"
}

build_abi arm64-v8a aarch64 armv8-a aarch64-linux-android26
build_abi armeabi-v7a arm armv7-a armv7a-linux-androideabi26 \
  --extra-cflags="-march=armv7-a -mfloat-abi=softfp -fPIC -O2" \
  --extra-ldflags="-Wl,--fix-cortex-a8 -fPIC"
build_abi x86 x86 i686 i686-linux-android26 --disable-asm
build_abi x86_64 x86_64 x86-64 x86_64-linux-android26 --disable-asm

# 3. Build libffmpegJNI.so and copy it into src/main/jniLibs/<abi>/ for all four ABIs.
for abi in arm64-v8a armeabi-v7a x86 x86_64; do
  build_dir=/tmp/jni-$abi
  cmake -S "$REPO/lib-decoder-ffmpeg/src/main/jni" -B "$build_dir" -G Ninja \
    -DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" \
    -DANDROID_ABI="$abi" -DANDROID_PLATFORM=android-26 -DCMAKE_BUILD_TYPE=Release \
    -DFFMPEG_INCLUDE_DIR="$FFSRC" -DFFMPEG_BUILD_DIR="$FFBUILD" -DFFMPEG_LIBS_DIR="$FFLIBS"
  cmake --build "$build_dir"
  "$TOOL/llvm-strip" --strip-unneeded "$build_dir/libffmpegJNI.so"
  mkdir -p "$REPO/lib-decoder-ffmpeg/src/main/jniLibs/$abi"
  cp "$build_dir/libffmpegJNI.so" "$REPO/lib-decoder-ffmpeg/src/main/jniLibs/$abi/"
done
```

The checked-in files under `src/main/jniLibs/<abi>/` are stripped native libraries; their byte
sizes are native-library sizes, not measured packaged APK size deltas.

## License

The Java sources are Apache-2.0 (Android Open Source Project). The bundled FFmpeg libraries are
built from FFmpeg 6.0.1 without `--enable-gpl` or `--enable-nonfree`, i.e. under the
LGPL-2.1-or-later. They are statically linked into `libffmpegJNI.so`; the ssilencce app itself is
GPL-3.0. FFmpeg source and the build recipe are public. Licensing/relinking compliance of a
particular distribution has not been reviewed by legal counsel.
