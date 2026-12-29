# ssilencce LAME JNI encoder: vendored LAME 3.100 libmp3lame (LGPL-2.1,
# see lame/COPYING) plus the JNI bridge in lame_jni.cpp. Built by AGP
# externalNativeBuild with NDK 26.1.10909125 for the four ABIs declared in
# lib-encoder-lame/build.gradle.kts.

cmake_minimum_required(VERSION 3.22.1)

project(ssilencce_lame C CXX)

set(LAME_DIR "${CMAKE_CURRENT_SOURCE_DIR}/lame")

# Encoder sources only: the upstream mpglib decoder interface
# (mpglib_interface.c), the lame frontend and the i386/vector assembly
# routines are intentionally not vendored; the generic C paths are used.
set(LAME_SOURCES
        "${LAME_DIR}/libmp3lame/VbrTag.c"
        "${LAME_DIR}/libmp3lame/bitstream.c"
        "${LAME_DIR}/libmp3lame/encoder.c"
        "${LAME_DIR}/libmp3lame/fft.c"
        "${LAME_DIR}/libmp3lame/gain_analysis.c"
        "${LAME_DIR}/libmp3lame/id3tag.c"
        "${LAME_DIR}/libmp3lame/lame.c"
        "${LAME_DIR}/libmp3lame/newmdct.c"
        "${LAME_DIR}/libmp3lame/presets.c"
        "${LAME_DIR}/libmp3lame/psymodel.c"
        "${LAME_DIR}/libmp3lame/quantize.c"
        "${LAME_DIR}/libmp3lame/quantize_pvt.c"
        "${LAME_DIR}/libmp3lame/reservoir.c"
        "${LAME_DIR}/libmp3lame/set_get.c"
        "${LAME_DIR}/libmp3lame/tables.c"
        "${LAME_DIR}/libmp3lame/takehiro.c"
        "${LAME_DIR}/libmp3lame/util.c"
        "${LAME_DIR}/libmp3lame/vbrquantize.c"
        "${LAME_DIR}/libmp3lame/version.c")

add_library(ssilencce-lame SHARED
        lame_jni.cpp
        ${LAME_SOURCES})

target_include_directories(ssilencce-lame PRIVATE
        "${LAME_DIR}/include"
        "${LAME_DIR}/libmp3lame")

# The vendored sources include <config.h> only under HAVE_CONFIG_H; the
# hand-written Android one lives next to the sources (see its header).
target_compile_definitions(ssilencce-lame PRIVATE HAVE_CONFIG_H=1)

# AGP feeds Debug builds -O0 through the toolchain; encoding must stay fast
# in debug builds too, so force -O2 after the toolchain flags. LAME's
# upstream code emits benign warnings with modern clang (e.g. the
# SHIFT_IN_BITS_VALUE macro in VbrTag.c); keep the build log readable.
target_compile_options(ssilencce-lame PRIVATE
        -O2
        -Wno-shift-negative-value
        -Wno-unused-function
        -Wno-unused-variable)

find_library(android_log_lib log)

target_link_libraries(ssilencce-lame PRIVATE
        android
        ${android_log_lib})

# Enable 16 KB ELF alignment (same as lib-decoder-ffmpeg).
target_link_options(ssilencce-lame PRIVATE
        "-Wl,-z,max-page-size=16384")
